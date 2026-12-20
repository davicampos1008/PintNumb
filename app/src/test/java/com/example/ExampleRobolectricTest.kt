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

  @Test
  fun `invalid cert hash surfaces sha1 and Firebase Console guidance`() {
    val sampleSha1 = "DD:90:0F:13:AE:B6:3A:C2:46:0B:AF:E9:9F:62:EC:2D:F4:91:66:2A"
    val certHashErr = com.google.firebase.auth.FirebaseAuthException("ERROR_INVALID_CERT_HASH", "Invalid cert hash")
    org.junit.Assert.assertFalse(com.example.auth.shouldAutoFallbackToGoogleWebOAuth(certHashErr, sampleSha1))
    val msg = com.example.auth.mapAuthFailureMessage(certHashErr, sampleSha1)
    assertTrue(msg.contains(sampleSha1))
    assertTrue(msg.contains("Firebase Console", ignoreCase = true))
  }

  @Test
  fun `offlineInterfaceCache persists interface config profile and progress locally`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val cache = com.example.data.OfflineInterfaceCache(context)

    val cfg = com.example.data.CachedInterfaceConfig(
      lastSyncEpochMs = 1766200000000L,
      remoteVersionTag = "v1.0.50",
      featuredTitle = "Carros & Contos Mágicos",
      featuredSubtitle = "Modo offline ativo",
      featuredBadge = "NOVO"
    )
    cache.saveInterfaceConfig(cfg)
    val loadedCfg = cache.loadInterfaceConfig()
    assertEquals("v1.0.50", loadedCfg.remoteVersionTag)
    assertEquals("Carros & Contos Mágicos", loadedCfg.featuredTitle)

    val uid = "offline_test_user"
    val profile = com.example.data.firebase.UserProfileDoc(
      id = uid,
      userId = uid,
      displayName = "Maria",
      coins = 250L,
      hints = 8L,
      completedCount = 3L,
      unlockedArtworkIds = listOf("car_alpine_rally_garage"),
      claimedRewardArtworkIds = listOf("car_crimson_track_racer"),
      dailyRewardDate = "2026-12-20",
      streakDays = 2L
    )
    cache.saveCachedProfile(uid, profile)
    val loadedProfile = cache.loadCachedProfile(uid)
    assertNotNull(loadedProfile)
    assertEquals(250L, loadedProfile!!.coins)
    assertTrue("car_alpine_rally_garage" in loadedProfile.unlockedArtworkIds)

    val progress = mapOf(
      "car_crimson_track_racer" to com.example.data.firebase.ArtworkProgressDoc(
        id = "car_crimson_track_racer",
        userId = uid,
        artworkId = "car_crimson_track_racer",
        filledRegionIds = listOf(0L, 1L, 5L),
        totalRegions = 92L,
        status = com.example.data.firebase.ArtworkProgressDoc.STATUS_IN_PROGRESS
      )
    )
    cache.saveCachedProgressMap(uid, progress)
    val loadedProgress = cache.loadCachedProgressMap(uid)
    assertEquals(setOf(0, 1, 5), loadedProgress["car_crimson_track_racer"]?.filledSet)
  }

  @Test
  fun `offlineArtworkManager downloads v2 artwork pack locally and PbnAssetLoader reads it offline`() =
    kotlinx.coroutines.test.runTest {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val manager = com.example.data.OfflineArtworkManager(context)
      val disneyArt = com.example.data.artworks.ArtworkCatalog.getById("disney_aloha_surf_cove")!!

      val result = manager.ensureDownloadedAndPrewarmed(disneyArt)
      assertTrue("Expected offline download to succeed: ${result.exceptionOrNull()}", result.isSuccess)
      assertTrue(manager.isDownloaded(disneyArt.id))

      val pbnFile = com.example.data.artworks.PbnAssetLoader.offlinePbnFile(context, disneyArt.id)
      val imgFile = com.example.data.artworks.PbnAssetLoader.offlineArtworkFile(context, disneyArt.id)
      val metaFile = java.io.File(com.example.data.artworks.PbnAssetLoader.offlinePackDir(context, disneyArt.id), "pack.meta")
      assertTrue("Missing offline geometry.pbn", pbnFile.exists() && pbnFile.length() > 100L)
      assertTrue("Missing offline artwork.img", imgFile.exists() && imgFile.length() > 1024L)
      assertEquals(
        com.example.data.OfflineArtworkManager.PACK_FORMAT_VERSION,
        JSONObject(metaFile.readText()).optInt("packVersion", -1)
      )

      val geometry = com.example.data.artworks.PbnAssetLoader.loadGeometry(context, disneyArt.id)
      assertEquals(disneyArt.totalRegions, geometry.regions.size)
      assertEquals(disneyArt.colorCount, geometry.palette.size)
      val bmp = com.example.data.artworks.PbnAssetLoader.loadFullHdBitmap(context, disneyArt.drawableResId, disneyArt.id)
      assertTrue("Expected non-empty bitmap (${bmp.width}x${bmp.height})", bmp.width > 0 && bmp.height > 0)
    }
}
