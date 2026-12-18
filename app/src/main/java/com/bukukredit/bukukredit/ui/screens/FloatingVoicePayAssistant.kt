package com.bukukredit.bukukredit.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.PaymentMethod
import com.bukukredit.bukukredit.service.AdaptivePerformanceAiEngine
import com.bukukredit.bukukredit.service.OfflineVoicePayEngine
import com.bukukredit.bukukredit.service.OfflineVoicePayResult
import com.bukukredit.bukukredit.service.VoicePayCandidate
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.ui.theme.DisplayRefreshCoordinator
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.cardBorderForAppearance
import com.bukukredit.bukukredit.ui.theme.glassAndFrameOverlay
import com.bukukredit.bukukredit.ui.theme.tactilePressScale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Permintaan terstruktur dari Asisten Suara AI Bayar (Offline) ke tab Kredit
 * untuk langsung memfilter pelanggan dan menekan tombol Bayar otomatis.
 */
data class VoicePayLaunchRequest(
    val requestId: Long = System.currentTimeMillis(),
    val searchQuery: String,
    val targetCredit: CreditContract?,
    val suggestedAmount: Long? = null,
    val suggestedMethod: PaymentMethod? = null,
    val suggestedNotes: String = "",
    val openedByVoiceAi: Boolean = true
)

private sealed interface VoiceAssistantPhase {
    data object Idle : VoiceAssistantPhase
    data class Listening(val partialText: String = "", val isOnDevice: Boolean = true) : VoiceAssistantPhase
    data class MatchedAutoPay(
        val credit: CreditContract,
        val summary: String,
        val spokenText: String
    ) : VoiceAssistantPhase
    data class MultipleChoices(
        val result: OfflineVoicePayResult.MultipleMatches
    ) : VoiceAssistantPhase
    data class PaidOffNotice(
        val result: OfflineVoicePayResult.AlreadyPaidOff
    ) : VoiceAssistantPhase
    data class NotFoundNotice(
        val spokenText: String,
        val message: String,
        val showManualInput: Boolean = true
    ) : VoiceAssistantPhase
}

/**
 * Asisten Suara AI Bayar Mengambang (100% Offline) yang tampil di seluruh tab utama:
 * Beranda, Kredit, Data, Laporan, dan Akun.
 *
 * Posisi tombol sejajar presisi tepat di atas tombol `+` (FAB) pada setiap tab:
 * - Horizontal: `end = 16.dp`, lebar `56.dp` (sama persis dengan FAB `+` Material 3)
 * - Vertikal: `bottom = bottomOverlayClearance + 84.dp` (`16.dp` + `56.dp` FAB + `12.dp` jarak)
 */
