import java.util.zip.ZipFile

import java.io.File
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.time.Duration

plugins {
    // Kotlin: version 2.3.0 (supports JDK 25+). Do not update automatically.
    kotlin("jvm") version "2.3.0"
    kotlin("plugin.serialization") version "2.3.0"
    application
    // Shadow plugin: version 9.0.0 (com.gradleup.shadow). Do not update automatically.
    id("com.gradleup.shadow") version "9.0.0"
    id("com.github.ben-manes.versions") version "0.51.0"
}

group = "llm.slop"
version = findProperty("version")?.takeIf { it != "unspecified" } ?: "0.9.1"

repositories {
    mavenCentral()
}

// -Pflames=true builds the Fractal Flame source (src/flame/, src/flameTest/, the curated Garden presets and the flame tools).
// Off by default, so release builds (CI's packageZips) leave it out: its provenance is unresolved (docs/developer/clean_room_provenance.md).
// checkNoFlames fails a flameless package that still carries any of it.
val flames = (findProperty("flames") as String?)?.toBoolean() ?: false

val lwjglVersion = "3.3.3"
// imgui-java: 1.92.7.1 (Dear ImGui 1.92, universal macOS arm64/x64). See docs/developer/imgui_upgrade_guide.md.
val imguiVersion = "1.92.7.1"

dependencies {
    // Kotlin
    implementation(kotlin("stdlib"))
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")

    // LWJGL - Core
    implementation(platform("org.lwjgl:lwjgl-bom:$lwjglVersion"))
    implementation("org.lwjgl:lwjgl")
    implementation("org.lwjgl:lwjgl-glfw")
    implementation("org.lwjgl:lwjgl-opengl")
    implementation("org.lwjgl:lwjgl-stb")

    // LWJGL - Natives for all platforms
    val lwjglNativesList = listOf("natives-linux", "natives-windows", "natives-macos", "natives-macos-arm64", "natives-linux-arm64")
    lwjglNativesList.forEach { platform ->
        runtimeOnly("org.lwjgl:lwjgl:$lwjglVersion:$platform")
        runtimeOnly("org.lwjgl:lwjgl-glfw:$lwjglVersion:$platform")
        runtimeOnly("org.lwjgl:lwjgl-opengl:$lwjglVersion:$platform")
        runtimeOnly("org.lwjgl:lwjgl-stb:$lwjglVersion:$platform")
    }

    // ImGui
    implementation("io.github.spair:imgui-java-binding:$imguiVersion")
    implementation("io.github.spair:imgui-java-lwjgl3:$imguiVersion")
    implementation("io.github.spair:imgui-java-natives-linux:$imguiVersion")
    implementation("io.github.spair:imgui-java-natives-windows:$imguiVersion")
    implementation("io.github.spair:imgui-java-natives-macos:$imguiVersion")

    // JACK Audio (Linux only - will add fallbacks later)
    implementation("org.jaudiolibs:jnajack:1.4.0")

    // Native interop (POSIX ioctl on Linux, Cocoa on macOS)
    implementation("net.java.dev.jna:jna:5.19.1")

    // Logging
    implementation("io.github.microutils:kotlin-logging-jvm:3.0.5")
    implementation("ch.qos.logback:logback-classic:1.5.38")

    // Testing
    testImplementation(kotlin("test"))
    testImplementation("io.mockk:mockk:1.13.8")
}

application {
    mainClass.set("llm.slop.liquidlsd.MainKt")
}

// Every test task: deletes never go to the developer's real system trash.
tasks.withType<Test> {
    systemProperty("lsd.noTrash", "true")
}

tasks.test {
    useJUnitPlatform {
        if (!project.hasProperty("testISF")) {
            excludeTags("isf-library")
        }
        // Excluded by default: these open real JACK/PipeWire or Java Sound devices against the
        // live system audio graph. A native hang here previously blocked the whole test task
        // forever with no error, and disrupted unrelated apps (e.g. VLC) sharing the graph.
        excludeTags("audio-hardware")
    }
    // Backstop so a future hang (native call, live-graph negotiation, etc.) fails the build
    // instead of blocking it indefinitely.
    timeout.set(Duration.ofMinutes(10))
}

val testISFLibrary = tasks.register<Test>("testISFLibrary") {
    group = "verification"
    description = "Runs the comprehensive ISF user library test suite against ~/.local/share/isf"
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    useJUnitPlatform {
        includeTags("isf-library")
    }
    timeout.set(Duration.ofMinutes(10))
}

val testAudioHardware = tasks.register<Test>("testAudioHardware") {
    group = "verification"
    description = "Opt-in only: runs tests that open real JACK/PipeWire or Java Sound audio " +
        "devices against the live system audio graph. Not run by default or in CI, since it " +
        "touches the live desktop audio session and can hang or disrupt other running audio apps."
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    useJUnitPlatform {
        includeTags("audio-hardware")
    }
    // Per-task backstop; individual tests also carry a JUnit5 @Timeout(threadMode = SEPARATE_THREAD)
    // so a native hang fails that one test instead of stalling the whole run.
    timeout.set(Duration.ofMinutes(2))
}

kotlin {
    // JDK 17 toolchain — Gradle auto-detects the provisioned JDK at ~/.gradle/jdks.
    // Produces JDK 17-compatible bytecode for cross-platform distribution.
    jvmToolchain(17)
    sourceSets {
        main {
            kotlin.exclude("**/ANDROID-REFERENCE/**")
            if (flames) kotlin.srcDir("src/flame/kotlin")
        }
        test {
            if (flames) kotlin.srcDir("src/flameTest/kotlin")
        }
    }
}

sourceSets {
    main { if (flames) resources.srcDir("src/flame/resources") }
}

tasks.withType<JavaExec> {
    jvmArgs(
        "-ea",
        "-XX:+UseZGC",
        "-XX:MaxGCPauseMillis=2",
        "-Xms512m",
        "-Xmx2g",
        "--enable-native-access=ALL-UNNAMED"
    )
    if (System.getProperty("os.name").lowercase().contains("mac")) {
        jvmArgs("-XstartOnFirstThread")
    }
}

