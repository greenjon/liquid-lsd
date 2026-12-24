package llm.slop.liquidlsd.ui

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShowRenameTest {
    @Test fun onlyAnotherItemsNameIsTaken() {
        val names = listOf("my set", "Other")
        assertFalse(ShowMenus.nameTaken(names, "My Set", old = "my set"))
        assertTrue(ShowMenus.nameTaken(names, "other", old = "my set"))
        assertTrue(ShowMenus.nameTaken(names, "My Set", old = null))
    }

    @Test fun aFileFoundUnderTheNewCapitalsIsNotInTheWay() {
        val dir = Files.createTempDirectory("lsd-rename").toFile()
        try {
            val old = File(dir, "my set.lsdset").apply { writeText("{}") }
            val capitals = File(dir, "My Set.lsdset")
            // What a disk that ignores capitals shows: the file itself at the new name. A hard link stands in for it elsewhere.
            if (!capitals.exists()) Files.createLink(capitals.toPath(), old.toPath())
            assertFalse(FileSystemManager.renameWouldReplace(old, capitals))
            val other = File(dir, "other.lsdset").apply { writeText("{}") }
            assertTrue(FileSystemManager.renameWouldReplace(old, other))
            val shout = File(dir, "MY SET.lsdset")
            if (!shout.exists()) { // a disk that tells capitals apart: a second file of its own
                shout.writeText("another")
                assertTrue(FileSystemManager.renameWouldReplace(old, shout))
            }
        } finally {
            dir.deleteRecursively()
        }
    }
}
