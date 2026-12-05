package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.BattleArenaCanvas
import com.example.ui.components.BottomGiftControlDeck
import com.example.ui.components.BurmeseVoiceCaptionPill
import com.example.ui.components.CameraPipOverlay
import com.example.ui.components.GiftBannerToast
import com.example.ui.components.LiveChatOverlayFeed
import com.example.ui.components.LiveControlsBottomSheet
import com.example.ui.components.SheetTab
import com.example.ui.components.TopLiveBattleHud
import com.example.ui.components.VictoryOverlay
import com.example.ui.theme.ClashLiveTheme
import com.example.ui.viewmodel.BattleViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: BattleViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()
        setContent {
            ClashLiveTheme {
                ClashLiveScreen(viewModel = viewModel)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppPause()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResume()
    }
}

@Composable
fun ClashLiveScreen(viewModel: BattleViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var activeSheetTab by remember { mutableStateOf<SheetTab?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Full-Screen Real-time CoC Live Battle Arena & VFX Canvas
        BattleArenaCanvas(
            uiState = uiState,
            modifier = Modifier.fillMaxSize(),
        )

        // 2. Compact Top Live HUD (Tiny LIVE pill + Non-overlapping buttons + HP bars)
        TopLiveBattleHud(
            uiState = uiState,
            onToggleCamera = { viewModel.toggleCamera(!uiState.isCameraEnabled) },
            onToggleMute = {
                viewModel.updateAudioSettings { it.copy(isMuted = !it.isMuted) }
            },
            onNextTrack = { viewModel.nextMusicTrack() },
            onOpenAudioSheet = { activeSheetTab = SheetTab.AUDIO },
            onOpenRulesSheet = { activeSheetTab = SheetTab.GIFTS },
            onOpenStreamSheet = { activeSheetTab = SheetTab.STREAM },
            onToggleCleanMode = { viewModel.toggleCleanStreamMode() },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        // 3. Animated Gift Banner Toast centered over the middle bridge (never overlaps castles!)
        GiftBannerToast(
            banner = uiState.activeBanner,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )

        // 4. Draggable CameraX Facecam PiP Overlay
        CameraPipOverlay(
            isCameraEnabled = uiState.isCameraEnabled,
            isFrontCamera = uiState.isFrontCamera,
            onToggleCamera = { viewModel.toggleCamera(it) },
            onFlipCamera = { viewModel.flipCamera() },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 152.dp, end = 10.dp),
        )

        // 5. Compact Live Chat Feed tucked along mid-left (never covers Boys or Girls Base!)
        LiveChatOverlayFeed(
            messages = uiState.chatMessages,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 8.dp, top = 76.dp),
        )

        // 6. Burmese Voice Caption Pill cleanly above bottom deck
        BurmeseVoiceCaptionPill(
            caption = uiState.lastVoiceCaption,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    horizontal = 12.dp,
                    vertical = if (uiState.isCleanStreamMode) 16.dp else 132.dp,
                ),
        )

        // 7. Bottom Team Selector & Gift Trigger Deck
        BottomGiftControlDeck(
            selectedTeam = uiState.selectedGiftTeam,
            giftRules = uiState.giftRules,
            isCleanStreamMode = uiState.isCleanStreamMode,
            onSelectTeam = { viewModel.selectGiftTeam(it) },
            onTriggerGift = { gift, team -> viewModel.triggerGift(gift, team) },
            onOpenAudioSheet = { activeSheetTab = SheetTab.AUDIO },
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        // 8. Victory Overlay & Auto-Next-Round Countdown
        VictoryOverlay(
            winnerTeam = uiState.winnerTeam,
            countdownSec = uiState.victoryCountdownSec,
            onRematchNow = { viewModel.resetRoundNow() },
        )

        // 9. Streamer Controls Bottom Sheet (Music/Audio, Gift Rules, TikTok Live Connection)
        activeSheetTab?.let { tab ->
            LiveControlsBottomSheet(
                uiState = uiState,
                initialTab = tab,
                onDismiss = { activeSheetTab = null },
                onUpdateAudio = { transform -> viewModel.updateAudioSettings(transform) },
                onTestBurmeseVoice = { viewModel.testBurmeseVoice() },
                onUpdateGiftRule = { gift, troop, count ->
                    viewModel.updateGiftRule(gift, troop, count)
                },
                onResetGiftRules = { viewModel.resetGiftRules() },
                onUpdateStreamConfig = { handle, bridgeWs, auto, maxHp, connectNow ->
                    viewModel.updateStreamConfig(handle, bridgeWs, auto, maxHp, connectNow)
                },
                onDisconnectLive = { viewModel.disconnectTikTokLive() },
                onToggleCleanMode = { viewModel.toggleCleanStreamMode() },
                onResetRound = { viewModel.resetRoundNow() },
            )
        }
    }
}
