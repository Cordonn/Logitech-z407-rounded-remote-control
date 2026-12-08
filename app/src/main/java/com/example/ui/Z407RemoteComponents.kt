package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BrightAzure
import com.example.ui.theme.ConnectedGreen
import com.example.ui.theme.ConnectedGreenBright
import com.example.ui.theme.ConnectingAmber
import com.example.ui.theme.DarkerBubbleBlue
import com.example.ui.theme.DeepBlue
import com.example.ui.theme.IceBackground
import com.example.ui.theme.InactiveBorder
import com.example.ui.theme.InactiveContent
import com.example.ui.theme.InactiveSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyText
import com.example.ui.theme.PastelCurtainCenter
import com.example.ui.theme.PastelCurtainLeft
import com.example.ui.theme.PastelCurtainRight
import com.example.ui.theme.PastelCurtainStroke
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueBorder
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.SlateBlueText
import com.example.z407remote.Z407BleController
import kotlin.math.roundToInt

data class FloatingCommandEffect(
    val id: Long,
    val icon: ImageVector,
    val startCenter: Offset,
    val tint: Color = RoyalBlue,
)

private val CrescentCurtainShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val arcStartY = h * 0.72f
    moveTo(0f, 0f)
    lineTo(w, 0f)
    lineTo(w, arcStartY)
    quadraticTo(w * 0.5f, h * 1.12f, 0f, arcStartY)
    close()
}

/**
 * Large slide switch in the top bar for Connect / Disconnect.
 * When active/connected, displays the Bluetooth icon alongside small Up/Down arrows.
 */
