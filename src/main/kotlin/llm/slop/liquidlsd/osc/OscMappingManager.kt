package llm.slop.liquidlsd.osc

import llm.slop.liquidlsd.parameters.RandHold
import llm.slop.liquidlsd.parameters.SlewTarget
import llm.slop.liquidlsd.macro.MacroOscBridge
import llm.slop.liquidlsd.parameters.ParameterResolver
import llm.slop.liquidlsd.parameters.SoftTakeover
import llm.slop.liquidlsd.rendering.Mixer
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import mu.KotlinLogging
import java.io.File
import java.util.concurrent.ConcurrentHashMap

internal fun sanitiseOscProfileName(name: String): String {
    val trimmed = name.trim()
    if (trimmed.contains("/") || trimmed.contains("\\") || trimmed.contains("..") || trimmed.any { it.code == 0 }) {
        throw IllegalArgumentException("Invalid characters in OSC profile name: $name")
    }
    if (!trimmed.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
        throw IllegalArgumentException("OSC profile name must contain only alphanumeric characters, underscores, and hyphens: $name")
    }
    return trimmed
}

internal fun oscProfileFile(oscDir: File, profileName: String): File {
    val safeName = sanitiseOscProfileName(profileName)
    val file = File(oscDir, "$safeName.json")
    val rootPath = oscDir.canonicalFile.toPath()
    val filePath = file.canonicalFile.toPath()
    require(filePath.startsWith(rootPath)) { "OSC profile path escapes library/osc: $profileName" }
    return file
}

@Serializable
enum class OscTakeoverMode {
    IMMEDIATE,       // Immediately jumps to the incoming OSC value
    SOFT_TAKEOVER    // Waits until the incoming value crosses the current parameter value
}

@Serializable
data class OscControlMapping(
    val parameterPath: String = "",
    val minVal: Float = 0f,
    val maxVal: Float = 1f,
    val inverted: Boolean = false,
    val slewMs: Float = 0f,
    val takeoverMode: OscTakeoverMode = OscTakeoverMode.IMMEDIATE,
    // The range the raw incoming OSC value is expected in (e.g. 0..127 for a MIDI-CC-style
    // controller, -1..1 for a bipolar surface), rescaled to 0..1 before minVal/maxVal output
    // scaling below. Defaults to 0..1 so existing profiles (saved before this field existed)
    // keep behaving exactly as before.
    val inputMin: Float = 0f,
    val inputMax: Float = 1f
)

@Serializable
data class OscMappingProfile(
    val profileName: String,
    // Keyed by OSC address. Multi-argument vector messages (e.g. TouchOSC "/2/xy") are
    // unpacked and keyed as "<address>/<argIndex>" (e.g. "/2/xy/0", "/2/xy/1").
    val mappings: Map<String, OscControlMapping> = emptyMap()
)

/**
 * Maps inbound OSC addresses to application parameters (min/max clamp, invert, slew,
 * soft takeover), forwards `/macro/<bankId>/knob/N` to [MacroOscBridge],
 * unpacks multi-argument vector messages (TouchOSC XY pads) into individually
 * addressable components, and persists mapping profiles as JSON under `library/osc/`.
 */
