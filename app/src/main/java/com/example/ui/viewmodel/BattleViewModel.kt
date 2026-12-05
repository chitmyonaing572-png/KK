package com.example.ui.viewmodel

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.MyanmarAudioEngine
import com.example.audio.SfxKind
import com.example.data.PersistedLiveConfig
import com.example.data.SettingsRepository
import com.example.live.LiveConnectionState
import com.example.live.TikTokLiveConnector
import com.example.live.TikTokLiveEvent
import com.example.model.AudioSettings
import com.example.model.FloatingText
import com.example.model.GiftBannerEvent
import com.example.model.GiftRuleConfig
import com.example.model.GiftType
import com.example.model.GiftVfxStyle
import com.example.model.LiveChatMessage
import com.example.model.Projectile
import com.example.model.ShockwaveRing
import com.example.model.Team
import com.example.model.TroopEntity
import com.example.model.TroopType
import com.example.model.VfxParticle
import com.example.ui.theme.BoysBright
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.GirlsBright
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.VictoryEmerald
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

data class BattleUiState(
    val girlsBaseHp: Int = 3000,
    val boysBaseHp: Int = 3000,
    val baseMaxHp: Int = 3000,
    val girlsWins: Int = 0,
    val boysWins: Int = 0,
    val roundNumber: Int = 1,
    val roundSecondsElapsed: Int = 0,
    val viewerCount: Int = 0,
    val likeCount: Long = 0L,
    val troops: List<TroopEntity> = emptyList(),
    val projectiles: List<Projectile> = emptyList(),
    val particles: List<VfxParticle> = emptyList(),
    val shockwaves: List<ShockwaveRing> = emptyList(),
    val floatingTexts: List<FloatingText> = emptyList(),
    val activeBanner: GiftBannerEvent? = null,
    val chatMessages: List<LiveChatMessage> = emptyList(),
    val winnerTeam: Team? = null,
    val victoryCountdownSec: Int = 0,
    val screenShake: Float = 0f,
    val girlsBaseHitFlash: Float = 0f,
    val boysBaseHitFlash: Float = 0f,
    val selectedGiftTeam: Team = Team.GIRLS,
    val isCameraEnabled: Boolean = false,
    val isFrontCamera: Boolean = true,
    val isCleanStreamMode: Boolean = false,
    val tiktokHandle: String = "",
    val bridgeWsUrl: String = "",
    val liveConnectionState: LiveConnectionState = LiveConnectionState.Disconnected,
    val autoLiveEnabled: Boolean = false,
    val audioSettings: AudioSettings = AudioSettings(),
    val giftRules: Map<GiftType, GiftRuleConfig> = GiftType.entries.associateWith {
        GiftRuleConfig(it.defaultTroop, it.defaultCount)
    },
    val lastVoiceCaption: String = "TikTok Live ချိတ်ဆက်ပြီး လက်ဆောင်ပေးမှ တိုက်ပွဲစတင်ပါမည်",
    val isMyanmarTtsReady: Boolean = false,
)

class BattleViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    private val audioEngine = MyanmarAudioEngine(application)
    private val liveConnector = TikTokLiveConnector(viewModelScope)

    private val _uiState = MutableStateFlow(BattleUiState())
    val uiState: StateFlow<BattleUiState> = _uiState.asStateFlow()

    private var nextEntityId = 1L
    private fun nextId(): Long = nextEntityId++

    private val rng = Random(System.currentTimeMillis())

    private var girlsTowerCooldown = 0f
    private var boysTowerCooldown = 0f
    private var lastBannerTeam: Team? = null
    private var lastBannerTimeMs = 0L
    private var comboCounter = 0

    // Tracks which team each real TikTok viewer voted for in chat, plus alternating fallback
    private val viewerTeamVotes = HashMap<String, Team>()
    private var nextUnassignedTeam = Team.GIRLS
    private var initialConfigLoaded = false

    private val demoSendersGirls = listOf("Su Myat 🌸", "May Thu 💖", "Hnin Wai ✨", "Phyu Sin 🦋")
    private val demoSendersBoys = listOf("Ko Kyaw ⚔️", "Min Khant 🛡️", "Zaw Min 🔥", "Aung Aung ⚡")

    init {
        observePersistedConfig()
        observeAudioCaptions()
        observeRealTikTokLive()
        startGameLoop()
        startOptionalDemoLoop()
    }

    private fun observePersistedConfig() {
        viewModelScope.launch {
            settingsRepo.configFlow.collect { cfg: PersistedLiveConfig ->
                audioEngine.updateSettings(cfg.audioSettings)
                val shouldAutoConnect = !initialConfigLoaded &&
                    (cfg.tiktokHandle.isNotBlank() || cfg.bridgeWsUrl.isNotBlank())
                initialConfigLoaded = true

                _uiState.update { state ->
                    val maxChanged = state.baseMaxHp != cfg.baseMaxHp
                    state.copy(
                        audioSettings = cfg.audioSettings,
                        tiktokHandle = cfg.tiktokHandle,
                        bridgeWsUrl = cfg.bridgeWsUrl,
                        autoLiveEnabled = cfg.autoLiveEnabled,
                        baseMaxHp = cfg.baseMaxHp,
                        girlsBaseHp = if (maxChanged) cfg.baseMaxHp else state.girlsBaseHp.coerceAtMost(cfg.baseMaxHp),
                        boysBaseHp = if (maxChanged) cfg.baseMaxHp else state.boysBaseHp.coerceAtMost(cfg.baseMaxHp),
                        giftRules = cfg.giftRules,
                    )
                }

                if (shouldAutoConnect) {
                    liveConnector.connect(cfg.tiktokHandle, cfg.bridgeWsUrl)
                }
            }
        }
    }

    private fun observeAudioCaptions() {
        viewModelScope.launch {
            audioEngine.lastVoiceText.collect { caption ->
                _uiState.update { it.copy(lastVoiceCaption = caption) }
            }
        }
        viewModelScope.launch {
            audioEngine.ttsAvailable.collect { available ->
                _uiState.update { it.copy(isMyanmarTtsReady = available) }
            }
        }
    }

    private fun observeRealTikTokLive() {
        viewModelScope.launch {
            liveConnector.connectionState.collect { connState ->
                _uiState.update { it.copy(liveConnectionState = connState) }
                if (connState is LiveConnectionState.Connected) {
                    appendChat(
                        LiveChatMessage(
                            id = nextId(),
                            sender = "LIVE",
                            message = "${connState.target} ချိတ်ဆက်ပြီးပါပြီ (${connState.modeLabel})",
                            team = null,
                        ),
                    )
                }
            }
        }

        viewModelScope.launch {
            liveConnector.events.collect { event ->
                when (event) {
                    is TikTokLiveEvent.ViewerCountUpdated -> {
                        _uiState.update { it.copy(viewerCount = event.count) }
                    }

                    is TikTokLiveEvent.ChatReceived -> {
                        val votedTeam = detectTeamFromComment(event.comment)
                        if (votedTeam != null) {
                            viewerTeamVotes[event.sender] = votedTeam
                        }
                        val team = votedTeam ?: viewerTeamVotes[event.sender]
                        appendChat(
                            LiveChatMessage(
                                id = nextId(),
                                sender = event.sender,
                                message = event.comment,
                                team = team,
                            ),
                        )
                    }

                    is TikTokLiveEvent.LikeReceived -> {
                        _uiState.update { s ->
                            val nextLikes = event.totalLikes ?: (s.likeCount + event.count)
                            s.copy(likeCount = nextLikes)
                        }
                        val team = viewerTeamVotes[event.sender]
                        if (team != null) {
                            // Subtle floating heart VFX on real likes
                            val heart = VfxParticle(
                                id = nextId(),
                                x = 0.2f + rng.nextFloat() * 0.6f,
                                y = if (team == Team.GIRLS) 0.28f else 0.72f,
                                vx = (rng.nextFloat() - 0.5f) * 0.08f,
                                vy = if (team == Team.GIRLS) 0.08f else -0.08f,
                                radius = 5f,
                                color = team.primaryColor,
                                life = 0.8f,
                                maxLife = 0.8f,
                                symbol = "💖",
                            )
                            _uiState.update { s ->
                                s.copy(particles = (s.particles + heart).takeLast(180))
                            }
                        }
                    }

                    is TikTokLiveEvent.GiftReceived -> {
                        val team = viewerTeamVotes[event.sender] ?: run {
                            val assigned = nextUnassignedTeam
                            nextUnassignedTeam = if (assigned == Team.GIRLS) Team.BOYS else Team.GIRLS
                            viewerTeamVotes[event.sender] = assigned
                            assigned
                        }
                        val repeats = event.repeatCount.coerceIn(1, 5)
                        repeat(repeats) {
                            triggerGift(
                                gift = event.mappedGift,
                                team = team,
                                senderName = event.sender,
                            )
                        }
                    }

                    is TikTokLiveEvent.MemberJoined -> {
                        appendChat(
                            LiveChatMessage(
                                id = nextId(),
                                sender = event.sender,
                                message = "Live ထဲဝင်လာပါပြီ 👋 (g / b ရိုက်ပြီး အဖွဲ့ရွေးနိုင်ပါတယ်)",
                                team = null,
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun detectTeamFromComment(comment: String): Team? {
        val lower = comment.trim().lowercase()
        return when {
            lower == "1" || lower == "g" || lower.contains("girl") ||
                lower.contains("မိန်း") || lower.contains("🌸") || lower.contains("💖") -> Team.GIRLS
            lower == "2" || lower == "b" || lower.contains("boy") ||
                lower.contains("ယောကျ") || lower.contains("⚔") || lower.contains("🛡") -> Team.BOYS
            else -> null
        }
    }

    fun onAppPause() = audioEngine.onPause()
    fun onAppResume() = audioEngine.onResume()

    override fun onCleared() {
        liveConnector.disconnect()
        audioEngine.release()
        super.onCleared()
    }

    // --- Streamer UI Actions ---

    fun connectTikTokLive(handle: String, bridgeWsUrl: String) {
        val current = _uiState.value
        viewModelScope.launch {
            settingsRepo.updateStreamConfig(
                tiktokHandle = handle,
                bridgeWsUrl = bridgeWsUrl,
                autoLiveEnabled = current.autoLiveEnabled,
                baseMaxHp = current.baseMaxHp,
            )
        }
        liveConnector.connect(handle, bridgeWsUrl)
    }

    fun disconnectTikTokLive() {
        liveConnector.disconnect()
        _uiState.update {
            it.copy(
                viewerCount = 0,
                likeCount = 0L,
            )
        }
    }

    fun selectGiftTeam(team: Team) {
        _uiState.update { it.copy(selectedGiftTeam = team) }
    }

    fun toggleCamera(enabled: Boolean) {
        _uiState.update { it.copy(isCameraEnabled = enabled) }
    }

    fun flipCamera() {
        _uiState.update { it.copy(isFrontCamera = !it.isFrontCamera) }
    }

    fun toggleCleanStreamMode() {
        _uiState.update { it.copy(isCleanStreamMode = !it.isCleanStreamMode) }
    }

    fun updateStreamConfig(
        tiktokHandle: String,
        bridgeWsUrl: String,
        autoLiveEnabled: Boolean,
        baseMaxHp: Int,
        connectNow: Boolean = false,
    ) {
        viewModelScope.launch {
            settingsRepo.updateStreamConfig(tiktokHandle, bridgeWsUrl, autoLiveEnabled, baseMaxHp)
        }
        if (connectNow) {
            liveConnector.connect(tiktokHandle, bridgeWsUrl)
        }
    }

    fun updateGiftRule(gift: GiftType, troop: TroopType, count: Int) {
        viewModelScope.launch {
            settingsRepo.updateGiftRule(gift, troop, count)
        }
    }

    fun resetGiftRules() {
        viewModelScope.launch {
            settingsRepo.resetGiftRules()
        }
    }

    fun updateAudioSettings(transform: (AudioSettings) -> AudioSettings) {
        val updated = transform(_uiState.value.audioSettings)
        audioEngine.updateSettings(updated)
        _uiState.update { it.copy(audioSettings = updated) }
        viewModelScope.launch {
            settingsRepo.updateAudioSettings(updated)
        }
    }

    fun nextMusicTrack() {
        updateAudioSettings { s ->
            s.copy(selectedTrackIndex = (s.selectedTrackIndex + 1) % 5, isMusicPlaying = true)
        }
    }

    fun testBurmeseVoice() {
        audioEngine.announceBurmese(
            "မင်္ဂလာပါ။ မိန်းကလေးစခန်းနဲ့ ယောကျားလေးစခန်း တိုက်ပွဲကြီး စတင်နေပါပြီ။",
            priority = true,
        )
    }

    fun resetRoundNow() {
        startNewRound(announce = true)
    }

    /**
     * Spawns troops ONLY when a real TikTok Live gift arrives (or when the streamer
     * manually taps a gift button / enables Test Mode).
     */
    fun triggerGift(
        gift: GiftType,
        team: Team,
        senderName: String? = null,
    ) {
        val state = _uiState.value
        if (state.winnerTeam != null) return

        val rule = state.giftRules[gift] ?: GiftRuleConfig(gift.defaultTroop, gift.defaultCount)
        val actualSender = senderName ?: if (team == Team.GIRLS) {
            demoSendersGirls.random(rng)
        } else {
            demoSendersBoys.random(rng)
        }

        val now = System.currentTimeMillis()
        if (lastBannerTeam == team && now - lastBannerTimeMs < 4500L) {
            comboCounter += 1
        } else {
            comboCounter = 1
        }
        lastBannerTeam = team
        lastBannerTimeMs = now

        val spawnOriginY = if (team == Team.GIRLS) 0.27f else 0.73f
        val newTroops = List(rule.spawnCount) { idx ->
            val laneX = if (rule.spawnCount == 1) {
                0.5f
            } else {
                val baseLane = if (idx % 2 == 0) 0.34f else 0.66f
                (baseLane + (rng.nextFloat() - 0.5f) * 0.10f).coerceIn(0.18f, 0.82f)
            }
            val jitterY = (rng.nextFloat() - 0.5f) * 0.03f
            TroopEntity(
                id = nextId(),
                team = team,
                type = rule.troopType,
                x = laneX,
                y = (spawnOriginY + jitterY).coerceIn(0.24f, 0.76f),
                hp = rule.troopType.maxHp,
                maxHp = rule.troopType.maxHp,
                stridePhase = rng.nextFloat() * 6.28f,
            )
        }

        val vfxParticles = buildGiftParticles(gift, team, spawnOriginY)
        val vfxRings = buildGiftShockwaves(gift, team, spawnOriginY)
        val shakeBoost = when (gift) {
            GiftType.LION -> 14f
            GiftType.CROWN -> 22f
            GiftType.DOUGHNUT -> 7f
            else -> 3f
        }

        val healTexts = mutableListOf<FloatingText>()
        val healedGirls = if (team == Team.GIRLS && gift.baseHeal > 0) {
            healTexts += FloatingText(
                id = nextId(),
                x = 0.5f,
                y = 0.23f,
                text = "+${gift.baseHeal} HP",
                color = VictoryEmerald,
                isLarge = true,
            )
            (state.girlsBaseHp + gift.baseHeal).coerceAtMost(state.baseMaxHp)
        } else {
            state.girlsBaseHp
        }

        val healedBoys = if (team == Team.BOYS && gift.baseHeal > 0) {
            healTexts += FloatingText(
                id = nextId(),
                x = 0.5f,
                y = 0.77f,
                text = "+${gift.baseHeal} HP",
                color = VictoryEmerald,
                isLarge = true,
            )
            (state.boysBaseHp + gift.baseHeal).coerceAtMost(state.baseMaxHp)
        } else {
            state.boysBaseHp
        }

        val banner = GiftBannerEvent(
            id = nextId(),
            senderName = actualSender,
            team = team,
            gift = gift,
            spawnedTroop = rule.troopType,
            spawnedCount = rule.spawnCount,
            comboCount = comboCounter,
            createdAtMs = now,
        )

        _uiState.update { current ->
            current.copy(
                girlsBaseHp = healedGirls,
                boysBaseHp = healedBoys,
                troops = (current.troops + newTroops).takeLast(64),
                particles = (current.particles + vfxParticles).takeLast(180),
                shockwaves = (current.shockwaves + vfxRings).takeLast(12),
                floatingTexts = (current.floatingTexts + healTexts).takeLast(24),
                activeBanner = banner,
                screenShake = (current.screenShake + shakeBoost).coerceAtMost(24f),
            )
        }

        appendChat(
            LiveChatMessage(
                id = nextId(),
                sender = actualSender,
                message = "${gift.emoji} ${gift.labelMm} → ${rule.troopType.labelMm} x${rule.spawnCount}",
                team = team,
                isGift = true,
            ),
        )

        audioEngine.playGiftSfx(gift)

        val troopPhrase = "${rule.troopType.labelMm} ${rule.spawnCount} ကောင်"
        val voiceMsg = "${team.displayNameMm} အတွက် ${String.format(gift.speechTemplateMm, troopPhrase)}"
        audioEngine.announceBurmese(
            textMm = voiceMsg,
            priority = gift.coinCost >= 30,
        )
    }

    private fun buildGiftParticles(gift: GiftType, team: Team, originY: Float): List<VfxParticle> {
        val count = when (gift.vfxStyle) {
            GiftVfxStyle.PETALS -> 26
            GiftVfxStyle.HEARTS -> 30
            GiftVfxStyle.LIGHTNING -> 34
            GiftVfxStyle.GOLD_SLASH -> 40
            GiftVfxStyle.DRAGON_FIRE -> 56
            GiftVfxStyle.SUPERNOVA -> 72
        }
        val symbol = when (gift.vfxStyle) {
            GiftVfxStyle.PETALS -> "🌸"
            GiftVfxStyle.HEARTS -> "💖"
            GiftVfxStyle.LIGHTNING -> "⚡"
            GiftVfxStyle.GOLD_SLASH -> "✨"
            GiftVfxStyle.DRAGON_FIRE -> "🔥"
            GiftVfxStyle.SUPERNOVA -> "👑"
        }
        val centerY = if (gift.coinCost >= 500) 0.5f else originY

        return List(count) { idx ->
            val angle = rng.nextFloat() * (2f * PI.toFloat())
            val speed = 0.14f + rng.nextFloat() * if (gift.coinCost >= 500) 0.65f else 0.38f
            val color = when {
                idx % 3 == 0 -> gift.accentColor
                idx % 3 == 1 -> team.glowColor
                else -> RoyalGold
            }
            VfxParticle(
                id = nextId(),
                x = 0.5f + (rng.nextFloat() - 0.5f) * 0.16f,
                y = centerY + (rng.nextFloat() - 0.5f) * 0.10f,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                radius = 4f + rng.nextFloat() * 7f,
                color = color,
                life = 0.9f + rng.nextFloat() * 0.7f,
                maxLife = 1.6f,
                symbol = if (idx % 4 == 0) symbol else null,
            )
        }
    }

    private fun buildGiftShockwaves(gift: GiftType, team: Team, originY: Float): List<ShockwaveRing> {
        val centerY = if (gift.coinCost >= 500) 0.5f else originY
        val rings = mutableListOf(
            ShockwaveRing(
                id = nextId(),
                x = 0.5f,
                y = centerY,
                radius = 0.03f,
                maxRadius = if (gift.coinCost >= 500) 0.75f else 0.42f,
                color = gift.accentColor,
            ),
        )
        if (gift.coinCost >= 30) {
            rings += ShockwaveRing(
                id = nextId(),
                x = 0.5f,
                y = centerY,
                radius = 0.01f,
                maxRadius = 0.58f,
                color = team.primaryColor,
            )
        }
        return rings
    }

    private fun appendChat(msg: LiveChatMessage) {
        _uiState.update { state ->
            state.copy(chatMessages = (state.chatMessages + msg).takeLast(14))
        }
    }

    private fun startOptionalDemoLoop() {
        viewModelScope.launch {
            while (isActive) {
                delay(2400L)
                val state = _uiState.value
                // Only runs when user explicitly enables Demo Test Mode
                if (!state.autoLiveEnabled || state.winnerTeam != null) continue
                val team = if (rng.nextBoolean()) Team.GIRLS else Team.BOYS
                val roll = rng.nextInt(100)
                val gift = when {
                    roll < 55 -> GiftType.ROSE
                    roll < 78 -> GiftType.HEART
                    roll < 90 -> GiftType.ICE_CREAM
                    roll < 97 -> GiftType.DOUGHNUT
                    else -> GiftType.LION
                }
                triggerGift(gift = gift, team = team)
            }
        }
    }

    private fun startGameLoop() {
        viewModelScope.launch {
            var lastTickNs = System.nanoTime()
            var secondAccumulator = 0f
            var countdownAccumulator = 0f
            var lowHpAnnouncedGirls = false
            var lowHpAnnouncedBoys = false

            while (isActive) {
                delay(20L)
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastTickNs) / 1_000_000_000f).coerceIn(0.005f, 0.05f)
                lastTickNs = nowNs

                val current = _uiState.value

                val bannerExpired = current.activeBanner != null &&
                    (System.currentTimeMillis() - current.activeBanner.createdAtMs) > 3200L

                if (current.winnerTeam != null) {
                    countdownAccumulator += dt
                    val updatedParticles = stepParticles(current.particles, dt)
                    val updatedRings = stepShockwaves(current.shockwaves, dt)
                    val updatedTexts = stepFloatingTexts(current.floatingTexts, dt)

                    if (countdownAccumulator >= 1f) {
                        countdownAccumulator -= 1f
                        val nextSec = current.victoryCountdownSec - 1
                        if (nextSec <= 0) {
                            lowHpAnnouncedGirls = false
                            lowHpAnnouncedBoys = false
                            startNewRound(announce = true)
                        } else {
                            _uiState.update {
                                it.copy(
                                    victoryCountdownSec = nextSec,
                                    particles = updatedParticles,
                                    shockwaves = updatedRings,
                                    floatingTexts = updatedTexts,
                                    screenShake = (it.screenShake - dt * 28f).coerceAtLeast(0f),
                                    activeBanner = if (bannerExpired) null else it.activeBanner,
                                )
                            }
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                particles = updatedParticles,
                                shockwaves = updatedRings,
                                floatingTexts = updatedTexts,
                                screenShake = (it.screenShake - dt * 28f).coerceAtLeast(0f),
                                activeBanner = if (bannerExpired) null else it.activeBanner,
                            )
                        }
                    }
                    continue
                }

                // Only tick round timer while battle troops exist or connected live
                val shouldTickClock = current.troops.isNotEmpty() ||
                    current.liveConnectionState is LiveConnectionState.Connected
                if (shouldTickClock) {
                    secondAccumulator += dt
                }
                val addSecond = if (secondAccumulator >= 1f) {
                    secondAccumulator -= 1f
                    1
                } else {
                    0
                }

                val stepResult = stepBattleSimulation(current, dt)

                if (!lowHpAnnouncedGirls && stepResult.girlsHp in 1..(current.baseMaxHp / 4)) {
                    lowHpAnnouncedGirls = true
                    audioEngine.announceBurmese("သတိ! မိန်းကလေးစခန်း ကျရှုံးခါနီးပါပြီ!", priority = true)
                }
                if (!lowHpAnnouncedBoys && stepResult.boysHp in 1..(current.baseMaxHp / 4)) {
                    lowHpAnnouncedBoys = true
                    audioEngine.announceBurmese("သတိ! ယောကျားလေးစခန်း ကျရှုံးခါနီးပါပြီ!", priority = true)
                }

                val winner = when {
                    stepResult.girlsHp <= 0 -> Team.BOYS
                    stepResult.boysHp <= 0 -> Team.GIRLS
                    else -> null
                }

                if (winner != null) {
                    lowHpAnnouncedGirls = false
                    lowHpAnnouncedBoys = false
                    countdownAccumulator = 0f
                    val confetti = buildVictoryConfetti(winner)
                    audioEngine.playSfx(SfxKind.BASE_EXPLOSION, 1.0f)
                    audioEngine.playSfx(SfxKind.VICTORY_FANFARE, 1.0f)
                    audioEngine.announceBurmese(
                        textMm = "${winner.displayNameMm} အနိုင်ရရှိပါတယ်! ဂုဏ်ယူပါတယ်!",
                        priority = true,
                    )
                    appendChat(
                        LiveChatMessage(
                            id = nextId(),
                            sender = "🏆 WINNER",
                            message = "${winner.displayNameMm} အနိုင်ရပြီ! 👑🎉",
                            team = winner,
                            isGift = true,
                        ),
                    )
                    _uiState.update { s ->
                        s.copy(
                            girlsBaseHp = stepResult.girlsHp.coerceAtLeast(0),
                            boysBaseHp = stepResult.boysHp.coerceAtLeast(0),
                            girlsWins = if (winner == Team.GIRLS) s.girlsWins + 1 else s.girlsWins,
                            boysWins = if (winner == Team.BOYS) s.boysWins + 1 else s.boysWins,
                            troops = stepResult.troops,
                            projectiles = emptyList(),
                            particles = (stepResult.particles + confetti).takeLast(200),
                            shockwaves = stepResult.shockwaves,
                            floatingTexts = stepResult.floatingTexts,
                            winnerTeam = winner,
                            victoryCountdownSec = 5,
                            screenShake = 24f,
                            activeBanner = if (bannerExpired) null else s.activeBanner,
                        )
                    }
                } else {
                    _uiState.update { s ->
                        s.copy(
                            girlsBaseHp = stepResult.girlsHp,
                            boysBaseHp = stepResult.boysHp,
                            roundSecondsElapsed = s.roundSecondsElapsed + addSecond,
                            troops = stepResult.troops,
                            projectiles = stepResult.projectiles,
                            particles = stepResult.particles,
                            shockwaves = stepResult.shockwaves,
                            floatingTexts = stepResult.floatingTexts,
                            girlsBaseHitFlash = stepResult.girlsFlash,
                            boysBaseHitFlash = stepResult.boysFlash,
                            screenShake = (s.screenShake - dt * 32f).coerceAtLeast(0f),
                            activeBanner = if (bannerExpired) null else s.activeBanner,
                        )
                    }
                }
            }
        }
    }

    private fun startNewRound(announce: Boolean) {
        _uiState.update { s ->
            s.copy(
                girlsBaseHp = s.baseMaxHp,
                boysBaseHp = s.baseMaxHp,
                roundNumber = s.roundNumber + 1,
                roundSecondsElapsed = 0,
                troops = emptyList(),
                projectiles = emptyList(),
                particles = emptyList(),
                shockwaves = emptyList(),
                floatingTexts = emptyList(),
                winnerTeam = null,
                victoryCountdownSec = 0,
                screenShake = 0f,
            )
        }
        if (announce) {
            audioEngine.playSfx(SfxKind.ROUND_START, 0.85f)
            audioEngine.announceBurmese("တိုက်ပွဲအသစ် စတင်ပါပြီ! လက်ဆောင်များပေးပို့ပြီး ကူညီကြပါ!", priority = true)
        }
    }

    private data class StepOutput(
        val girlsHp: Int,
        val boysHp: Int,
        val girlsFlash: Float,
        val boysFlash: Float,
        val troops: List<TroopEntity>,
        val projectiles: List<Projectile>,
        val particles: List<VfxParticle>,
        val shockwaves: List<ShockwaveRing>,
        val floatingTexts: List<FloatingText>,
    )

    private fun stepBattleSimulation(state: BattleUiState, dt: Float): StepOutput {
        var girlsHp = state.girlsBaseHp
        var boysHp = state.boysBaseHp
        var girlsFlash = (state.girlsBaseHitFlash - dt * 3.5f).coerceAtLeast(0f)
        var boysFlash = (state.boysBaseHitFlash - dt * 3.5f).coerceAtLeast(0f)

        val mutableTroops = state.troops.map { it.copy() }.toMutableList()
        val newProjectiles = state.projectiles.toMutableList()
        val spawnedParticles = state.particles.toMutableList()
        val spawnedTexts = state.floatingTexts.toMutableList()

        // Bases sit cleanly at y = 0.24 (Girls top) and y = 0.76 (Boys bottom)
        val girlsBaseY = 0.24f
        val boysBaseY = 0.76f

        girlsTowerCooldown = (girlsTowerCooldown - dt).coerceAtLeast(0f)
        boysTowerCooldown = (boysTowerCooldown - dt).coerceAtLeast(0f)

        if (girlsTowerCooldown <= 0f) {
            val intruder = mutableTroops
                .filter { it.team == Team.BOYS && it.hp > 0 && it.y < 0.42f }
                .minByOrNull { it.y }
            if (intruder != null) {
                girlsTowerCooldown = 1.05f
                newProjectiles += Projectile(
                    id = nextId(),
                    team = Team.GIRLS,
                    x = 0.5f,
                    y = girlsBaseY,
                    targetX = intruder.x,
                    targetY = intruder.y,
                    damage = 38,
                    color = GirlsBright,
                    isCannonBall = false,
                )
                audioEngine.playSfx(SfxKind.ARROW_SHOT, 0.35f)
            }
        }

        if (boysTowerCooldown <= 0f) {
            val intruder = mutableTroops
                .filter { it.team == Team.GIRLS && it.hp > 0 && it.y > 0.58f }
                .maxByOrNull { it.y }
            if (intruder != null) {
                boysTowerCooldown = 1.15f
                newProjectiles += Projectile(
                    id = nextId(),
                    team = Team.BOYS,
                    x = 0.5f,
                    y = boysBaseY,
                    targetX = intruder.x,
                    targetY = intruder.y,
                    damage = 42,
                    color = BoysBright,
                    isCannonBall = true,
                )
                audioEngine.playSfx(SfxKind.CANNON_BLAST, 0.30f)
            }
        }

        val troopDamageMap = HashMap<Long, Int>()
        val troopsUpdated = mutableListOf<TroopEntity>()

        for (troop in mutableTroops) {
            if (troop.hp <= 0) continue

            val enemyBaseY = if (troop.team == Team.GIRLS) boysBaseY else girlsBaseY
            val enemyBaseX = 0.5f

            val nearestEnemy = mutableTroops
                .filter { it.team != troop.team && it.hp > 0 }
                .minByOrNull { hypot(it.x - troop.x, it.y - troop.y) }

            val enemyDist = nearestEnemy?.let { hypot(it.x - troop.x, it.y - troop.y) } ?: Float.MAX_VALUE
            val baseDist = hypot(enemyBaseX - troop.x, enemyBaseY - troop.y)

            val targetIsEnemy = nearestEnemy != null && enemyDist < 0.22f && enemyDist < baseDist
            val targetX = if (targetIsEnemy) nearestEnemy!!.x else enemyBaseX
            val targetY = if (targetIsEnemy) nearestEnemy!!.y else enemyBaseY
            val distToTarget = if (targetIsEnemy) enemyDist else baseDist

            var nextX = troop.x
            var nextY = troop.y
            var nextTimer = (troop.attackTimer - dt).coerceAtLeast(0f)
            var nextStride = troop.stridePhase

            if (distToTarget > troop.type.attackRange) {
                val angle = atan2(targetY - troop.y, targetX - troop.x)
                nextX = (troop.x + cos(angle) * troop.type.speedPerSec * dt).coerceIn(0.10f, 0.90f)
                nextY = (troop.y + sin(angle) * troop.type.speedPerSec * dt).coerceIn(0.22f, 0.78f)
                nextStride += dt * 10f
            } else if (nextTimer <= 0f) {
                nextTimer = troop.type.attackCooldownSec
                if (troop.type.isRanged) {
                    newProjectiles += Projectile(
                        id = nextId(),
                        team = troop.team,
                        x = troop.x,
                        y = troop.y,
                        targetX = targetX,
                        targetY = targetY,
                        damage = troop.type.attackDamage,
                        color = troop.type.projectileColor,
                        isCannonBall = troop.type == TroopType.DRAGON,
                    )
                    if (troop.type == TroopType.ARCHER) {
                        audioEngine.playSfx(SfxKind.ARROW_SHOT, 0.28f)
                    }
                } else {
                    if (targetIsEnemy && nearestEnemy != null) {
                        troopDamageMap[nearestEnemy.id] =
                            (troopDamageMap[nearestEnemy.id] ?: 0) + troop.type.attackDamage
                        spawnedParticles += makeHitSparks(targetX, targetY, troop.type.projectileColor, 4)
                        spawnedTexts += FloatingText(
                            id = nextId(),
                            x = targetX,
                            y = targetY - 0.02f,
                            text = "-${troop.type.attackDamage}",
                            color = Color.White,
                        )
                        audioEngine.playSfx(SfxKind.SWORD_CLASH, 0.30f)
                    } else {
                        if (troop.team == Team.GIRLS) {
                            boysHp = (boysHp - troop.type.attackDamage).coerceAtLeast(0)
                            boysFlash = 1f
                        } else {
                            girlsHp = (girlsHp - troop.type.attackDamage).coerceAtLeast(0)
                            girlsFlash = 1f
                        }
                        spawnedParticles += makeHitSparks(enemyBaseX, enemyBaseY, RoyalGold, 7)
                        spawnedTexts += FloatingText(
                            id = nextId(),
                            x = enemyBaseX + (rng.nextFloat() - 0.5f) * 0.12f,
                            y = enemyBaseY,
                            text = "-${troop.type.attackDamage}",
                            color = DangerCrimson,
                            isLarge = troop.type.attackDamage >= 100,
                        )
                        audioEngine.playSfx(SfxKind.CANNON_BLAST, 0.40f)
                    }
                }
            }

            troopsUpdated += troop.copy(
                x = nextX,
                y = nextY,
                attackTimer = nextTimer,
                hitFlash = (troop.hitFlash - dt * 5f).coerceAtLeast(0f),
                stridePhase = nextStride,
            )
        }

        val survivingProjectiles = mutableListOf<Projectile>()
        for (proj in newProjectiles) {
            val dx = proj.targetX - proj.x
            val dy = proj.targetY - proj.y
            val dist = hypot(dx, dy)
            val speed = if (proj.isCannonBall) 0.58f else 0.78f
            val step = speed * dt

            if (dist <= step + 0.025f) {
                val enemyHit = troopsUpdated
                    .filter { it.team != proj.team }
                    .minByOrNull { hypot(it.x - proj.targetX, it.y - proj.targetY) }

                val hitTroop = enemyHit != null &&
                    hypot(enemyHit.x - proj.targetX, enemyHit.y - proj.targetY) < 0.07f

                if (hitTroop && enemyHit != null) {
                    troopDamageMap[enemyHit.id] = (troopDamageMap[enemyHit.id] ?: 0) + proj.damage
                    spawnedParticles += makeHitSparks(proj.targetX, proj.targetY, proj.color, 4)
                    spawnedTexts += FloatingText(
                        id = nextId(),
                        x = proj.targetX,
                        y = proj.targetY - 0.02f,
                        text = "-${proj.damage}",
                        color = Color.White,
                    )
                } else {
                    val targetBaseY = if (proj.team == Team.GIRLS) boysBaseY else girlsBaseY
                    if (hypot(0.5f - proj.targetX, targetBaseY - proj.targetY) < 0.14f) {
                        if (proj.team == Team.GIRLS) {
                            boysHp = (boysHp - proj.damage).coerceAtLeast(0)
                            boysFlash = 1f
                        } else {
                            girlsHp = (girlsHp - proj.damage).coerceAtLeast(0)
                            girlsFlash = 1f
                        }
                        spawnedParticles += makeHitSparks(proj.targetX, proj.targetY, proj.color, 6)
                        spawnedTexts += FloatingText(
                            id = nextId(),
                            x = proj.targetX,
                            y = proj.targetY,
                            text = "-${proj.damage}",
                            color = DangerCrimson,
                            isLarge = proj.damage >= 100,
                        )
                    }
                }
            } else {
                val angle = atan2(dy, dx)
                survivingProjectiles += proj.copy(
                    x = proj.x + cos(angle) * step,
                    y = proj.y + sin(angle) * step,
                )
            }
        }

        val finalTroops = mutableListOf<TroopEntity>()
        for (t in troopsUpdated) {
            val dmg = troopDamageMap[t.id] ?: 0
            val newHp = t.hp - dmg
            if (newHp > 0) {
                finalTroops += t.copy(
                    hp = newHp,
                    hitFlash = if (dmg > 0) 1f else t.hitFlash,
                )
            } else {
                spawnedParticles += makeHitSparks(t.x, t.y, t.team.primaryColor, 8)
            }
        }

        return StepOutput(
            girlsHp = girlsHp,
            boysHp = boysHp,
            girlsFlash = girlsFlash,
            boysFlash = boysFlash,
            troops = finalTroops,
            projectiles = survivingProjectiles.takeLast(48),
            particles = stepParticles(spawnedParticles, dt).takeLast(180),
            shockwaves = stepShockwaves(state.shockwaves, dt).takeLast(12),
            floatingTexts = stepFloatingTexts(spawnedTexts, dt).takeLast(24),
        )
    }

    private fun makeHitSparks(x: Float, y: Float, color: Color, count: Int): List<VfxParticle> {
        return List(count) {
            val angle = rng.nextFloat() * (2f * PI.toFloat())
            val speed = 0.08f + rng.nextFloat() * 0.16f
            VfxParticle(
                id = nextId(),
                x = x,
                y = y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                radius = 2.5f + rng.nextFloat() * 3.5f,
                color = color,
                life = 0.35f,
                maxLife = 0.35f,
            )
        }
    }

    private fun buildVictoryConfetti(winner: Team): List<VfxParticle> {
        val colors = listOf(winner.primaryColor, winner.glowColor, RoyalGold, VictoryEmerald, Color.White)
        return List(75) { idx ->
            val angle = rng.nextFloat() * (2f * PI.toFloat())
            val speed = 0.12f + rng.nextFloat() * 0.45f
            VfxParticle(
                id = nextId(),
                x = 0.5f + (rng.nextFloat() - 0.5f) * 0.4f,
                y = 0.45f + (rng.nextFloat() - 0.5f) * 0.2f,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed - 0.12f,
                radius = 5f + rng.nextFloat() * 6f,
                color = colors[idx % colors.size],
                life = 2.2f,
                maxLife = 2.2f,
                symbol = if (idx % 5 == 0) "🎉" else if (idx % 5 == 2) "👑" else null,
            )
        }
    }

    private fun stepParticles(list: List<VfxParticle>, dt: Float): List<VfxParticle> {
        return list.mapNotNull { p ->
            val nextLife = p.life - dt
            if (nextLife <= 0f) null
            else p.copy(
                x = p.x + p.vx * dt,
                y = p.y + p.vy * dt,
                vx = p.vx * (1f - dt * 1.4f),
                vy = p.vy * (1f - dt * 1.4f),
                life = nextLife,
                alpha = (nextLife / p.maxLife).coerceIn(0f, 1f),
            )
        }
    }

    private fun stepShockwaves(list: List<ShockwaveRing>, dt: Float): List<ShockwaveRing> {
        return list.mapNotNull { r ->
            val nextR = r.radius + dt * 0.85f
            if (nextR >= r.maxRadius) null
            else r.copy(
                radius = nextR,
                alpha = (1f - nextR / r.maxRadius).coerceIn(0f, 1f),
            )
        }
    }

    private fun stepFloatingTexts(list: List<FloatingText>, dt: Float): List<FloatingText> {
        return list.mapNotNull { ft ->
            val nextLife = ft.life - dt * 1.25f
            if (nextLife <= 0f) null
            else ft.copy(
                y = ft.y - dt * 0.06f,
                life = nextLife,
            )
        }
    }
}