@Composable
fun ConnectionSlideSwitch(
    status: ConnectionStatus,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isConnected = status == ConnectionStatus.CONNECTED
    val isConnecting = status == ConnectionStatus.CONNECTING
    val targetFraction = if (isConnected || isConnecting) 1f else 0f

    var dragFraction by remember { mutableFloatStateOf(targetFraction) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(targetFraction) {
        if (!isDragging) {
            dragFraction = targetFraction
        }
    }

    val animatedFraction by animateFloatAsState(
        targetValue = if (isDragging) dragFraction else targetFraction,
        animationSpec = spring(),
        label = "slide_switch_pos",
    )

    val trackColor by animateColorAsState(
        targetValue = when (status) {
            ConnectionStatus.CONNECTED -> ConnectedGreenBright
            ConnectionStatus.CONNECTING -> ConnectingAmber
            ConnectionStatus.DISCONNECTED -> PureWhite.copy(alpha = 0.20f)
        },
        animationSpec = spring(),
        label = "slide_switch_track",
    )

    val switchWidth = 148.dp
    val switchHeight = 46.dp
    val thumbSize = 38.dp
    val padding = 4.dp

    Surface(
        shape = RoundedCornerShape(23.dp),
        color = trackColor,
        border = BorderStroke(1.2.dp, PureWhite.copy(alpha = 0.65f)),
        shadowElevation = 3.dp,
        modifier = modifier
            .width(switchWidth)
            .height(switchHeight)
            .clip(RoundedCornerShape(23.dp))
            .pointerInput(status) {
                detectTapGestures {
                    if (status == ConnectionStatus.DISCONNECTED) {
                        onConnect()
                    } else {
                        onDisconnect()
                    }
                }
            }
            .pointerInput(status) {
                val maxTravelPx = (size.width - thumbSize.toPx() - padding.toPx() * 2).coerceAtLeast(1f)
                detectHorizontalDragGestures(
                    onDragStart = {
                        isDragging = true
                        dragFraction = targetFraction
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragFraction = (dragFraction + dragAmount / maxTravelPx).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        val slideRight = dragFraction >= 0.5f
                        isDragging = false
                        if (slideRight && status == ConnectionStatus.DISCONNECTED) {
                            onConnect()
                        } else if (!slideRight && status != ConnectionStatus.DISCONNECTED) {
                            onDisconnect()
                        }
                    },
                    onDragCancel = {
                        isDragging = false
                        dragFraction = targetFraction
                    },
                )
            }
            .testTag(if (status == ConnectionStatus.DISCONNECTED) "connect_button" else "disconnect_button"),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            val maxOffsetPx = with(LocalDensity.current) { (maxWidth - thumbSize).toPx().coerceAtLeast(0f) }

            // Status label inside track
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = if (animatedFraction > 0.5f) 10.dp else 44.dp,
                        end = if (animatedFraction > 0.5f) 44.dp else 10.dp,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = when (status) {
                        ConnectionStatus.CONNECTED -> stringResource(R.string.status_connected)
                        ConnectionStatus.CONNECTING -> stringResource(R.string.status_connecting)
                        ConnectionStatus.DISCONNECTED -> stringResource(R.string.action_connect)
                    },
                    color = PureWhite,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }

            // Sliding Thumb
            Surface(
                shape = CircleShape,
                color = PureWhite,
                shadowElevation = 3.dp,
                modifier = Modifier
                    .offset { IntOffset((maxOffsetPx * animatedFraction).roundToInt(), 0) }
                    .size(thumbSize)
                    .align(Alignment.CenterStart),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isConnected) {
                        // Connected: Bluetooth + small Up/Down arrows icon next to it
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bluetooth,
                                contentDescription = stringResource(R.string.status_connected),
                                tint = ConnectedGreen,
                                modifier = Modifier.size(16.dp),
                            )
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = null,
                                tint = ConnectedGreen,
                                modifier = Modifier
                                    .offset(x = (-2).dp)
                                    .size(13.dp),
                            )
                        }
                    } else if (isConnecting) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.BluetoothSearching,
                            contentDescription = stringResource(R.string.status_connecting),
                            tint = ConnectingAmber,
                            modifier = Modifier.size(19.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Bluetooth,
                            contentDescription = stringResource(R.string.action_connect),
                            tint = RoyalBlue,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PastelCurtainsHeader(
    uiState: Z407UiState,
    isConnected: Boolean,
    onEditMacClick: () -> Unit,
    onHandshakeClick: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    var handshakeCenter by remember { mutableStateOf(Offset.Zero) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        // Left Curtain: Last Response
        Surface(
            shape = CrescentCurtainShape,
            color = PastelCurtainLeft,
            border = BorderStroke(1.dp, PastelCurtainStroke),
            shadowElevation = 2.dp,
            modifier = Modifier
                .weight(1f)
                .height(74.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(R.string.label_last_response),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    color = SlateBlueText,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = uiState.lastResponseHex.ifEmpty { stringResource(R.string.no_response_yet) },
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (uiState.lastResponseHex.isNotEmpty()) RoyalBlue else SlateBlueText,
                    maxLines = 1,
                )
                if (uiState.lastResponseDescription.isNotEmpty()) {
                    Text(
                        text = uiState.lastResponseDescription,
                        fontSize = 8.5.sp,
                        color = DeepBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Center Curtain: Handshake (harmonized with background when inactive)
        Surface(
            shape = CrescentCurtainShape,
            color = if (isConnected) PastelCurtainCenter else InactiveSurface,
            border = BorderStroke(
                width = 1.2.dp,
                color = if (isConnected) RoyalBlue.copy(alpha = 0.45f) else InactiveBorder,
            ),
            shadowElevation = if (isConnected) 4.dp else 1.dp,
            modifier = Modifier
                .weight(1.06f)
                .height(82.dp)
                .onGloballyPositioned { coords ->
                    handshakeCenter = coords.boundsInRoot().center
                }
                .clip(CrescentCurtainShape)
                .clickable(
                    enabled = isConnected,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = RoyalBlue),
                    onClick = { onHandshakeClick(handshakeCenter) },
                )
                .testTag("handshake_button"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Handshake,
                    contentDescription = stringResource(R.string.action_handshake),
                    tint = if (isConnected) RoyalBlue else InactiveContent,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.action_handshake),
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 11.5.sp,
                    color = if (isConnected) DeepBlue else InactiveContent,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(R.string.handshake_codes),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 8.5.sp,
                    color = if (isConnected) SlateBlueText else InactiveContent,
                    maxLines = 1,
                )
            }
        }

        // Right Curtain: MAC + current MAC underneath
        Surface(
            shape = CrescentCurtainShape,
            color = PastelCurtainRight,
            border = BorderStroke(1.dp, PastelCurtainStroke),
            shadowElevation = 2.dp,
            modifier = Modifier
                .weight(1f)
                .height(74.dp)
                .clip(CrescentCurtainShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = RoyalBlue),
                    onClick = onEditMacClick,
                )
                .testTag("edit_mac_button"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = stringResource(R.string.label_mac_address),
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        color = SlateBlueText,
                    )
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.action_edit_mac),
                        tint = RoyalBlue,
                        modifier = Modifier.size(10.dp),
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = uiState.macAddress,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 9.sp,
                    color = NavyText,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * 4 large bubble buttons below the curtains:
 * - USB (81-03), Bluetooth (81-01) with nested Pair (82-00) on its left, AUX (81-02).
 * - Whichever mode (USB, Bluetooth, AUX) was pressed last stays green.
 * - Inactive/unselected buttons harmonize softly with the background until connected.
 */
@Composable
fun InputBubblesRow(
    enabled: Boolean,
    selectedInput: InputSource?,
    onInputSelect: (ByteArray, String, InputSource, ImageVector, Offset) -> Unit,
    onPairingClick: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    var usbCenter by remember { mutableStateOf(Offset.Zero) }
    var btCenter by remember { mutableStateOf(Offset.Zero) }
    var pairCenter by remember { mutableStateOf(Offset.Zero) }
    var auxCenter by remember { mutableStateOf(Offset.Zero) }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left Large Bubble: USB (81-03)
        LargeInputBubble(
            label = stringResource(R.string.input_usb),
            hexCode = "81-03",
            icon = Icons.Rounded.Usb,
            selected = selectedInput == InputSource.USB,
            enabled = enabled,
            onClick = {
                onInputSelect(
                    Z407BleController.CMD_INPUT_USB,
                    "INPUT_USB",
                    InputSource.USB,
                    Icons.Rounded.Usb,
                    usbCenter,
                )
            },
            modifier = Modifier
                .weight(0.92f)
                .height(82.dp)
                .onGloballyPositioned { usbCenter = it.boundsInRoot().center }
                .testTag("input_usb_button"),
        )

        // Center Large Bubble: Bluetooth (81-01) + nested darker-blue Pair (82-00) on left
        Box(
            modifier = Modifier
                .weight(1.62f)
                .height(90.dp),
            contentAlignment = Alignment.Center,
        ) {
            val btSelected = selectedInput == InputSource.BLUETOOTH
            val btBg by animateColorAsState(
                targetValue = when {
                    btSelected && enabled -> ConnectedGreen
                    btSelected && !enabled -> ConnectedGreen.copy(alpha = 0.72f)
                    !enabled -> InactiveSurface
                    else -> PureWhite
                },
                animationSpec = spring(),
                label = "bt_bubble_bg",
            )
            val btBorder = when {
                btSelected -> ConnectedGreen
                !enabled -> InactiveBorder
                else -> RoyalBlue.copy(alpha = 0.55f)
            }
            val btContent = when {
                btSelected -> PureWhite
                !enabled -> InactiveContent
                else -> DeepBlue
            }

            // Main Bluetooth Bubble
            Surface(
                shape = CircleShape,
                color = btBg,
                border = BorderStroke(if (btSelected) 2.dp else 1.4.dp, btBorder),
                shadowElevation = if (btSelected || enabled) 4.dp else 0.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { btCenter = it.boundsInRoot().center }
                    .clip(CircleShape)
                    .clickable(
                        enabled = enabled,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = if (btSelected) PureWhite else RoyalBlue),
                        onClick = {
                            onInputSelect(
                                Z407BleController.CMD_INPUT_BT,
                                "INPUT_BT",
                                InputSource.BLUETOOTH,
                                Icons.Rounded.Bluetooth,
                                btCenter,
                            )
                        },
                    )
                    .testTag("input_bt_button"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 56.dp, end = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bluetooth,
                        contentDescription = stringResource(R.string.input_bt),
                        tint = btContent,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = stringResource(R.string.input_bt),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = btContent,
                        maxLines = 1,
                    )
                    Text(
                        text = "81-01",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.5.sp,
                        color = btContent.copy(alpha = 0.85f),
                    )
                }
            }

            // Nested Smaller Darker-Blue Pairing Bubble with Pair + 82-00 code (no confirmation!)
            val pairBg = if (enabled) DarkerBubbleBlue else InactiveSurface
            val pairBorder = if (enabled) PureWhite else InactiveBorder
            val pairTint = if (enabled) PureWhite else InactiveContent
            Surface(
                shape = CircleShape,
                color = pairBg,
                border = BorderStroke(1.8.dp, pairBorder),
                shadowElevation = if (enabled) 5.dp else 0.dp,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 5.dp)
                    .size(58.dp)
                    .onGloballyPositioned { pairCenter = it.boundsInRoot().center }
                    .clip(CircleShape)
                    .clickable(
                        enabled = enabled,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = PureWhite),
                        onClick = { onPairingClick(pairCenter) },
                    )
                    .testTag("pairing_button"),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(2.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.BluetoothSearching,
                        contentDescription = stringResource(R.string.action_pairing),
                        tint = pairTint,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.action_pairing),
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = pairTint,
                        maxLines = 1,
                    )
                    Text(
                        text = "82-00",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 7.sp,
                        color = pairTint.copy(alpha = 0.85f),
                        maxLines = 1,
                    )
                }
            }
        }

        // Right Large Bubble: AUX (81-02)
        LargeInputBubble(
            label = stringResource(R.string.input_aux),
            hexCode = "81-02",
            icon = Icons.Rounded.Cable,
            selected = selectedInput == InputSource.AUX,
            enabled = enabled,
            onClick = {
                onInputSelect(
                    Z407BleController.CMD_INPUT_AUX,
                    "INPUT_AUX",
                    InputSource.AUX,
                    Icons.Rounded.Cable,
                    auxCenter,
                )
            },
            modifier = Modifier
                .weight(0.92f)
                .height(82.dp)
                .onGloballyPositioned { auxCenter = it.boundsInRoot().center }
                .testTag("input_aux_button"),
        )
    }
}