// Render on the NVIDIA GPU (PRIME offload) when running from Gradle on Linux. Skip with -PnoNvidia.
tasks.named<JavaExec>("run") {
    // -PrunDir=<dir>: run with another working directory, so the app reads that directory's library/ and preferences
    // (scripts/render_tour.sh --library stages one there).
    (project.findProperty("runDir") as String?)?.let { workingDir = file(it) }
    // NVIDIA's threaded optimizations held on to about 20 MB of memory a minute under X11. Same as the Linux launchers.
    if (System.getProperty("os.name").lowercase().contains("linux") && System.getenv("__GL_THREADED_OPTIMIZATIONS") == null) {
        environment("__GL_THREADED_OPTIMIZATIONS", "0")
    }
    if (System.getProperty("os.name").lowercase().contains("linux") && !project.hasProperty("noNvidia")) {
        environment("__NV_PRIME_RENDER_OFFLOAD", "1")
        environment("__GLX_VENDOR_LIBRARY_NAME", "nvidia")
        environment("__VK_LAYER_NV_optimus", "NVIDIA_only")
    }
}

val generateDocs = tasks.register("generateDocs") {
    group = "documentation"
    description = "Generates HTML documentation using mkdocs if available."
    inputs.files(fileTree("docs"), "mkdocs.yml")
    outputs.dir("src/main/resources/docs")

    // Captured at configuration time — `project.projectDir` can't be read inside doLast under the
    // configuration cache (Task.project is unavailable at execution time).
    val docsOutputDir = layout.projectDirectory.dir("src/main/resources/docs").asFile

    // Gradle 9: exec is no longer available on Project; use providers.exec or ProcessBuilder directly.
    doLast {
        val hasMkdocs = try {
            val pb = ProcessBuilder("mkdocs", "--version")
            val proc = pb.start()
            proc.waitFor() == 0
        } catch (e: java.io.IOException) {
            false
        }

        if (hasMkdocs) {
            val result = ProcessBuilder("mkdocs", "build", "-d", docsOutputDir.absolutePath)
                .inheritIO()
                .start()
                .waitFor()
            if (result != 0) throw GradleException("mkdocs build failed with exit code $result")
        } else {
            logger.info("mkdocs executable not found. Skipping documentation generation; using existing resource files if present.")
        }
    }
}

tasks.withType<Jar> {
    manifest {
        attributes(
            "Implementation-Title" to "Liquid LSD",
            "Implementation-Version" to project.version
        )
    }
}

abstract class SyncDefaultsTask : DefaultTask() {
    @get:Internal
    abstract val libraryDir: DirectoryProperty

    @get:Internal
    abstract val defaultsDir: DirectoryProperty

    @TaskAction
    fun sync() {
        val lib = libraryDir.get().asFile
        val def = defaultsDir.get().asFile
        val presetsSrc = File(lib, "presets")
        val presetsDest = File(def, "presets")
        if (presetsSrc.exists()) {
            presetsDest.mkdirs()
            presetsSrc.listFiles { f -> f.isFile && f.extension.lowercase() == "lsd" }?.forEach { f ->
                f.copyTo(File(presetsDest, f.name), overwrite = true)
                println("Synced preset to defaults: ${f.name}")
            }
        }
        val playlistsSrc = File(lib, "playlists")
        val playlistsDest = File(def, "playlists")
        if (playlistsSrc.exists()) {
            playlistsDest.mkdirs()
            playlistsSrc.listFiles { f -> f.isFile && f.extension.lowercase() == "lsdplay" }?.forEach { f ->
                f.copyTo(File(playlistsDest, f.name), overwrite = true)
                println("Synced playlist to defaults: ${f.name}")
            }
        }
        val fxChainsSrc = File(lib, "fx_chains")
        val fxChainsDest = File(def, "fx_chains")
        if (fxChainsSrc.exists()) {
            fxChainsDest.mkdirs()
            fxChainsSrc.listFiles { f -> f.isFile && f.extension.lowercase() == "lsdfxchain" }?.forEach { f ->
                f.copyTo(File(fxChainsDest, f.name), overwrite = true)
                println("Synced fx chain to defaults: ${f.name}")
            }
        }
        val transitionsSrc = File(lib, "transitions")
        val transitionsDest = File(def, "transitions")
        if (transitionsSrc.exists()) {
            transitionsDest.mkdirs()
            transitionsSrc.listFiles { f -> f.isFile && f.extension.lowercase() == "lsdtrans" }?.forEach { f ->
                f.copyTo(File(transitionsDest, f.name), overwrite = true)
                println("Synced transition to defaults: ${f.name}")
            }
        }
        val transPlaylistsSrc = File(lib, "transition_playlists")
        val transPlaylistsDest = File(def, "transition_playlists")
        if (transPlaylistsSrc.exists()) {
            transPlaylistsDest.mkdirs()
            transPlaylistsSrc.listFiles { f -> f.isFile && f.extension.lowercase() == "lsdtransplay" }?.forEach { f ->
                f.copyTo(File(transPlaylistsDest, f.name), overwrite = true)
                println("Synced transition playlist to defaults: ${f.name}")
            }
        }
    }
}

abstract class PrepareDefaultAssetsTask : DefaultTask() {
    @get:InputDirectory
    abstract val defaultsDir: DirectoryProperty

    /** web/presets: the `web-*.lsd` presets (scripts/gen_web_presets.py) ship as desktop factory presets too. */
    @get:InputDirectory
    abstract val webPresetsDir: DirectoryProperty

    /** web/fxchains: the `web-*.lsdfxchain` chains are the desktop's factory FX chains. */
    @get:InputDirectory
    abstract val webFxChainsDir: DirectoryProperty

    /**
     * Copies web/<dir>/web-*.<ext> into [outDir] without the `web-` prefix (file name and "name") or the "web" tag,
     * which mean nothing on the desktop. Returns the shipped file names.
     */
    private fun shipWebContent(inDir: File, ext: String, outDir: File): List<String> {
        val files = inDir.listFiles { f -> f.isFile && f.name.startsWith("web-") && f.extension.lowercase() == ext }
            ?.sortedBy { it.name } ?: emptyList()
        return files.map { f ->
            @Suppress("UNCHECKED_CAST")
            val dto = groovy.json.JsonSlurper().parse(f) as MutableMap<String, Any?>
            dto["name"] = (dto["name"] as? String ?: f.nameWithoutExtension).removePrefix("web-")
            (dto["tags"] as? List<*>)?.let { tags -> dto["tags"] = tags.filter { it != "web" } }
            val outName = f.name.removePrefix("web-")
            if (File(outDir, outName).exists()) throw GradleException("Factory content name clash: $outName (from ${f.name})")
            File(outDir, outName).writeText(groovy.json.JsonOutput.prettyPrint(groovy.json.JsonOutput.toJson(dto)) + "\n")
            outName
        }
    }

