package com.arcfuel.fasting.data

import com.arcfuel.fasting.domain.Macros
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupCodecTest {

    private val oatmeal = Macros(calories = 389.0, protein = 16.9, carbs = 66.3, fat = 6.9)

    @Test
    fun `encode then decode keeps every section intact`() {
        val backup = ArcBackup(
            exportedAtMillis = 1_700_000_000_000,
            foods = listOf(BackupFood("Oats", oatmeal)),
            diary = listOf(BackupDiaryEntry(19_700, "Oats", 80.0, oatmeal, 1_700_000_100_000)),
            fasts = listOf(
                BackupFast(startedAtMillis = 1_699_000_000_000, endedAtMillis = 1_699_060_000_000, targetHours = 16),
                BackupFast(startedAtMillis = 1_700_500_000_000, endedAtMillis = null, targetHours = 20),
            ),
            goals = DailyGoals(calories = 2200.0, protein = 160.0, carbs = 210.0, fat = 70.0),
            selectedFastHours = 18,
        )

        assertEquals(backup, BackupCodec.decode(BackupCodec.encode(backup)))
    }

    @Test
    fun `optional goals and selected hours stay absent when not set`() {
        val backup = ArcBackup(0, emptyList(), emptyList(), emptyList(), goals = null, selectedFastHours = null)

        val decoded = BackupCodec.decode(BackupCodec.encode(backup))

        assertNull(decoded.goals)
        assertNull(decoded.selectedFastHours)
    }

    @Test
    fun `rejects files that are not arc fuel backups or come from a newer version`() {
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode("""{"foods":[]}""")
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode("""{"format":"arcfuel-backup","version":99}""")
        }
    }
}