@Composable
private fun LargeInputBubble(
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
            selected && enabled -> ConnectedGreen
            selected && !enabled -> ConnectedGreen.copy(alpha = 0.72f)
            !enabled -> InactiveSurface
            else -> PureWhite
        },
        animationSpec = spring(),
        label = "input_bubble_bg",
    )
    val borderColor = when {
        selected -> ConnectedGreen
        !enabled -> InactiveBorder
        else -> SkyBlueBorder
    }
    val contentColor = when {
        selected -> PureWhite
        !enabled -> InactiveContent
        else -> DeepBlue
    }

    Surface(
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(if (selected) 2.dp else 1.4.dp, borderColor),
        shadowElevation = if (selected || enabled) 3.dp else 0.dp,
        modifier = modifier
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = if (selected) PureWhite else RoyalBlue),
                onClick = onClick,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = contentColor,
                maxLines = 1,
            )
            Text(
                text = hexCode,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.5.sp,
                color = contentColor.copy(alpha = 0.85f),
            )
        }
    }
}

/**
 * 2x taller vertical stepped slider (0..100) with a large '+' button at top and large '-' button at bottom,
 * triggering vibration on every single step moved.
 */
@Composable
fun TallSteppedSliderColumn(
    title: String,
    currentStep: Int,
    maxSteps: Int,
    enabled: Boolean,
    plusDescription: String,
    minusDescription: String,
    plusTestTag: String,
    minusTestTag: String,
    onStepVibrate: () -> Unit,
    onStepButtonClick: (delta: Int, icon: ImageVector, centerOffset: Offset) -> Unit,
    onStepCommitted: (targetStep: Int, centerOffset: Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    var previewStep by remember(currentStep) { mutableFloatStateOf(currentStep.toFloat()) }
    var lastVibratedStep by remember(currentStep) { mutableIntStateOf(currentStep) }
    var isDragging by remember { mutableStateOf(false) }

    var sliderCenter by remember { mutableStateOf(Offset.Zero) }
    var plusCenter by remember { mutableStateOf(Offset.Zero) }
    var minusCenter by remember { mutableStateOf(Offset.Zero) }

    val displayedStep = if (isDragging) previewStep.roundToInt().coerceIn(0, maxSteps) else currentStep

    Surface(
        modifier = modifier
            .width(64.dp)
            .height(366.dp),
        shape = RoundedCornerShape(30.dp),
        color = if (enabled) PureWhite else InactiveSurface,
        border = BorderStroke(1.dp, if (enabled) SkyBlueBorder else InactiveBorder),
        shadowElevation = if (enabled) 3.dp else 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 6.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Large '+' Button at Top
            Surface(
                shape = CircleShape,
                color = if (enabled) RoyalBlue else InactiveSurface,
                border = BorderStroke(1.dp, if (enabled) RoyalBlue else InactiveBorder),
                shadowElevation = if (enabled) 2.dp else 0.dp,
                modifier = Modifier
                    .size(48.dp)
                    .onGloballyPositioned { plusCenter = it.boundsInRoot().center }
                    .clip(CircleShape)
                    .clickable(
                        enabled = enabled,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = PureWhite),
                        onClick = { onStepButtonClick(+1, Icons.Rounded.Add, plusCenter) },
                    )
                    .testTag(plusTestTag),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = plusDescription,
                        tint = if (enabled) PureWhite else InactiveContent,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            // Title & live percentage/step readout
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = title,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) RoyalBlue else InactiveContent,
                    letterSpacing = 0.5.sp,
                )
                Text(
                    text = "$displayedStep%",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = if (enabled) NavyText else InactiveContent,
                )
            }

            // Tall 100-division Vertical Slider Track
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .onGloballyPositioned { sliderCenter = it.boundsInRoot().center }
                    .pointerInput(enabled, maxSteps, currentStep) {
                        if (!enabled) return@pointerInput
                        detectTapGestures { offset ->
                            val ratio = (1f - (offset.y / size.height.toFloat())).coerceIn(0f, 1f)
                            val target = (ratio * maxSteps).roundToInt().coerceIn(0, maxSteps)
                            if (target != currentStep) {
                                onStepVibrate()
                            }
                            previewStep = target.toFloat()
                            onStepCommitted(target, sliderCenter)
                        }
                    }
                    .pointerInput(enabled, maxSteps) {
                        if (!enabled) return@pointerInput
                        detectVerticalDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                val ratio = (1f - (offset.y / size.height.toFloat())).coerceIn(0f, 1f)
                                val step = (ratio * maxSteps).roundToInt().coerceIn(0, maxSteps)
                                previewStep = ratio * maxSteps
                                lastVibratedStep = step
                            },
                            onVerticalDrag = { change, _ ->
                                change.consume()
                                val ratio = (1f - (change.position.y / size.height.toFloat())).coerceIn(0f, 1f)
                                previewStep = ratio * maxSteps
                                val stepped = previewStep.roundToInt().coerceIn(0, maxSteps)
                                if (stepped != lastVibratedStep) {
                                    lastVibratedStep = stepped
                                    onStepVibrate()
                                }
                            },
                            onDragEnd = {
                                val target = previewStep.roundToInt().coerceIn(0, maxSteps)
                                isDragging = false
                                onStepCommitted(target, sliderCenter)
                            },
                            onDragCancel = {
                                isDragging = false
                                previewStep = currentStep.toFloat()
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                val fraction = (displayedStep.toFloat() / maxSteps.toFloat()).coerceIn(0f, 1f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val trackWidth = 12.dp.toPx()
                    val trackLeft = (size.width - trackWidth) / 2f
                    val topPad = 8.dp.toPx()
                    val bottomPad = 8.dp.toPx()
                    val usableHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                    // Background track
                    drawRoundRect(
                        color = if (enabled) SkyBlueSoft else IceBackground,
                        topLeft = Offset(trackLeft, topPad),
                        size = Size(trackWidth, usableHeight),
                        cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f),
                    )

                    // Tick divisions along the tall track (20 visual ticks representing 100 steps cleanly)
                    val visualTicks = 20
                    for (i in 0..visualTicks) {
                        val y = topPad + usableHeight * (1f - i.toFloat() / visualTicks.toFloat())
                        val isMajor = i % 5 == 0
                        drawLine(
                            color = if (enabled) SkyBlueBorder else InactiveBorder,
                            start = Offset(trackLeft - if (isMajor) 7.dp.toPx() else 4.dp.toPx(), y),
                            end = Offset(trackLeft - 1.5.dp.toPx(), y),
                            strokeWidth = if (isMajor) 1.4.dp.toPx() else 0.9.dp.toPx(),
                        )
                    }

                    // Active fill bar
                    val fillHeight = usableHeight * fraction
                    val fillTop = topPad + (usableHeight - fillHeight)
                    if (fillHeight > 0f) {
                        drawRoundRect(
                            color = if (enabled) RoyalBlue else InactiveContent.copy(alpha = 0.45f),
                            topLeft = Offset(trackLeft, fillTop),
                            size = Size(trackWidth, fillHeight),
                            cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f),
                        )
                    }

                    // Thumb circle
                    val thumbY = topPad + usableHeight * (1f - fraction)
                    val thumbRadius = 11.dp.toPx()
                    drawCircle(
                        color = if (enabled) PureWhite else InactiveSurface,
                        radius = thumbRadius,
                        center = Offset(size.width / 2f, thumbY),
                    )
                    drawCircle(
                        color = if (enabled) RoyalBlue else InactiveContent,
                        radius = thumbRadius,
                        center = Offset(size.width / 2f, thumbY),
                        style = Stroke(width = 2.5.dp.toPx()),
                    )
                }
            }

            // Large '-' Button at Bottom
            Surface(
                shape = CircleShape,
                color = if (enabled) SkyBlueSoft else InactiveSurface,
                border = BorderStroke(1.2.dp, if (enabled) RoyalBlue.copy(alpha = 0.45f) else InactiveBorder),
                shadowElevation = if (enabled) 1.dp else 0.dp,
                modifier = Modifier
                    .size(48.dp)
                    .onGloballyPositioned { minusCenter = it.boundsInRoot().center }
                    .clip(CircleShape)
                    .clickable(
                        enabled = enabled,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = RoyalBlue),
                        onClick = { onStepButtonClick(-1, Icons.Rounded.Remove, minusCenter) },
                    )
                    .testTag(minusTestTag),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = minusDescription,
                        tint = if (enabled) DeepBlue else InactiveContent,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
    }
}