    @get:Input
    abstract val appVersion: Property<String>

    /** Ship the curated Garden flames (defaults/presets/garden/): only in a -Pflames=true build. */
    @get:Input
    abstract val includeFlames: Property<Boolean>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun prepare() {
        val outBase = outputDir.get().asFile
        val presetsOut = File(outBase, "default_presets")
        val playlistsOut = File(outBase, "default_playlists")
        val fxChainsOut = File(outBase, "default_fx_chains")
        presetsOut.mkdirs()
        playlistsOut.mkdirs()
        fxChainsOut.mkdirs()

        // Write version.txt
        File(outBase, "version.txt").writeText(appVersion.get().trim() + "\n")

        val inBase = defaultsDir.get().asFile
        val presetsIn = File(inBase, "presets")
        val presetFiles = if (presetsIn.exists()) {
            presetsIn.listFiles { f -> f.isFile && f.extension.lowercase() == "lsd" }?.sortedBy { it.name } ?: emptyList<File>()
        } else emptyList<File>()

        presetsOut.deleteRecursively()
        presetsOut.mkdirs()
        val presetManifest = File(presetsOut, "manifest.txt")
        val presetLines = mutableListOf<String>()
        presetFiles.forEach { f ->
            f.copyTo(File(presetsOut, f.name), overwrite = true)
            presetLines.add(f.name)
        }
        presetLines += shipWebContent(webPresetsDir.get().asFile, "lsd", presetsOut)
        // the curated Garden flames (defaults/presets/garden/**): .lsd presets and their thumbnails, keeping their sub-folders
        val gardenIn = File(presetsIn, "garden")
        if (includeFlames.get() && gardenIn.exists()) {
            gardenIn.walkTopDown().filter { it.isFile && it.extension.lowercase() in setOf("lsd", "png") }.sortedBy { it.path }.forEach { f ->
                val rel = f.relativeTo(presetsIn).path.replace(File.separatorChar, '/')
                File(presetsOut, rel).also { it.parentFile.mkdirs() }.let { f.copyTo(it, overwrite = true) }
                presetLines.add(rel)
            }
        }
        presetManifest.writeText(presetLines.joinToString("\n"))

        val playlistsIn = File(inBase, "playlists")
        val playlistFiles = if (playlistsIn.exists()) {
            playlistsIn.listFiles { f -> f.isFile && f.extension.lowercase() == "lsdplay" }?.sortedBy { it.name } ?: emptyList<File>()
        } else emptyList<File>()

        val playlistManifest = File(playlistsOut, "manifest.txt")
        val playlistLines = mutableListOf<String>()
        playlistFiles.forEach { f ->
            f.copyTo(File(playlistsOut, f.name), overwrite = true)
            playlistLines.add(f.name)
        }
        playlistManifest.writeText(playlistLines.joinToString("\n"))

        val fxChainsIn = File(inBase, "fx_chains")
        val fxChainFiles = if (fxChainsIn.exists()) {
            fxChainsIn.listFiles { f -> f.isFile && f.extension.lowercase() == "lsdfxchain" }?.sortedBy { it.name } ?: emptyList<File>()
        } else emptyList<File>()

        fxChainsOut.deleteRecursively()
        fxChainsOut.mkdirs()
        val fxChainManifest = File(fxChainsOut, "manifest.txt")
        val fxChainLines = mutableListOf<String>()
        fxChainFiles.forEach { f ->
            f.copyTo(File(fxChainsOut, f.name), overwrite = true)
            fxChainLines.add(f.name)
        }
        fxChainLines += shipWebContent(webFxChainsDir.get().asFile, "lsdfxchain", fxChainsOut)
        fxChainManifest.writeText(fxChainLines.joinToString("\n"))

        val transitionsOut = File(outBase, "default_transition_presets")
        transitionsOut.mkdirs()
        val transitionsIn = File(inBase, "transitions")
        val transFiles = if (transitionsIn.exists()) {
            transitionsIn.listFiles { f -> f.isFile && f.extension.lowercase() == "lsdtrans" }?.sortedBy { it.name } ?: emptyList<File>()
        } else emptyList<File>()
        val transManifest = File(transitionsOut, "manifest.txt")
        val transLines = mutableListOf<String>()
        transFiles.forEach { f ->
            f.copyTo(File(transitionsOut, f.name), overwrite = true)
            transLines.add(f.name)
        }
        transManifest.writeText(transLines.joinToString("\n"))

        val transPlaylistsOut = File(outBase, "default_transition_playlists")
        transPlaylistsOut.mkdirs()
        val transPlaylistsIn = File(inBase, "transition_playlists")
        val transPlayFiles = if (transPlaylistsIn.exists()) {
            transPlaylistsIn.listFiles { f -> f.isFile && f.extension.lowercase() == "lsdtransplay" }?.sortedBy { it.name } ?: emptyList<File>()
        } else emptyList<File>()
        val transPlayManifest = File(transPlaylistsOut, "manifest.txt")
        val transPlayLines = mutableListOf<String>()
        transPlayFiles.forEach { f ->
            f.copyTo(File(transPlaylistsOut, f.name), overwrite = true)
            transPlayLines.add(f.name)
        }
        transPlayManifest.writeText(transPlayLines.joinToString("\n"))

        val stylesOut = File(outBase, "default_styles")
        stylesOut.deleteRecursively()
        stylesOut.mkdirs()
        val styleFiles = File(inBase, "styles").listFiles { f -> f.isFile && f.extension.lowercase() == "lsdstyle" }?.sortedBy { it.name } ?: emptyList<File>()
        styleFiles.forEach { f -> f.copyTo(File(stylesOut, f.name), overwrite = true) }
        File(stylesOut, "manifest.txt").writeText(styleFiles.joinToString("\n") { it.name })
    }
}

val syncDefaultsFromLibrary = tasks.register<SyncDefaultsTask>("syncDefaultsFromLibrary") {
    group = "distribution"
    description = "Syncs presets and playlists from library/ into defaults/ for version control and distribution."
    libraryDir.set(layout.projectDirectory.dir("library"))
    defaultsDir.set(layout.projectDirectory.dir("defaults"))
}

