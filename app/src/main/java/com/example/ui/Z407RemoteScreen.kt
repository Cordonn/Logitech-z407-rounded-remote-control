package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AlertRed
import com.example.ui.theme.ConnectedGreen
import com.example.ui.theme.ConnectedGreenBg
import com.example.ui.theme.ConnectingAmber
import com.example.ui.theme.ConnectingAmberBg
import com.example.ui.theme.DeepBlue
import com.example.ui.theme.InactiveBorder
import com.example.ui.theme.InactiveContent
import com.example.ui.theme.InactiveSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyText
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueBorder
import com.example.ui.theme.SkyBlueCard
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.SlateBlueText
import com.example.ui.theme.TopBarLightBlueBadge
import com.example.z407remote.Z407BleController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun Z407RemoteScreen(
    uiState: Z407UiState,
    onRequestPermissions: () -> Unit,
    onHandshakeClick: () -> Unit,
    onUpdateMac: (String) -> Unit,
    onCommandClick: (ByteArray, String, InputSource?) -> Unit,
    onButtonVibrate: () -> Unit,
    onBassStepButton: (Int) -> Unit,
    onVolumeStepButton: (Int) -> Unit,
    onBassStepCommitted: (Int) -> Unit,
    onVolumeStepCommitted: (Int) -> Unit,
    onToggleLogExpanded: () -> Unit,
    onClearLogs: () -> Unit,
    onGetLogsText: () -> String,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val copiedFeedback = stringResource(R.string.log_copied_feedback)
    val mainScrollState = rememberScrollState()

    var showMacDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    val floatingEffects = remember { mutableStateListOf<FloatingCommandEffect>() }
    var nextEffectId by remember { mutableLongStateOf(0L) }

    fun triggerFloatingIcon(icon: ImageVector, center: Offset, tint: Color = RoyalBlue) {
        if (center != Offset.Zero) {
            floatingEffects.add(
                FloatingCommandEffect(
                    id = ++nextEffectId,
                    icon = icon,
                    startCenter = center,
                    tint = tint,
                ),
            )
        }
    }

    LaunchedEffect(uiState.isLogExpanded) {
        if (uiState.isLogExpanded) {
            delay(180L)
            mainScrollState.animateScrollTo(mainScrollState.maxValue)
        }
    }

    val isConnected = uiState.connectionStatus == ConnectionStatus.CONNECTED

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier = modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.navigationBarsPadding(),
                    )
                },
                topBar = {
                    Z407TopBar(status = uiState.connectionStatus)
                },
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .navigationBarsPadding()
                        .verticalScroll(mainScrollState),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // 3 Hanging Pastel Crescent Curtains directly under Top Bar
                    PastelCurtainsHeader(
                        uiState = uiState,
                        onEditMacClick = {
                            onButtonVibrate()
                            showMacDialog = true
                        },
                        onHandshakeClick = { center ->
                            triggerFloatingIcon(Icons.Rounded.Handshake, center, DeepBlue)
                            onHandshakeClick()
                        },
                    )

                    Column(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (!uiState.hasBluetoothPermissions) {
                            PermissionBannerCard(
                                onRequestPermissions = {
                                    onButtonVibrate()
                                    onRequestPermissions()
                                },
                            )
                        }

                        // 4 Large Input Bubbles (last selected mode stays Green; Pair sends 82-00 immediately without confirmation)
                        InputBubblesRow(
                            enabled = isConnected,
                            selectedInput = uiState.selectedInput,
                            onInputSelect = { cmd, label, source, icon, center ->
                                triggerFloatingIcon(icon, center, ConnectedGreen)
                                onCommandClick(cmd, label, source)
                            },
                            onPairingClick = { center ->
                                triggerFloatingIcon(Icons.AutoMirrored.Rounded.BluetoothSearching, center, DeepBlue)
                                onCommandClick(Z407BleController.CMD_PAIRING, "PAIRING", null)
                            },
                        )

                        // Middle Section: Left 2x-tall Bass Slider (0..100) + Center Hanging Media & Glass Reset & Small Tones + Right 2x-tall Vol Slider (0..100)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TallSteppedSliderColumn(
                                title = stringResource(R.string.label_bass),
                                currentStep = uiState.bassLevel,
                                maxSteps = Z407ViewModel.BASS_MAX_STEPS,
                                enabled = isConnected,
                                plusDescription = stringResource(R.string.action_bass_up),
                                minusDescription = stringResource(R.string.action_bass_down),
                                plusTestTag = "bass_up_button",
                                minusTestTag = "bass_down_button",
                                onStepVibrate = onButtonVibrate,
                                onStepButtonClick = { delta, icon, center ->
                                    triggerFloatingIcon(icon, center, RoyalBlue)
                                    onBassStepButton(delta)
                                },
                                onStepCommitted = { target, center ->
                                    if (target != uiState.bassLevel) {
                                        triggerFloatingIcon(Icons.Rounded.GraphicEq, center, RoyalBlue)
                                    }
                                    onBassStepCommitted(target)
                                },
                                modifier = Modifier.testTag("bass_slider"),
                            )

                            // Center Column between the two tall sliders
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                HangingCircularMediaCluster(
                                    enabled = isConnected,
                                    onPlayPauseClick = { center ->
                                        triggerFloatingIcon(Icons.Rounded.PlayArrow, center, RoyalBlue)
                                        onCommandClick(Z407BleController.CMD_PLAY_PAUSE, "PLAY_PAUSE", null)
                                    },
                                    onPrevClick = { center ->
                                        triggerFloatingIcon(Icons.Rounded.SkipPrevious, center, DeepBlue)
                                        onCommandClick(Z407BleController.CMD_PREV_TRACK, "PREV_TRACK", null)
                                    },
                                    onNextClick = { center ->
                                        triggerFloatingIcon(Icons.Rounded.SkipNext, center, DeepBlue)
                                        onCommandClick(Z407BleController.CMD_NEXT_TRACK, "NEXT_TRACK", null)
                                    },
                                )

                                GlassResetButton(
                                    enabled = isConnected,
                                    onClick = { center ->
                                        onButtonVibrate()
                                        triggerFloatingIcon(Icons.Rounded.RestartAlt, center, AlertRed)
                                        showResetDialog = true
                                    },
                                )

                                SmallTonesRow(
                                    enabled = isConnected,
                                    onToneClick = { cmd, label, center ->
                                        triggerFloatingIcon(Icons.Rounded.MusicNote, center, RoyalBlue)
                                        onCommandClick(cmd, label, null)
                                    },
                                )
                            }

                            TallSteppedSliderColumn(
                                title = stringResource(R.string.label_volume),
                                currentStep = uiState.volumeLevel,
                                maxSteps = Z407ViewModel.VOLUME_MAX_STEPS,
                                enabled = isConnected,
                                plusDescription = stringResource(R.string.action_vol_up),
                                minusDescription = stringResource(R.string.action_vol_down),
                                plusTestTag = "vol_up_button",
                                minusTestTag = "vol_down_button",
                                onStepVibrate = onButtonVibrate,
                                onStepButtonClick = { delta, icon, center ->
                                    triggerFloatingIcon(icon, center, RoyalBlue)
                                    onVolumeStepButton(delta)
                                },
                                onStepCommitted = { target, center ->
                                    if (target != uiState.volumeLevel) {
                                        triggerFloatingIcon(Icons.Rounded.GraphicEq, center, RoyalBlue)
                                    }
                                    onVolumeStepCommitted(target)
                                },
                                modifier = Modifier.testTag("volume_slider"),
                            )
                        }

                        // Bottom Toggle Button for BLE Event Log (closed by default, persisted in DataStore)
                        Surface(
                            onClick = onToggleLogExpanded,
                            shape = RoundedCornerShape(16.dp),
                            color = if (uiState.isLogExpanded) RoyalBlue else InactiveSurface,
                            border = BorderStroke(
                                1.dp,
                                if (uiState.isLogExpanded) RoyalBlue else SkyBlueBorder,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("toggle_log_button"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Terminal,
                                        contentDescription = null,
                                        tint = if (uiState.isLogExpanded) PureWhite else RoyalBlue,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.section_ble_log),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (uiState.isLogExpanded) PureWhite else NavyText,
                                    )
                                    if (uiState.logs.isNotEmpty()) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (uiState.isLogExpanded) PureWhite.copy(alpha = 0.22f) else PureWhite,
                                        ) {
                                            Text(
                                                text = "${uiState.logs.size}",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (uiState.isLogExpanded) PureWhite else RoyalBlue,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                                Icon(
                                    imageVector = if (uiState.isLogExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = if (uiState.isLogExpanded) PureWhite else RoyalBlue,
                                )
                            }
                        }

                        // Expandable Persistent BLE Log Box
                        AnimatedVisibility(
                            visible = uiState.isLogExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            BleLogCard(
                                logs = uiState.logs,
                                onClear = onClearLogs,
                                onCopy = {
                                    onButtonVibrate()
                                    clipboardManager.setText(AnnotatedString(onGetLogsText()))
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(copiedFeedback)
                                    }
                                },
                            )
                        }
                    }
                }
            }

            // Floating Rising & Fading Command Icons Overlay
            FloatingCommandOverlay(
                effects = floatingEffects,
                onEffectFinished = { finishedId ->
                    floatingEffects.removeAll { it.id == finishedId }
                },
            )
        }

        if (showMacDialog) {
            MacAddressDialog(
                currentMac = uiState.macAddress,
                onDismiss = {
                    onButtonVibrate()
                    showMacDialog = false
                },
                onSave = { newMac ->
                    onUpdateMac(newMac)
                    showMacDialog = false
                },
            )
        }

        if (showResetDialog) {
            AlertDialog(
                onDismissRequest = { showResetDialog = false },
                containerColor = PureWhite,
                title = {
                    Text(
                        text = stringResource(R.string.confirm_dangerous_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = NavyText,
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.confirm_factory_reset_message),
                        style = MaterialTheme.typography.bodyLarge,
                        color = SlateBlueText,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onCommandClick(Z407BleController.CMD_FACTORY_RESET, "FACTORY_RESET", null)
                            showResetDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AlertRed,
                            contentColor = PureWhite,
                        ),
                        modifier = Modifier.testTag("confirm_dangerous_button"),
                    ) {
                        Text(stringResource(R.string.action_confirm))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            onButtonVibrate()
                            showResetDialog = false
                        },
                    ) {
                        Text(stringResource(R.string.action_cancel), color = RoyalBlue)
                    }
                },
            )
        }
    }
}