/**
 * Circular Play/Pause hub (larger) with smaller circular Prev & Next buttons hanging from it.
 */
@Composable
fun HangingCircularMediaCluster(
    enabled: Boolean,
    onPlayPauseClick: (Offset) -> Unit,
    onPrevClick: (Offset) -> Unit,
    onNextClick: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    var playCenter by remember { mutableStateOf(Offset.Zero) }
    var prevCenter by remember { mutableStateOf(Offset.Zero) }
    var nextCenter by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(174.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        // Hanging tether curves connecting the smaller Prev & Next circles to the larger Play/Pause circle
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val hubCenter = Offset(w * 0.5f, 44.dp.toPx())
            val prevTarget = Offset(w * 0.24f, h - 30.dp.toPx())
            val nextTarget = Offset(w * 0.76f, h - 30.dp.toPx())

            val tetherColor = if (enabled) BrightAzure.copy(alpha = 0.55f) else InactiveBorder
            val leftPath = Path().apply {
                moveTo(hubCenter.x - 24.dp.toPx(), hubCenter.y + 22.dp.toPx())
                quadraticTo(
                    w * 0.25f,
                    hubCenter.y + 42.dp.toPx(),
                    prevTarget.x,
                    prevTarget.y - 24.dp.toPx(),
                )
            }
            val rightPath = Path().apply {
                moveTo(hubCenter.x + 24.dp.toPx(), hubCenter.y + 22.dp.toPx())
                quadraticTo(
                    w * 0.75f,
                    hubCenter.y + 42.dp.toPx(),
                    nextTarget.x,
                    nextTarget.y - 24.dp.toPx(),
                )
            }

            drawPath(
                path = leftPath,
                color = tetherColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
            )
            drawPath(
                path = rightPath,
                color = tetherColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        // Larger Upper-Center Circle: Play / Pause (80-04)
        Surface(
            shape = CircleShape,
            color = if (enabled) RoyalBlue else InactiveSurface,
            border = BorderStroke(2.5.dp, if (enabled) PureWhite else InactiveBorder),
            shadowElevation = if (enabled) 7.dp else 0.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp)
                .size(86.dp)
                .onGloballyPositioned { playCenter = it.boundsInRoot().center }
                .clip(CircleShape)
                .clickable(
                    enabled = enabled,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = PureWhite),
                    onClick = { onPlayPauseClick(playCenter) },
                )
                .testTag("play_pause_button"),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.action_play_pause),
                    tint = if (enabled) PureWhite else InactiveContent,
                    modifier = Modifier.size(34.dp),
                )
                Text(
                    text = "80-04",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    color = if (enabled) PureWhite.copy(alpha = 0.88f) else InactiveContent,
                )
            }
        }

        // Hanging Left & Right Smaller Circles: Prev (80-06) and Next (80-05)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left Hanging Circle: Prev (80-06)
            Surface(
                shape = CircleShape,
                color = if (enabled) PureWhite else InactiveSurface,
                border = BorderStroke(1.4.dp, if (enabled) RoyalBlue.copy(alpha = 0.55f) else InactiveBorder),
                shadowElevation = if (enabled) 4.dp else 0.dp,
                modifier = Modifier
                    .size(58.dp)
                    .onGloballyPositioned { prevCenter = it.boundsInRoot().center }
                    .clip(CircleShape)
                    .clickable(
                        enabled = enabled,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = RoyalBlue),
                        onClick = { onPrevClick(prevCenter) },
                    )
                    .testTag("prev_button"),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.action_prev_track),
                        tint = if (enabled) DeepBlue else InactiveContent,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "80-06",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 8.sp,
                        color = if (enabled) SlateBlueText else InactiveContent,
                    )
                }
            }

            // Right Hanging Circle: Next (80-05)
            Surface(
                shape = CircleShape,
                color = if (enabled) PureWhite else InactiveSurface,
                border = BorderStroke(1.4.dp, if (enabled) RoyalBlue.copy(alpha = 0.55f) else InactiveBorder),
                shadowElevation = if (enabled) 4.dp else 0.dp,
                modifier = Modifier
                    .size(58.dp)
                    .onGloballyPositioned { nextCenter = it.boundsInRoot().center }
                    .clip(CircleShape)
                    .clickable(
                        enabled = enabled,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = RoyalBlue),
                        onClick = { onNextClick(nextCenter) },
                    )
                    .testTag("next_button"),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.action_next_track),
                        tint = if (enabled) DeepBlue else InactiveContent,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "80-05",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 8.sp,
                        color = if (enabled) SlateBlueText else InactiveContent,
                    )
                }
            }
        }
    }
}