val prepareDefaultAssets = tasks.register<PrepareDefaultAssetsTask>("prepareDefaultAssets") {
    group = "build"
    description = "Prepares bundled presets and playlists with manifests for classpath packaging."
    defaultsDir.set(layout.projectDirectory.dir("defaults"))
    webPresetsDir.set(layout.projectDirectory.dir("web/presets"))
    webFxChainsDir.set(layout.projectDirectory.dir("web/fxchains"))
    appVersion.set(project.version.toString())
    includeFlames.set(flames)
    outputDir.set(layout.buildDirectory.dir("generated/default_assets"))
}

// THIRD_PARTY_NOTICES.txt, for the jar and the zips. Fails on a shipped library missing from src/main/notices/libraries.txt.
val thirdPartyNotices = tasks.register("thirdPartyNotices") {
    group = "distribution"
    description = "Generates the third-party license notices from the runtime dependencies and src/main/notices."
    val artifacts = configurations.runtimeClasspath.get().incoming.artifacts.resolvedArtifacts
    val noticesDir = layout.projectDirectory.dir("src/main/notices").asFile
    val fontsDir = layout.projectDirectory.dir("src/main/resources/fonts").asFile
    val output = layout.buildDirectory.file("generated/notices/THIRD_PARTY_NOTICES.txt")
    inputs.files(configurations.runtimeClasspath)
    inputs.dir(noticesDir)
    inputs.files(fileTree(fontsDir) { include("LICENSE-*.txt") })
    outputs.file(output)
    doLast {
        val table = File(noticesDir, "libraries.txt").readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .associate { line -> line.split("|").map { it.trim() }.let { it[0] to it.drop(1) } }
        val rule = "=".repeat(78)
        fun section(title: String, body: String) = "\n$rule\n$title\n$rule\n\n${body.trim()}\n"
        val modules = artifacts.get().mapNotNull { it.id.componentIdentifier as? org.gradle.api.artifacts.component.ModuleComponentIdentifier }
        val versions = modules.groupBy { it.group }.mapValues { (_, ids) -> ids.map { it.version }.distinct().sorted() }
        val missing = modules.map { it.group }.distinct().filter { it !in table } .sorted()
        if (missing.isNotEmpty()) throw GradleException("Add these shipped libraries to src/main/notices/libraries.txt: $missing")

        // Notices the libraries carry themselves; several ship the same file, so each text appears once.
        val seen = mutableSetOf<Int>()
        fun normalized(s: String) = s.replace(Regex("\\s+"), " ").trim()
        val apache = normalized(File(noticesDir, "licenses/Apache-2.0.txt").readText())
        val carried = StringBuilder()
        artifacts.get().sortedBy { it.file.name }.forEach { a ->
            ZipFile(a.file).use { zip ->
                zip.entries().asSequence()
                    .filter { !it.isDirectory && Regex("(?i)META-INF/([^/]*/)?(LICEN[CS]E|NOTICE)[^/]*").matches(it.name) }
                    .sortedBy { it.name }
                    .forEach { e ->
                        val body = zip.getInputStream(e).readBytes().toString(Charsets.UTF_8)
                        val key = normalized(body)
                        if (key != apache && key.isNotEmpty() && seen.add(key.hashCode())) carried.append(section("${a.file.name}: ${e.name}", body))
                    }
            }
        }

        val text = StringBuilder()
        text.append("Third-party notices for Liquid LSD\n\n")
        text.append("Liquid LSD itself is under the GNU General Public License version 3: see LICENSE.\n")
        text.append("It includes the software below, under the licenses shown. Each license's full text follows the list.\n")
        text.append(section("Libraries", table.toSortedMap().entries.filter { (group, _) -> group in versions }.joinToString("\n") { (group, row) ->
            "${row[0]} ${versions.getValue(group).joinToString(", ")}\n    License: ${row[1]}\n    Source: ${row[2]}"
        }))
        File(noticesDir, "bundled").listFiles()!!.sortedBy { it.name }.forEach { f ->
            val body = f.readText()
            text.append(section(body.lineSequence().first(), body.substringAfter('\n')))
        }
        fontsDir.listFiles()!!.filter { it.name.startsWith("LICENSE-") }.sortedBy { it.name }.forEach { f ->
            text.append(section("Font: ${f.name.removePrefix("LICENSE-").removeSuffix(".txt")}", f.readText()))
        }
        text.append(carried)
        File(noticesDir, "licenses").listFiles()!!.sortedBy { it.name }.forEach { f ->
            text.append(section("License text: ${f.name.removeSuffix(".txt")}", f.readText()))
        }
        output.get().asFile.apply { parentFile.mkdirs() }.writeText(text.toString())
    }
}