@Composable
private fun Z407TopBar(
    status: ConnectionStatus,
) {
    Surface(
        color = RoyalBlue,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top-Left: Provided Z407 Speaker PNG inside light-blue rounded badge + Title + "by cordonn"
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TopBarLightBlueBadge,
                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.6f)),
                    modifier = Modifier.size(width = 52.dp, height = 42.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(3.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_z407_logo),
                            contentDescription = stringResource(R.string.speaker_image_description),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                Column {
                    Text(
                        text = stringResource(R.string.speaker_model_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = 17.sp,
                        color = PureWhite,
                    )
                    Text(
                        text = stringResource(R.string.brand_byline),
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Thin,
                        fontSize = 9.sp,
                        letterSpacing = 0.8.sp,
                        color = PureWhite.copy(alpha = 0.85f),
                    )
                }
            }

            // Right: Passive status indicator badge (Connect button removed from top bar as requested)
            val (badgeBg, badgeText, badgeLabel) = when (status) {
                ConnectionStatus.CONNECTED -> Triple(
                    ConnectedGreenBg,
                    ConnectedGreen,
                    stringResource(R.string.status_connected),
                )
                ConnectionStatus.CONNECTING -> Triple(
                    ConnectingAmberBg,
                    ConnectingAmber,
                    stringResource(R.string.status_connecting),
                )
                ConnectionStatus.DISCONNECTED -> Triple(
                    PureWhite.copy(alpha = 0.16f),
                    PureWhite.copy(alpha = 0.9f),
                    stringResource(R.string.status_disconnected),
                )
            }

            Surface(
                shape = CircleShape,
                color = badgeBg,
                border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.35f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = when (status) {
                            ConnectionStatus.CONNECTED -> Icons.Rounded.BluetoothConnected
                            ConnectionStatus.CONNECTING -> Icons.AutoMirrored.Rounded.BluetoothSearching
                            ConnectionStatus.DISCONNECTED -> Icons.Rounded.Bluetooth
                        },
                        contentDescription = badgeLabel,
                        tint = badgeText,
                        modifier = Modifier.size(14.dp),
                    )
                    if (status == ConnectionStatus.CONNECTED) {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = null,
                            tint = badgeText,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                    Text(
                        text = badgeLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeText,
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassResetButton(
    enabled: Boolean,
    onClick: (Offset) -> Unit,
) {
    var resetCenter by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .onGloballyPositioned { resetCenter = it.boundsInRoot().center }
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = AlertRed),
                onClick = { onClick(resetCenter) },
            )
            .testTag("factory_reset_button"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    colors = if (enabled) {
                        listOf(PureWhite, AlertRed.copy(alpha = 0.45f), SkyBlueBorder)
                    } else {
                        listOf(InactiveBorder, InactiveBorder)
                    },
                ),
            ),
            shadowElevation = if (enabled) 4.dp else 0.dp,
        ) {
            Box(
                modifier = Modifier
                    .background(
                        brush = Brush.verticalGradient(
                            colors = if (enabled) {
                                listOf(
                                    PureWhite.copy(alpha = 0.94f),
                                    SkyBlueSoft.copy(alpha = 0.78f),
                                )
                            } else {
                                listOf(InactiveSurface, InactiveSurface)
                            },
                        ),
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = stringResource(R.string.action_factory_reset),
                        tint = if (enabled) AlertRed else InactiveContent,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.action_factory_reset),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (enabled) AlertRed else InactiveContent,
                    )
                    Text(
                        text = "83-00",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = if (enabled) SlateBlueText else InactiveContent,
                    )
                }
            }
        }
    }
}

