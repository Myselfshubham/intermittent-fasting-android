package com.arcfuel.fasting.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateManifestTest {

    @Test
    fun `parses a valid manifest and detects a newer build`() {
        val info = UpdateManifest.parse(
            """{"versionCode": 7, "versionName": "1.1.7",
                "apkUrl": "https://github.com/x/y/releases/latest/download/ArcFuel-debug.apk"}""",
        )

        assertEquals(7L, info.versionCode)
        assertEquals("1.1.7", info.versionName)
        assertTrue(info.isNewerThan(6L))
        assertFalse(info.isNewerThan(7L))
    }

    @Test
    fun `rejects an apk link that is not https`() {
        assertThrows(IllegalArgumentException::class.java) {
            UpdateManifest.parse(
                """{"versionCode": 7, "versionName": "1.1.7", "apkUrl": "http://example.com/app.apk"}""",
            )
        }
    }
}