tasks.processResources {
    duplicatesStrategy = DuplicatesStrategy.INCLUDE
    dependsOn(generateDocs)
    dependsOn(thirdPartyNotices)
    from(layout.buildDirectory.dir("generated/notices"))
    dependsOn(prepareDefaultAssets)
    from("library/sources") {
        into("default_sources")
        if (!flames) exclude("fractal_flame/**")
    }
    inputs.property("flames", flames)
    from(layout.buildDirectory.dir("generated/default_assets"))
}

    val packageThumbDrive = tasks.register("packageThumbDrive") {
        group = "distribution"
        description = "Downloads platform JREs and packages the application for a thumb drive."
        dependsOn("shadowJar")
        notCompatibleWithConfigurationCache("Downloads platform JREs and unpacks dynamically")

        val distDir = file("build/dist")
        val jreCacheDir = file("build/jre-cache")

        // TODO: update these checksums when upgrading the JRE version
        // Obtain from: https://api.adoptium.net/v3/assets/...
        val jreChecksums = mapOf(
            "windows-x64.zip" to "EXPECTED_SHA256_HERE",
            "linux-x64.tar.gz" to "EXPECTED_SHA256_HERE",
            "linux-arm64.tar.gz" to "EXPECTED_SHA256_HERE",
            "macos-x64.tar.gz" to "EXPECTED_SHA256_HERE",
            "macos-aarch64.tar.gz" to "EXPECTED_SHA256_HERE"
        )

        fun verifyChecksum(file: File, expectedSha256: String) {
            if (expectedSha256 == "EXPECTED_SHA256_HERE") {
                logger.warn("Checksum not pinned for ${file.name} — update jreChecksums in build.gradle.kts")
                return
            }
            val digest = MessageDigest.getInstance("SHA-256")
            val actual = file.inputStream().use { digest.digest(it.readBytes()) }
                .joinToString("") { "%02x".format(it) }
            require(actual == expectedSha256) {
                "Checksum mismatch for ${file.name}: expected $expectedSha256, got $actual"
            }
        }

        inputs.file(tasks.named("shadowJar").map { it.outputs.files.singleFile })
        inputs.dir("library")
        outputs.dir(distDir)

        doLast {
            distDir.deleteRecursively()
            distDir.mkdirs()
            jreCacheDir.mkdirs()

            // 1. Copy shadowJar
            val jarFile = tasks.named("shadowJar").get().outputs.files.singleFile
            val destJar = file("$distDir/lsd-all.jar")
            jarFile.copyTo(destJar, overwrite = true)
            println("Copied shadowJar to ${destJar.absolutePath}")
            file("LICENSE").copyTo(file("$distDir/LICENSE"), overwrite = true)
            file("build/generated/notices/THIRD_PARTY_NOTICES.txt").copyTo(file("$distDir/THIRD_PARTY_NOTICES.txt"), overwrite = true)

            // Copy library directory (visual sources, presets, midi profiles, playlists)
            val libraryDir = file("library")
            if (libraryDir.exists()) {
                val destLib = file("$distDir/library")
                libraryDir.copyRecursively(destLib, overwrite = true)
                // The bundled sources ship in the jar: the first run copies them out, and a later version only replaces files nobody
                // edited. A copy in the zip would overwrite edited shaders the moment a new version is unzipped over an old one.
                File(destLib, "sources").deleteRecursively()
                println("Copied library to ${destLib.absolutePath}")
            }
            val defPresets = file("defaults/presets")
            if (defPresets.exists()) {
                val destPresets = file("$distDir/library/presets")
                destPresets.mkdirs()
                defPresets.listFiles { f -> f.isFile && f.extension.lowercase() == "lsd" }?.forEach { f ->
                    val target = File(destPresets, f.name)
                    if (!target.exists()) f.copyTo(target)
                }
            }
            val defPlaylists = file("defaults/playlists")
            if (defPlaylists.exists()) {
                val destPlaylists = file("$distDir/library/playlists")
                destPlaylists.mkdirs()
                defPlaylists.listFiles { f -> f.isFile && f.extension.lowercase() == "lsdplay" }?.forEach { f ->
                    val target = File(destPlaylists, f.name)
                    if (!target.exists()) f.copyTo(target)
                }
            }

            // Copy icon and desktop entry
            val iconSrc = file("src/main/resources/icons/icon.png")
            if (iconSrc.exists()) {
                iconSrc.copyTo(file("$distDir/icon.png"), overwrite = true)
            }
            val icoSrc = file("src/main/resources/icons/icon.ico")
            if (icoSrc.exists()) {
                icoSrc.copyTo(file("$distDir/icon.ico"), overwrite = true)
            }
            val desktopSrc = file("liquid-lsd.desktop")
            if (desktopSrc.exists()) {
                desktopSrc.copyTo(file("$distDir/liquid-lsd.desktop"), overwrite = true)
            }

            // 2. Define platforms, their URLs, extension, and JRE folder
            val platforms = listOf(
                Triple("windows-x64", "https://api.adoptium.net/v3/binary/latest/17/ga/windows/x64/jre/hotspot/normal/eclipse", "zip"),
                Triple("linux-x64", "https://api.adoptium.net/v3/binary/latest/17/ga/linux/x64/jre/hotspot/normal/eclipse", "tar.gz"),
                Triple("linux-arm64", "https://api.adoptium.net/v3/binary/latest/17/ga/linux/aarch64/jre/hotspot/normal/eclipse", "tar.gz"),
                Triple("macos-x64", "https://api.adoptium.net/v3/binary/latest/17/ga/mac/x64/jre/hotspot/normal/eclipse", "tar.gz"),
                Triple("macos-aarch64", "https://api.adoptium.net/v3/binary/latest/17/ga/mac/aarch64/jre/hotspot/normal/eclipse", "tar.gz")
            )

            platforms.forEach { (name, url, ext) ->
                val filename = "$name.$ext"
                val cacheFile = file("$jreCacheDir/$filename")
                if (!cacheFile.exists()) {
                    println("Downloading JRE for $name...")
                    try {
                        URI(url).toURL().openStream().use { input ->
                            Files.copy(input, cacheFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
                        }
                        println("Successfully downloaded JRE for $name.")
                    } catch (e: Exception) {
                        throw GradleException("Failed to download JRE for $name from $url: ${e.message}", e)
                    }
                } else {
                    println("Using cached JRE for $name.")
                }
                verifyChecksum(cacheFile, jreChecksums[filename] ?: "EXPECTED_SHA256_HERE")

            // Extract JRE
            val targetJreDir = file("$distDir/jre/$name")
            targetJreDir.mkdirs()
            println("Extracting JRE for $name to ${targetJreDir.absolutePath}...")

            if (ext == "zip") {
                copy {
                    from(zipTree(cacheFile)) {
                        eachFile {
                            val segments = relativePath.segments
                            if (segments.size > 1) {
                                relativePath = RelativePath(true, *segments.sliceArray(1 until segments.size))
                            } else {
                                exclude()
                            }
                        }
                    }
                    into(targetJreDir)
                    includeEmptyDirs = false
                }
            } else {
                copy {
                    from(tarTree(resources.gzip(cacheFile))) {
                        eachFile {
                            val segments = relativePath.segments
                            if (segments.size > 1) {
                                relativePath = RelativePath(true, *segments.sliceArray(1 until segments.size))
                            } else {
                                exclude()
                            }
                        }
                    }
                    into(targetJreDir)
                    includeEmptyDirs = false
                }
            }
        }

        // 3. Write launchers
        val runWindows = file("$distDir/run-windows.bat")
        runWindows.writeText("""
            @echo off
            setlocal
            cd /d "%~dp0"
            if exist "jre\windows-x64\bin\java.exe" (
                "jre\windows-x64\bin\java.exe" --enable-native-access=ALL-UNNAMED -ea -XX:+UseZGC -XX:MaxGCPauseMillis=2 -Xms512m -Xmx2g -jar lsd-all.jar %*
            ) else (
                echo Bundled JRE not found. Trying system java...
                java --enable-native-access=ALL-UNNAMED -ea -XX:+UseZGC -XX:MaxGCPauseMillis=2 -Xms512m -Xmx2g -jar lsd-all.jar %*
            )
            endlocal
        """.trimIndent().replace("\n", "\r\n")) // Windows CRLF

        val runLinux = file("$distDir/run-linux.sh")
        runLinux.writeText("""
            #!/bin/bash
            SCRIPT_DIR="$(cd "$(dirname "${'$'}{BASH_SOURCE[0]}")" && pwd)"
            cd "${'$'}SCRIPT_DIR"
            # NVIDIA's threaded optimizations held on to about 20 MB of memory a minute under X11.
            export __GL_THREADED_OPTIMIZATIONS="${'$'}{__GL_THREADED_OPTIMIZATIONS:-0}"
            # Hybrid-graphics laptops (NVIDIA plus an Intel or AMD GPU): render on the NVIDIA GPU through PRIME render
            # offload, as `gradle run` does, rather than the integrated one the desktop runs on. LSD_GPU=integrated
            # keeps the default GPU; a vendor already chosen with __GLX_VENDOR_LIBRARY_NAME is left alone.
            if [ "${'$'}{LSD_GPU:-}" != "integrated" ] && [ -z "${'$'}{__GLX_VENDOR_LIBRARY_NAME:-}" ] && [ -e /proc/driver/nvidia/version ] \
                && grep -qsvx 0x10de /sys/class/drm/card[0-9]*/device/vendor; then
                export __NV_PRIME_RENDER_OFFLOAD=1 __GLX_VENDOR_LIBRARY_NAME=nvidia __VK_LAYER_NV_optimus=NVIDIA_only
            fi
            # Java writes file names in the locale's charset: under LANG=C a preset named "Café" would be saved as "Caf?".
            if [ "${'$'}(locale charmap 2>/dev/null)" != "UTF-8" ]; then
                for l in C.UTF-8 C.utf8 en_US.UTF-8 en_US.utf8; do
                    if locale -a 2>/dev/null | grep -qx "${'$'}l"; then export LC_ALL="${'$'}l"; break; fi
                done
            fi

            if [ -f "jre/linux-x64/bin/java" ]; then
                chmod +x "jre/linux-x64/bin/java"
                exec "./jre/linux-x64/bin/java" --enable-native-access=ALL-UNNAMED -ea -XX:+UseZGC -XX:MaxGCPauseMillis=2 -Xms512m -Xmx2g -jar lsd-all.jar "${'$'}@"
            else
                echo "Bundled JRE not found. Trying system java..."
                exec java --enable-native-access=ALL-UNNAMED -ea -XX:+UseZGC -XX:MaxGCPauseMillis=2 -Xms512m -Xmx2g -jar lsd-all.jar "${'$'}@"
            fi
        """.trimIndent())
        runLinux.setExecutable(true)

        val runLinuxArm = file("$distDir/run-linux-arm.sh")
        runLinuxArm.writeText("""
            #!/bin/bash
            SCRIPT_DIR="$(cd "$(dirname "${'$'}{BASH_SOURCE[0]}")" && pwd)"
            cd "${'$'}SCRIPT_DIR"
            # NVIDIA's threaded optimizations held on to about 20 MB of memory a minute under X11.
            export __GL_THREADED_OPTIMIZATIONS="${'$'}{__GL_THREADED_OPTIMIZATIONS:-0}"
            # Hybrid-graphics laptops (NVIDIA plus an Intel or AMD GPU): render on the NVIDIA GPU through PRIME render
            # offload, as `gradle run` does, rather than the integrated one the desktop runs on. LSD_GPU=integrated
            # keeps the default GPU; a vendor already chosen with __GLX_VENDOR_LIBRARY_NAME is left alone.
            if [ "${'$'}{LSD_GPU:-}" != "integrated" ] && [ -z "${'$'}{__GLX_VENDOR_LIBRARY_NAME:-}" ] && [ -e /proc/driver/nvidia/version ] \
                && grep -qsvx 0x10de /sys/class/drm/card[0-9]*/device/vendor; then
                export __NV_PRIME_RENDER_OFFLOAD=1 __GLX_VENDOR_LIBRARY_NAME=nvidia __VK_LAYER_NV_optimus=NVIDIA_only
            fi
            # Java writes file names in the locale's charset: under LANG=C a preset named "Café" would be saved as "Caf?".
            if [ "${'$'}(locale charmap 2>/dev/null)" != "UTF-8" ]; then
                for l in C.UTF-8 C.utf8 en_US.UTF-8 en_US.utf8; do
                    if locale -a 2>/dev/null | grep -qx "${'$'}l"; then export LC_ALL="${'$'}l"; break; fi
                done
            fi

            if [ -f "jre/linux-arm64/bin/java" ]; then
                chmod +x "jre/linux-arm64/bin/java"
                exec "./jre/linux-arm64/bin/java" --enable-native-access=ALL-UNNAMED -ea -XX:+UseZGC -XX:MaxGCPauseMillis=2 -Xms512m -Xmx2g -jar lsd-all.jar "${'$'}@"
            else
                echo "Bundled JRE not found. Trying system java..."
                exec java --enable-native-access=ALL-UNNAMED -ea -XX:+UseZGC -XX:MaxGCPauseMillis=2 -Xms512m -Xmx2g -jar lsd-all.jar "${'$'}@"
            fi
        """.trimIndent())
        runLinuxArm.setExecutable(true)

        val runMacArm = file("$distDir/run-mac-arm.command")
        runMacArm.writeText("""
            #!/bin/bash
            SCRIPT_DIR="$(cd "$(dirname "${'$'}{BASH_SOURCE[0]}")" && pwd)"
            cd "${'$'}SCRIPT_DIR"

            # Remove the download quarantine from the whole folder (macOS Gatekeeper): the bundled JRE, and the
            # Syphon framework in library/natives, which won't load while quarantined.
            xattr -dr com.apple.quarantine . 2>/dev/null || true

            JAVA_BIN=""
            if [ -f "jre/macos-aarch64/Contents/Home/bin/java" ]; then
                JAVA_BIN="jre/macos-aarch64/Contents/Home/bin/java"
            elif [ -f "jre/macos-aarch64/bin/java" ]; then
                JAVA_BIN="jre/macos-aarch64/bin/java"
            fi

            if [ -n "${'$'}JAVA_BIN" ]; then
                chmod +x "${'$'}JAVA_BIN"
                exec "./${'$'}JAVA_BIN" -XstartOnFirstThread --enable-native-access=ALL-UNNAMED -ea -XX:+UseZGC -XX:MaxGCPauseMillis=2 -Xms512m -Xmx2g -jar lsd-all.jar "${'$'}@"
            else
                echo "Bundled JRE not found. Trying system java..."
                exec java -XstartOnFirstThread --enable-native-access=ALL-UNNAMED -ea -XX:+UseZGC -XX:MaxGCPauseMillis=2 -Xms512m -Xmx2g -jar lsd-all.jar "${'$'}@"
            fi
        """.trimIndent())
        runMacArm.setExecutable(true)

        val runMacIntel = file("$distDir/run-mac-intel.command")
        runMacIntel.writeText("""
            #!/bin/bash
            SCRIPT_DIR="$(cd "$(dirname "${'$'}{BASH_SOURCE[0]}")" && pwd)"
            cd "${'$'}SCRIPT_DIR"

            # Remove the download quarantine from the whole folder (macOS Gatekeeper): the bundled JRE, and the
            # Syphon framework in library/natives, which won't load while quarantined.
            xattr -dr com.apple.quarantine . 2>/dev/null || true

            JAVA_BIN=""
            if [ -f "jre/macos-x64/Contents/Home/bin/java" ]; then
                JAVA_BIN="jre/macos-x64/Contents/Home/bin/java"
            elif [ -f "jre/macos-x64/bin/java" ]; then
                JAVA_BIN="jre/macos-x64/bin/java"
            fi

            if [ -n "${'$'}JAVA_BIN" ]; then
                chmod +x "${'$'}JAVA_BIN"
                exec "./${'$'}JAVA_BIN" -XstartOnFirstThread --enable-native-access=ALL-UNNAMED -ea -XX:+UseZGC -XX:MaxGCPauseMillis=2 -Xms512m -Xmx2g -jar lsd-all.jar "${'$'}@"
            else
                echo "Bundled JRE not found. Trying system java..."
                exec java -XstartOnFirstThread --enable-native-access=ALL-UNNAMED -ea -XX:+UseZGC -XX:MaxGCPauseMillis=2 -Xms512m -Xmx2g -jar lsd-all.jar "${'$'}@"
            fi
        """.trimIndent())
        runMacIntel.setExecutable(true)

        val installDesktop = file("$distDir/install-desktop.sh")
        installDesktop.writeText("""
            #!/bin/bash
            set -e
            SCRIPT_DIR="$(cd "$(dirname "${'$'}{BASH_SOURCE[0]}")" && pwd)"
            APPS_DIR="${'$'}{XDG_DATA_HOME:-${'$'}HOME/.local/share}/applications"
            ICONS_DIR="${'$'}{XDG_DATA_HOME:-${'$'}HOME/.local/share}/icons/hicolor/512x512/apps"

            mkdir -p "${'$'}APPS_DIR" "${'$'}ICONS_DIR"

            if [ -f "${'$'}SCRIPT_DIR/icon.png" ]; then
                cp "${'$'}SCRIPT_DIR/icon.png" "${'$'}ICONS_DIR/liquid-lsd.png"
            fi

            cat << DESKTOP_EOF > "${'$'}APPS_DIR/liquid-lsd.desktop"
            [Desktop Entry]
            Version=1.0
            Type=Application
            Name=Liquid LSD
            GenericName=Audio-Reactive Visual Synthesizer
            Comment=Libre Shader Decks - Real-time audio-reactive graphics workstation
            Exec="${'$'}SCRIPT_DIR/run-linux.sh" %F
            Icon=liquid-lsd
            Terminal=false
            Categories=AudioVideo;Video;
            StartupNotify=true
            StartupWMClass=liquid-lsd
            DESKTOP_EOF

            chmod +x "${'$'}APPS_DIR/liquid-lsd.desktop"

            command -v update-desktop-database >/dev/null 2>&1 && update-desktop-database "${'$'}APPS_DIR" 2>/dev/null || true
            command -v gtk-update-icon-cache >/dev/null 2>&1 && gtk-update-icon-cache "${'$'}{XDG_DATA_HOME:-${'$'}HOME/.local/share}/icons/hicolor" 2>/dev/null || true

            echo "✓ Liquid LSD desktop entry and icon installed to ${'$'}APPS_DIR/liquid-lsd.desktop"
        """.trimIndent())
        installDesktop.setExecutable(true)

        println("Launcher scripts generated successfully.")
    }
}

// A build without -Pflames=true must carry no Fractal Flame: no flame or Garden class, no fractal_flame source, no Garden presets.
val checkNoFlames = tasks.register("checkNoFlames") {
    group = "verification"
    description = "Fails if the shadow jar (or build/dist) of a build without -Pflames=true contains any Fractal Flame code or content."
    dependsOn("shadowJar")
    mustRunAfter(packageThumbDrive) // so a packaging run checks the finished build/dist too
    val jar = tasks.named("shadowJar").map { it.outputs.files.singleFile }
    val dist = file("build/dist")
    val enabled = !flames
    onlyIf { enabled }
    doLast {
        val bad = Regex("""(^|/)(Flame[A-Z][^/]*|Garden(Kt)?|Garden\$[^/]*|GenomePool[^/]*|PoolMember)\.class$|(^|/)fractal_flame(/|\.json$)|^default_presets/garden/|^META-INF/services/llm\.slop\.liquidlsd\.rendering\.SourceExtension$""")
        val found = ZipFile(jar.get()).use { z -> z.entries().asSequence().map { it.name }.filter { bad.containsMatchIn(it) }.toList() }
        val distFound = if (dist.isDirectory) dist.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() == "lsd" && it.readText().contains("\"fractal_flame\"") }
            .map { it.relativeTo(dist).path }.toList() else emptyList()
        if (found.isNotEmpty() || distFound.isNotEmpty()) {
            throw GradleException("Fractal Flame content in a build without -Pflames=true:\n" + (found + distFound).take(20).joinToString("\n"))
        }
        println("checkNoFlames: ${jar.get().name} carries no Fractal Flame")
    }
}

