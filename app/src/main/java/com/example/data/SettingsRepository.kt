package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AudioSettings
import com.example.model.GiftRuleConfig
import com.example.model.GiftType
import com.example.model.TroopType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.clashLiveDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "clash_live_prefs",
)

data class PersistedLiveConfig(
    val audioSettings: AudioSettings = AudioSettings(),
    val tiktokHandle: String = "",
    val bridgeWsUrl: String = "",
    val autoLiveEnabled: Boolean = false,
    val baseMaxHp: Int = 3000,
    val giftRules: Map<GiftType, GiftRuleConfig> = GiftType.entries.associateWith {
        GiftRuleConfig(it.defaultTroop, it.defaultCount)
    },
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val TRACK_INDEX = intPreferencesKey("track_index")
        val MUSIC_PLAYING = booleanPreferencesKey("music_playing")
        val IS_MUTED = booleanPreferencesKey("is_muted")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val VOICE_VOLUME = floatPreferencesKey("voice_volume")
        val TIKTOK_HANDLE = stringPreferencesKey("tiktok_handle")
        val BRIDGE_WS_URL = stringPreferencesKey("bridge_ws_url")
        val AUTO_LIVE = booleanPreferencesKey("auto_live")
        val BASE_MAX_HP = intPreferencesKey("base_max_hp")

        fun giftTroopKey(giftId: String) = stringPreferencesKey("gift_troop_$giftId")
        fun giftCountKey(giftId: String) = intPreferencesKey("gift_count_$giftId")
    }

    val configFlow: Flow<PersistedLiveConfig> = context.clashLiveDataStore.data.map { prefs ->
        val rules = GiftType.entries.associateWith { gift ->
            val troopName = prefs[Keys.giftTroopKey(gift.id)]
            val troop = TroopType.entries.firstOrNull { it.name == troopName } ?: gift.defaultTroop
            val count = (prefs[Keys.giftCountKey(gift.id)] ?: gift.defaultCount).coerceIn(1, 10)
            GiftRuleConfig(troopType = troop, spawnCount = count)
        }
        PersistedLiveConfig(
            audioSettings = AudioSettings(
                selectedTrackIndex = (prefs[Keys.TRACK_INDEX] ?: 0).coerceIn(0, 4),
                isMusicPlaying = prefs[Keys.MUSIC_PLAYING] ?: true,
                isMuted = prefs[Keys.IS_MUTED] ?: false,
                musicVolume = (prefs[Keys.MUSIC_VOLUME] ?: 0.65f).coerceIn(0f, 1f),
                sfxVolume = (prefs[Keys.SFX_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
                voiceVolume = (prefs[Keys.VOICE_VOLUME] ?: 0.90f).coerceIn(0f, 1f),
            ),
            tiktokHandle = prefs[Keys.TIKTOK_HANDLE] ?: "",
            bridgeWsUrl = prefs[Keys.BRIDGE_WS_URL] ?: "",
            autoLiveEnabled = prefs[Keys.AUTO_LIVE] ?: false,
            baseMaxHp = (prefs[Keys.BASE_MAX_HP] ?: 3000).coerceIn(1500, 10000),
            giftRules = rules,
        )
    }

    suspend fun updateAudioSettings(settings: AudioSettings) {
        context.clashLiveDataStore.edit { prefs ->
            prefs[Keys.TRACK_INDEX] = settings.selectedTrackIndex.coerceIn(0, 4)
            prefs[Keys.MUSIC_PLAYING] = settings.isMusicPlaying
            prefs[Keys.IS_MUTED] = settings.isMuted
            prefs[Keys.MUSIC_VOLUME] = settings.musicVolume.coerceIn(0f, 1f)
            prefs[Keys.SFX_VOLUME] = settings.sfxVolume.coerceIn(0f, 1f)
            prefs[Keys.VOICE_VOLUME] = settings.voiceVolume.coerceIn(0f, 1f)
        }
    }

    suspend fun updateStreamConfig(
        tiktokHandle: String,
        bridgeWsUrl: String,
        autoLiveEnabled: Boolean,
        baseMaxHp: Int,
    ) {
        context.clashLiveDataStore.edit { prefs ->
            prefs[Keys.TIKTOK_HANDLE] = tiktokHandle.trim()
            prefs[Keys.BRIDGE_WS_URL] = bridgeWsUrl.trim()
            prefs[Keys.AUTO_LIVE] = autoLiveEnabled
            prefs[Keys.BASE_MAX_HP] = baseMaxHp.coerceIn(1500, 10000)
        }
    }

    suspend fun updateGiftRule(gift: GiftType, troop: TroopType, count: Int) {
        context.clashLiveDataStore.edit { prefs ->
            prefs[Keys.giftTroopKey(gift.id)] = troop.name
            prefs[Keys.giftCountKey(gift.id)] = count.coerceIn(1, 10)
        }
    }

    suspend fun resetGiftRules() {
        context.clashLiveDataStore.edit { prefs ->
            GiftType.entries.forEach { gift ->
                prefs[Keys.giftTroopKey(gift.id)] = gift.defaultTroop.name
                prefs[Keys.giftCountKey(gift.id)] = gift.defaultCount
            }
        }
    }
}
