package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import com.example.ui.theme.DarkerBubbleBlue
import com.example.ui.theme.DeepBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NavyText
import com.example.ui.theme.PastelCurtainCenter
import com.example.ui.theme.PastelCurtainLeft
import com.example.ui.theme.PastelCurtainRight
import com.example.ui.theme.PastelCurtainStroke
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueBorder
import com.example.ui.theme.SkyBlueCard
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

/**
 * Custom crescent-draped curtain shape hanging from the top edge with a smooth downward arc.
 */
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
            shadowElevation = 3.dp,
            modifier = Modifier
                .weight(1f)
                .height(78.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 8.dp, end = 8.dp, top = 7.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(R.string.label_last_response),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    color = SlateBlueText,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = uiState.lastResponseHex.ifEmpty { stringResource(R.string.no_response_yet) },
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (uiState.lastResponseHex.isNotEmpty()) RoyalBlue else SlateBlueText,
                    maxLines = 1,
                )
                if (uiState.lastResponseDescription.isNotEmpty()) {
                    Text(
                        text = uiState.lastResponseDescription,
                        fontSize = 9.sp,
                        color = DeepBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Center Curtain: Handshake
        Surface(
            shape = CrescentCurtainShape,
            color = if (isConnected) PastelCurtainCenter else PastelCurtainCenter.copy(alpha = 0.72f),
            border = BorderStroke(
                width = 1.2.dp,
                color = if (isConnected) RoyalBlue.copy(alpha = 0.45f) else PastelCurtainStroke,
            ),
            shadowElevation = if (isConnected) 5.dp else 2.dp,
            modifier = Modifier
                .weight(1.06f)
                .height(86.dp)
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
                    .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Handshake,
                    contentDescription = stringResource(R.string.action_handshake),
                    tint = if (isConnected) RoyalBlue else SlateBlueText.copy(alpha = 0.55f),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.action_handshake),
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 12.sp,
                    color = if (isConnected) DeepBlue else SlateBlueText.copy(alpha = 0.65f),
                    maxLines = 1,
                )
                Text(
                    text = stringResource(R.string.handshake_codes),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    color = SlateBlueText,
                    maxLines = 1,
                )
            }
        }

        // Right Curtain: MAC + current MAC underneath
        Surface(
            shape = CrescentCurtainShape,
            color = PastelCurtainRight,
            border = BorderStroke(1.dp, PastelCurtainStroke),
            shadowElevation = 3.dp,
            modifier = Modifier
                .weight(1f)
                .height(78.dp)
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
                    .padding(start = 6.dp, end = 6.dp, top = 7.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = stringResource(R.string.label_mac_address),
                        fontSize = 9.sp,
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
                    fontSize = 9.5.sp,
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
 * - Left: USB (81-03)
 * - Center: Bluetooth (81-01) with smaller darker-blue Pairing (82-00) bubble inset on its left
 * - Right: AUX (81-02)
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
                .weight(0.95f)
                .height(84.dp)
                .onGloballyPositioned { usbCenter = it.boundsInRoot().center }
                .testTag("input_usb_button"),
        )

        // Center Large Bubble: Bluetooth (81-01) + nested darker-blue Pair (82-00) on left
        Box(
            modifier = Modifier
                .weight(1.55f)
                .height(92.dp),
            contentAlignment = Alignment.Center,
        ) {
            val btSelected = selectedInput == InputSource.BLUETOOTH
            val btBg = when {
                !enabled && btSelected -> RoyalBlue.copy(alpha = 0.45f)
                !enabled -> SkyBlueSoft
                btSelected -> RoyalBlue
                else -> BrightAzure.copy(alpha = 0.14f)
            }
            val btContent = when {
                !enabled -> SlateBlueText.copy(alpha = 0.5f)
                btSelected -> PureWhite
                else -> DeepBlue
            }

            // Main Bluetooth Bubble
            Surface(
                shape = CircleShape,
                color = btBg,
                border = BorderStroke(
                    width = if (btSelected) 2.dp else 1.5.dp,
                    color = if (enabled) RoyalBlue.copy(alpha = 0.6f) else SkyBlueBorder,
                ),
                shadowElevation = if (btSelected) 6.dp else 3.dp,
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
                        .padding(start = 48.dp, end = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bluetooth,
                        contentDescription = stringResource(R.string.input_bt),
                        tint = btContent,
                        modifier = Modifier.size(26.dp),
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
                        fontSize = 10.sp,
                        color = btContent.copy(alpha = 0.85f),
                    )
                }
            }

            // Nested Smaller Darker-Blue Pairing Bubble tucked into the left of Bluetooth bubble
            Surface(
                shape = CircleShape,
                color = if (enabled) DarkerBubbleBlue else DarkerBubbleBlue.copy(alpha = 0.42f),
                border = BorderStroke(2.dp, PureWhite),
                shadowElevation = if (enabled) 5.dp else 1.dp,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
                    .size(54.dp)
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
                        imageVector = Icons.Rounded.BluetoothSearching,
                        contentDescription = stringResource(R.string.action_pairing),
                        tint = PureWhite,
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        text = stringResource(R.string.action_pairing),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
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
                .weight(0.95f)
                .height(84.dp)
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
    val bgColor = when {
        !enabled && selected -> RoyalBlue.copy(alpha = 0.45f)
        !enabled -> SkyBlueSoft
        selected -> RoyalBlue
        else -> PureWhite
    }
    val contentColor = when {
        !enabled -> SlateBlueText.copy(alpha = 0.5f)
        selected -> PureWhite
        else -> DeepBlue
    }

    Surface(
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.5.dp,
            color = if (selected) RoyalBlue else SkyBlueBorder,
        ),
        shadowElevation = if (selected) 5.dp else 2.dp,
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
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
            )
            Text(
                text = hexCode,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                color = contentColor.copy(alpha = 0.82f),
            )
        }
    }
}