// every platform zip is checked before it is written
tasks.withType<Zip>().matching { it.name.startsWith("zip") }.configureEach { dependsOn(checkNoFlames) }

val zipWindows = tasks.register<Zip>("zipWindows") {
    dependsOn(packageThumbDrive)
    archiveFileName.set("liquid-lsd-windows-x64.zip")
    destinationDirectory.set(layout.buildDirectory.dir("distributions"))
    into("liquid-lsd-windows-x64")
    from("build/dist") {
        include("run-windows.bat")
        include("icon.ico")
        include("lsd-all.jar")
        include("LICENSE")
        include("THIRD_PARTY_NOTICES.txt")
        include("jre/windows-x64/**")
        include("library/**")
    }
}

val zipLinux = tasks.register<Zip>("zipLinux") {
    dependsOn(packageThumbDrive)
    archiveFileName.set("liquid-lsd-linux-x64.zip")
    destinationDirectory.set(layout.buildDirectory.dir("distributions"))
    into("liquid-lsd-linux-x64")
    from("build/dist") {
        include("run-linux.sh")
        include("install-desktop.sh")
        include("liquid-lsd.desktop")
        include("icon.png")
        include("lsd-all.jar")
        include("LICENSE")
        include("THIRD_PARTY_NOTICES.txt")
        include("jre/linux-x64/**")
        include("library/**")
    }
    eachFile {
        if (name.endsWith(".sh") || name.endsWith(".command") || name == "java" || name == "jspawnhelper" || path.contains("/bin/")) {
            permissions { unix("755") }
        }
    }
}

