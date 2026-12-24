package llm.slop.liquidlsd.presets

import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FactoryContentTest {
    private val library = Files.createTempDirectory("factory_content").toFile()

    @AfterTest fun cleanUp() { library.deleteRecursively() }

    private val chain = "fx_chains/a.lsdfxchain"
    private fun json(v: String, name: String = "a", tags: String = "\"kick\"") = """{"name": "$name", "tags": [$tags], "slots": [{"v": $v}]}"""
    private fun file(path: String) = File(library, path)
    private fun put(path: String, text: String) = file(path).apply { parentFile.mkdirs() }.writeText(text)

    /** Ships [current]; [history] (path to an older version) and the current versions are on the list, first shipped at 100 s. */
    private fun content(current: Map<String, String>, history: List<Pair<String, String>> = emptyList(), first: Map<String, Long> = emptyMap()): FactoryContent {
        val all = history + current.toList()
        val hashed = all.map { (p, t) -> p to FactoryContent.hashes(p, t.toByteArray())!! }
        return FactoryContent(
            library, FactoryContent.Bundle(current.keys.toList()) { current[it]?.toByteArray() },
            FactoryContent.Shipped(hashed.mapTo(HashSet()) { (p, h) -> "$p ${h.first}" }, hashed.mapTo(HashSet()) { (p, h) -> "$p ${h.second}" },
                all.associate { (p, _) -> p to (first[p] ?: 100L) })
        )
    }

    private val later = 200_000L // milliseconds: after everything first shipped at 100 s

    @Test
    fun anUneditedOldVersionIsReplacedAndTheSecondRunChangesNothing() {
        put(chain, """{ "slots":[{"v":1.0}], "tags":["kick"],"name":"a" }""") // another formatting of the old version
        val c = content(mapOf(chain to json("2")), listOf(chain to json("1")))
        assertEquals(listOf(chain), c.update(later).updated)
        assertEquals(json("2"), file(chain).readText())
        assertEquals(FactoryContent.Result(), c.update(later))
    }

    @Test
    fun anEditedFileIsKept() {
        put(chain, json("7"))
        assertEquals(FactoryContent.Result(), content(mapOf(chain to json("2")), listOf(chain to json("1"))).update(later))
        assertEquals(json("7"), file(chain).readText())
    }

    @Test
    fun anUnreadableFileIsKept() {
        put(chain, "{ broken")
        assertEquals(FactoryContent.Result(), content(mapOf(chain to json("2"))).update(later))
        assertEquals("{ broken", file(chain).readText())
    }

    @Test
    fun theUsersNameAndTagsSurviveAnUpdate() {
        put(chain, json("1", name = "mine", tags = "\"kick\", \"favorite\""))
        assertEquals(listOf(chain), content(mapOf(chain to json("2")), listOf(chain to json("1"))).update(later).updated)
        assertEquals(FactoryContent.hashes(chain, json("2", "mine", "\"kick\", \"favorite\"").toByteArray()), FactoryContent.hashes(chain, file(chain).readBytes()))
    }

    @Test
    fun aDeletedFileStaysDeletedUntilRestored() {
        val c = content(mapOf(chain to json("1")))
        assertEquals(listOf(chain), c.restore().added)
        file(chain).delete()
        assertEquals(FactoryContent.Result(), c.update(later))
        assertFalse(file(chain).exists())
        assertEquals(listOf(chain), c.restore().added)
    }

    @Test
    fun aNewFactoryFileIsAddedOnce() {
        content(mapOf(chain to json("1"))).restore()
        val b = "presets/b.lsd"
        val c = content(mapOf(chain to json("1"), b to json("5")))
        assertEquals(listOf(b), c.update(later).added)
        file(b).delete()
        assertEquals(emptyList(), c.update(later).added)
    }

    @Test
    fun aLibraryWithoutARecordGetsOnlyWhatShippedAfterItWasInstalled() {
        val b = "presets/b.lsd"
        put("styles/x.lsdstyle", "{}")
        val res = content(mapOf(chain to json("1"), b to json("5")), first = mapOf(b to 300L)).update(later)
        assertEquals(listOf(b), res.added, "the chain shipped before the install, so it was deleted; b is new")
    }

    @Test
    fun aRetiredUnusedFileMovesAsideAndStaysWhenPutBack() {
        put(chain, json("1"))
        val c = content(emptyMap(), listOf(chain to json("1")))
        assertEquals(listOf(chain), c.update(later).retired)
        assertFalse(file(chain).exists())
        assertEquals(json("1"), file(".retired/$chain").readText())

        file(".retired/$chain").copyTo(file(chain))
        assertEquals(emptyList(), c.update(later).retired)
        assertTrue(file(chain).exists())
    }

    @Test
    fun aRetiredFileThatIsEditedTaggedOrUsedStays() {
        val c = content(emptyMap(), listOf(chain to json("1")))
        fun stays(why: String) { assertEquals(emptyList(), c.update(later).retired, why); assertTrue(file(chain).exists(), why) }
        put(chain, json("7")); stays("edited")
        put(chain, json("1", tags = "\"kick\", \"favorite\"")); stays("tagged")
        put(chain, json("1"))
        for ((path, text) in listOf(
            "last_session.json" to """{"q": ["${'$'}{LIBRARY}/fx_chains/a.lsdfxchain"]}""",
            "sets/s.lsdset" to """{"queues": [{"items": ["${'$'}{LIBRARY}/fx_chains/a.lsdfxchain"]}]}""",
            "fx_playlists/p.lsdfxplay" to """{"items": ["a"]}""",
            "playlists/p.lsdplay" to "# list\nC:\\lib\\fx_chains\\a.lsdfxchain\n",
            "fx_saved_favorites.json" to """["/x/library/fx_chains/a.lsdfxchain"]"""
        )) {
            put(path, text); stays("used by $path"); file(path).delete()
        }
        put("last_session.json", """{"name": "a"}""")
        assertEquals(listOf(chain), c.update(later).retired, "a bare word in the session isn't a reference")
    }

    @Test
    fun gardenFlamesAreNotRetiredByABuildWithoutThem() {
        val flame = "presets/garden/curated/f.lsd"
        put(flame, json("1"))
        assertEquals(emptyList(), content(mapOf(chain to json("1")), listOf(flame to json("1"))).update(later).retired)
    }

    @Test
    fun oneFileThatCannotBeWrittenIsTriedAgainNextTime() {
        val b = "presets/b.lsd"
        content(mapOf(chain to json("1"))).restore()
        put("presets", "in the way") // a file where the folder should be
        val c = content(mapOf(chain to json("1"), b to json("5")))
        assertEquals(1, c.update(later).failed)
        file("presets").delete()
        assertEquals(listOf(b), c.update(later).added)
    }

    @Test
    fun aRestoreThatCannotWriteSaysSoAndIsNotTakenForADeletion() {
        val b = "presets/b.lsd"
        put("presets", "in the way")
        val c = content(mapOf(chain to json("1"), b to json("5")))
        val res = c.restore()
        assertEquals(listOf(chain), res.added)
        assertEquals(1, res.failed)
        file("presets").delete()
        assertEquals(listOf(b), c.update(later).added)
    }

    @Test
    fun theNoticeCountsWhatChanged() {
        assertNull(FactoryContent.Result().notice())
        assertEquals("Factory files: 2 updated, 1 new", FactoryContent.Result(listOf("x.lsd", "x.png"), listOf("a.lsd", "b.lsd")).notice())
    }

    /** Also proves the script's hashes and the build's web-* renaming agree with this code. */
    @Test
    fun everyBundledFileIsInTheShippedList() {
        val shipped = FactoryContent.Shipped.fromClasspath()
        val bundle = FactoryContent.Bundle.fromClasspath()
        val garden = File("defaults/presets/garden").walkTopDown().filter { it.isFile && it.extension in setOf("lsd", "png") }
            .map { "presets/" + it.relativeTo(File("defaults/presets")).path.replace('\\', '/') to it.readBytes() }
        val files = bundle.paths.map { it to bundle.read(it)!! } + garden
        assertTrue(files.size > 150, "found the factory files")
        val missing = files.filter { (p, bytes) -> "$p ${FactoryContent.hashes(p, bytes)!!.second}" !in shipped.fulls || p !in shipped.firstShipped }.map { it.first }
        assertTrue(missing.isEmpty(), "Run ./scripts/shipped_content_hashes.py: these factory files aren't in shipped_content_hashes.txt: $missing")
    }
}