@Composable
fun FloatingVoicePayOverlay(
    data: LedgerWorkspaceData,
    bottomOverlayClearance: Dp,
    onExecuteVoicePay: (VoicePayLaunchRequest) -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appearance = LocalAppAppearance.current
    val colorScheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val latestData by rememberUpdatedState(data)
    val latestOnExecute by rememberUpdatedState(onExecuteVoicePay)
    val latestOnMessage by rememberUpdatedState(onMessage)

    var phase by remember { mutableStateOf<VoiceAssistantPhase>(VoiceAssistantPhase.Idle) }
    var rmsDb by remember { mutableFloatStateOf(0f) }
    var manualInputVisible by remember { mutableStateOf(false) }
    var manualQueryText by remember { mutableStateOf("") }
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    val isHutangMode = data.appMode == AppOperatingMode.HUTANG_PIUTANG
    val isListening = phase is VoiceAssistantPhase.Listening
    val isPanelOpen = phase !is VoiceAssistantPhase.Idle

    fun stopAndReleaseRecognizer() {
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
        rmsDb = 0f
    }

    fun dismissAssistant() {
        stopAndReleaseRecognizer()
        manualInputVisible = false
        phase = VoiceAssistantPhase.Idle
    }

    fun dispatchAutoPay(
        credit: CreditContract,
        searchQuery: String,
        suggestedAmount: Long?,
        suggestedMethod: PaymentMethod?,
        payFullRemaining: Boolean,
        spokenText: String,
        summary: String
    ) {
        if (appearance.hapticFeedbackEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        val effectiveAmount = when {
            payFullRemaining -> credit.remainingBalance
            suggestedAmount != null && suggestedAmount > 0L -> suggestedAmount
            else -> null
        }
        val notes = if (spokenText.isNotBlank()) {
            "AI Bayar Offline: ${spokenText.take(60)}"
        } else {
            ""
        }
        phase = VoiceAssistantPhase.MatchedAutoPay(
            credit = credit,
            summary = summary,
            spokenText = spokenText
        )
        latestOnExecute(
            VoicePayLaunchRequest(
                requestId = System.nanoTime(),
                searchQuery = searchQuery,
                targetCredit = credit,
                suggestedAmount = effectiveAmount,
                suggestedMethod = suggestedMethod,
                suggestedNotes = notes,
                openedByVoiceAi = true
            )
        )
        scope.launch {
            delay(320L)
            if (phase is VoiceAssistantPhase.MatchedAutoPay) {
                dismissAssistant()
            }
        }
    }

    fun processOfflineHypotheses(hypotheses: List<String>) {
        val currentData = latestData
        val resolved = OfflineVoicePayEngine.resolve(
            hypotheses = hypotheses,
            credits = currentData.credits,
            customers = currentData.customers
        )
        when (resolved) {
            is OfflineVoicePayResult.AutoPayMatch -> {
                dispatchAutoPay(
                    credit = resolved.credit,
                    searchQuery = resolved.searchQuery,
                    suggestedAmount = resolved.suggestedAmount,
                    suggestedMethod = resolved.suggestedMethod,
                    payFullRemaining = resolved.payFullRemaining,
                    spokenText = resolved.spokenText,
                    summary = resolved.summaryText
                )
            }

            is OfflineVoicePayResult.MultipleMatches -> {
                // Langsung pindah ke tab Kredit & filter nama yang cocok, lalu tampilkan pilihan 1-ketuk Bayar
                latestOnExecute(
                    VoicePayLaunchRequest(
                        requestId = System.nanoTime(),
                        searchQuery = resolved.searchQuery,
                        targetCredit = null,
                        openedByVoiceAi = true
                    )
                )
                manualQueryText = resolved.searchQuery
                phase = VoiceAssistantPhase.MultipleChoices(resolved)
            }

            is OfflineVoicePayResult.AlreadyPaidOff -> {
                latestOnExecute(
                    VoicePayLaunchRequest(
                        requestId = System.nanoTime(),
                        searchQuery = resolved.searchQuery,
                        targetCredit = null,
                        openedByVoiceAi = true
                    )
                )
                manualQueryText = resolved.searchQuery
                phase = VoiceAssistantPhase.PaidOffNotice(resolved)
            }

            is OfflineVoicePayResult.NotFound -> {
                manualQueryText = resolved.searchQuery
                manualInputVisible = true
                phase = VoiceAssistantPhase.NotFoundNotice(
                    spokenText = resolved.spokenText,
                    message = resolved.summaryText,
                    showManualInput = true
                )
            }
        }
    }

    // Fallback zero-permission system Speech Recognizer Intent (tetap memprioritaskan mode offline)
    val fallbackSpeechIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.filter { it.isNotBlank() }
                .orEmpty()
            if (matches.isNotEmpty()) {
                processOfflineHypotheses(matches)
            } else {
                manualInputVisible = true
                phase = VoiceAssistantPhase.NotFoundNotice(
                    spokenText = "",
                    message = "Suara belum terdengar. Coba ucapkan lagi atau ketik nama pelanggan di bawah."
                )
            }
        } else if (phase is VoiceAssistantPhase.Listening) {
            dismissAssistant()
        }
    }

    fun launchSystemOfflineIntentFallback() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale("id", "ID").toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (isHutangMode) "Sebutkan nama debitur untuk bayar..." else "Sebutkan nama pelanggan untuk bayar..."
            )
        }
        runCatching {
            fallbackSpeechIntentLauncher.launch(intent)
        }.onFailure {
            manualInputVisible = true
            phase = VoiceAssistantPhase.NotFoundNotice(
                spokenText = "",
                message = "Layanan mikrofon offline tidak tersedia di perangkat ini. Ketik nama pelanggan di bawah untuk langsung Bayar otomatis."
            )
        }
    }

    fun startOfflineVoiceRecognition() {
        DisplayRefreshCoordinator.pulseInteractionBoost()
        stopAndReleaseRecognizer()

        val canUseOnDevice = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }.getOrDefault(false)
        val canUseStandard = runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)

        if (!canUseOnDevice && !canUseStandard) {
            launchSystemOfflineIntentFallback()
            return
        }

        val recognizer = runCatching {
            if (canUseOnDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            } else {
                SpeechRecognizer.createSpeechRecognizer(context)
            }
        }.getOrNull()

        if (recognizer == null) {
            launchSystemOfflineIntentFallback()
            return
        }

        speechRecognizer = recognizer
        manualInputVisible = false
        phase = VoiceAssistantPhase.Listening(partialText = "", isOnDevice = canUseOnDevice)

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                phase = VoiceAssistantPhase.Listening(partialText = "", isOnDevice = canUseOnDevice)
            }

            override fun onBeginningOfSpeech() {}

            override fun onRmsChanged(rmsdB: Float) {
                rmsDb = rmsdB.coerceIn(0f, 12f)
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                rmsDb = 0f
            }

            override fun onError(error: Int) {
                stopAndReleaseRecognizer()
                when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                        manualInputVisible = true
                        phase = VoiceAssistantPhase.NotFoundNotice(
                            spokenText = "",
                            message = "Belum ada suara yang cocok. Ketuk mikrofon untuk ulang atau ketik nama pelanggan."
                        )
                    }
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
                    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                    SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE,
                    SpeechRecognizer.ERROR_SERVER,
                    SpeechRecognizer.ERROR_SERVER_DISCONNECTED -> {
                        // Jika paket suara offline Google belum terpasang di HP, buka mode ketik offline instan
                        manualInputVisible = true
                        phase = VoiceAssistantPhase.NotFoundNotice(
                            spokenText = "",
                            message = "Paket suara offline Bahasa Indonesia belum aktif di HP. Gunakan ketik cepat offline di bawah atau coba ulang mikrofon."
                        )
                    }
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        launchSystemOfflineIntentFallback()
                    }
                    else -> {
                        manualInputVisible = true
                        phase = VoiceAssistantPhase.NotFoundNotice(
                            spokenText = "",
                            message = "Mikrofon berhenti sementara. Ketuk Ulang atau ketik nama pelanggan di bawah."
                        )
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                val matches = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.filter { it.isNotBlank() }
                    .orEmpty()
                stopAndReleaseRecognizer()
                if (matches.isEmpty()) {
                    manualInputVisible = true
                    phase = VoiceAssistantPhase.NotFoundNotice(
                        spokenText = "",
                        message = "Suara tidak terbaca jelas. Silakan ucapkan ulang nama pelanggan."
                    )
                } else {
                    processOfflineHypotheses(matches)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotBlank() && phase is VoiceAssistantPhase.Listening) {
                    phase = VoiceAssistantPhase.Listening(partialText = partial, isOnDevice = canUseOnDevice)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            // Wajib utamakan pengenalan suara OFFLINE di perangkat
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1300L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1000L)
        }

        runCatching {
            recognizer.startListening(recognizerIntent)
        }.onFailure {
            stopAndReleaseRecognizer()
            launchSystemOfflineIntentFallback()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startOfflineVoiceRecognition()
        } else {
            latestOnMessage("Izin mikrofon ditolak — beralih ke mode suara sistem / ketik offline.")
            launchSystemOfflineIntentFallback()
        }
    }

    fun triggerVoicePayButton() {
        if (appearance.hapticFeedbackEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        if (isListening) {
            stopAndReleaseRecognizer()
            dismissAssistant()
            return
        }
        val hasMicPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMicPermission) {
            startOfflineVoiceRecognition()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopAndReleaseRecognizer() }
    }

    BackHandler(enabled = isPanelOpen) {
        dismissAssistant()
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Panel overlay ringkas saat mendengarkan / memilih pelanggan / ketik cepat offline
        AnimatedVisibility(
            visible = isPanelOpen,
            enter = fadeIn(tween(150)) + slideInVertically(
                animationSpec = spring(dampingRatio = 0.84f, stiffness = 480f),
                initialOffsetY = { it / 3 }
            ) + scaleIn(initialScale = 0.94f, animationSpec = tween(160)),
            exit = fadeOut(tween(120)) + slideOutVertically(
                animationSpec = tween(130),
                targetOffsetY = { it / 4 }
            ) + scaleOut(targetScale = 0.96f, animationSpec = tween(120)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = bottomOverlayClearance + 152.dp
                )
        ) {
            FloatingVoicePayPanelCard(
                phase = phase,
                rmsDb = rmsDb,
                isHutangMode = isHutangMode,
                manualInputVisible = manualInputVisible,
                manualQueryText = manualQueryText,
                onManualQueryChange = { manualQueryText = it },
                onToggleManualInput = {
                    if (isListening) stopAndReleaseRecognizer()
                    manualInputVisible = !manualInputVisible
                    if (manualInputVisible && phase is VoiceAssistantPhase.Listening) {
                        phase = VoiceAssistantPhase.NotFoundNotice(
                            spokenText = "",
                            message = "Ketik nama pelanggan lalu tekan Bayar Otomatis (100% Offline).",
                            showManualInput = true
                        )
                    }
                },
                onSubmitManualQuery = {
                    val trimmed = manualQueryText.trim()
                    if (trimmed.isNotBlank()) {
                        processOfflineHypotheses(listOf(trimmed))
                    }
                },
                onPickCandidate = { candidate, result ->
                    dispatchAutoPay(
                        credit = candidate.credit,
                        searchQuery = candidate.credit.customerName,
                        suggestedAmount = result.suggestedAmount,
                        suggestedMethod = result.suggestedMethod,
                        payFullRemaining = result.payFullRemaining,
                        spokenText = result.spokenText,
                        summary = "${candidate.credit.customerName} dipilih — membuka Bayar otomatis."
                    )
                },
                onRetryVoice = { triggerVoicePayButton() },
                onDismiss = { dismissAssistant() }
            )
        }

        // Tombol Mengambang "AI Bayar" — sejajar presisi tepat di atas tombol `+` pada SETIAP tab
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = bottomOverlayClearance + 84.dp),
            contentAlignment = Alignment.Center
        ) {
            val voicePerfSnap by AdaptivePerformanceAiEngine.snapshot.collectAsStateWithLifecycle()
            val ecoReducedAnimations = voicePerfSnap.powerSaveModeActive || voicePerfSnap.thermalThrottleActive
            if (isListening && !ecoReducedAnimations) {
                val pulseTransition = rememberInfiniteTransition(label = "voicePayPulse")
                val pulseScale by pulseTransition.animateFloat(
                    initialValue = 1.0f,
                    targetValue = 1.38f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "voicePulseScale"
                )
                val pulseAlpha by pulseTransition.animateFloat(
                    initialValue = 0.55f,
                    targetValue = 0.0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "voicePulseAlpha"
                )
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(colorScheme.error.copy(alpha = pulseAlpha))
                )
            } else if (isListening) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(colorScheme.error.copy(alpha = 0.22f))
                )
            }

            FloatingVoicePayActionButton(
                isListening = isListening,
                isLiquidOptic = appearance.glassMaterialStyle.isLiquidGlassOptic,
                onClick = { triggerVoicePayButton() }
            )
        }
    }
}

