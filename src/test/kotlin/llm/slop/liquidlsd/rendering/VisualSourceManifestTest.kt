package llm.slop.liquidlsd.rendering

import kotlinx.serialization.json.Json
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class VisualSourceManifestTest {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    @Test
    fun testAllSourceManifestsAreValid() {
        val sourcesDir = File("library/sources")
        assertTrue(sourcesDir.exists() && sourcesDir.isDirectory, "library/sources must exist")

        val folders = sourcesDir.listFiles { file -> file.isDirectory } ?: emptyArray()
        assertTrue(folders.isNotEmpty(), "There should be at least one visual source folder")

        val discoveredIds = mutableSetOf<String>()

        for (folder in folders) {
            val metaFile = File(folder, "meta.json")
            val fragFile = File(folder, "shader.frag")
            val isfFile = folder.listFiles { it.isFile && (it.extension == "fs" || it.extension == "isf" || it.extension == "frag") }?.firstOrNull()

            if (metaFile.exists()) {
                assertTrue(fragFile.exists(), "Source folder '${folder.name}' with meta.json missing shader.frag")

                val metaText = metaFile.readText()
                val meta = json.decodeFromString<SourceMeta>(metaText)

                assertEquals(folder.name, meta.id, "Source folder name and meta.id should match")
                assertTrue(meta.name.isNotBlank(), "Source display name must not be blank")
                // an extension source (the Fractal Flame) may build all of its parameters in code, so its meta.json lists none
                if (meta.id !in SourceExtensions.EXTENSION_SOURCE_IDS) assertTrue(meta.parameters.isNotEmpty(), "Source should define parameters")

                discoveredIds.add(meta.id)
            } else if (isfFile != null) {
                // ISF format source folder without meta.json
                val rawSource = isfFile.readText()
                val header = llm.slop.liquidlsd.rendering.isf.ISFParser.parseHeader(rawSource)
                assertTrue(header != null, "Source folder '${folder.name}' missing meta.json and valid ISF header in ${isfFile.name}")

                val displayName = header.DESCRIPTION ?: folder.name
                assertTrue(displayName.isNotBlank(), "ISF display name must not be blank")
                assertTrue(header.INPUTS.isNotEmpty(), "ISF source '${folder.name}' should define inputs")

                discoveredIds.add(folder.name)
            } else {
                assertTrue(false, "Source folder '${folder.name}' missing both meta.json and ISF shader file")
            }
        }

        for (expectedId in VisualSourceRegistry.DEFAULT_SOURCE_IDS) {
            assertTrue(discoveredIds.contains(expectedId), "Expected visual source '$expectedId' must be discovered in library/sources")
        }
    }

    @Test
    fun testMandalaSourceHasNoBgParams() {
        val metaFile = File("library/sources/mandala/meta.json")
        assertTrue(metaFile.exists(), "mandala/meta.json must exist")

        val meta = json.decodeFromString<SourceMeta>(metaFile.readText())
        assertEquals("mandala", meta.id)

        val paramNames = meta.parameters.map { it.name }.toSet()
        val legacyBgParams = listOf(
            "Bg Style", "Bg Feedback", "Bg Hue", "Bg Sat", "Bg Val", "Bg Sweep", "Bg Speed", "Bg Zoom"
        )
        for (bgParam in legacyBgParams) {
            assertTrue(!paramNames.contains(bgParam), "Mandala should not contain legacy background parameter: $bgParam")
        }
    }

    @Test
    fun testEnsureDefaultSourcesExtractsBundledDefaults() {
        val tempDir = java.nio.file.Files.createTempDirectory("test_sources").toFile()
        try {
            VisualSourceRegistry.ensureDefaultSources(tempDir)
            val mandalaMeta = File(tempDir, "mandala/meta.json")
            val mandalaFrag = File(tempDir, "mandala/shader.frag")
            assertTrue(mandalaMeta.exists(), "ensureDefaultSources should extract mandala/meta.json")
            assertTrue(mandalaFrag.exists(), "ensureDefaultSources should extract mandala/shader.frag")
            assertTrue(mandalaMeta.length() > 0, "Extracted meta.json should not be empty")
            assertTrue(mandalaFrag.length() > 0, "Extracted shader.frag should not be empty")

            for (sourceId in VisualSourceRegistry.DEFAULT_SOURCE_IDS) {
                if (sourceId == "mandala") continue
                val shaderFile = File(tempDir, "$sourceId/$sourceId.fs")
                assertTrue(shaderFile.exists(), "ensureDefaultSources should extract $sourceId/$sourceId.fs")
                assertTrue(shaderFile.length() > 0, "Extracted $sourceId.fs should not be empty")
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun aBundledSourceUpdateReplacesAnUneditedCopyAndKeepsAnEditedOne() {
        val tempDir = java.nio.file.Files.createTempDirectory("test_sources").toFile()
        try {
            val old = "old shipped".toByteArray()
            val new = "new shipped".toByteArray()
            val edited = "my edit".toByteArray()
            File(tempDir, "kifs").mkdirs()
            File(tempDir, "kifs/kifs.fs").writeBytes(old)
            File(tempDir, "metaballs").mkdirs()
            File(tempDir, "metaballs/metaballs.fs").writeBytes(edited)
            val shipped = setOf("kifs/kifs.fs ${VisualSourceRegistry.sha256(old)}", "metaballs/metaballs.fs ${VisualSourceRegistry.sha256(old)}")

            VisualSourceRegistry.ensureDefaultSources(tempDir, shipped) { rel -> if (rel == "kifs/kifs.fs" || rel == "metaballs/metaballs.fs") new else null }

            assertEquals("new shipped", File(tempDir, "kifs/kifs.fs").readText(), "an unedited shipped version is updated")
            assertEquals("my edit", File(tempDir, "metaballs/metaballs.fs").readText(), "an edited copy is kept")
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun everyBundledSourceFileIsInTheShippedHashList() {
        val shipped = VisualSourceRegistry.shippedHashes()
        val root = File("library/sources")
        val missing = root.walkTopDown().filter { it.isFile }.map { "${it.relativeTo(root).path.replace('\\', '/')} ${VisualSourceRegistry.sha256(it.readBytes())}" }
            .filter { it !in shipped }.toList()
        assertTrue(missing.isEmpty(), "Run ./scripts/shipped_source_hashes.py: these bundled files aren't in shipped_source_hashes.txt: $missing")
    }

    /**
     * The build overlays library/sources onto default_sources, so the jar always ships the library copy; the
     * checked-in default_sources mirror is what tests read straight from disk. Keep them identical so the tests
     * see what ships (a 2026-11-06 fix once landed in library/sources only).
     */
    @Test
    fun bundledSourceTreesAreIdentical() {
        val library = File("library/sources")
        val mirror = File("src/main/resources/default_sources")
        fun files(root: File) = root.walkTopDown().filter { it.isFile }
            .associate { it.relativeTo(root).path.replace('\\', '/') to it.readBytes() }
        val a = files(library)
        // an extension source's mirror lives with the extension (src/flame/resources/default_sources/fractal_flame)
        val b = files(mirror) + SourceExtensions.EXTENSION_SOURCE_IDS.flatMap { id ->
            files(File("src/flame/resources/default_sources")).filterKeys { it.startsWith("$id/") }.toList()
        }
        val problems = (a.keys + b.keys).sorted().mapNotNull { path ->
            when {
                path !in b -> "only in library/sources: $path"
                path !in a -> "only in default_sources: $path"
                !a.getValue(path).contentEquals(b.getValue(path)) -> "differs: $path"
                else -> null
            }
        }
        assertTrue(problems.isEmpty(), "Copy library/sources over src/main/resources/default_sources (an extension source: src/flame/resources/default_sources):\n" + problems.joinToString("\n"))
    }
}
