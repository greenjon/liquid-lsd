package llm.slop.liquidlsd.utils

import java.io.File
import java.nio.file.AccessDeniedException
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class AtomicFileTest {
    private fun tempDir(): File = Files.createTempDirectory("atomic").toFile().apply { deleteOnExit() }

    @Test
    fun `replaces the file and leaves no temp file behind`() {
        val dir = tempDir()
        val f = File(dir, "my preset.lsd").apply { writeText("old") }
        AtomicFile.write(f, "new")
        assertEquals("new", f.readText())
        assertEquals(listOf("my preset.lsd"), dir.list()!!.toList())
    }

    @Test
    fun `creates missing folders`() {
        val f = File(tempDir(), "a/b/c.json")
        AtomicFile.write(f, "{}")
        assertEquals("{}", f.readText())
    }

    @Test
    fun `a read-only file is refused and kept`() {
        val dir = tempDir()
        val f = File(dir, "locked.lsdfxchain").apply { writeText("keep me"); setWritable(false) }
        try {
            assertFailsWith<AccessDeniedException> { AtomicFile.write(f, "overwritten") }
            assertEquals("keep me", f.readText())
            assertTrue(dir.list()!!.none { it.endsWith(".tmp") })
        } finally {
            f.setWritable(true)
        }
    }

    @Test
    fun `an unreadable file is kept beside itself and the user is told`() {
        val dir = tempDir()
        val f = File(dir, "default.json").apply { writeText("{\"mappings\": {\"cc1\": ") }
        while (UserNotice.poll() != null) { }
        val copy = AtomicFile.keepUnreadable(f, "MIDI profile default.json")!!
        assertEquals("default.json.unreadable", copy.name)
        assertEquals(f.readText(), copy.readText())
        assertTrue(UserNotice.poll()!!.contains("kept it as default.json.unreadable"))
        // A second failure doesn't overwrite the first copy.
        val second = AtomicFile.keepUnreadable(f)!!
        assertTrue(second.name.startsWith("default.json.unreadable-"))
        assertEquals(f.readText(), copy.readText())
    }

    @Test
    fun `an empty file isn't kept`() {
        val f = File(tempDir(), "x.json").apply { writeText("") }
        assertEquals(null, AtomicFile.keepUnreadable(f))
    }

    @Test
    fun `permissions are kept, and a new file follows the umask`() {
        if (!java.nio.file.FileSystems.getDefault().supportedFileAttributeViews().contains("posix")) return
        val dir = tempDir()
        val shared = File(dir, "shared.lsd").apply { writeText("a") }
        Files.setPosixFilePermissions(shared.toPath(), java.nio.file.attribute.PosixFilePermissions.fromString("rw-rw-r--"))
        AtomicFile.write(shared, "b")
        assertEquals("rw-rw-r--", java.nio.file.attribute.PosixFilePermissions.toString(Files.getPosixFilePermissions(shared.toPath())))
        // A new file gets what a plain write would (the umask), not the temp file's private rw-------.
        val plain = File(dir, "plain.lsd").apply { writeText("p") }
        val fresh = File(dir, "new.lsd")
        AtomicFile.write(fresh, "c")
        assertEquals(Files.getPosixFilePermissions(plain.toPath()), Files.getPosixFilePermissions(fresh.toPath()))
        assertEquals("c", fresh.readText())
        // The umask probe is gone too.
        assertEquals(setOf("shared.lsd", "plain.lsd", "new.lsd"), dir.list()!!.toSet())
    }

    @Test
    fun `properties survive a round trip, also outside ASCII`() {
        val target = File(tempDir(), "p.properties")
        val props = java.util.Properties().apply { setProperty("name", "Spaz é → ✨"); setProperty("path", "C:\\x = y") }
        AtomicFile.writeProperties(target, props, "test")
        assertEquals(props, java.util.Properties().apply { target.inputStream().use { load(it) } })
        assertEquals(listOf(target.name), target.parentFile.list()!!.toList())
    }
}
