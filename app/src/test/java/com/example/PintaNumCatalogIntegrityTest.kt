package com.example

import com.example.data.LocalGuestAtelierDataSource
import com.example.data.artworks.ArtworkCatalog
import com.example.model.ArtworkCategory
import com.example.model.Difficulty
import com.example.update.AppUpdateManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedInputStream
import java.io.DataInputStream
import java.io.File
import java.io.FileInputStream

class PintaNumCatalogIntegrityTest {

    private fun resolveAssetsPbnDir(): File {
        val candidates = listOf(
            File("src/main/assets/pbn"),
            File("app/src/main/assets/pbn")
        )
        return candidates.first { it.isDirectory }
    }

    @Test
    fun all139Artworks_haveValidPbn2BinaryAssetsMatchingCatalogStats() {
        val pbnDir = resolveAssetsPbnDir()
        val artworks = ArtworkCatalog.allArtworks
        assertEquals("Catalog must contain 139 artworks", 139, artworks.size)

        val uniqueIds = artworks.map { it.id }.toSet()
        assertEquals("Artwork IDs must be unique", artworks.size, uniqueIds.size)

        for (art in artworks) {
            val file = File(pbnDir, "${art.id}.pbn")
            assertTrue("Missing PBN file for ${art.id}: ${file.absolutePath}", file.exists())

            DataInputStream(BufferedInputStream(FileInputStream(file), 16384)).use { dis ->
                val magic = String(byteArrayOf(dis.readByte(), dis.readByte(), dis.readByte(), dis.readByte()))
                assertEquals("Invalid PBN magic for ${art.id}", "PBN2", magic)

                val paletteCount = dis.readUnsignedShort()
                assertEquals("Palette count mismatch for ${art.id}", art.colorCount, paletteCount)
                for (i in 0 until paletteCount) {
                    dis.readInt() // argb
                    val name = dis.readUTF()
                    assertTrue("Blank color name in ${art.id}", name.isNotBlank())
                }

                val regionCount = dis.readUnsignedShort()
                assertEquals("Region count mismatch for ${art.id}", art.totalRegions, regionCount)
                for (r in 0 until regionCount) {
                    val id = dis.readUnsignedShort()
                    assertEquals("Sequential region ID expected in ${art.id}", r, id)
                    val colorNumber = dis.readUnsignedShort()
                    assertTrue(
                        "Out-of-range colorNumber $colorNumber in ${art.id}",
                        colorNumber in 1..paletteCount
                    )
                    dis.readUnsignedShort() // lx
                    dis.readUnsignedShort() // ly
                    dis.readUnsignedShort() // lr
                    val loopCount = dis.readUnsignedByte()
                    assertTrue("Region $id in ${art.id} must have >=1 loop", loopCount >= 1)
                    var netSignedArea = 0.0
                    for (li in 0 until loopCount) {
                        val ptCount = dis.readUnsignedShort()
                        assertTrue("Loop in ${art.id} region $id must have >=3 points", ptCount >= 3)
                        val xs = FloatArray(ptCount)
                        val ys = FloatArray(ptCount)
                        for (pi in 0 until ptCount) {
                            val x = dis.readUnsignedShort()
                            val y = dis.readUnsignedShort()
                            assertTrue("X out of 0..10000 in ${art.id}", x in 0..10000)
                            assertTrue("Y out of 0..10000 in ${art.id}", y in 0..10000)
                            xs[pi] = x / 10f
                            ys[pi] = y / 10f
                        }
                        var a = 0.0
                        for (pi in 0 until ptCount) {
                            val pj = (pi + 1) % ptCount
                            a += xs[pi] * ys[pj] - xs[pj] * ys[pi]
                        }
                        netSignedArea += a * 0.5
                    }
                    val areaPct = kotlin.math.abs(netSignedArea) / 10000.0
                    assertTrue(
                        "Region $id in ${art.id} is too large (${"%.1f".format(areaPct)}% > 10%)",
                        areaPct <= 10.0
                    )
                }
            }
        }
    }

    @Test
    fun newDisneyAndCarsCollections_arePresentAndProperlyCategorized() {
        val carsIds = listOf(
            "car_crimson_track_racer",
            "car_mint_coast_convertible",
            "car_neon_tokyo_coupe",
            "car_alpine_rally_garage"
        )
        val disneyIds = listOf(
            "disney_savanna_sunrise",
            "disney_pacific_outrigger",
            "disney_sky_lantern_lake",
            "disney_woodland_cottage",
            "disney_rose_library",
            "disney_frost_aurora",
            "disney_aloha_surf_cove",
            "disney_bamboo_blossom_temple",
            "disney_neverland_pirate_cove",
            "disney_balloon_house_clouds",
            "disney_fiesta_marigold_bridge",
            "disney_olympus_cloud_temple"
        )
        carsIds.forEach { id ->
            val art = ArtworkCatalog.getById(id)
            assertNotNull("Missing car artwork $id", art)
            assertEquals(ArtworkCategory.CARS, art!!.category)
        }
        disneyIds.forEach { id ->
            val art = ArtworkCatalog.getById(id)
            assertNotNull("Missing Disney artwork $id", art)
            assertEquals(ArtworkCategory.CINEMA, art!!.category)
        }
        assertEquals(4, carsIds.size)
        assertEquals(12, disneyIds.size)
    }