/**
 * Vertical stepped slider for Bass (0..15) and Volume (0..32).
 * Fires N sequential UP/DOWN BLE commands equal to the step delta on drag release or tap.
 */
@Composable
fun VerticalSteppedSlider(
    title: String,
    currentStep: Int,
    maxSteps: Int,
    enabled: Boolean,
    accentIcon: ImageVector,
    onStepCommitted: (targetStep: Int, centerOffset: Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    var previewStep by remember(currentStep) { mutableFloatStateOf(currentStep.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }
    var sliderCenter by remember { mutableStateOf(Offset.Zero) }

    val displayedStep = if (isDragging) previewStep.roundToInt().coerceIn(0, maxSteps) else currentStep

    Surface(
        modifier = modifier
            .width(56.dp)
            .height(216.dp),
        shape = RoundedCornerShape(24.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, SkyBlueBorder),
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) RoyalBlue else SlateBlueText.copy(alpha = 0.5f),
                letterSpacing = 0.5.sp,
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .onGloballyPositioned { sliderCenter = it.boundsInRoot().center }
                    .pointerInput(enabled, maxSteps, currentStep) {
                        if (!enabled) return@pointerInput
                        detectTapGestures { offset ->
                            val ratio = (1f - (offset.y / size.height.toFloat())).coerceIn(0f, 1f)
                            val target = (ratio * maxSteps).roundToInt().coerceIn(0, maxSteps)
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
                                previewStep = ratio * maxSteps
                            },
                            onVerticalDrag = { change, _ ->
                                change.consume()
                                val ratio = (1f - (change.position.y / size.height.toFloat())).coerceIn(0f, 1f)
                                previewStep = ratio * maxSteps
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
                        color = SkyBlueSoft,
                        topLeft = Offset(trackLeft, topPad),
                        size = Size(trackWidth, usableHeight),
                        cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f),
                    )

                    // Tick marks showing divisions
                    val tickCount = if (maxSteps <= 15) maxSteps else 16
                    for (i in 0..tickCount) {
                        val y = topPad + usableHeight * (1f - i.toFloat() / tickCount.toFloat())
                        drawLine(
                            color = SkyBlueBorder,
                            start = Offset(trackLeft - 5.dp.toPx(), y),
                            end = Offset(trackLeft - 1.5.dp.toPx(), y),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }

                    // Active fill bar
                    val fillHeight = usableHeight * fraction
                    val fillTop = topPad + (usableHeight - fillHeight)
                    if (fillHeight > 0f) {
                        drawRoundRect(
                            color = if (enabled) RoyalBlue else SlateBlueText.copy(alpha = 0.35f),
                            topLeft = Offset(trackLeft, fillTop),
                            size = Size(trackWidth, fillHeight),
                            cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f),
                        )
                    }

                    // Thumb circle
                    val thumbY = topPad + usableHeight * (1f - fraction)
                    val thumbRadius = 10.dp.toPx()
                    drawCircle(
                        color = PureWhite,
                        radius = thumbRadius,
                        center = Offset(size.width / 2f, thumbY),
                    )
                    drawCircle(
                        color = if (enabled) RoyalBlue else SlateBlueText.copy(alpha = 0.5f),
                        radius = thumbRadius,
                        center = Offset(size.width / 2f, thumbY),
                        style = Stroke(width = 2.5.dp.toPx()),
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = accentIcon,
                    contentDescription = null,
                    tint = if (enabled) RoyalBlue else SlateBlueText.copy(alpha = 0.45f),
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = "$displayedStep/$maxSteps",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = NavyText,
                )
            }
        }
    }
}

/**
 * Center Media Box between the two vertical sliders:
 * - Upper-center dome connected from below: Play / Pause (80-04)
 * - Lower rectangle with Prev (80-06) and Next (80-05) sweeping inward from the sides like slides.
 */
