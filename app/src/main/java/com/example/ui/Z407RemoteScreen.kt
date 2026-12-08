package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.BluetoothDisabled
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AlertRed
import com.example.ui.theme.BrightAzure
import com.example.ui.theme.ConnectedGreen
import com.example.ui.theme.ConnectedGreenBg
import com.example.ui.theme.ConnectingAmber
import com.example.ui.theme.ConnectingAmberBg
import com.example.ui.theme.DeepBlue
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

/**
 * Crescent-shaped semi-circular tab attached directly beneath the Connected pill for Disconnecting.
 */
private val DisconnectCrescentShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(0f, 0f)
    lineTo(w, 0f)
    cubicTo(
        w * 0.88f, h * 1.15f,
        w * 0.12f, h * 1.15f,
        0f, 0f,
    )
    close()
}

@Composable
fun Z407RemoteScreen(
    uiState: Z407UiState,
    onRequestPermissions: () -> Unit,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onHandshakeClick: () -> Unit,
    onUpdateMac: (String) -> Unit,
    onCommandClick: (ByteArray, String, InputSource?) -> Unit,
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
    var pendingDangerCommand by remember { mutableStateOf<Pair<ByteArray, String>?>(null) }

    val floatingEffects = remember { mutableStateListOf<FloatingCommandEffect>() }
    var nextEffectId by remember { mutableLongStateOf(0L) }

    fun triggerFloatingIcon(icon: ImageVector, center: Offset, tint: androidx.compose.ui.graphics.Color = RoyalBlue) {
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

    // Automatically scroll down when the user opens the BLE Event Log drawer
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
                    Z407TopBar(
                        status = uiState.connectionStatus,
                        onConnectClick = onConnectClick,
                        onDisconnectClick = onDisconnectClick,
                    )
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
                        isConnected = isConnected,
                        onEditMacClick = { showMacDialog = true },
                        onHandshakeClick = { center ->
                            triggerFloatingIcon(Icons.Rounded.Handshake, center, DeepBlue)
                            onHandshakeClick()
                        },
                    )

                    Column(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (!uiState.hasBluetoothPermissions) {
                            PermissionBannerCard(onRequestPermissions = onRequestPermissions)
                        }

                        // 4 Large Input Bubbles: USB (81-03), Bluetooth (81-01) + nested Pair (82-00), AUX (81-02)
                        InputBubblesRow(
                            enabled = isConnected,
                            selectedInput = uiState.selectedInput,
                            onInputSelect = { cmd, label, source, icon, center ->
                                triggerFloatingIcon(icon, center, RoyalBlue)
                                onCommandClick(cmd, label, source)
                            },
                            onPairingClick = { center ->
                                triggerFloatingIcon(Icons.Rounded.BluetoothSearching, center, DeepBlue)
                                pendingDangerCommand = Z407BleController.CMD_PAIRING to "PAIRING"
                            },
                        )

                        // Dual Stepped Sliders (Bass 15 steps on Left, Vol 32 steps on Right) + Center Slide Media Box
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            VerticalSteppedSlider(
                                title = stringResource(R.string.label_bass),
                                currentStep = uiState.bassLevel,
                                maxSteps = Z407ViewModel.BASS_MAX_STEPS,
                                enabled = isConnected,
                                accentIcon = Icons.Rounded.GraphicEq,
                                onStepCommitted = { target, center ->
                                    if (target != uiState.bassLevel) {
                                        triggerFloatingIcon(Icons.Rounded.GraphicEq, center, RoyalBlue)
                                    }
                                    onBassStepCommitted(target)
                                },
                                modifier = Modifier.testTag("bass_slider"),
                            )

                            CenterSlideMediaBox(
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
                                modifier = Modifier.weight(1f),
                            )

                            VerticalSteppedSlider(
                                title = stringResource(R.string.label_volume),
                                currentStep = uiState.volumeLevel,
                                maxSteps = Z407ViewModel.VOLUME_MAX_STEPS,
                                enabled = isConnected,
                                accentIcon = Icons.AutoMirrored.Rounded.VolumeUp,
                                onStepCommitted = { target, center ->
                                    if (target != uiState.volumeLevel) {
                                        triggerFloatingIcon(Icons.AutoMirrored.Rounded.VolumeUp, center, RoyalBlue)
                                    }
                                    onVolumeStepCommitted(target)
                                },
                                modifier = Modifier.testTag("volume_slider"),
                            )
                        }

                        // Tiny Reset button + 4 Circular Music Note Tone Buttons (1, 2, 3, 4)
                        ResetAndTonesRow(
                            enabled = isConnected,
                            onResetClick = { center ->
                                triggerFloatingIcon(Icons.Rounded.RestartAlt, center, AlertRed)
                                pendingDangerCommand = Z407BleController.CMD_FACTORY_RESET to "FACTORY_RESET"
                            },
                            onToneClick = { cmd, label, center ->
                                triggerFloatingIcon(Icons.Rounded.MusicNote, center, RoyalBlue)
                                onCommandClick(cmd, label, null)
                            },
                        )

                        // Bottom Toggle Button for BLE Event Log
                        Surface(
                            onClick = onToggleLogExpanded,
                            shape = RoundedCornerShape(16.dp),
                            color = if (uiState.isLogExpanded) RoyalBlue else SkyBlueSoft,
                            border = BorderStroke(1.dp, if (uiState.isLogExpanded) RoyalBlue else SkyBlueBorder),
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
                onDismiss = { showMacDialog = false },
                onSave = { newMac ->
                    onUpdateMac(newMac)
                    showMacDialog = false
                },
            )
        }

        pendingDangerCommand?.let { (cmd, label) ->
            val isReset = label == "FACTORY_RESET"
            AlertDialog(
                onDismissRequest = { pendingDangerCommand = null },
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
                        text = if (isReset) {
                            stringResource(R.string.confirm_factory_reset_message)
                        } else {
                            stringResource(R.string.confirm_pairing_message)
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = SlateBlueText,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onCommandClick(cmd, label, null)
                            pendingDangerCommand = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isReset) AlertRed else RoyalBlue,
                            contentColor = PureWhite,
                        ),
                        modifier = Modifier.testTag("confirm_dangerous_button"),
                    ) {
                        Text(stringResource(R.string.action_confirm))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDangerCommand = null }) {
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
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit,
) {
    val isConnected = status == ConnectionStatus.CONNECTED
    val isConnecting = status == ConnectionStatus.CONNECTING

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
            // Left: Light-blue badge with B&W Z407 icon + "Logitech Z407" + small thin "by cordonn"
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TopBarLightBlueBadge,
                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.55f)),
                    modifier = Modifier.size(width = 52.dp, height = 38.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(4.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_z407_silhouette),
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
                        fontSize = 9.5.sp,
                        letterSpacing = 0.8.sp,
                        color = PureWhite.copy(alpha = 0.84f),
                    )
                }
            }

            // Right: Connect / Connected pill + Crescent Disconnect handle attached directly underneath
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val (pillBg, pillText, pillIcon, labelRes) = when (status) {
                    ConnectionStatus.CONNECTED -> Quad(
                        ConnectedGreenBg,
                        ConnectedGreen,
                        Icons.Rounded.BluetoothConnected,
                        R.string.status_connected,
                    )
                    ConnectionStatus.CONNECTING -> Quad(
                        ConnectingAmberBg,
                        ConnectingAmber,
                        Icons.Rounded.BluetoothSearching,
                        R.string.status_connecting,
                    )
                    ConnectionStatus.DISCONNECTED -> Quad(
                        PureWhite,
                        RoyalBlue,
                        Icons.Rounded.Bluetooth,
                        R.string.action_connect,
                    )
                }

                val animatedBg by animateColorAsState(
                    targetValue = pillBg,
                    animationSpec = spring(),
                    label = "top_connect_bg",
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = animatedBg,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(
                            enabled = status == ConnectionStatus.DISCONNECTED,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = RoyalBlue),
                            onClick = onConnectClick,
                        )
                        .testTag("connect_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = pillIcon,
                            contentDescription = null,
                            tint = pillText,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            fontSize = 12.sp,
                            color = pillText,
                        )
                    }
                }

                // Crescent-shaped circular tab attached directly beneath Connected/Connect pill to Disconnect
                Surface(
                    shape = DisconnectCrescentShape,
                    color = if (isConnected || isConnecting) PureWhite else PureWhite.copy(alpha = 0.24f),
                    border = BorderStroke(
                        1.dp,
                        if (isConnected || isConnecting) AlertRed.copy(alpha = 0.55f) else PureWhite.copy(alpha = 0.35f),
                    ),
                    shadowElevation = if (isConnected || isConnecting) 3.dp else 0.dp,
                    modifier = Modifier
                        .offset(y = (-1).dp)
                        .width(66.dp)
                        .height(22.dp)
                        .clip(DisconnectCrescentShape)
                        .clickable(
                            enabled = isConnected || isConnecting,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = AlertRed),
                            onClick = onDisconnectClick,
                        )
                        .testTag("disconnect_button"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(bottom = 2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LinkOff,
                            contentDescription = stringResource(R.string.action_disconnect),
                            tint = if (isConnected || isConnecting) AlertRed else PureWhite.copy(alpha = 0.65f),
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResetAndTonesRow(
    enabled: Boolean,
    onResetClick: (Offset) -> Unit,
    onToneClick: (ByteArray, String, Offset) -> Unit,
) {
    var resetCenter by remember { mutableStateOf(Offset.Zero) }
    var tone1Center by remember { mutableStateOf(Offset.Zero) }
    var tone2Center by remember { mutableStateOf(Offset.Zero) }
    var tone3Center by remember { mutableStateOf(Offset.Zero) }
    var tone4Center by remember { mutableStateOf(Offset.Zero) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Very small Reset button with accessible touch area
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .onGloballyPositioned { resetCenter = it.boundsInRoot().center }
                .clip(RoundedCornerShape(14.dp))
                .clickable(
                    enabled = enabled,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = AlertRed),
                    onClick = { onResetClick(resetCenter) },
                )
                .testTag("factory_reset_button"),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (enabled) PureWhite else SkyBlueCard,
                border = BorderStroke(
                    1.dp,
                    if (enabled) AlertRed.copy(alpha = 0.55f) else SkyBlueBorder,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = stringResource(R.string.action_factory_reset),
                        tint = if (enabled) AlertRed else SlateBlueText.copy(alpha = 0.45f),
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = stringResource(R.string.action_factory_reset),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (enabled) AlertRed else SlateBlueText.copy(alpha = 0.45f),
                    )
                }
            }
        }

        // 4 Circular Music-Note Tone Buttons: 1, 2, 3, 4
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToneCircleButton(
                number = 1,
                enabled = enabled,
                onClick = { onToneClick(Z407BleController.CMD_TONE_1, "TONE_1", tone1Center) },
                modifier = Modifier
                    .onGloballyPositioned { tone1Center = it.boundsInRoot().center }
                    .testTag("tone_1_button"),
            )
            ToneCircleButton(
                number = 2,
                enabled = enabled,
                onClick = { onToneClick(Z407BleController.CMD_TONE_2, "TONE_2", tone2Center) },
                modifier = Modifier
                    .onGloballyPositioned { tone2Center = it.boundsInRoot().center }
                    .testTag("tone_2_button"),
            )
            ToneCircleButton(
                number = 3,
                enabled = enabled,
                onClick = { onToneClick(Z407BleController.CMD_TONE_3, "TONE_3", tone3Center) },
                modifier = Modifier
                    .onGloballyPositioned { tone3Center = it.boundsInRoot().center }
                    .testTag("tone_3_button"),
            )
            ToneCircleButton(
                number = 4,
                enabled = enabled,
                onClick = { onToneClick(Z407BleController.CMD_UNKNOWN_1, "TONE_4", tone4Center) },
                modifier = Modifier
                    .onGloballyPositioned { tone4Center = it.boundsInRoot().center }
                    .testTag("tone_4_button"),
            )
        }
    }
}

@Composable
private fun ToneCircleButton(
    number: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CircleShape,
        color = if (enabled) SkyBlueSoft else SkyBlueCard,
        border = BorderStroke(1.2.dp, if (enabled) RoyalBlue.copy(alpha = 0.45f) else SkyBlueBorder),
        shadowElevation = if (enabled) 2.dp else 0.dp,
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = RoyalBlue),
                onClick = onClick,
            ),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = stringResource(R.string.tone_description, number),
                tint = if (enabled) RoyalBlue else SlateBlueText.copy(alpha = 0.45f),
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = number.toString(),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = if (enabled) DeepBlue else SlateBlueText.copy(alpha = 0.45f),
            )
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
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = SlateBlueText,
                                )
                                Text(
                                    text = entry.message,
                                    fontFamily = JetBrainsMonoFontFamily,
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

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
)