    @Test
    fun everyCategoryAndCinemaSubTheme_hasAllThreeDifficulties() {
        for (cat in ArtworkCategory.entries) {
            for (diff in Difficulty.entries) {
                val list = ArtworkCatalog.filter(cat, diff, null)
                assertTrue("Missing $cat / $diff artworks", list.isNotEmpty())
            }
        }
        for (sub in ArtworkCatalog.cinemaSubThemes) {
            for (diff in Difficulty.entries) {
                val list = ArtworkCatalog.filter(ArtworkCategory.CINEMA, diff, sub)
                assertTrue("Missing Cinema sub-theme $sub / $diff artworks", list.isNotEmpty())
            }
        }
    }

    @Test
    fun guestMode_completionAwardsGenerousCoinsAndUnlocksNewArtwork() = runTest {
        val ds = LocalGuestAtelierDataSource()
        val initialProfile = ds.observeUserProfile(LocalGuestAtelierDataSource.GUEST_USER_ID).first()!!
        val starterArt = ArtworkCatalog.getById("hero_spider_skyline")
        assertNotNull(starterArt)

        // Complete artwork
        val allRegions = (0 until starterArt!!.totalRegions).toSet()
        val saveRes = ds.saveArtworkProgress(starterArt.id, allRegions, starterArt.totalRegions, false)
        assertTrue(saveRes.isSuccess)

        val rewardRes = ds.awardCompletionReward(
            profile = initialProfile,
            artworkId = starterArt.id,
            rewardCoins = starterArt.rewardCoins,
            rewardHints = starterArt.rewardHints
        )
        assertTrue(rewardRes.isSuccess)
        assertEquals(true, rewardRes.getOrNull())

        val afterReward = ds.observeUserProfile(LocalGuestAtelierDataSource.GUEST_USER_ID).first()!!
        assertEquals(initialProfile.coins + Difficulty.EASY.rewardCoins, afterReward.coins)

        // Unlock a locked Super-Heróis artwork with earned coins
        val lockedArt = ArtworkCatalog.getById("hero_cosmos_gems")!!
        val unlockRes = ds.unlockArtwork(afterReward, lockedArt.id, lockedArt.unlockCost)
        assertTrue(unlockRes.isSuccess)

        val afterUnlock = ds.observeUserProfile(LocalGuestAtelierDataSource.GUEST_USER_ID).first()!!
        assertTrue(lockedArt.id in afterUnlock.unlockedArtworkIds)
    }