/**
 * Full-screen overlay rendering rising, scaling, fading command icons from each button's center.
 */
@Composable
fun FloatingCommandOverlay(
    effects: List<FloatingCommandEffect>,
    onEffectFinished: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        effects.forEach { effect ->
            FloatingIconParticle(
                effect = effect,
                onFinished = { onEffectFinished(effect.id) },
            )
        }
    }
}

@Composable
private fun FloatingIconParticle(
    effect: FloatingCommandEffect,
    onFinished: () -> Unit,
) {
    val progress = remember(effect.id) { Animatable(0f) }
    val density = LocalDensity.current
    val riseDistancePx = with(density) { 104.dp.toPx() }
    val halfBoxPx = with(density) { 20.dp.toPx() }

    LaunchedEffect(effect.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing),
        )
        onFinished()
    }

    val p = progress.value
    val alpha = (1f - p).coerceIn(0f, 1f)
    val scale = 0.95f + (0.35f * p)
    val yOffset = effect.startCenter.y - halfBoxPx - (riseDistancePx * p)
    val xOffset = effect.startCenter.x - halfBoxPx

    Surface(
        shape = CircleShape,
        color = PureWhite.copy(alpha = alpha * 0.92f),
        border = BorderStroke(1.dp, effect.tint.copy(alpha = alpha * 0.5f)),
        modifier = Modifier
            .offset { IntOffset(xOffset.roundToInt(), yOffset.roundToInt()) }
            .size(40.dp)
            .graphicsLayer {
                this.alpha = alpha
                this.scaleX = scale
                this.scaleY = scale
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = effect.icon,
                contentDescription = null,
                tint = effect.tint,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