@Composable
fun CenterSlideMediaBox(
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
        modifier = modifier.height(216.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Architectural slide-ramp connector background painted in Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Lower rectangular dock path with curved side slide ramps rising to meet Play/Pause hub
            val dockTop = h * 0.46f
            val dockBottom = h * 0.90f
            val path = Path().apply {
                moveTo(w * 0.04f, h * 0.24f)
                // Left slide curve sweeping down into lower dock
                cubicTo(
                    w * 0.14f, h * 0.50f,
                    w * 0.26f, dockTop,
                    w * 0.38f, dockTop,
                )
                // Connect smoothly across center hub
                lineTo(w * 0.62f, dockTop)
                // Right slide curve rising to right rim
                cubicTo(
                    w * 0.74f, dockTop,
                    w * 0.86f, h * 0.50f,
                    w * 0.96f, h * 0.24f,
                )
                lineTo(w * 0.96f, dockBottom - 20.dp.toPx())
                quadraticTo(w * 0.96f, dockBottom, w * 0.84f, dockBottom)
                lineTo(w * 0.16f, dockBottom)
                quadraticTo(w * 0.04f, dockBottom, w * 0.04f, dockBottom - 20.dp.toPx())
                close()
            }

            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    colors = listOf(SkyBlueSoft, SkyBlueCard),
                ),
            )
            drawPath(
                path = path,
                color = SkyBlueBorder,
                style = Stroke(width = 1.5.dp.toPx()),
            )

            // Center vertical bridge connecting lower rectangle up into Play/Pause dome
            val bridgeW = 46.dp.toPx()
            drawRoundRect(
                color = if (enabled) RoyalBlue.copy(alpha = 0.14f) else SkyBlueBorder.copy(alpha = 0.4f),
                topLeft = Offset((w - bridgeW) / 2f, h * 0.30f),
                size = Size(bridgeW, dockTop - h * 0.22f),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
            )

            // Decorative slide guide lines from Prev & Next inward toward center dock
            drawLine(
                color = if (enabled) BrightAzure.copy(alpha = 0.35f) else SkyBlueBorder,
                start = Offset(w * 0.14f, h * 0.48f),
                end = Offset(w * 0.44f, h * 0.78f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = if (enabled) BrightAzure.copy(alpha = 0.35f) else SkyBlueBorder,
                start = Offset(w * 0.86f, h * 0.48f),
                end = Offset(w * 0.56f, h * 0.78f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // Upper-Center Play / Pause Hub connected from below
        Surface(
            shape = CircleShape,
            color = if (enabled) RoyalBlue else SkyBlueSoft,
            border = BorderStroke(2.5.dp, PureWhite),
            shadowElevation = if (enabled) 7.dp else 2.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp)
                .size(76.dp)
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
                    tint = if (enabled) PureWhite else SlateBlueText.copy(alpha = 0.5f),
                    modifier = Modifier.size(32.dp),
                )
                Text(
                    text = "80-04",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    color = if (enabled) PureWhite.copy(alpha = 0.88f) else SlateBlueText.copy(alpha = 0.5f),
                )
            }
        }

        // Bottom Slide-in Prev & Next Wings inside the connected rectangle
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, bottom = 26.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left Slide-Wing: Prev (80-06)
            Surface(
                shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 16.dp, topEnd = 10.dp, bottomEnd = 22.dp),
                color = if (enabled) PureWhite else PureWhite.copy(alpha = 0.65f),
                border = BorderStroke(1.2.dp, if (enabled) RoyalBlue.copy(alpha = 0.45f) else SkyBlueBorder),
                shadowElevation = if (enabled) 3.dp else 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp)
                    .padding(end = 6.dp)
                    .onGloballyPositioned { prevCenter = it.boundsInRoot().center }
                    .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 16.dp, topEnd = 10.dp, bottomEnd = 22.dp))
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
                        tint = if (enabled) DeepBlue else SlateBlueText.copy(alpha = 0.45f),
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = stringResource(R.string.action_prev_track),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (enabled) NavyText else SlateBlueText.copy(alpha = 0.5f),
                    )
                    Text(
                        text = "80-06",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 8.5.sp,
                        color = SlateBlueText,
                    )
                }
            }

            // Right Slide-Wing: Next (80-05)
            Surface(
                shape = RoundedCornerShape(topStart = 10.dp, bottomStart = 22.dp, topEnd = 20.dp, bottomEnd = 16.dp),
                color = if (enabled) PureWhite else PureWhite.copy(alpha = 0.65f),
                border = BorderStroke(1.2.dp, if (enabled) RoyalBlue.copy(alpha = 0.45f) else SkyBlueBorder),
                shadowElevation = if (enabled) 3.dp else 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp)
                    .padding(start = 6.dp)
                    .onGloballyPositioned { nextCenter = it.boundsInRoot().center }
                    .clip(RoundedCornerShape(topStart = 10.dp, bottomStart = 22.dp, topEnd = 20.dp, bottomEnd = 16.dp))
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
                        tint = if (enabled) DeepBlue else SlateBlueText.copy(alpha = 0.45f),
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = stringResource(R.string.action_next_track),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (enabled) NavyText else SlateBlueText.copy(alpha = 0.5f),
                    )
                    Text(
                        text = "80-05",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 8.5.sp,
                        color = SlateBlueText,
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