object OscMappingManager {
    private val logger = KotlinLogging.logger {}
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }
    private val oscDir = File("library/osc")

    var activeProfileName = "default"
        private set

    private var activeProfile = OscMappingProfile("Default Profile")

    private val hasTakenOver = ConcurrentHashMap<String, Boolean>()
    private val lastPhysicalScaled = ConcurrentHashMap<String, Float>()

    private class SlewState {
        var hasTarget = false
        var targetValue = 0f
        var hasSmoothed = false
        var smoothedValue = 0f
    }
    private val slewStates = ConcurrentHashMap<String, SlewState>()

    private var lastUpdateTimeNanos = System.nanoTime()

    private val feedbackListener = MacroOscBridge.MacroFeedbackListener { address, value ->
        OscEngine.sendFloat(address, value)
    }

    init {
        if (!oscDir.exists()) oscDir.mkdirs()
        loadProfile(activeProfileName)
        MacroOscBridge.addListener(feedbackListener)
    }

    fun listProfiles(): List<String> {
        val files = oscDir.listFiles { _, name -> name.endsWith(".json") } ?: emptyArray()
        val list = files.map { it.nameWithoutExtension }.sorted().toMutableList()
        if (list.isEmpty()) list.add("default")
        return list
    }

    fun loadProfile(profileName: String) {
        val safeProfileName = try { sanitiseOscProfileName(profileName) } catch (e: Exception) { "default" }
        val file = oscProfileFile(oscDir, safeProfileName)
        if (file.exists()) {
            try {
                val content = file.readText()
                activeProfile = json.decodeFromString<OscMappingProfile>(content)
                activeProfileName = safeProfileName
                logger.info { "Loaded OSC mapping profile: $safeProfileName" }
            } catch (e: Exception) {
                logger.error(e) { "Failed to load OSC profile: $safeProfileName" }
                llm.slop.liquidlsd.utils.AtomicFile.keepUnreadable(file, "OSC profile ${file.name}")
            }
        } else {
            activeProfile = OscMappingProfile(safeProfileName)
            activeProfileName = safeProfileName
            saveActiveProfile()
        }
        resetRuntimeState()
    }

    fun saveActiveProfile() {
        val file = oscProfileFile(oscDir, activeProfileName)
        try {
            llm.slop.liquidlsd.utils.AtomicFile.write(file, json.encodeToString(activeProfile))
            logger.info { "Saved OSC mapping profile: $activeProfileName" }
        } catch (e: Exception) {
            logger.error(e) { "Failed to save OSC profile: $activeProfileName" }
        }
    }

    fun deleteProfile(profileName: String): Boolean {
        if (profileName == "default") return false
        val safeProfileName = try { sanitiseOscProfileName(profileName) } catch (e: Exception) { return false }
        val file = oscProfileFile(oscDir, safeProfileName)
        return try {
            val deleted = file.delete()
            if (deleted && activeProfileName == safeProfileName) loadProfile("default")
            deleted
        } catch (e: Exception) {
            logger.error(e) { "Failed to delete OSC profile: $safeProfileName" }
            false
        }
    }

    fun getMappings(): Map<String, OscControlMapping> = activeProfile.mappings
    fun getMappingForAddress(address: String): OscControlMapping? = activeProfile.mappings[address]
    fun hasMapping(address: String): Boolean = activeProfile.mappings.containsKey(address)

    /** Reverse lookup: the OSC address bound to [parameterPath], or null if unmapped. */
    fun getAddressForParameter(parameterPath: String): String? =
        activeProfile.mappings.entries.find { it.value.parameterPath == parameterPath }?.key

    fun addMapping(address: String, mapping: OscControlMapping) {
        val newMappings = activeProfile.mappings.toMutableMap()
        newMappings[address] = mapping
        activeProfile = activeProfile.copy(mappings = newMappings)
        resetRuntimeState()
    }

    fun updateMapping(address: String, mapping: OscControlMapping) = addMapping(address, mapping)

    fun removeMapping(address: String) {
        val newMappings = activeProfile.mappings.toMutableMap()
        newMappings.remove(address)
        activeProfile = activeProfile.copy(mappings = newMappings)
        resetRuntimeState()
    }

    fun clearAllMappings() {
        activeProfile = activeProfile.copy(mappings = emptyMap())
        resetRuntimeState()
    }

    /** Re-arms soft takeover for every mapping whose target is [path]: software moved it, so the controller must pick it up again. */
    fun rearmTakeoverForPath(path: String) {
        activeProfile.mappings.forEach { (address, mapping) ->
            if (mapping.parameterPath == path) hasTakenOver.remove(address)
        }
    }

    private fun resetRuntimeState() {
        hasTakenOver.clear()
        lastPhysicalScaled.clear()
        slewStates.clear()
    }

    fun isSoftTakeoverActive(address: String): Boolean {
        val mapping = activeProfile.mappings[address]
        if (mapping?.takeoverMode == OscTakeoverMode.SOFT_TAKEOVER) {
            return hasTakenOver[address] ?: false
        }
        return true
    }
    fun getPhysicalPosition(address: String): Float? = lastPhysicalScaled[address]

    private fun asFloat(arg: Any): Float? = when (arg) {
        is Float -> arg
        is Int -> arg.toFloat()
        else -> null
    }

    /**
     * Dispatches an inbound OSC message. If OSC Learn is armed, the message is consumed
     * to establish a new binding instead of being routed normally. Otherwise, `/macro/<bankId>/knob/N`
     * and `/macro/<bankId>/switch/N` are forwarded straight to [MacroOscBridge]; multi-argument vector
     * messages (e.g. TouchOSC "/2/xy") are unpacked per-component; everything else is
     * resolved against the active mapping profile.
     */
    fun onOscMessage(message: OscMessage, mixer: Mixer) {
        if (OscLearnState.isLearning()) {
            OscLearnState.captureLearnedAddress(message)
            return
        }

        if (message.address.startsWith("/macro/")) {
            val value = message.args.firstNotNullOfOrNull { asFloat(it) } ?: return
            MacroOscBridge.handleOscMessage(message.address, value)
            return
        }

        if (message.args.size > 1) {
            message.args.forEachIndexed { index, arg ->
                val value = asFloat(arg) ?: return@forEachIndexed
                dispatchToParameter("${message.address}/$index", value, mixer)
            }
        } else {
            val value = message.args.firstNotNullOfOrNull { asFloat(it) } ?: return
            dispatchToParameter(message.address, value, mixer)
        }
    }

    /**
     * Formats a user-friendly label for a parameter path, handling both base paths
     * and nested modulator variables (e.g. "Deck A/geometry/zoom [Speed]").
     */
    fun formatDisplayPath(parameterPath: String): String {
        if (parameterPath.contains(":mod/")) {
            val base = parameterPath.substringBefore(":mod/")
            val remainder = parameterPath.substringAfter(":mod/")
            val prop = remainder.substringAfter("/")
            val label = llm.slop.liquidlsd.parameters.ModulatorPropertyAccessor.formatPropertyLabel(prop)
            return "$base [$label]"
        }
        return parameterPath
    }

    /**
     * Resolves an OSC mapping parameter path to a getter and setter.
     * Supports both direct parameters (e.g. "Mixer/crossfade") and nested modulator
     * variables (e.g. "Deck A/geometry/zoom:mod/<modulator id>/subdivision"; a numeric id is a legacy list position).
     */
    private fun resolveTarget(mixer: Mixer, parameterPath: String): Pair<(() -> Float?), ((Float) -> Unit)>? {
        if (parameterPath.contains(":mod/")) {
            val baseParamPath = parameterPath.substringBefore(":mod/")
            val remainder = parameterPath.substringAfter(":mod/")
            val modRef = remainder.substringBefore("/").ifEmpty { return null }
            val propName = remainder.substringAfter("/")
            val param = ParameterResolver.findParameterByPath(mixer, baseParamPath) ?: return null
            val getter: () -> Float? = {
                llm.slop.liquidlsd.parameters.ModulatorPropertyAccessor.findByPathRef(param, modRef)?.let { llm.slop.liquidlsd.parameters.ModulatorPropertyAccessor.get(it, propName, param) }
            }
            val setter: (Float) -> Unit = { v ->
                llm.slop.liquidlsd.parameters.ModulatorPropertyAccessor.findByPathRef(param, modRef)?.let { llm.slop.liquidlsd.parameters.ModulatorPropertyAccessor.set(it, propName, v, param) }
            }
            return Pair(getter, setter)
        } else {
            val param = ParameterResolver.findParameterByPath(mixer, parameterPath) ?: return null
            val getter: () -> Float? = { param.baseValue }
            val setter: (Float) -> Unit = { v -> param.baseValue = v }
            return Pair(getter, setter)
        }
    }

    private fun dispatchToParameter(key: String, rawValue: Float, mixer: Mixer) {
        val mapping = activeProfile.mappings[key] ?: return
        if (llm.slop.liquidlsd.macro.MacroEngine.mappingSuspendReason(mapping.parameterPath) != null) return
        val (getter, setter) = resolveTarget(mixer, mapping.parameterPath) ?: return

        var norm = if (mapping.inputMax != mapping.inputMin) {
            ((rawValue - mapping.inputMin) / (mapping.inputMax - mapping.inputMin)).coerceIn(0f, 1f)
        } else {
            rawValue.coerceIn(0f, 1f)
        }
        if (mapping.inverted) norm = 1f - norm
        val scaledTarget = mapping.minVal + norm * (mapping.maxVal - mapping.minVal)

        val prevPhys = lastPhysicalScaled[key]
        lastPhysicalScaled[key] = scaledTarget

        if (mapping.takeoverMode == OscTakeoverMode.SOFT_TAKEOVER) {
            val alreadyTakenOver = hasTakenOver[key] ?: false
            if (!alreadyTakenOver) {
                val currentVal = getter() ?: 0f
                val tolerance = (mapping.maxVal - mapping.minVal) * SoftTakeover.TOLERANCE_FRACTION
                if (SoftTakeover.caught(prevPhys, scaledTarget, currentVal, tolerance)) hasTakenOver[key] = true
            }
        } else {
            hasTakenOver[key] = true
        }

        if (hasTakenOver[key] != true) return

        val state = slewStates.getOrPut(key) { SlewState() }
        if (!mapping.parameterPath.contains(":mod/")) ParameterResolver.findParameterByPath(mixer, mapping.parameterPath)?.holdFromRand()
        state.targetValue = scaledTarget
        state.hasTarget = true
        if (mapping.slewMs <= 0f) {
            setter(scaledTarget)
            state.smoothedValue = scaledTarget
            state.hasSmoothed = true
        }
    }

    /** Per-frame slew smoothing convergence for OSC-mapped parameters with `slewMs > 0`. */
    fun update(mixer: Mixer) {
        val nowNanos = System.nanoTime()
        val dtSeconds = ((nowNanos - lastUpdateTimeNanos) / 1_000_000_000.0).toFloat().coerceIn(0.0001f, 0.1f)
        lastUpdateTimeNanos = nowNanos

        for ((key, mapping) in activeProfile.mappings) {
            if (mapping.slewMs <= 0f) continue
            val state = slewStates[key] ?: continue
            if (!state.hasTarget) continue
            if (llm.slop.liquidlsd.macro.MacroEngine.mappingSuspendReason(mapping.parameterPath) != null) continue
            val (getter, setter) = resolveTarget(mixer, mapping.parameterPath) ?: continue
            // Handed back to Rand mid-slew: the target is the hand's, so it goes too.
            if (!mapping.parameterPath.contains(":mod/") &&
                ParameterResolver.findParameterByPath(mixer, mapping.parameterPath)?.randHold == RandHold.RELEASING
            ) {
                state.hasTarget = false
                state.hasSmoothed = false
                continue
            }

            val current = if (state.hasSmoothed) state.smoothedValue else (getter() ?: 0f)
            val tau = (mapping.slewMs / 1000f).coerceAtLeast(0.001f)
            val alpha = (1.0f - kotlin.math.exp(-dtSeconds / tau)).coerceIn(0.01f, 1.0f)
            val nextVal = current + (state.targetValue - current) * alpha
            state.smoothedValue = nextVal
            state.hasSmoothed = true
            if (SlewTarget.converged(current, nextVal, state.targetValue, mapping.maxVal - mapping.minVal)) {
                // Stop writing, so that whatever moves the parameter next (Rand, a load, the UI) is not undone.
                setter(state.targetValue)
                state.hasTarget = false
                state.hasSmoothed = false
            } else {
                setter(nextVal)
            }
        }
    }
}
