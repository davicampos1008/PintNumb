package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.update.AppUpdateManager
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `parseVersionJson extracts release fields and normalizes sha256`() {
    val certRaw = "43:51:02:5E:ED:4A:79:23:86:AD:D4:A8:03:A2:05:16:2C:CB:95:6E:99:D9:24:DC:C6:82:11:4F:5A:11:9C:F8"
    val certNorm = "4351025eed4a792386add4a803a205162ccb956e99d924dcc682114f5a119cf8"
    val json = JSONObject(
      """
      {
        "versionCode": 1025,
        "versionName": "1.0.25",
        "tagName": "v1.0.25",
        "apkName": "PintaNum-v1.0.25.apk",
        "apkUrl": "https://github.com/joao/PintaNum/releases/download/v1.0.25/PintaNum-v1.0.25.apk",
        "apkSizeBytes": 18500000,
        "signingSha256": "$certRaw",
        "releaseNotes": "Correções de login e atualização"
      }
      """.trimIndent()
    )
    val parsed = AppUpdateManager.parseVersionJson(json, "joao/PintaNum")
    assertNotNull(parsed)
    assertEquals(1025, parsed!!.versionCode)
    assertEquals("1.0.25", parsed.versionName)
    assertEquals("v1.0.25", parsed.tagName)
    assertEquals(certNorm, parsed.signingSha256)
    assertEquals("Correções de login e atualização", parsed.releaseNotes)
  }
}
