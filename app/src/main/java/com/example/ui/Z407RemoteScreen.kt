package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BluetoothDisabled
import androidx.compose.material.icons.outlined.Cable
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsInputComponent
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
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
import com.example.ui.theme.AlertRedBg
import com.example.ui.theme.BrightAzure
import com.example.ui.theme.ConnectedGreen
import com.example.ui.theme.ConnectedGreenBg
import com.example.ui.theme.ConnectingAmber
import com.example.ui.theme.ConnectingAmberBg
import com.example.ui.theme.DeepBlue
import com.example.ui.theme.DisconnectedSlate
import com.example.ui.theme.DisconnectedSlateBg
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyText
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueBorder
import com.example.ui.theme.SkyBlueCard
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.SlateBlueText
import com.example.z407remote.Z407BleController
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Z407RemoteScreen(
    uiState: Z407UiState,
    onRequestPermissions: () -> Unit,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onHandshakeClick: () -> Unit,
    onUpdateMac: (String) -> Unit,
    onCommandClick: (ByteArray, String, InputSource?) -> Unit,
    onClearLogs: () -> Unit,
    onGetLogsText: () -> String,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val copiedFeedback = stringResource(R.string.log_copied_feedback)

    var showMacDialog by remember { mutableStateOf(false) }
    var pendingDangerCommand by remember { mutableStateOf<Pair<ByteArray, String>?>(null) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = RoyalBlue,
                        titleContentColor = PureWhite,
                        actionIconContentColor = PureWhite,
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = PureWhite.copy(alpha = 0.18f),
                                modifier = Modifier.size(38.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Speaker,
                                        contentDescription = null,
                                        tint = PureWhite,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.speaker_model_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PureWhite,
                                )
                                Text(
                                    text = stringResource(R.string.speaker_subtitle),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PureWhite.copy(alpha = 0.85f),
                                )
                            }
                        }
                    },
                    actions = {
                        ConnectionStatusChip(
                            status = uiState.connectionStatus,
                            onHeader = true,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    },
                )
            },
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                val isWide = maxWidth >= 700.dp

                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (!uiState.hasBluetoothPermissions) {
                                PermissionBannerCard(onRequestPermissions = onRequestPermissions)
                            }
                            SpeakerHeroCard(
                                uiState = uiState,
                                onConnectClick = onConnectClick,
                                onDisconnectClick = onDisconnectClick,
                                onHandshakeClick = onHandshakeClick,
                                onEditMacClick = { showMacDialog = true },
                            )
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

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            PlaybackAndAudioCard(
                                enabled = uiState.connectionStatus == ConnectionStatus.CONNECTED,
                                onCommandClick = { cmd, label ->
                                    onCommandClick(cmd, label, null)
                                },
                            )
                            InputSourceCard(
                                enabled = uiState.connectionStatus == ConnectionStatus.CONNECTED,
                                selectedInput = uiState.selectedInput,
                                onInputSelect = { cmd, label, source ->
                                    onCommandClick(cmd, label, source)
                                },
                            )
                            SystemTonesCard(
                                enabled = uiState.connectionStatus == ConnectionStatus.CONNECTED,
                                onToneClick = { cmd, label ->
                                    onCommandClick(cmd, label, null)
                                },
                                onDangerousCommandClick = { cmd, label ->
                                    pendingDangerCommand = cmd to label
                                },
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Column(
                            modifier = Modifier.widthIn(max = 600.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            if (!uiState.hasBluetoothPermissions) {
                                PermissionBannerCard(onRequestPermissions = onRequestPermissions)
                            }
                            SpeakerHeroCard(
                                uiState = uiState,
                                onConnectClick = onConnectClick,
                                onDisconnectClick = onDisconnectClick,
                                onHandshakeClick = onHandshakeClick,
                                onEditMacClick = { showMacDialog = true },
                            )
                            PlaybackAndAudioCard(
                                enabled = uiState.connectionStatus == ConnectionStatus.CONNECTED,
                                onCommandClick = { cmd, label ->
                                    onCommandClick(cmd, label, null)
                                },
                            )
                            InputSourceCard(
                                enabled = uiState.connectionStatus == ConnectionStatus.CONNECTED,
                                selectedInput = uiState.selectedInput,
                                onInputSelect = { cmd, label, source ->
                                    onCommandClick(cmd, label, source)
                                },
                            )
                            SystemTonesCard(
                                enabled = uiState.connectionStatus == ConnectionStatus.CONNECTED,
                                onToneClick = { cmd, label ->
                                    onCommandClick(cmd, label, null)
                                },
                                onDangerousCommandClick = { cmd, label ->
                                    pendingDangerCommand = cmd to label
                                },
                            )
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
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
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
private fun PermissionBannerCard(
    onRequestPermissions: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SkyBlueSoft),
        border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = RoyalBlue,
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
private fun SpeakerHeroCard(
    uiState: Z407UiState,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onHandshakeClick: () -> Unit,
    onEditMacClick: () -> Unit,
) {
    val isConnected = uiState.connectionStatus == ConnectionStatus.CONNECTED
    val isConnecting = uiState.connectionStatus == ConnectionStatus.CONNECTING

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, SkyBlueBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Visual speaker showcase box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(SkyBlueSoft, SkyBlueCard),
                        ),
                    ),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_z407_speaker_1796740042242),
                    contentDescription = stringResource(R.string.speaker_image_description),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )

                // Top-start status pill overlay
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                ) {
                    ConnectionStatusChip(
                        status = uiState.connectionStatus,
                        onHeader = false,
                    )
                }

                // Bottom service UUID badge
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = DeepBlue.copy(alpha = 0.86f),
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = if (uiState.notificationsReady) {
                                "0xFDC2 • Notify Ready"
                            } else {
                                stringResource(R.string.ble_service_badge)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // MAC address & Last Response metrics row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // MAC Address Card
                Surface(
                    modifier = Modifier.weight(1.15f),
                    shape = RoundedCornerShape(14.dp),
                    color = SkyBlueCard,
                    border = BorderStroke(1.dp, SkyBlueBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.label_mac_address),
                                style = MaterialTheme.typography.labelMedium,
                                color = SlateBlueText,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = uiState.macAddress,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = NavyText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        IconButton(
                            onClick = onEditMacClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("edit_mac_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(R.string.action_edit_mac),
                                tint = RoyalBlue,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                // Last Response Card
                Surface(
                    modifier = Modifier.weight(0.85f),
                    shape = RoundedCornerShape(14.dp),
                    color = if (uiState.lastResponseHex.isNotEmpty()) SkyBlueSoft else SkyBlueCard,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.lastResponseHex.isNotEmpty()) RoyalBlue.copy(alpha = 0.45f) else SkyBlueBorder,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.label_last_response),
                            style = MaterialTheme.typography.labelMedium,
                            color = SlateBlueText,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = uiState.lastResponseHex.ifEmpty {
                                    stringResource(R.string.no_response_yet)
                                },
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = if (uiState.lastResponseHex.isNotEmpty()) RoyalBlue else SlateBlueText,
                                maxLines = 1,
                            )
                        }
                        if (uiState.lastResponseDescription.isNotEmpty()) {
                            Text(
                                text = uiState.lastResponseDescription,
                                style = MaterialTheme.typography.labelMedium,
                                color = DeepBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Connect / Disconnect + Handshake primary action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (isConnected || isConnecting) {
                    OutlinedButton(
                        onClick = onDisconnectClick,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, AlertRed.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = AlertRedBg.copy(alpha = 0.55f),
                            contentColor = AlertRed,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("disconnect_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LinkOff,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_disconnect),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                } else {
                    Button(
                        onClick = onConnectClick,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalBlue,
                            contentColor = PureWhite,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("connect_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bluetooth,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_connect),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onHandshakeClick,
                    enabled = isConnected,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = BrightAzure,
                        contentColor = PureWhite,
                        disabledContainerColor = SkyBlueSoft,
                        disabledContentColor = SlateBlueText.copy(alpha = 0.5f),
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("handshake_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Handshake,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.action_handshake),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "84-05 / 84-00",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectionStatusChip(
    status: ConnectionStatus,
    onHeader: Boolean,
) {
    val (bgColor, textColor, icon, labelRes) = when (status) {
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
            if (onHeader) PureWhite.copy(alpha = 0.16f) else DisconnectedSlateBg,
            if (onHeader) PureWhite else DisconnectedSlate,
            Icons.Outlined.BluetoothDisabled,
            R.string.status_disconnected,
        )
    }

    val animatedBg by animateColorAsState(targetValue = bgColor, animationSpec = spring(), label = "status_bg")

    Surface(
        shape = CircleShape,
        color = animatedBg,
        border = if (!onHeader) BorderStroke(1.dp, textColor.copy(alpha = 0.25f)) else null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = textColor,
            )
        }
    }
}

@Composable
private fun PlaybackAndAudioCard(
    enabled: Boolean,
    onCommandClick: (ByteArray, String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, SkyBlueBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SectionHeader(
                icon = Icons.Rounded.GraphicEq,
                title = stringResource(R.string.section_playback),
            )

            // Transport controls: Prev / Play-Pause / Next
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RemoteCommandButton(
                    title = stringResource(R.string.action_prev_track),
                    hexCode = "80-06",
                    icon = Icons.Rounded.SkipPrevious,
                    enabled = enabled,
                    primary = false,
                    onClick = { onCommandClick(Z407BleController.CMD_PREV_TRACK, "PREV_TRACK") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("prev_button"),
                )

                RemoteCommandButton(
                    title = stringResource(R.string.action_play_pause),
                    hexCode = "80-04",
                    icon = Icons.Rounded.PlayArrow,
                    enabled = enabled,
                    primary = true,
                    onClick = { onCommandClick(Z407BleController.CMD_PLAY_PAUSE, "PLAY_PAUSE") },
                    modifier = Modifier
                        .weight(1.35f)
                        .testTag("play_pause_button"),
                )

                RemoteCommandButton(
                    title = stringResource(R.string.action_next_track),
                    hexCode = "80-05",
                    icon = Icons.Rounded.SkipNext,
                    enabled = enabled,
                    primary = false,
                    onClick = { onCommandClick(Z407BleController.CMD_NEXT_TRACK, "NEXT_TRACK") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("next_button"),
                )
            }

            HorizontalDivider(color = SkyBlueBorder.copy(alpha = 0.7f))

            // Volume & Bass rockers side by side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RockerControlBox(
                    title = stringResource(R.string.label_volume),
                    upLabel = "Vol +",
                    upHex = "80-02",
                    downLabel = "Vol -",
                    downHex = "80-03",
                    upIcon = Icons.AutoMirrored.Rounded.VolumeUp,
                    downIcon = Icons.AutoMirrored.Rounded.VolumeDown,
                    enabled = enabled,
                    onUpClick = { onCommandClick(Z407BleController.CMD_VOL_UP, "VOL_UP") },
                    onDownClick = { onCommandClick(Z407BleController.CMD_VOL_DOWN, "VOL_DOWN") },
                    upTestTag = "vol_up_button",
                    downTestTag = "vol_down_button",
                    modifier = Modifier.weight(1f),
                )

                RockerControlBox(
                    title = stringResource(R.string.label_bass),
                    upLabel = "Bass +",
                    upHex = "80-00",
                    downLabel = "Bass -",
                    downHex = "80-01",
                    upIcon = Icons.Rounded.Speaker,
                    downIcon = Icons.Rounded.Speaker,
                    enabled = enabled,
                    onUpClick = { onCommandClick(Z407BleController.CMD_BASS_UP, "BASS_UP") },
                    onDownClick = { onCommandClick(Z407BleController.CMD_BASS_DOWN, "BASS_DOWN") },
                    upTestTag = "bass_up_button",
                    downTestTag = "bass_down_button",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun RemoteCommandButton(
    title: String,
    hexCode: String,
    icon: ImageVector,
    enabled: Boolean,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        colors = if (primary) {
            ButtonDefaults.buttonColors(
                containerColor = RoyalBlue,
                contentColor = PureWhite,
                disabledContainerColor = SkyBlueSoft,
                disabledContentColor = SlateBlueText.copy(alpha = 0.5f),
            )
        } else {
            ButtonDefaults.buttonColors(
                containerColor = SkyBlueSoft,
                contentColor = DeepBlue,
                disabledContainerColor = SkyBlueCard,
                disabledContentColor = SlateBlueText.copy(alpha = 0.45f),
            )
        },
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
        modifier = modifier.minimumInteractiveComponentSize(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                modifier = Modifier.size(if (primary) 26.dp else 22.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = hexCode,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = if (primary) PureWhite.copy(alpha = 0.85f) else SlateBlueText,
                )
            }
        }
    }
}

@Composable
private fun RockerControlBox(
    title: String,
    upLabel: String,
    upHex: String,
    downLabel: String,
    downHex: String,
    upIcon: ImageVector,
    downIcon: ImageVector,
    enabled: Boolean,
    onUpClick: () -> Unit,
    onDownClick: () -> Unit,
    upTestTag: String,
    downTestTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = SkyBlueCard,
        border = BorderStroke(1.dp, SkyBlueBorder),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = NavyText,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onDownClick,
                    enabled = enabled,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PureWhite,
                        contentColor = RoyalBlue,
                        disabledContainerColor = PureWhite.copy(alpha = 0.6f),
                        disabledContentColor = SlateBlueText.copy(alpha = 0.45f),
                    ),
                    border = BorderStroke(1.dp, if (enabled) SkyBlueBorder else SkyBlueBorder.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag(downTestTag),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = downIcon,
                            contentDescription = downLabel,
                            modifier = Modifier.size(18.dp),
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = downLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = downHex,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }

                Button(
                    onClick = onUpClick,
                    enabled = enabled,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalBlue,
                        contentColor = PureWhite,
                        disabledContainerColor = SkyBlueSoft,
                        disabledContentColor = SlateBlueText.copy(alpha = 0.45f),
                    ),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag(upTestTag),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = upIcon,
                            contentDescription = upLabel,
                            modifier = Modifier.size(18.dp),
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = upLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = upHex,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InputSourceCard(
    enabled: Boolean,
    selectedInput: InputSource?,
    onInputSelect: (ByteArray, String, InputSource) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, SkyBlueBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionHeader(
                icon = Icons.Rounded.SettingsInputComponent,
                title = stringResource(R.string.section_input_source),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                InputOptionButton(
                    label = stringResource(R.string.input_bt),
                    hexCode = "81-01",
                    icon = if (selectedInput == InputSource.BLUETOOTH) Icons.Rounded.Bluetooth else Icons.Outlined.Bluetooth,
                    selected = selectedInput == InputSource.BLUETOOTH,
                    enabled = enabled,
                    onClick = {
                        onInputSelect(Z407BleController.CMD_INPUT_BT, "INPUT_BT", InputSource.BLUETOOTH)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_bt_button"),
                )

                InputOptionButton(
                    label = stringResource(R.string.input_usb),
                    hexCode = "81-02",
                    icon = if (selectedInput == InputSource.USB) Icons.Rounded.Usb else Icons.Outlined.Usb,
                    selected = selectedInput == InputSource.USB,
                    enabled = enabled,
                    onClick = {
                        onInputSelect(Z407BleController.CMD_INPUT_USB, "INPUT_USB", InputSource.USB)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_usb_button"),
                )

                InputOptionButton(
                    label = stringResource(R.string.input_aux),
                    hexCode = "81-03",
                    icon = if (selectedInput == InputSource.AUX) Icons.Rounded.Cable else Icons.Outlined.Cable,
                    selected = selectedInput == InputSource.AUX,
                    enabled = enabled,
                    onClick = {
                        onInputSelect(Z407BleController.CMD_INPUT_AUX, "INPUT_AUX", InputSource.AUX)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_aux_button"),
                )
            }
        }
    }
}

@Composable
private fun InputOptionButton(
    label: String,
    hexCode: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            !enabled && selected -> RoyalBlue.copy(alpha = 0.35f)
            !enabled -> SkyBlueCard
            selected -> RoyalBlue
            else -> SkyBlueSoft
        },
        animationSpec = spring(),
        label = "input_bg",
    )
    val contentColor = when {
        !enabled -> SlateBlueText.copy(alpha = 0.5f)
        selected -> PureWhite
        else -> DeepBlue
    }

    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = bgColor,
            contentColor = contentColor,
            disabledContainerColor = bgColor,
            disabledContentColor = contentColor,
        ),
        border = if (!selected) BorderStroke(1.dp, SkyBlueBorder) else null,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
        modifier = modifier.minimumInteractiveComponentSize(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = hexCode,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = contentColor.copy(alpha = 0.85f),
                )
            }
        }
    }
}

@Composable
private fun SystemTonesCard(
    enabled: Boolean,
    onToneClick: (ByteArray, String) -> Unit,
    onDangerousCommandClick: (ByteArray, String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, SkyBlueBorder),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Surface(
                onClick = { expanded = !expanded },
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("toggle_system_tones"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SectionHeader(
                        icon = Icons.Rounded.MusicNote,
                        title = stringResource(R.string.section_system_tones),
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = RoyalBlue,
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SmallHexButton(
                            label = stringResource(R.string.action_tone_1),
                            hex = "85-01",
                            enabled = enabled,
                            onClick = { onToneClick(Z407BleController.CMD_TONE_1, "TONE_1") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tone_1_button"),
                        )
                        SmallHexButton(
                            label = stringResource(R.string.action_tone_2),
                            hex = "85-02",
                            enabled = enabled,
                            onClick = { onToneClick(Z407BleController.CMD_TONE_2, "TONE_2") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tone_2_button"),
                        )
                        SmallHexButton(
                            label = stringResource(R.string.action_tone_3),
                            hex = "85-03",
                            enabled = enabled,
                            onClick = { onToneClick(Z407BleController.CMD_TONE_3, "TONE_3") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tone_3_button"),
                        )
                        SmallHexButton(
                            label = stringResource(R.string.action_tone_0),
                            hex = "85-00",
                            enabled = enabled,
                            onClick = { onToneClick(Z407BleController.CMD_UNKNOWN_1, "TONE_0") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tone_0_button"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                onDangerousCommandClick(Z407BleController.CMD_PAIRING, "PAIRING")
                            },
                            enabled = enabled,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("pairing_button"),
                        ) {
                            Text(
                                text = "${stringResource(R.string.action_pairing)} (82-00)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (enabled) RoyalBlue else SlateBlueText.copy(alpha = 0.5f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                onDangerousCommandClick(Z407BleController.CMD_FACTORY_RESET, "FACTORY_RESET")
                            },
                            enabled = enabled,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertRed),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("factory_reset_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${stringResource(R.string.action_factory_reset)} (83-00)",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallHexButton(
    label: String,
    hex: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = SkyBlueSoft,
            contentColor = DeepBlue,
            disabledContainerColor = SkyBlueCard,
            disabledContentColor = SlateBlueText.copy(alpha = 0.45f),
        ),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
        modifier = modifier.minimumInteractiveComponentSize(),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = hex,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                )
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
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, SkyBlueBorder),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SectionHeader(
                    icon = Icons.Rounded.Terminal,
                    title = stringResource(R.string.section_ble_log),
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
                    .heightIn(min = 160.dp, max = 250.dp)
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
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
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
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = entry.timestamp,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        color = SlateBlueText,
                                    )
                                }
                                Text(
                                    text = entry.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = msgColor,
                                    fontWeight = if (entry.type == LogEntryType.RX) FontWeight.SemiBold else FontWeight.Normal,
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
private fun SectionHeader(
    icon: ImageVector,
    title: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = SkyBlueSoft,
            modifier = Modifier.size(32.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = RoyalBlue,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = NavyText,
        )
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
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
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
                }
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
