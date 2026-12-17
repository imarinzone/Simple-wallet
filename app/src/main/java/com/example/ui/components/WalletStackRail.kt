package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CardEntity
import com.example.data.StackEntity
import com.example.data.StackPurpose
import com.example.security.HapticsHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

fun stackPurposeIcon(purpose: StackPurpose): ImageVector {
    return when (purpose) {
        StackPurpose.WALLET -> Icons.Default.AccountBalanceWallet
        StackPurpose.WORK -> Icons.Default.Work
        StackPurpose.TRAVEL -> Icons.Default.Flight
        StackPurpose.IDENTITY -> Icons.Default.Badge
        StackPurpose.SHOPPING -> Icons.Default.ShoppingBag
        StackPurpose.TRANSIT -> Icons.Default.DirectionsTransit
        StackPurpose.REWARDS -> Icons.Default.CardGiftcard
    }
}

private fun buildScallopedClockPath(
    cx: Float,
    cy: Float,
    baseR: Float,
    lobes: Int = 8,
    lobeDepthRatio: Float = 0.14f
): Path {
    val path = Path()
    val steps = 180
    val stepAngle = (2.0 * PI) / steps
    var first = true
    for (i in 0..steps) {
        val angle = i * stepAngle
        val r = baseR - (baseR * lobeDepthRatio * (0.5f - 0.5f * cos(lobes * angle).toFloat()))
        val x = cx + r * cos(angle).toFloat()
        val y = cy + r * sin(angle).toFloat()
        if (first) {
            path.moveTo(x, y)
            first = false
        } else {
            path.lineTo(x, y)
        }
    }
    path.close()
    return path
}

/**
 * Integrated "New Stack" pager page shown when swiping past the last stack.
 * Uses the exact same rotating scalloped Pixel '+' badge as the rest of the app;
 * long-pressing the '+' badge plays a scalloped bloom animation and creates a new stack.
 */
