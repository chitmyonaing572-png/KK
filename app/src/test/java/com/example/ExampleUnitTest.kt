package com.example

import com.example.model.AudioSettings
import com.example.model.GiftType
import com.example.model.MyanmarCopyrightFreeTracks
import com.example.model.Team
import com.example.model.TroopType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `girls and boys bases have proper Burmese labels`() {
        assertEquals("မိန်းကလေးစခန်း", Team.GIRLS.displayNameMm)
        assertEquals("ယောကျားလေးစခန်း", Team.BOYS.displayNameMm)
    }

    @Test
    fun `five copyright-free Myanmar tracks are configured with valid BPM`() {
        assertEquals(5, MyanmarCopyrightFreeTracks.size)
        MyanmarCopyrightFreeTracks.forEachIndexed { idx, track ->
            assertEquals(idx, track.index)
            assertTrue(track.bpm in 60..180)
            assertTrue(track.titleMm.isNotBlank())
        }
    }

    @Test
    fun `gifts map to troops and valid coin costs`() {
        assertEquals(6, GiftType.entries.size)
        assertEquals(TroopType.ARCHER, GiftType.ROSE.defaultTroop)
        assertEquals(3, GiftType.ROSE.defaultCount)
        GiftType.entries.forEach { gift ->
            assertTrue(gift.coinCost > 0)
            assertTrue(gift.defaultCount > 0)
            assertTrue(gift.labelMm.isNotBlank())
            assertTrue(gift.speechTemplateMm.contains("%s"))
        }
    }

    @Test
    fun `audio settings defaults are bounded`() {
        val defaults = AudioSettings()
        assertTrue(defaults.musicVolume in 0f..1f)
        assertTrue(defaults.sfxVolume in 0f..1f)
        assertTrue(defaults.voiceVolume in 0f..1f)
        assertEquals(0, defaults.selectedTrackIndex)
    }

    @Test
    fun `tiktok gift mapping handles rose, heart, lion, and crown`() {
        assertEquals(GiftType.ROSE, com.example.live.TikTokLiveConnector.mapTikTokGift("Rose", 1))
        assertEquals(GiftType.HEART, com.example.live.TikTokLiveConnector.mapTikTokGift("Finger Heart", 5))
        assertEquals(GiftType.LION, com.example.live.TikTokLiveConnector.mapTikTokGift("Lion", 500))
        assertEquals(GiftType.CROWN, com.example.live.TikTokLiveConnector.mapTikTokGift("TikTok Universe", 44999))
    }
}
