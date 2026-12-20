package io.github.gonbei774.calisthenicsmemory.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class AutoBackupFilesTest {
    @Test fun `names are UTC and sort by time`() {
        val a = AutoBackupFiles.nameAt(Instant.parse("2026-12-19T23:30:05Z"))
        val b = AutoBackupFiles.nameAt(Instant.parse("2026-12-20T00:10:00Z"))
        assertEquals("kalimory_auto_20261219T233005Z.json", a)
        assertEquals(listOf(a, b), listOf(b, a).sorted())
    }

    @Test fun `only the newest seven automatic backups stay`() {
        val names = (1..10).map { AutoBackupFiles.nameAt(Instant.parse("2026-12-%02dT08:00:00Z".format(it))) }
        assertEquals(names.take(3), AutoBackupFiles.surplus(names.shuffled()).sorted())
    }

    @Test fun `manual backups and other files are never listed for deletion`() {
        val auto = (1..9).map { AutoBackupFiles.nameAt(Instant.parse("2026-12-%02dT08:00:00Z".format(it))) }
        val others = listOf("kalimory_backup_2026-01-01_10-00-00.json", "notes.txt", "kalimory_auto_old.json")
        assertEquals(auto.take(2), AutoBackupFiles.surplus(others + auto).sorted())
    }

    @Test fun `a provider's duplicate suffix still counts as an automatic backup`() {
        val names = listOf("kalimory_auto_20261201T080000Z (1).json", "kalimory_auto_20261202T080000Z.json")
        assertEquals(emptyList<String>(), AutoBackupFiles.surplus(names))
        assertEquals(listOf("kalimory_auto_20261201T080000Z (1).json"), AutoBackupFiles.surplus(names, keep = 1))
    }
}