@Composable
private fun FloatingVoicePayActionButton(
    isListening: Boolean,
    isLiquidOptic: Boolean,
    onClick: () -> Unit
) {
    val appearance = LocalAppAppearance.current
    val colorScheme = MaterialTheme.colorScheme
    val activeAccent = if (isListening) colorScheme.error else colorScheme.tertiary

    if (isLiquidOptic) {
        val isDark = colorScheme.surface.luminance() < 0.5f
        val glassFill = lerp(
            if (isDark) Color(0xFF1A2636) else Color(0xFFFFFFFF),
            activeAccent,
            if (isDark) 0.46f else 0.28f
        ).copy(alpha = if (isDark) 0.72f else 0.78f)
        val glassContent = if (isDark) Color.White else activeAccent

        FloatingActionButton(
            onClick = onClick,
            shape = CircleShape,
            containerColor = glassFill,
            contentColor = glassContent,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 0.dp,
                pressedElevation = 0.dp,
                focusedElevation = 0.dp,
                hoveredElevation = 0.dp
            ),
            modifier = Modifier
                .size(56.dp)
                .tactilePressScale()
                .clip(CircleShape)
                .glassAndFrameOverlay(
                    appearance = appearance.copy(
                        glassReflectionStrength = appearance.glassReflectionStrength.coerceAtLeast(0.78f)
                    ),
                    colorScheme = colorScheme,
                    cornerRadiusDp = 28.dp,
                    drawGlassRim = true
                )
                .testTag("floating_ai_voice_pay_button")
        ) {
            VoicePayButtonGlyph(isListening = isListening, tint = glassContent)
        }
    } else {
        val containerColor = if (isListening) colorScheme.error else colorScheme.tertiaryContainer
        val contentColor = if (isListening) colorScheme.onError else colorScheme.onTertiaryContainer

        FloatingActionButton(
            onClick = onClick,
            containerColor = containerColor,
            contentColor = contentColor,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 4.dp,
                pressedElevation = 6.dp
            ),
            modifier = Modifier
                .size(56.dp)
                .tactilePressScale()
                .testTag("floating_ai_voice_pay_button")
        ) {
            VoicePayButtonGlyph(isListening = isListening, tint = contentColor)
        }
    }
}