    @Test
    fun appUpdater_normalizesGitHubRepoSlugsAndComparesVersionsCorrectly() {
        assertEquals("joao/PintaNum", AppUpdateManager.normalizeRepoSlug("joao/PintaNum"))
        assertEquals("joao/PintaNum", AppUpdateManager.normalizeRepoSlug("https://github.com/joao/PintaNum.git"))
        assertEquals("joao/PintaNum", AppUpdateManager.normalizeRepoSlug("github.com/joao/PintaNum/releases"))
        assertEquals("", AppUpdateManager.normalizeRepoSlug("invalid-slug"))

        // Prefer versionCode when present
        assertTrue(AppUpdateManager.isRemoteNewer(remoteCode = 5, remoteVersionName = "1.0.5", localCode = 4, localVersionName = "1.0.4"))
        assertFalse(AppUpdateManager.isRemoteNewer(remoteCode = 4, remoteVersionName = "1.0.4", localCode = 4, localVersionName = "1.0.4"))
        assertFalse(AppUpdateManager.isRemoteNewer(remoteCode = 3, remoteVersionName = "2.0.0", localCode = 4, localVersionName = "1.0.4"))

        // Fallback to SemVer when versionCode is absent
        assertTrue(AppUpdateManager.isRemoteNewer(remoteCode = 0, remoteVersionName = "v1.2.0", localCode = 1, localVersionName = "1.1.9"))
        assertFalse(AppUpdateManager.isRemoteNewer(remoteCode = 0, remoteVersionName = "1.0.0", localCode = 1, localVersionName = "1.0.0"))
        assertTrue(AppUpdateManager.compareSemVer("1.0.10", "1.0.9") > 0)

        // Unique tagged APK filenames avoid cross-release cache collisions
        assertEquals("pintanum_v1005_v1.0.5.apk", AppUpdateManager.apkFileName(1005, "v1.0.5"))
        assertEquals("pintanum_v0_v2.0_beta.apk", AppUpdateManager.apkFileName(0, "v2.0/beta"))

        // Signing certificate matching detects mismatched keystores while normalizing colons/case
        val certA = "43:51:02:5E:ED:4A:79:23:86:AD:D4:A8:03:A2:05:16:2C:CB:95:6E:99:D9:24:DC:C6:82:11:4F:5A:11:9C:F8"
        val certANormalized = "4351025eed4a792386add4a803a205162ccb956e99d924dcc682114f5a119cf8"
        val certB = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
        assertFalse(AppUpdateManager.hasCertificateMismatch(setOf(certA), setOf(certANormalized)))
        assertTrue(AppUpdateManager.hasCertificateMismatch(setOf(certA), setOf(certB)))
        assertFalse(AppUpdateManager.hasCertificateMismatch(emptySet(), setOf(certANormalized)))

        // Always select only the newest/highest valid APK release when multiple exist
        val rOld = com.example.update.AppReleaseInfo(
            versionCode = 1002,
            versionName = "1.0.2",
            tagName = "v1.0.2",
            releaseNotes = "old",
            apkDownloadUrl = "https://example.com/102.apk",
            apkSizeBytes = 1000L,
            publishedAt = "2026-12-18T10:00:00Z"
        )
        val rNewest = com.example.update.AppReleaseInfo(
            versionCode = 1010,
            versionName = "1.0.10",
            tagName = "v1.0.10",
            releaseNotes = "newest",
            apkDownloadUrl = "https://example.com/1010.apk",
            apkSizeBytes = 1000L,
            publishedAt = "2026-12-19T10:00:00Z"
        )
        val rMiddle = com.example.update.AppReleaseInfo(
            versionCode = 1005,
            versionName = "1.0.5",
            tagName = "v1.0.5",
            releaseNotes = "mid",
            apkDownloadUrl = "https://example.com/105.apk",
            apkSizeBytes = 1000L,
            publishedAt = "2026-12-18T15:00:00Z"
        )
        val picked = AppUpdateManager.selectLatestRelease(listOf(rOld, rNewest, rMiddle))
        assertEquals("v1.0.10", picked?.tagName)
        assertTrue(AppUpdateManager.compareReleases(rNewest, rMiddle) > 0)

        // Extended slug normalization
        assertEquals("joao/PintaNum", AppUpdateManager.normalizeRepoSlug("https://www.github.com/joao/PintaNum.git?tab=releases#top"))

        // Zero-rate-limit web redirect tag extraction & release derivation
        val tagFromRedirect = AppUpdateManager.extractTagFromRedirectLocation(
            "https://github.com/joao/PintaNum/releases/tag/v1.0.30?ref=latest"
        )
        assertEquals("v1.0.30", tagFromRedirect)
        val derived = AppUpdateManager.buildReleaseFromLatestTag("joao/PintaNum", tagFromRedirect!!)
        assertEquals("1.0.30", derived.versionName)
        assertEquals(
            "https://github.com/joao/PintaNum/releases/download/v1.0.30/PintaNum-v1.0.30.apk",
            derived.apkDownloadUrl
        )

        // Actionable update error messages
        val dnsMsg = AppUpdateManager.mapUpdateErrorMessage(java.net.UnknownHostException("github.com"), "joao/PintaNum")
        assertTrue(dnsMsg.contains("DNS", ignoreCase = true) || dnsMsg.contains("internet", ignoreCase = true))
        val timeoutMsg = AppUpdateManager.mapUpdateErrorMessage(java.net.SocketTimeoutException("timeout"), "joao/PintaNum")
        assertTrue(timeoutMsg.contains("demorou", ignoreCase = true))
    }

    @Test
    fun googleAuthDiagnostics_surfacesSha1AndActionableReasonInsteadOfSilentFailure() {
        val sampleSha1 = "AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99:AA:BB:CC:DD"

        val playServicesBlocked = com.example.auth.classifyCancellationDiagnostic(
            rawMessage = "[28444] Developer console is not set up correctly",
            sha1 = sampleSha1
        )
        assertTrue(playServicesBlocked.isTechnicalFailure)
        assertTrue(playServicesBlocked.userMessage.contains(sampleSha1))

        val genericActivityCancel = com.example.auth.classifyCancellationDiagnostic(
            rawMessage = "Activity is cancelled by the user.",
            sha1 = sampleSha1
        )
        assertFalse(genericActivityCancel.isTechnicalFailure)
        assertTrue(genericActivityCancel.userMessage.contains(sampleSha1))
        assertTrue(genericActivityCancel.userMessage.contains("navegador", ignoreCase = true))

        // Play Services technical rejection & NoCredential automatically fall back to browser Google OAuth
        assertTrue(
            com.example.auth.shouldAutoFallbackToGoogleWebOAuth(
                androidx.credentials.exceptions.GetCredentialCancellationException("[28444] Developer error"),
                sampleSha1
            )
        )
        assertTrue(
            com.example.auth.shouldAutoFallbackToGoogleWebOAuth(
                androidx.credentials.exceptions.NoCredentialException("No credentials available"),
                sampleSha1
            )
        )
        assertFalse(
            com.example.auth.shouldAutoFallbackToGoogleWebOAuth(
                androidx.credentials.exceptions.GetCredentialCancellationException("Activity is cancelled by the user."),
                sampleSha1
            )
        )

        val noCredMsg = com.example.auth.mapAuthFailureMessage(
            androidx.credentials.exceptions.NoCredentialException("No credentials available"),
            sha1 = sampleSha1
        )
        assertTrue(noCredMsg.contains("navegador", ignoreCase = true))
    }
}