val zipLinuxArm = tasks.register<Zip>("zipLinuxArm") {
    dependsOn(packageThumbDrive)
    archiveFileName.set("liquid-lsd-linux-arm64.zip")
    destinationDirectory.set(layout.buildDirectory.dir("distributions"))
    into("liquid-lsd-linux-arm64")
    from("build/dist") {
        include("run-linux-arm.sh")
        include("install-desktop.sh")
        include("liquid-lsd.desktop")
        include("icon.png")
        include("lsd-all.jar")
        include("LICENSE")
        include("THIRD_PARTY_NOTICES.txt")
        include("jre/linux-arm64/**")
        include("library/**")
    }
    eachFile {
        if (name.endsWith(".sh") || name.endsWith(".command") || name == "java" || name == "jspawnhelper" || path.contains("/bin/")) {
            permissions { unix("755") }
        }
    }
}

val zipMacArm = tasks.register<Zip>("zipMacArm") {
    dependsOn(packageThumbDrive)
    archiveFileName.set("liquid-lsd-macos-arm64.zip")
    destinationDirectory.set(layout.buildDirectory.dir("distributions"))
    into("liquid-lsd-macos-arm64")
    from("build/dist") {
        include("run-mac-arm.command")
        include("lsd-all.jar")
        include("LICENSE")
        include("THIRD_PARTY_NOTICES.txt")
        include("jre/macos-aarch64/**")
        include("library/**")
    }
    eachFile {
        if (name.endsWith(".sh") || name.endsWith(".command") || name == "java" || name == "jspawnhelper" || path.contains("/bin/")) {
            permissions { unix("755") }
        }
    }
}