@Composable
private fun VoicePayButtonGlyph(
    isListening: Boolean,
    tint: Color
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                contentDescription = if (isListening) {
                    "Hentikan Asisten Suara AI Bayar"
                } else {
                    "Asisten Suara AI Bayar Offline"
                },
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
            Text(
                text = if (isListening) "STOP" else "AI",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    letterSpacing = 0.4.sp
                ),
                fontWeight = FontWeight.ExtraBold,
                color = tint,
                maxLines = 1
            )
        }

        if (!isListening) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = tint.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 7.dp, end = 8.dp)
                    .size(11.dp)
            )
        }
    }
}

@Composable
private fun FloatingVoicePayPanelCard(
    phase: VoiceAssistantPhase,
    rmsDb: Float,
    isHutangMode: Boolean,
    manualInputVisible: Boolean,
    manualQueryText: String,
    onManualQueryChange: (String) -> Unit,
    onToggleManualInput: () -> Unit,
    onSubmitManualQuery: () -> Unit,
    onPickCandidate: (VoicePayCandidate, OfflineVoicePayResult.MultipleMatches) -> Unit,
    onRetryVoice: () -> Unit,
    onDismiss: () -> Unit
) {
    val appearance = LocalAppAppearance.current
    val colorScheme = MaterialTheme.colorScheme
    val cardBorder = cardBorderForAppearance(appearance) ?: BorderStroke(
        width = 1.dp,
        color = colorScheme.primary.copy(alpha = 0.28f)
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colorScheme.surfaceContainerHigh,
        border = cardBorder,
        shadowElevation = 10.dp,
        tonalElevation = 6.dp,
        modifier = Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .testTag("floating_ai_voice_pay_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header ringkas dengan lencana Offline
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        colorScheme.primary.copy(alpha = 0.20f),
                                        colorScheme.tertiary.copy(alpha = 0.26f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (phase) {
                                is VoiceAssistantPhase.Listening -> Icons.Rounded.GraphicEq
                                is VoiceAssistantPhase.MatchedAutoPay -> Icons.Rounded.CheckCircle
                                else -> Icons.Rounded.AutoAwesome
                            },
                            contentDescription = null,
                            tint = when (phase) {
                                is VoiceAssistantPhase.MatchedAutoPay -> LedgerTokens.InflowGreen
                                is VoiceAssistantPhase.Listening -> colorScheme.error
                                else -> colorScheme.primary
                            },
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Asisten Suara AI Bayar",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = LedgerTokens.InflowBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OfflineBolt,
                                        contentDescription = null,
                                        tint = LedgerTokens.InflowGreen,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "Offline",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = LedgerTokens.InflowGreen
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (isHutangMode) {
                                "Cari debitur di Piutang & langsung klik Bayar"
                            } else {
                                "Cari pelanggan di Kredit & langsung klik Bayar"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleManualInput,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("voice_pay_toggle_keyboard")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Keyboard,
                            contentDescription = "Ketik nama pelanggan offline",
                            tint = if (manualInputVisible) colorScheme.primary else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("voice_pay_close_panel")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup Asisten Suara",
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Isi sesuai fase aktif
            when (phase) {
                is VoiceAssistantPhase.Listening -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.30f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VoiceEqualizerBars(rmsDb = rmsDb, barColor = colorScheme.error)
                            Text(
                                text = phase.partialText.ifBlank {
                                    "Mendengarkan... Ucapkan nama pelanggan"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (phase.partialText.isNotBlank()) FontWeight.Bold else FontWeight.Medium,
                                color = if (phase.partialText.isNotBlank()) {
                                    colorScheme.onSurface
                                } else {
                                    colorScheme.onSurfaceVariant
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Contoh: \"Bayar Pak Budi\", \"Ibu Siti 200 ribu transfer\", \"Lunasi Hendra\"",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                is VoiceAssistantPhase.MatchedAutoPay -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LedgerTokens.InflowBg,
                        border = BorderStroke(1.dp, LedgerTokens.InflowGreen.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Payments,
                                contentDescription = null,
                                tint = LedgerTokens.InflowGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${phase.credit.customerName} — ${phase.credit.productName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = phase.summary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LedgerTokens.InflowGreen,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }

                is VoiceAssistantPhase.MultipleChoices -> {
                    val res = phase.result
                    Text(
                        text = res.summaryText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 230.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        res.candidates.forEach { candidate ->
                            val c = candidate.credit
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onPickCandidate(candidate, res) }
                                    .testTag("voice_pay_candidate_${c.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = c.customerName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${c.productName} • Sisa ${FormatUtils.formatRupiah(c.remainingBalance)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Button(
                                        onClick = { onPickCandidate(candidate, res) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Text("Bayar", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onRetryVoice,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ucapkan Nama Lebih Spesifik")
                    }
                }

                is VoiceAssistantPhase.PaidOffNotice -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = LedgerTokens.InflowGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = phase.result.summaryText,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    Button(
                        onClick = onRetryVoice,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cari Pelanggan Lain")
                    }
                }

                is VoiceAssistantPhase.NotFoundNotice -> {
                    if (phase.spokenText.isNotBlank()) {
                        Text(
                            text = "Terdengar: \"${phase.spokenText}\"",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = phase.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onRetryVoice,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("voice_pay_retry_mic_button")
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ucapkan Lagi")
                        }
                    }
                }

                VoiceAssistantPhase.Idle -> Unit
            }

            // Input ketik cepat offline (selalu tersedia sebagai pendamping saat lingkungan bising)
            if (manualInputVisible) {
                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = manualQueryText,
                        onValueChange = onManualQueryChange,
                        placeholder = {
                            Text(
                                text = "Ketik nama, cth: Budi 200rb",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmitManualQuery() }),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("voice_pay_manual_input")
                    )
                    FilledTonalIconButton(
                        onClick = onSubmitManualQuery,
                        enabled = manualQueryText.isNotBlank(),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("voice_pay_manual_submit")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Cari dan Bayar Otomatis"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceEqualizerBars(
    rmsDb: Float,
    barColor: Color
) {
    val eqPerfSnap by AdaptivePerformanceAiEngine.snapshot.collectAsStateWithLifecycle()
    val ecoMode = eqPerfSnap.powerSaveModeActive || eqPerfSnap.thermalThrottleActive
    val levelBoost by animateFloatAsState(
        targetValue = (rmsDb / 10f).coerceIn(0f, 1f),
        animationSpec = tween(if (ecoMode) 140 else 90),
        label = "eqBoost"
    )

    val weights = if (ecoMode) {
        listOf(
            (0.45f + levelBoost * 0.35f).coerceIn(0.25f, 1f),
            (0.65f + levelBoost * 0.35f).coerceIn(0.25f, 1f),
            (0.82f + levelBoost * 0.18f).coerceIn(0.30f, 1f),
            (0.65f + levelBoost * 0.35f).coerceIn(0.25f, 1f),
            (0.45f + levelBoost * 0.35f).coerceIn(0.25f, 1f)
        )
    } else {
        val infinite = rememberInfiniteTransition(label = "voiceEqWave")
        val phaseA by infinite.animateFloat(
            initialValue = 0.35f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(340), RepeatMode.Reverse),
            label = "eqA"
        )
        val phaseB by infinite.animateFloat(
            initialValue = 0.95f,
            targetValue = 0.30f,
            animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
            label = "eqB"
        )
        val phaseC by infinite.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(290), RepeatMode.Reverse),
            label = "eqC"
        )
        listOf(
            (0.32f + phaseA * 0.48f + levelBoost * 0.25f).coerceIn(0.25f, 1f),
            (0.42f + phaseB * 0.50f + levelBoost * 0.30f).coerceIn(0.25f, 1f),
            (0.55f + phaseC * 0.45f + levelBoost * 0.35f).coerceIn(0.30f, 1f),
            (0.42f + phaseA * 0.50f + levelBoost * 0.30f).coerceIn(0.25f, 1f),
            (0.32f + phaseB * 0.48f + levelBoost * 0.25f).coerceIn(0.25f, 1f)
        )
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(28.dp)
    ) {
        weights.forEach { w ->
            Box(
                modifier = Modifier
                    .width(4.5.dp)
                    .height((26f * w).dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(barColor)
            )
        }
    }
}