@Composable
private fun SmallTonesRow(
    enabled: Boolean,
    onToneClick: (ByteArray, String, Offset) -> Unit,
) {
    var tone1Center by remember { mutableStateOf(Offset.Zero) }
    var tone2Center by remember { mutableStateOf(Offset.Zero) }
    var tone3Center by remember { mutableStateOf(Offset.Zero) }
    var tone4Center by remember { mutableStateOf(Offset.Zero) }

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SmallToneCircleButton(
            number = 1,
            enabled = enabled,
            onClick = { onToneClick(Z407BleController.CMD_TONE_1, "TONE_1", tone1Center) },
            modifier = Modifier
                .onGloballyPositioned { tone1Center = it.boundsInRoot().center }
                .testTag("tone_1_button"),
        )
        SmallToneCircleButton(
            number = 2,
            enabled = enabled,
            onClick = { onToneClick(Z407BleController.CMD_TONE_2, "TONE_2", tone2Center) },
            modifier = Modifier
                .onGloballyPositioned { tone2Center = it.boundsInRoot().center }
                .testTag("tone_2_button"),
        )
        SmallToneCircleButton(
            number = 3,
            enabled = enabled,
            onClick = { onToneClick(Z407BleController.CMD_TONE_3, "TONE_3", tone3Center) },
            modifier = Modifier
                .onGloballyPositioned { tone3Center = it.boundsInRoot().center }
                .testTag("tone_3_button"),
        )
        SmallToneCircleButton(
            number = 4,
            enabled = enabled,
            onClick = { onToneClick(Z407BleController.CMD_UNKNOWN_1, "TONE_4", tone4Center) },
            modifier = Modifier
                .onGloballyPositioned { tone4Center = it.boundsInRoot().center }
                .testTag("tone_4_button"),
        )
    }
}