@Composable
fun NewStackPlusPage(
    nextStackNumber: Int,
    onCreateStackTriggered: () -> Unit,
    haptics: HapticsHelper? = null,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    val holdProgress = remember { Animatable(0f) }
    val bloomWave = remember { Animatable(0f) }
    var isHolding by remember { mutableStateOf(false) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val sheetSurfaceColor = MaterialTheme.colorScheme.surfaceContainerLow

    val infiniteTransition = rememberInfiniteTransition(label = "newStackPlusClock")
    val idleRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "newStackIdleRotation"
    )

    val subtitleColor by animateColorAsState(
        targetValue = if (isHolding) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "newStackHintColor"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        val minDimPx = min(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val baseRadiusPx = (minDimPx * 0.145f).coerceIn(
            with(density) { 50.dp.toPx() },
            with(density) { 82.dp.toPx() }
        )
        val touchSizeDp = with(density) { (baseRadiusPx * 2.5f).toDp() }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(touchSizeDp)
                    .testTag("new_stack_plus_handle")
                    .semantics {
                        contentDescription = "Press and hold plus to create stack $nextStackNumber"
                    }
                    .pointerInput(baseRadiusPx) {
                        val moveSlopPx = viewConfiguration.touchSlop
                        val centerX = size.width / 2f
                        val centerY = size.height / 2f
                        val hitRadiusPx = baseRadiusPx * 1.15f

                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val dist = hypot(down.position.x - centerX, down.position.y - centerY)
                            if (dist > hitRadiusPx) return@awaitEachGesture

                            var canceledByMove = false
                            var holdSucceeded = false
                            var totalMove = 0f
                            isHolding = true
                            haptics?.cardSelect()

                            val holdJob = coroutineScope.launch {
                                bloomWave.snapTo(0f)
                                val halfPointJob = launch {
                                    delay(240L)
                                    haptics?.cardDragTick()
                                }
                                holdProgress.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
                                )
                                halfPointJob.cancel()
                                holdSucceeded = true
                                haptics?.success()
                                bloomWave.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                                )
                                holdProgress.snapTo(0f)
                                bloomWave.snapTo(0f)
                                isHolding = false
                                onCreateStackTriggered()
                            }

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        break
                                    }
                                    totalMove += change.positionChange().getDistance()
                                    val netDist = (change.position - down.position).getDistance()
                                    if (totalMove > moveSlopPx * 1.5f || netDist > moveSlopPx * 1.5f) {
                                        canceledByMove = true
                                        break
                                    }
                                }
                            } finally {
                                if (!holdSucceeded) {
                                    holdJob.cancel()
                                    isHolding = false
                                    coroutineScope.launch {
                                        if (!canceledByMove && holdProgress.value < 0.25f) {
                                            // Subtle bounce cue on quick tap
                                            holdProgress.animateTo(0.22f, tween(90))
                                        }
                                        holdProgress.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        )
                                        bloomWave.snapTo(0f)
                                    }
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val progress = holdProgress.value
                    val bloom = bloomWave.value

                    val activeScale = 1f + (progress * 0.16f) + (bloom * 0.12f)
                    val currentRadius = baseRadiusPx * activeScale
                    val fillColor = lerp(sheetSurfaceColor, primaryContainer, progress)
                    val currentRot = idleRotation + (progress * 52f) + (bloom * 38f)

                    // Outer expanding scalloped bloom wave while holding or completing
                    if (progress > 0.02f || bloom > 0.01f) {
                        val rippleRadius = baseRadiusPx * (1.02f + progress * 0.42f + bloom * 0.55f)
                        val rippleAlpha = ((1f - bloom) * (0.18f + progress * 0.42f)).coerceIn(0f, 0.7f)
                        rotate(currentRot * 0.75f, pivot = Offset(cx, cy)) {
                            val haloPath = buildScallopedClockPath(cx, cy, rippleRadius)
                            drawPath(
                                path = haloPath,
                                color = primaryColor.copy(alpha = rippleAlpha),
                                style = Stroke(width = (2.dp.toPx() + progress * 1.5.dp.toPx()))
                            )
                        }
                    }

                    // Main scalloped badge matching bottom '+' badge
                    rotate(currentRot, pivot = Offset(cx, cy)) {
                        val clockPath = buildScallopedClockPath(cx, cy, currentRadius)
                        drawPath(
                            path = clockPath,
                            color = fillColor.copy(alpha = 0.96f),
                            style = Fill
                        )
                        drawPath(
                            path = clockPath,
                            color = primaryColor.copy(alpha = 0.90f),
                            style = Stroke(width = (2.4f + progress * 1.4f).dp.toPx())
                        )
                    }

                    // Geometric centered '+' cross
                    val plusHalfArm = baseRadiusPx * (0.30f + progress * 0.06f)
                    val plusStrokeWidth = (baseRadiusPx * 0.072f).coerceIn(3.dp.toPx(), 6.5.dp.toPx()) + (1.5.dp.toPx() * progress)
                    rotate(progress * 90f, pivot = Offset(cx, cy)) {
                        drawLine(
                            color = primaryColor,
                            start = Offset(cx - plusHalfArm, cy),
                            end = Offset(cx + plusHalfArm, cy),
                            strokeWidth = plusStrokeWidth,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = primaryColor,
                            start = Offset(cx, cy - plusHalfArm),
                            end = Offset(cx, cy + plusHalfArm),
                            strokeWidth = plusStrokeWidth,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = if (isHolding) "Creating Stack #$nextStackNumber..." else "Hold + to create a new stack",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isHolding) FontWeight.Bold else FontWeight.Medium,
                color = subtitleColor,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Swipe back to switch between stacks",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun CreateOrEditStackDialog(
    existingStack: StackEntity?,
    canDelete: Boolean,
    nextStackNumber: Int,
    onDismiss: () -> Unit,
    onSave: (name: String, iconKey: String) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var name by remember(existingStack?.id) {
        mutableStateOf(existingStack?.name ?: "")
    }
    var selectedPurpose by remember(existingStack?.id) {
        mutableStateOf(StackPurpose.fromKey(existingStack?.iconKey))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingStack == null) "New Stack #$nextStackNumber" else "Edit Stack",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(24) },
                    label = { Text("Stack Name") },
                    placeholder = { Text("e.g. Work, Travel, IDs, Shopping") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stack_name_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StackPurpose.entries.forEach { purpose ->
                        val isSelected = selectedPurpose == purpose
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedPurpose = purpose
                                if (name.isBlank() || StackPurpose.entries.any { it.label.equals(name.trim(), ignoreCase = true) }) {
                                    name = purpose.label
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = stackPurposeIcon(purpose),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = purpose.label,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                if (existingStack != null && canDelete && onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.testTag("delete_stack_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Stack (keeps cards in Stack 1)")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val resolvedName = name.trim().ifBlank { selectedPurpose.label }
                    onSave(resolvedName, selectedPurpose.key)
                },
                modifier = Modifier.testTag("save_stack_button")
            ) {
                Text(if (existingStack == null) "Create Stack" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.extraLarge
    )
}

@Composable
fun MoveCardToStackDialog(
    card: CardEntity,
    stacks: List<StackEntity>,
    cardCountsByStack: Map<Long, Int>,
    onDismiss: () -> Unit,
    onMoveToStack: (Long) -> Unit,
    onCreateStackAndMove: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.SwapHoriz,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Move Card to Stack",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Choose which stack should hold \"${card.title.ifBlank { "this card" }}\":",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))

                stacks.forEachIndexed { index, stack ->
                    val isCurrent = stack.id == card.stackId
                    val count = cardCountsByStack[stack.id] ?: 0
                    val purpose = StackPurpose.fromKey(stack.iconKey)

                    Surface(
                        onClick = { onMoveToStack(stack.id) },
                        enabled = !isCurrent,
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("move_to_stack_option_${index + 1}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = stackPurposeIcon(purpose),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = stack.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$count ${if (count == 1) "card" else "cards"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (isCurrent) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Current Stack",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                TextButton(
                    onClick = onCreateStackAndMove,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_stack_and_move_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Stack & Move Card")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.extraLarge
    )
}