val zipMacIntel = tasks.register<Zip>("zipMacIntel") {
    dependsOn(packageThumbDrive)
    archiveFileName.set("liquid-lsd-macos-x64.zip")
    destinationDirectory.set(layout.buildDirectory.dir("distributions"))
    into("liquid-lsd-macos-x64")
    from("build/dist") {
        include("run-mac-intel.command")
        include("lsd-all.jar")
        include("LICENSE")
        include("THIRD_PARTY_NOTICES.txt")
        include("jre/macos-x64/**")
        include("library/**")
    }
    eachFile {
        if (name.endsWith(".sh") || name.endsWith(".command") || name == "java" || name == "jspawnhelper" || path.contains("/bin/")) {
            permissions { unix("755") }
        }
    }
}


val packageZips = tasks.register("packageZips") {
    group = "distribution"
    description = "Assembles all platform-specific distribution ZIP archives."
    dependsOn(zipWindows, zipLinux, zipLinuxArm, zipMacArm, zipMacIntel)
}

val checkWebSync = tasks.register<Exec>("checkWebSync") {
    group = "verification"
    description = "Checks synchronization state and detects drift between Desktop and Web application assets."
    commandLine("python3", "scripts/sync_web.py", "--check")
}

val captureResponsiveApp = tasks.register<JavaExec>("captureResponsiveApp") {
    group = "verification"
    description = "Captures UI screenshots across standard responsive resolutions."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("llm.slop.liquidlsd.MainKt")
    args = listOf(
        "--screenshot-ui=build/screenshots/ui-desktop-1080p.png",
        "--window=1920x1080",
        "--screenshot-after-frames=6",
        "--no-audio"
    )
}

if (flames) {
    val flameStats = tasks.register<JavaExec>("flameStats") {
        group = "tools"
        description = "Ranks the variations used by folders of .flame files. -Pargs=\"--source label=dir ... --out build/flame-stats\""
        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("llm.slop.liquidlsd.tools.FlameStats")
        args = (project.findProperty("args") as String? ?: "").split(" ").filter { it.isNotBlank() }
    }

    val compareVariation = tasks.register<JavaExec>("compareVariation") {
        group = "tools"
        description = "Compares our shader's variation with an observed table. -Pargs=\"name table.csv [--p a,b,c,d] [--w 1]\""
        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("llm.slop.liquidlsd.tools.FlameVariationCompare")
        args = (project.findProperty("args") as String? ?: "").split(" ").filter { it.isNotBlank() }
    }

    val curateFlames = tasks.register<JavaExec>("curateFlames") {
        group = "tools"
        description = "Searches for interesting Fractal Flame genomes offline (needs a GL context). Pass options with -Pargs=\"--candidates 20000 --out build/curated-flames\"."
        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set("llm.slop.liquidlsd.tools.FlameCurator")
        args = (project.findProperty("args") as String? ?: "").split(" ").filter { it.isNotBlank() }
    }
}

val captureUiLab = tasks.register<JavaExec>("captureUiLab") {
    group = "verification"
    description = "Captures isolated UI Lab component gallery screenshot."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("llm.slop.liquidlsd.MainKt")
    args = listOf(
        "--ui-lab",
        "--screenshot-ui=build/screenshots/ui-lab-1080p.png",
        "--window=1280x720",
        "--screenshot-after-frames=6",
        "--no-audio"
    )
}

val syncWeb = tasks.register<Exec>("syncWeb") {
    group = "build"
    description = "Synchronizes and transpiles Desktop shaders and assets into the WebGL2 web application (web/)."
    commandLine("python3", "scripts/sync_web.py", "--apply")
}