@Composable
private fun SmallToneCircleButton(
    number: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = RoyalBlue),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = if (enabled) SkyBlueSoft else InactiveSurface,
            border = BorderStroke(
                1.dp,
                if (enabled) RoyalBlue.copy(alpha = 0.45f) else InactiveBorder,
            ),
            shadowElevation = if (enabled) 2.dp else 0.dp,
            modifier = Modifier.size(36.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = stringResource(R.string.tone_description, number),
                    tint = if (enabled) RoyalBlue else InactiveContent,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = number.toString(),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = if (enabled) DeepBlue else InactiveContent,
                )
            }
        }
    }
}

@Composable
private fun PermissionBannerCard(
    onRequestPermissions: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SkyBlueSoft),
        border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = RoyalBlue,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.permission_banner_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyText,
                )
            }
            Text(
                text = stringResource(R.string.permission_banner_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = SlateBlueText,
            )
            Button(
                onClick = onRequestPermissions,
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalBlue,
                    contentColor = PureWhite,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("grant_permission_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bluetooth,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_grant_permission))
            }
        }
    }
}

@Composable
private fun BleLogCard(
    logs: List<BleLogEntry>,
    onClear: () -> Unit,
    onCopy: () -> Unit,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            listState.animateScrollToItem(logs.lastIndex)
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, SkyBlueBorder),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.section_ble_log),
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyText,
                )
                Row {
                    IconButton(
                        onClick = onCopy,
                        enabled = logs.isNotEmpty(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("copy_log_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.action_copy_log),
                            tint = if (logs.isNotEmpty()) RoyalBlue else SlateBlueText.copy(alpha = 0.4f),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IconButton(
                        onClick = onClear,
                        enabled = logs.isNotEmpty(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clear_log_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.action_clear_log),
                            tint = if (logs.isNotEmpty()) AlertRed else SlateBlueText.copy(alpha = 0.4f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp, max = 220.dp)
                    .testTag("ble_log_box"),
                shape = RoundedCornerShape(14.dp),
                color = SkyBlueCard,
                border = BorderStroke(1.dp, SkyBlueBorder),
            ) {
                if (logs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.log_empty_state),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateBlueText,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        items(logs, key = { it.id }) { entry ->
                            val msgColor = when (entry.type) {
                                LogEntryType.TX -> RoyalBlue
                                LogEntryType.RX -> ConnectedGreen
                                LogEntryType.ERROR -> AlertRed
                                LogEntryType.INFO -> NavyText
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(
                                    text = entry.timestamp,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    color = SlateBlueText,
                                )
                                Text(
                                    text = entry.message,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = msgColor,
                                    fontWeight = if (entry.type == LogEntryType.RX) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MacAddressDialog(
    currentMac: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var macInput by remember(currentMac) { mutableStateOf(currentMac) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = {
            Text(
                text = stringResource(R.string.dialog_mac_title),
                style = MaterialTheme.typography.titleMedium,
                color = NavyText,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = macInput,
                    onValueChange = { macInput = it },
                    singleLine = true,
                    placeholder = {
                        Text(stringResource(R.string.dialog_mac_hint))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mac_address_input"),
                )
                TextButton(
                    onClick = { macInput = Z407BleController.TARGET_MAC },
                ) {
                    Text(
                        text = "${stringResource(R.string.action_reset_default)}: ${Z407BleController.TARGET_MAC}",
                        style = MaterialTheme.typography.labelMedium,
                        color = RoyalBlue,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(macInput) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalBlue,
                    contentColor = PureWhite,
                ),
                modifier = Modifier.testTag("save_mac_button"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = SlateBlueText)
            }
        },
    )
}
