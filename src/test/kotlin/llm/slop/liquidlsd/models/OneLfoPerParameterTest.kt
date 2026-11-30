package llm.slop.liquidlsd.models

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import llm.slop.liquidlsd.parameters.CvModulator
import org.junit.jupiter.api.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OneLfoPerParameterTest {

    private val lfoA = CvModulator(sourceId = "lfo", id = "a")
    private val lfoB = CvModulator(sourceId = "lfo", id = "b")
    private val audio = CvModulator(sourceId = "audio_amp", id = "audio", bypassed = true)

    @Test
    fun `a leftover second LFO is dropped and other sources stay`() {
        assertEquals(listOf(lfoA, audio), oneLfoPerParameter(listOf(lfoA, lfoB.copy(bypassed = true), audio)))
    }

    @Test
    fun `the live LFO wins over an earlier muted one`() {
        val mutedFirst = lfoA.copy(bypassed = true)
        assertEquals(listOf(lfoB), oneLfoPerParameter(listOf(mutedFirst, lfoB)))
    }

    @Test
    fun `all muted keeps the first`() {
        val a = lfoA.copy(bypassed = true)
        assertEquals(listOf(a), oneLfoPerParameter(listOf(a, lfoB.copy(bypassed = true))))
    }

    @Test
    fun `no stock source ships two LFO modulators on one parameter`() {
        val dir = File("src/main/resources/stock_defaults/sources")
        val files = dir.listFiles { f -> f.extension == "json" }.orEmpty()
        assertTrue(files.isNotEmpty(), "no stock sources found in $dir")
        val offenders = mutableListOf<String>()
        for (file in files) {
            val params = Json.parseToJsonElement(file.readText()).jsonObject["parameters"] as? JsonObject ?: continue
            for ((key, param) in params) {
                val mods = param.jsonObject["modulators"] as? JsonArray ?: continue
                val lfos = mods.count { it.jsonObject["sourceId"]?.jsonPrimitive?.content == "lfo" }
                if (lfos > 1) offenders += "${file.name} $key"
            }
        }
        assertEquals(emptyList(), offenders)
    }
}
