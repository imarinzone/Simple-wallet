package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contactless
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.CardEntity
import com.example.data.StackEntity
import com.example.data.StackPurpose
import com.example.data.StackRailSide
import com.example.security.HapticsHelper
import com.example.ui.components.CreateOrEditStackDialog
import com.example.ui.components.CreditCardItem
import com.example.ui.components.MoveCardToStackDialog
import com.example.ui.components.WalletStackRail
import com.example.ui.components.stackPurposeIcon
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Creates the scalloped Google Pixel Clock path centered at arbitrary (cx, cy) with given outer radius [baseR].
 */
fun createCenteredGoogleClockPath(
    cx: Float,
    cy: Float,
    baseR: Float,
    lobes: Int = 8,
    lobeDepthRatio: Float = 0.15f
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
 * Material 3 Expressive Wallet Home Screen in Jetpack Compose.
 * - Dedicated Stack View with drag-to-reorder and 3D holographic shine on all cards
 * - Tapping a card reveals its Material 3 detailed view with quick Copy action
 * - Bottom rotating Google Pixel clock scalloped border "+ Add" button shown only when no card is selected
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletHomeScreen(
    cards: List<CardEntity>,
    stacks: List<StackEntity> = listOf(StackEntity(id = 1L, name = "Personal")),
    activeStackId: Long = 1L,
    stackRailSide: StackRailSide = StackRailSide.LEFT,
    onSelectStack: (Long) -> Unit = {},
    onCreateStack: (String, String, CardEntity?) -> Unit = { _, _, _ -> },
    onRenameStack: (StackEntity, String, String) -> Unit = { _, _, _ -> },
    onDeleteStack: (StackEntity) -> Unit = {},
    onMoveCardToStack: (CardEntity, Long) -> Unit = { _, _ -> },
    onToggleStackRailSide: () -> Unit = {},
    onAddNewCard: () -> Unit,
    onChooseCameraScan: () -> Unit = onAddNewCard,
    onChooseNfcScan: () -> Unit = onAddNewCard,
    onChooseManualEntry: () -> Unit = onAddNewCard,
    onNavigateToSettings: () -> Unit,
    onNavigateToSync: () -> Unit,
    onLockWallet: () -> Unit,
    onDeleteCard: (CardEntity) -> Unit,
    onEditCard: (CardEntity) -> Unit = {},
    onReorderCards: (List<CardEntity>) -> Unit = {},
    isOverlayOpen: Boolean = false,
    haptics: HapticsHelper? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var showMenu by remember { mutableStateOf(false) }
    var cardToDelete by remember { mutableStateOf<CardEntity?>(null) }
    var selectedCardId by remember { mutableStateOf<Long?>(null) }
    var isReorderingCard by remember { mutableStateOf(false) }
    var reorderingPosition by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    var showCreateStackDialog by remember { mutableStateOf(false) }
    var stackToManage by remember { mutableStateOf<StackEntity?>(null) }
    var cardToMoveToStack by remember { mutableStateOf<CardEntity?>(null) }
    var pendingCardForNewStack by remember { mutableStateOf<CardEntity?>(null) }
    val stackDropBounds = remember { mutableStateMapOf<Long, Rect>() }
    var hoveredDropStackId by remember { mutableStateOf<Long?>(null) }

    val resolvedStacks = remember(stacks) {
        stacks.ifEmpty { listOf(StackEntity(id = 1L, name = "Personal")) }
    }
    val activeStackIndex = remember(resolvedStacks, activeStackId) {
        val idx = resolvedStacks.indexOfFirst { it.id == activeStackId }
        if (idx >= 0) idx else 0
    }
    val activeStack = resolvedStacks[activeStackIndex]
    val stackIdsSet = remember(resolvedStacks) { resolvedStacks.map { it.id }.toSet() }
    val fallbackStackId = resolvedStacks.first().id

    val cardsInActiveStack = remember(cards, activeStack.id, stackIdsSet, fallbackStackId) {
        cards.filter { card ->
            val mappedId = if (card.stackId in stackIdsSet) card.stackId else fallbackStackId
            mappedId == activeStack.id
        }
    }
    val cardCountsByStack = remember(cards, stackIdsSet, fallbackStackId) {
        val counts = mutableMapOf<Long, Int>()
        cards.forEach { card ->
            val mappedId = if (card.stackId in stackIdsSet) card.stackId else fallbackStackId
            counts[mappedId] = (counts[mappedId] ?: 0) + 1
        }
        counts
    }

    LaunchedEffect(resolvedStacks) {
        val validIds = resolvedStacks.map { it.id }.toSet()
        stackDropBounds.keys.retainAll(validIds)
    }

    // Clear selection when switching stacks or when the selected card is removed/moved out
    LaunchedEffect(activeStack.id) {
        selectedCardId = null
    }
    LaunchedEffect(cardsInActiveStack, selectedCardId) {
        if (selectedCardId != null && cardsInActiveStack.none { it.id == selectedCardId }) {
            selectedCardId = null
        }
    }

    val isCardSelected = selectedCardId != null && cardsInActiveStack.any { it.id == selectedCardId }

    val maxAddDragOffset = 260f
    val addCardDragOffset = remember { Animatable(0f) }
    var lastAddCardHapticMilestone by remember { mutableFloatStateOf(0f) }

    val mainScrollState = rememberScrollState()
    val density = LocalDensity.current
    var bottomOverscrollUpPx by remember { mutableFloatStateOf(0f) }
    var hasTriggeredOverscrollHaptic by remember { mutableStateOf(false) }
    val showAllSlideThresholdPx = with(density) { 88.dp.toPx() }
    val showAllImmediateThresholdPx = with(density) { 132.dp.toPx() }

    var scrollBeforeSelection by remember { mutableIntStateOf(0) }
    var wasCardSelected by remember { mutableStateOf(false) }
    var scrollViewportHeightPx by remember { mutableIntStateOf(0) }
    var detailsCardHeightPx by remember { mutableIntStateOf(0) }

    // Smoothly auto-scroll down to reveal card details on select, and scroll back when out of focus
    LaunchedEffect(selectedCardId) {
        val activeSelectedId = selectedCardId
        val selectedIdx = if (activeSelectedId != null) {
            cardsInActiveStack.indexOfFirst { it.id == activeSelectedId }
        } else {
            -1
        }

        if (selectedIdx >= 0) {
            if (!wasCardSelected) {
                scrollBeforeSelection = mainScrollState.value
                wasCardSelected = true
            }
            addCardDragOffset.snapTo(0f)

            // Wait briefly for card details panel to start expanding
            delay(150)
            val estimatedDetailsAndFooterPx = if (detailsCardHeightPx > 0) {
                detailsCardHeightPx + with(density) { 128.dp.toPx() }.roundToInt()
            } else {
                with(density) { 500.dp.toPx() }.roundToInt()
            }
            val finalStackAndSpacersPx = with(density) {
                (8.dp + 210.dp + (selectedIdx * 72).dp + 20.dp).toPx()
            }.roundToInt()
            val estimatedFinalMaxScroll = if (scrollViewportHeightPx > 0) {
                (finalStackAndSpacersPx + estimatedDetailsAndFooterPx - scrollViewportHeightPx).coerceAtLeast(0)
            } else {
                mainScrollState.maxValue
            }
            val firstTarget = min(mainScrollState.maxValue, estimatedFinalMaxScroll)
            if (!mainScrollState.isScrollInProgress && firstTarget != mainScrollState.value) {
                mainScrollState.animateScrollTo(
                    value = firstTarget,
                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                )
            }

            // Once expansion and stack animations finish settling, align smoothly to the full details view
            delay(220)
            val settledTarget = mainScrollState.maxValue
            if (!mainScrollState.isScrollInProgress && abs(settledTarget - mainScrollState.value) > 4) {
                mainScrollState.animateScrollTo(
                    value = settledTarget,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                )
            }
        } else if (wasCardSelected) {
            wasCardSelected = false
            bottomOverscrollUpPx = 0f
            hasTriggeredOverscrollHaptic = false

            val immediateRestore = scrollBeforeSelection.coerceIn(0, mainScrollState.maxValue)
            if (mainScrollState.value != immediateRestore) {
                mainScrollState.animateScrollTo(
                    value = immediateRestore,
                    animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)
                )
            }
            if (scrollBeforeSelection > immediateRestore) {
                delay(240)
                val finalRestore = scrollBeforeSelection.coerceIn(0, mainScrollState.maxValue)
                if (!mainScrollState.isScrollInProgress && mainScrollState.value != finalRestore) {
                    mainScrollState.animateScrollTo(
                        value = finalRestore,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                    )
                }
            }
        }
    }

    val slideUpToShowAllConnection = remember(isCardSelected, showAllSlideThresholdPx, showAllImmediateThresholdPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // If user pulls back down after overscrolling at bottom, release the overscroll indicator first
                if (isCardSelected && bottomOverscrollUpPx > 0f && available.y > 0f) {
                    val consumedY = min(bottomOverscrollUpPx, available.y)
                    bottomOverscrollUpPx = (bottomOverscrollUpPx - consumedY).coerceAtLeast(0f)
                    if (bottomOverscrollUpPx < showAllSlideThresholdPx) {
                        hasTriggeredOverscrollHaptic = false
                    }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (!isCardSelected || source != NestedScrollSource.UserInput) return Offset.Zero

                // available.y < 0f means user is sliding UP past the bottom of the card details
                if (available.y < 0f && !mainScrollState.canScrollForward) {
                    bottomOverscrollUpPx = (bottomOverscrollUpPx - available.y)
                        .coerceIn(0f, showAllImmediateThresholdPx * 1.25f)

                    if (bottomOverscrollUpPx >= showAllSlideThresholdPx && !hasTriggeredOverscrollHaptic) {
                        hasTriggeredOverscrollHaptic = true
                        haptics?.cardDragTick()
                    }

                    if (bottomOverscrollUpPx >= showAllImmediateThresholdPx) {
                        bottomOverscrollUpPx = 0f
                        hasTriggeredOverscrollHaptic = false
                        haptics?.stackCollapse()
                        selectedCardId = null
                    }
                    return Offset(0f, available.y)
                } else if (consumed.y > 0f) {
                    bottomOverscrollUpPx = 0f
                    hasTriggeredOverscrollHaptic = false
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (isCardSelected && bottomOverscrollUpPx >= showAllSlideThresholdPx) {
                    bottomOverscrollUpPx = 0f
                    hasTriggeredOverscrollHaptic = false
                    haptics?.stackCollapse()
                    selectedCardId = null
                    return available
                }
                bottomOverscrollUpPx = 0f
                hasTriggeredOverscrollHaptic = false
                return Velocity.Zero
            }
        }
    }

    val isAddMenuOpen = addCardDragOffset.value > 20f

    // Hardware back navigation handler: collapses merged Add Card plus sign or deselects card
    BackHandler(enabled = isAddMenuOpen || isCardSelected) {
        if (isAddMenuOpen) {
            haptics?.stackCollapse()
            coroutineScope.launch {
                addCardDragOffset.animateTo(
                    0f,
                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                )
            }
        } else {
            haptics?.stackCollapse()
            selectedCardId = null
        }
    }

    // Show the half-visible plus sign on home screen ONLY when no card is selected or being reordered
    val isPlusSignOn = !isCardSelected && !isOverlayOpen && cardToDelete == null && !isReorderingCard

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // ================= 1. MATERIAL 3 TOP APP BAR =================
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "One Wallet",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (cards.isNotEmpty()) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "${cards.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                },
                actions = {
                    Box {
                        FilledTonalIconButton(
                            onClick = {
                                haptics?.cardSelect()
                                showMenu = true
                            },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More Options"
                            )
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            shape = MaterialTheme.shapes.large,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Settings",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    onNavigateToSettings()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Backup & Sync",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Sync,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    onNavigateToSync()
                                }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Lock Wallet",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    onLockWallet()
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )

            // ================= 2. LEFT/RIGHT STACK RAIL + MAIN SCROLLABLE STACK CONTENT =================
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (stackRailSide == StackRailSide.LEFT) {
                    WalletStackRail(
                        stacks = resolvedStacks,
                        activeStackId = activeStack.id,
                        cardCountsByStack = cardCountsByStack,
                        railSide = stackRailSide,
                        isCardDragging = isReorderingCard,
                        hoveredDropStackId = hoveredDropStackId,
                        onSelectStack = onSelectStack,
                        onManageStack = { stackToManage = it },
                        onAddStack = {
                            pendingCardForNewStack = null
                            showCreateStackDialog = true
                        },
                        onToggleRailSide = onToggleStackRailSide,
                        onStackBoundsChanged = { id, rect -> stackDropBounds[id] = rect },
                        haptics = haptics
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    // Active Stack Header Pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = if (stackRailSide == StackRailSide.LEFT) 8.dp else 14.dp,
                                end = if (stackRailSide == StackRailSide.RIGHT) 8.dp else 14.dp,
                                top = 2.dp,
                                bottom = 6.dp
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                haptics?.cardSelect()
                                stackToManage = activeStack
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .testTag("active_stack_header_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = stackPurposeIcon(StackPurpose.fromKey(activeStack.iconKey)),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "#${activeStackIndex + 1} • ${activeStack.name}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "${cardsInActiveStack.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .onSizeChanged { size ->
                                if (size.height > 0) {
                                    scrollViewportHeightPx = size.height
                                }
                            }
                            .nestedScroll(slideUpToShowAllConnection)
                            .verticalScroll(mainScrollState, enabled = !isReorderingCard)
                    ) {
                        if (cardsInActiveStack.isEmpty()) {
                            // Material 3 Expressive Empty Stack State
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Card(
                                    shape = MaterialTheme.shapes.extraLarge,
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 32.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Surface(
                                            modifier = Modifier.size(76.dp),
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = stackPurposeIcon(StackPurpose.fromKey(activeStack.iconKey)),
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(36.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Text(
                                            text = "No Cards in #${activeStackIndex + 1} • ${activeStack.name}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = if (cards.isNotEmpty()) {
                                                "Tap + below to add a card here, or hold & drag a card from another stack onto #${activeStackIndex + 1}."
                                            } else {
                                                "Drag up from the + sign at the bottom or tap below to scan a card with Camera OCR, NFC, or manual entry."
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(20.dp))
                                        FilledTonalButton(
                                            onClick = {
                                                haptics?.cardDraw()
                                                coroutineScope.launch {
                                                    addCardDragOffset.animateTo(
                                                        maxAddDragOffset,
                                                        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                                                    )
                                                }
                                            },
                                            modifier = Modifier.height(48.dp),
                                            shape = MaterialTheme.shapes.large
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Add Card to Stack",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            // ================= DEDICATED STACK VIEW =================
                            VerticalStackedCardsView(
                                cards = cardsInActiveStack,
                                activeStackId = activeStack.id,
                                stacks = resolvedStacks,
                                railSide = stackRailSide,
                                stackDropBounds = stackDropBounds,
                                hoveredDropStackId = hoveredDropStackId,
                                selectedCardId = selectedCardId,
                                onSelectCard = { id -> selectedCardId = id },
                                onEditCard = onEditCard,
                                onDeleteCard = { card -> cardToDelete = card },
                                onRequestMoveDialog = { card -> cardToMoveToStack = card },
                                onMoveCardToStack = onMoveCardToStack,
                                onHoveredDropStackChanged = { hoveredDropStackId = it },
                                onReorderCards = onReorderCards,
                                onDetailsHeightChanged = { heightPx ->
                                    if (heightPx > 0) {
                                        detailsCardHeightPx = heightPx
                                    }
                                },
                                onReorderingChanged = { active, pos ->
                                    isReorderingCard = active
                                    reorderingPosition = pos
                                },
                                scrollState = mainScrollState,
                                viewportHeightPx = scrollViewportHeightPx,
                                slideUpProgress = (bottomOverscrollUpPx / showAllSlideThresholdPx).coerceIn(0f, 1f),
                                haptics = haptics
                            )
                        }
                    }
                }

                if (stackRailSide == StackRailSide.RIGHT) {
                    WalletStackRail(
                        stacks = resolvedStacks,
                        activeStackId = activeStack.id,
                        cardCountsByStack = cardCountsByStack,
                        railSide = stackRailSide,
                        isCardDragging = isReorderingCard,
                        hoveredDropStackId = hoveredDropStackId,
                        onSelectStack = onSelectStack,
                        onManageStack = { stackToManage = it },
                        onAddStack = {
                            pendingCardForNewStack = null
                            showCreateStackDialog = true
                        },
                        onToggleRailSide = onToggleStackRailSide,
                        onStackBoundsChanged = { id, rect -> stackDropBounds[id] = rect },
                        haptics = haptics
                    )
                }
            }
        }

        // Subtle floating reorder / drop-to-stack indicator pill while holding & moving a card
        val hoveredTargetIndex = hoveredDropStackId?.let { targetId ->
            resolvedStacks.indexOfFirst { it.id == targetId }
        } ?: -1
        val hoveredTargetStack = if (hoveredTargetIndex >= 0) resolvedStacks[hoveredTargetIndex] else null

        AnimatedVisibility(
            visible = isReorderingCard && (hoveredTargetStack != null || reorderingPosition != null),
            enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { -it / 2 },
            exit = fadeOut(tween(160)) + slideOutVertically(tween(180)) { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp)
                .zIndex(2000f)
        ) {
            val pos = reorderingPosition
            if (hoveredTargetStack != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.35f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier.testTag("card_drop_target_stack_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "Move to stack",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Drop to move to #${hoveredTargetIndex + 1} • ${hoveredTargetStack.name}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            } else if (pos != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier.testTag("card_reorder_position_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = "Reordering card",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Position ${pos.first} of ${pos.second}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // ================= 3. HALF-SCREEN EXPANDING PLUS SIGN WITH MERGED ADD CARD SCREEN =================
        AnimatedVisibility(
            visible = isPlusSignOn,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(160))
        ) {
            val pullFraction = (addCardDragOffset.value / maxAddDragOffset).coerceIn(0f, 1f)
            val primaryColor = MaterialTheme.colorScheme.primary
            val sheetSurfaceColor = MaterialTheme.colorScheme.surfaceContainerLow

            val infiniteTransition = rememberInfiniteTransition(label = "GoogleClockBorderTransition")
            val idleClockRotation by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 16000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "idleClockRotation"
            )

            val currentRotation = idleClockRotation + (addCardDragOffset.value * 0.6f)

            // Fading animations: '+' cross fades out as the Add Card text & options fade in inside the half-screen plus sign
            val plusCrossAlpha = (1f - (pullFraction / 0.45f)).coerceIn(0f, 1f)
            val addCardTextAlpha = ((pullFraction - 0.25f) / 0.75f).coerceIn(0f, 1f)

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                val availableWidthPx = constraints.maxWidth.toFloat()
                val availableHeightPx = constraints.maxHeight.toFloat()
                val minScreenDimPx = min(availableWidthPx, availableHeightPx)

                // Scale the bottom '+' badge proportionally to the Android screen size
                val minRadiusPx = (minScreenDimPx * 0.135f).coerceIn(
                    with(density) { 46.dp.toPx() },
                    with(density) { 80.dp.toPx() }
                )
                val maxRadiusPx = maxOf(availableWidthPx * 0.72f, availableHeightPx * 0.48f)
                val minRadiusDp = with(density) { minRadiusPx.toDp() }
                val bottomMarginDp = 12.dp
                val bottomMarginPx = with(density) { bottomMarginDp.toPx() }
                val handleSizeDp = minRadiusDp * 2.15f

                // Tap-outside area in the upper half of the screen to collapse the expanded plus sign
                if (pullFraction > 0.6f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable {
                                haptics?.stackCollapse()
                                coroutineScope.launch {
                                    addCardDragOffset.animateTo(
                                        0f,
                                        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                                    )
                                }
                            }
                    )
                }

                // Canvas drawing the scalloped plus sign: scaled by screen size at bottom center, expanding up to half screen
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val currentRadius = minRadiusPx + (maxRadiusPx - minRadiusPx) * pullFraction

                    // At pullFraction = 0f, the full scalloped circle sits cleanly at bottom center above the nav bar
                    // At pullFraction = 1f, the top edge of the scalloped plus sign lands right at half screen (0.45 * height)
                    val startCy = size.height - minRadiusPx - bottomMarginPx
                    val targetCy = (size.height * 0.45f) + (maxRadiusPx * 0.92f)
                    val cy = startCy + (targetCy - startCy) * pullFraction

                    rotate(currentRotation, pivot = Offset(cx, cy)) {
                        val clockPath = createCenteredGoogleClockPath(
                            cx = cx,
                            cy = cy,
                            baseR = currentRadius,
                            lobes = 8,
                            lobeDepthRatio = 0.14f
                        )

                        drawPath(
                            path = clockPath,
                            color = sheetSurfaceColor.copy(alpha = (0.92f + pullFraction * 0.07f).coerceIn(0f, 0.99f)),
                            style = Fill
                        )

                        drawPath(
                            path = clockPath,
                            color = primaryColor.copy(alpha = 0.90f),
                            style = Stroke(width = (2.4f + pullFraction * 1.4f).dp.toPx())
                        )
                    }

                    // '+' cross drawn at the exact geometric center (cx, cy) of the scalloped circle
                    if (plusCrossAlpha > 0.01f) {
                        val plusHalfArm = (minRadiusPx * 0.30f) + ((minRadiusPx * 0.42f) * pullFraction)
                        val plusStrokeWidth = (minRadiusPx * 0.072f).coerceIn(3.dp.toPx(), 6.5.dp.toPx()) + (4.dp.toPx() * pullFraction)

                        drawLine(
                            color = primaryColor.copy(alpha = plusCrossAlpha),
                            start = Offset(cx - plusHalfArm, cy),
                            end = Offset(cx + plusHalfArm, cy),
                            strokeWidth = plusStrokeWidth,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = primaryColor.copy(alpha = plusCrossAlpha),
                            start = Offset(cx, cy - plusHalfArm),
                            end = Offset(cx, cy + plusHalfArm),
                            strokeWidth = plusStrokeWidth,
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Bottom-up drag handle strictly scoped to the circular '+' badge bounds
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = bottomMarginDp)
                        .size(handleSizeDp)
                        .testTag("add_card_plus_handle")
                        .pointerInput(minRadiusPx) {
                            val pullTouchSlop = viewConfiguration.touchSlop
                            val hitRadiusPx = minRadiusPx * 1.05f
                            val centerX = size.width / 2f
                            val centerY = size.height / 2f

                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                // When sheet is already expanded, let the sheet handle interactions/dismissal
                                if (addCardDragOffset.value > 20f) return@awaitEachGesture
                                val distFromCenter = hypot(down.position.x - centerX, down.position.y - centerY)
                                if (distFromCenter > hitRadiusPx) return@awaitEachGesture

                                var totalDragY = 0f
                                var totalDragX = 0f
                                var isPullingUp = false

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        if (isPullingUp) change.consume()
                                        break
                                    }

                                    val delta = change.positionChange()
                                    totalDragY += delta.y
                                    totalDragX += delta.x

                                    // Require dragging from bottom up while touching the '+' sign (never open from a stray tap or card scroll)
                                    if (!isPullingUp && -totalDragY > pullTouchSlop && abs(totalDragY) > abs(totalDragX) * 1.25f) {
                                        isPullingUp = true
                                        selectedCardId = null
                                    }

                                    if (isPullingUp) {
                                        change.consume()
                                        val nextPull = (addCardDragOffset.value - delta.y * 1.15f).coerceIn(0f, maxAddDragOffset)
                                        coroutineScope.launch {
                                            addCardDragOffset.snapTo(nextPull)
                                        }
                                        if (abs(nextPull - lastAddCardHapticMilestone) >= 18f) {
                                            haptics?.cardDragTick()
                                            lastAddCardHapticMilestone = nextPull
                                        }
                                    }
                                }

                                if (isPullingUp) {
                                    val currentPull = addCardDragOffset.value
                                    if (currentPull >= 75f) {
                                        haptics?.cardDraw()
                                        coroutineScope.launch {
                                            addCardDragOffset.animateTo(
                                                maxAddDragOffset,
                                                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                                            )
                                        }
                                    } else {
                                        haptics?.stackCollapse()
                                        coroutineScope.launch {
                                            addCardDragOffset.animateTo(
                                                0f,
                                                spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                                            )
                                        }
                                    }
                                    lastAddCardHapticMilestone = 0f
                                }
                            }
                        }
                )

                // Merged Add Card Screen inside the half-screen plus sign with smooth fading animation and swipe-down to close
                if (addCardTextAlpha > 0.01f) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxHeight(0.48f)
                            .pointerInput(Unit) {
                                val pullTouchSlop = viewConfiguration.touchSlop
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                    if (addCardDragOffset.value <= 130f) return@awaitEachGesture

                                    var totalDragY = 0f
                                    var totalDragX = 0f
                                    var isPullingDown = false

                                    while (true) {
                                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) {
                                            if (isPullingDown) change.consume()
                                            break
                                        }

                                        val delta = change.positionChange()
                                        totalDragY += delta.y
                                        totalDragX += delta.x

                                        if (!isPullingDown && totalDragY > pullTouchSlop && abs(totalDragY) > abs(totalDragX) * 1.25f) {
                                            isPullingDown = true
                                        }

                                        if (isPullingDown) {
                                            change.consume()
                                            val nextPull = (addCardDragOffset.value - delta.y * 1.15f).coerceIn(0f, maxAddDragOffset)
                                            coroutineScope.launch {
                                                addCardDragOffset.snapTo(nextPull)
                                            }
                                        }
                                    }

                                    if (isPullingDown) {
                                        if (addCardDragOffset.value >= 180f) {
                                            coroutineScope.launch {
                                                addCardDragOffset.animateTo(
                                                    maxAddDragOffset,
                                                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                                                )
                                            }
                                        } else {
                                            haptics?.stackCollapse()
                                            coroutineScope.launch {
                                                addCardDragOffset.animateTo(
                                                    0f,
                                                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            .graphicsLayer {
                                alpha = addCardTextAlpha
                                translationY = (1f - addCardTextAlpha) * 28f
                            }
                            .padding(horizontal = 24.dp)
                            .padding(top = 18.dp, bottom = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Header Row inside the half-screen plus sign
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Add Card to Wallet",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Choose how you would like to add your card",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            FilledTonalIconButton(
                                onClick = {
                                    haptics?.stackCollapse()
                                    coroutineScope.launch {
                                        addCardDragOffset.animateTo(
                                            0f,
                                            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                                        )
                                    }
                                },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close"
                                )
                            }
                        }

                        // Merged Scan Options inside the half-screen plus sign
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MergedAddCardOptionItem(
                                title = "Camera Scan",
                                subtitle = "Instant on-device OCR recognition from card photo",
                                icon = Icons.Default.CameraAlt,
                                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                                enabled = pullFraction > 0.7f,
                                onClick = {
                                    coroutineScope.launch {
                                        addCardDragOffset.snapTo(0f)
                                        onChooseCameraScan()
                                    }
                                }
                            )

                            MergedAddCardOptionItem(
                                title = "NFC Tap",
                                subtitle = "Hold contactless card to the back of your phone",
                                icon = Icons.Default.Sensors,
                                iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                                enabled = pullFraction > 0.7f,
                                onClick = {
                                    coroutineScope.launch {
                                        addCardDragOffset.snapTo(0f)
                                        onChooseNfcScan()
                                    }
                                }
                            )

                            MergedAddCardOptionItem(
                                title = "Manual Entry",
                                subtitle = "Type card details and choose official card art",
                                icon = Icons.Default.Edit,
                                iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                enabled = pullFraction > 0.7f,
                                onClick = {
                                    coroutineScope.launch {
                                        addCardDragOffset.snapTo(0f)
                                        onChooseManualEntry()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Delete Card Confirmation Dialog
        if (cardToDelete != null) {
            AlertDialog(
                onDismissRequest = { cardToDelete = null },
                title = {
                    Text(
                        text = "Remove Card",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                text = {
                    Text(
                        text = "Are you sure you want to remove ${cardToDelete!!.title} from your wallet?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            haptics?.cardSelect()
                            onDeleteCard(cardToDelete!!)
                            if (selectedCardId == cardToDelete!!.id) {
                                selectedCardId = null
                            }
                            cardToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Text("Remove", style = MaterialTheme.typography.labelLarge)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { cardToDelete = null }) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = MaterialTheme.shapes.extraLarge
            )
        }

        // Create / Rename Stack Dialog
        if (showCreateStackDialog || stackToManage != null) {
            val editing = stackToManage
            val isDefaultPrimary = editing != null && resolvedStacks.firstOrNull()?.id == editing.id
            CreateOrEditStackDialog(
                existingStack = editing,
                canDelete = editing != null && !isDefaultPrimary && resolvedStacks.size > 1,
                nextStackNumber = resolvedStacks.size + 1,
                onDismiss = {
                    showCreateStackDialog = false
                    stackToManage = null
                    pendingCardForNewStack = null
                },
                onSave = { name, iconKey ->
                    haptics?.success()
                    if (editing != null) {
                        onRenameStack(editing, name, iconKey)
                    } else {
                        val moveCard = pendingCardForNewStack
                        onCreateStack(name, iconKey, moveCard)
                        if (moveCard != null) {
                            Toast.makeText(context, "Moved to \"$name\"", Toast.LENGTH_SHORT).show()
                        }
                    }
                    showCreateStackDialog = false
                    stackToManage = null
                    pendingCardForNewStack = null
                },
                onDelete = if (editing != null && !isDefaultPrimary && resolvedStacks.size > 1) {
                    {
                        haptics?.cardSelect()
                        onDeleteStack(editing)
                        Toast.makeText(
                            context,
                            "Stack \"${editing.name}\" removed; cards kept in Stack 1",
                            Toast.LENGTH_SHORT
                        ).show()
                        stackToManage = null
                    }
                } else null
            )
        }

        // Move Card Between Stacks Dialog
        val moveCandidate = cardToMoveToStack
        if (moveCandidate != null) {
            MoveCardToStackDialog(
                card = moveCandidate,
                stacks = resolvedStacks,
                cardCountsByStack = cardCountsByStack,
                onDismiss = { cardToMoveToStack = null },
                onMoveToStack = { targetStackId ->
                    val targetIdx = resolvedStacks.indexOfFirst { it.id == targetStackId }
                    val targetStack = resolvedStacks.getOrNull(targetIdx)
                    haptics?.success()
                    onMoveCardToStack(moveCandidate, targetStackId)
                    if (targetStack != null) {
                        Toast.makeText(
                            context,
                            "Moved to #${targetIdx + 1} • ${targetStack.name}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    cardToMoveToStack = null
                    if (selectedCardId == moveCandidate.id) {
                        selectedCardId = null
                    }
                },
                onCreateStackAndMove = {
                    pendingCardForNewStack = moveCandidate
                    cardToMoveToStack = null
                    showCreateStackDialog = true
                }
            )
        }
    }
}

/**
 * Vertical stacked cards view in Material 3 Compose.
 * - Supports long-press dragging to reorder cards (shadowless)
 * - Keeps 3D tilt & holographic shining animation active even when no card is selected
 * - Tapping a card selects it and opens its detailed view below the stack
 */
@Composable
private fun VerticalStackedCardsView(
    cards: List<CardEntity>,
    activeStackId: Long,
    stacks: List<StackEntity>,
    railSide: StackRailSide,
    stackDropBounds: Map<Long, Rect>,
    hoveredDropStackId: Long?,
    selectedCardId: Long?,
    onSelectCard: (Long?) -> Unit,
    onEditCard: (CardEntity) -> Unit,
    onDeleteCard: (CardEntity) -> Unit,
    onRequestMoveDialog: (CardEntity) -> Unit,
    onMoveCardToStack: (CardEntity, Long) -> Unit,
    onHoveredDropStackChanged: (Long?) -> Unit,
    onReorderCards: (List<CardEntity>) -> Unit = {},
    onDetailsHeightChanged: (Int) -> Unit = {},
    onReorderingChanged: (Boolean, Pair<Int, Int>?) -> Unit = { _, _ -> },
    scrollState: ScrollState? = null,
    viewportHeightPx: Int = 0,
    slideUpProgress: Float = 0f,
    haptics: HapticsHelper? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val smoothSlideEasing = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
    val primaryHighlightColor = MaterialTheme.colorScheme.primary

    var orderedCards by remember { mutableStateOf(cards) }
    var draggingCardId by remember { mutableStateOf<Long?>(null) }
    var settlingCardId by remember { mutableStateOf<Long?>(null) }
    var dragStartSlotYPx by remember { mutableFloatStateOf(0f) }
    var totalDragOffsetY by remember { mutableFloatStateOf(0f) }
    var rawDragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragTiltDegrees by remember { mutableFloatStateOf(0f) }
    val settleOffsetY = remember { Animatable(0f) }
    val settleOffsetX = remember { Animatable(0f) }

    val currentStacks by rememberUpdatedState(stacks)
    val currentActiveStackId by rememberUpdatedState(activeStackId)
    val currentStackDropBounds by rememberUpdatedState(stackDropBounds)
    val currentHoveredDropStackId by rememberUpdatedState(hoveredDropStackId)
    val currentOnMoveCardToStack by rememberUpdatedState(onMoveCardToStack)
    val currentOnHoveredDropStackChanged by rememberUpdatedState(onHoveredDropStackChanged)

    // Keep local card list synced with database whenever not actively dragging
    LaunchedEffect(cards, draggingCardId) {
        if (draggingCardId == null) {
            orderedCards = cards
        }
    }

    // Auto-scroll smoothly when dragging a held card near the top or bottom viewport edge
    LaunchedEffect(draggingCardId, viewportHeightPx) {
        val activeDragId = draggingCardId ?: return@LaunchedEffect
        val activeScroll = scrollState ?: return@LaunchedEffect
        if (viewportHeightPx <= 0) return@LaunchedEffect

        val stepPx = with(density) { 72.dp.toPx() }
        val topSpacerPx = with(density) { 8.dp.toPx() }
        val cardHeightPx = with(density) { 210.dp.toPx() }
        val edgeZonePx = with(density) { 74.dp.toPx() }
        val maxScrollSpeedPx = with(density) { 12.dp.toPx() }
        val maxOvershootPx = with(density) { 44.dp.toPx() }

        while (draggingCardId == activeDragId) {
            if (currentHoveredDropStackId == null) {
                val maxVisualY = (orderedCards.lastIndex.coerceAtLeast(0) * stepPx) + maxOvershootPx
                val visualSlotY = (dragStartSlotYPx + totalDragOffsetY).coerceIn(-maxOvershootPx, maxVisualY)
                val cardContentTop = topSpacerPx + visualSlotY
                val cardViewportTop = cardContentTop - activeScroll.value
                val cardViewportBottom = cardViewportTop + cardHeightPx

                val scrollDelta = when {
                    cardViewportTop < edgeZonePx && activeScroll.canScrollBackward -> {
                        val ratio = ((edgeZonePx - cardViewportTop) / edgeZonePx).coerceIn(0.2f, 1f)
                        -(maxScrollSpeedPx * ratio)
                    }
                    cardViewportBottom > (viewportHeightPx - edgeZonePx) && activeScroll.canScrollForward -> {
                        val ratio = ((cardViewportBottom - (viewportHeightPx - edgeZonePx)) / edgeZonePx).coerceIn(0.2f, 1f)
                        (maxScrollSpeedPx * ratio)
                    }
                    else -> 0f
                }

                if (scrollDelta != 0f) {
                    val consumed = activeScroll.scrollBy(scrollDelta)
                    if (consumed != 0f) {
                        totalDragOffsetY += consumed
                        val updatedVisualY = (dragStartSlotYPx + totalDragOffsetY).coerceIn(-maxOvershootPx, maxVisualY)
                        var idx = orderedCards.indexOfFirst { it.id == activeDragId }
                        while (idx >= 0 && idx < orderedCards.lastIndex && (updatedVisualY - (idx * stepPx)) > stepPx * 0.52f) {
                            val updated = orderedCards.toMutableList()
                            val moved = updated.removeAt(idx)
                            idx += 1
                            updated.add(idx, moved)
                            orderedCards = updated
                            haptics?.cardReorderTick()
                            onReorderingChanged(true, (idx + 1) to updated.size)
                        }
                        while (idx > 0 && (updatedVisualY - (idx * stepPx)) < -stepPx * 0.52f) {
                            val updated = orderedCards.toMutableList()
                            val moved = updated.removeAt(idx)
                            idx -= 1
                            updated.add(idx, moved)
                            orderedCards = updated
                            haptics?.cardReorderTick()
                            onReorderingChanged(true, (idx + 1) to updated.size)
                        }
                    }
                }
            }
            delay(16L)
        }
    }

    var isNumberRevealed by remember { mutableStateOf(false) }
    var isCvvRevealed by remember { mutableStateOf(false) }

    // Reset reveal states when switching selected card
    LaunchedEffect(selectedCardId) {
        isNumberRevealed = false
        isCvvRevealed = false
    }

    val selectedIndex = if (selectedCardId != null) {
        orderedCards.indexOfFirst { it.id == selectedCardId }
    } else {
        -1
    }
    val activeCard = if (selectedIndex >= 0) orderedCards[selectedIndex] else null
    val isAnyCardDragging = draggingCardId != null

    // Collapse stack height smoothly in lockstep with cards gliding left / returning
    val visibleStackCount = if (selectedIndex >= 0) selectedIndex + 1 else orderedCards.size
    val targetStackHeight = 210.dp + ((visibleStackCount - 1).coerceAtLeast(0) * 72).dp
    val animatedStackHeight by animateDpAsState(
        targetValue = targetStackHeight,
        animationSpec = tween(durationMillis = 380, easing = smoothSlideEasing),
        label = "stackHeight"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = if (railSide == StackRailSide.LEFT) 8.dp else 14.dp,
                end = if (railSide == StackRailSide.RIGHT) 8.dp else 14.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(4.dp))

        // Overlapping Stack of Cards:
        // - Hold any card to lift & drag it to reorder OR drop onto any stack on the side rail
        // - Tap any card to reveal details while cards below glide smoothly left without jumping behind the selected card
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(animatedStackHeight)
        ) {
            val containerWidthPx = with(density) { maxWidth.toPx() }
            val slideLeftOffscreenPx = -(containerWidthPx + with(density) { 56.dp.toPx() })
            val stepPx = with(density) { 72.dp.toPx() }
            val maxOvershootPx = with(density) { 44.dp.toPx() }

            orderedCards.forEachIndexed { index, card ->
                key(card.id) {
                    val isBeingDragged = draggingCardId == card.id
                    val isSettling = settlingCardId == card.id
                    val isSelected = selectedCardId == card.id
                    val isBelowSelected = selectedIndex >= 0 && index > selectedIndex

                    val currentIsBelowSelected by rememberUpdatedState(isBelowSelected)
                    val currentSelectedCardId by rememberUpdatedState(selectedCardId)

                    val slotOffsetY = remember { Animatable(index * stepPx) }
                    LaunchedEffect(index, isBeingDragged, isSettling) {
                        val targetPx = index * stepPx
                        if (isBeingDragged || isSettling) {
                            slotOffsetY.snapTo(targetPx)
                        } else {
                            slotOffsetY.animateTo(
                                targetValue = targetPx,
                                animationSpec = spring(
                                    dampingRatio = 0.78f,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    }

                    val targetScale = when {
                        isBeingDragged && hoveredDropStackId != null -> 0.84f
                        isBeingDragged -> 1.055f
                        isAnyCardDragging -> 0.975f
                        isSelected -> 1.015f
                        else -> 1f
                    }
                    val cardScale by animateFloatAsState(
                        targetValue = targetScale,
                        animationSpec = spring(
                            dampingRatio = 0.76f,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "scale_${card.id}"
                    )

                    val animatedDragShadowPx by animateFloatAsState(
                        targetValue = if (isBeingDragged) with(density) { 22.dp.toPx() } else 0f,
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                        label = "dragShadow_${card.id}"
                    )

                    val animatedBorderAlpha by animateFloatAsState(
                        targetValue = if (isBeingDragged) 0.9f else 0f,
                        animationSpec = tween(durationMillis = 180),
                        label = "dragBorder_${card.id}"
                    )

                    val animatedTilt by animateFloatAsState(
                        targetValue = if (isBeingDragged) dragTiltDegrees else 0f,
                        animationSpec = spring(
                            dampingRatio = 0.75f,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "dragTilt_${card.id}"
                    )

                    val cascadeDelayMs = if (isBelowSelected) {
                        ((index - selectedIndex - 1).coerceIn(0, 4) * 22)
                    } else {
                        0
                    }
                    val targetTranslationX = if (isBelowSelected) slideLeftOffscreenPx else 0f
                    val animatedTranslationX by animateFloatAsState(
                        targetValue = targetTranslationX,
                        animationSpec = tween(
                            durationMillis = 380,
                            delayMillis = cascadeDelayMs,
                            easing = smoothSlideEasing
                        ),
                        label = "slideLeftX_${card.id}"
                    )

                    // Keep card clearly visible as it glides left / returns, feathering smoothly only near the screen edge
                    val slideProgress = (abs(animatedTranslationX) / abs(slideLeftOffscreenPx).coerceAtLeast(1f)).coerceIn(0f, 1f)
                    val slideAlpha = (1f - ((slideProgress - 0.68f) / 0.32f).coerceIn(0f, 1f))
                    val dragDimAlpha by animateFloatAsState(
                        targetValue = if (isAnyCardDragging && !isBeingDragged) 0.92f else 1f,
                        animationSpec = tween(durationMillis = 180),
                        label = "dragDim_${card.id}"
                    )

                    // Pin layout Y at dragStartSlotYPx while dragging so pointerInput coordinates NEVER shift mid-drag
                    val maxVisualY = (orderedCards.lastIndex.coerceAtLeast(0) * stepPx) + maxOvershootPx
                    val stableLayoutYPx = when {
                        isBeingDragged -> dragStartSlotYPx
                        isSettling -> index * stepPx
                        else -> slotOffsetY.value
                    }
                    val liveExtraY = when {
                        isBeingDragged -> {
                            val clampedVisualY = (dragStartSlotYPx + totalDragOffsetY).coerceIn(-maxOvershootPx, maxVisualY)
                            clampedVisualY - dragStartSlotYPx
                        }
                        isSettling -> settleOffsetY.value
                        else -> 0f
                    }
                    val liveExtraX = when {
                        isBeingDragged -> rawDragOffsetX
                        isSettling -> settleOffsetX.value
                        else -> 0f
                    }

                    var cardRootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wallet_stack_card_${card.id}")
                            .offset { IntOffset(0, stableLayoutYPx.roundToInt()) }
                            // Preserve natural stack z-order when resting/sliding; elevate only while dragged or settling
                            .zIndex(
                                when {
                                    isBeingDragged -> 1000f
                                    isSettling -> 999f
                                    else -> index.toFloat()
                                }
                            )
                            .onGloballyPositioned { coords ->
                                cardRootCoords = coords
                            }
                            // Place pointerInput BEFORE graphicsLayer so visual translation never perturbs pointer deltas
                            .pointerInput(card.id) {
                                val touchSlop = viewConfiguration.touchSlop
                                val holdMoveTolerancePx = min(touchSlop, with(density) { 10.dp.toPx() })
                                val holdDurationMs = maxOf(viewConfiguration.longPressTimeoutMillis, 480L)
                                val maxHorizontalDriftPx = with(density) { 26.dp.toPx() }
                                val railDropSlopPx = with(density) { 18.dp.toPx() }

                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    if (currentIsBelowSelected) return@awaitEachGesture

                                    val scrollWasInProgress = scrollState?.isScrollInProgress == true
                                    val scrollStartValue = scrollState?.value ?: 0
                                    var movedBeyondSlop = scrollWasInProgress
                                    var releasedBeforeHold = false
                                    var releasedChangeConsumed = false
                                    var cumulativeDistance = 0f

                                    val holdCompleted = if (scrollWasInProgress) {
                                        false
                                    } else {
                                        withTimeoutOrNull(holdDurationMs) {
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                // Cancel hold if a second finger touches down
                                                if (event.changes.count { it.pressed } > 1) {
                                                    movedBeyondSlop = true
                                                    break
                                                }
                                                val change = event.changes.firstOrNull { it.id == down.id }
                                                if (change == null || !change.pressed) {
                                                    releasedBeforeHold = true
                                                    releasedChangeConsumed = change?.isConsumed == true
                                                    break
                                                }
                                                if (change.isConsumed) {
                                                    movedBeyondSlop = true
                                                    break
                                                }
                                                if (scrollState != null && (scrollState.isScrollInProgress || abs(scrollState.value - scrollStartValue) > 2)) {
                                                    movedBeyondSlop = true
                                                    break
                                                }
                                                val delta = change.positionChange()
                                                cumulativeDistance += delta.getDistance()
                                                val netDistance = (change.position - down.position).getDistance()
                                                if (cumulativeDistance > holdMoveTolerancePx || netDistance > holdMoveTolerancePx) {
                                                    movedBeyondSlop = true
                                                    break
                                                }
                                            }
                                            false
                                        } ?: true
                                    }

                                    val scrollDidMove = scrollState != null && abs(scrollState.value - scrollStartValue) > 2
                                    if (releasedBeforeHold && !movedBeyondSlop && !releasedChangeConsumed && !scrollDidMove) {
                                        if (draggingCardId == null && !currentIsBelowSelected) {
                                            haptics?.cardDraw()
                                            onSelectCard(if (currentSelectedCardId == card.id) null else card.id)
                                        }
                                        return@awaitEachGesture
                                    }

                                    if (!holdCompleted || movedBeyondSlop || scrollDidMove || (scrollState?.isScrollInProgress == true) || currentIsBelowSelected) {
                                        return@awaitEachGesture
                                    }

                                    // === HOLD ENGAGED: LIFT CARD & START DRAG-TO-REORDER ===
                                    if (currentSelectedCardId != null) {
                                        onSelectCard(null)
                                    }
                                    val initialOrderIds = orderedCards.map { it.id }
                                    val startIdx = orderedCards.indexOfFirst { it.id == card.id }.coerceAtLeast(0)

                                    settlingCardId = null
                                    dragStartSlotYPx = startIdx * stepPx
                                    totalDragOffsetY = 0f
                                    rawDragOffsetX = 0f
                                    dragTiltDegrees = 0f
                                    draggingCardId = card.id
                                    onReorderingChanged(true, (startIdx + 1) to orderedCards.size)
                                    haptics?.cardPickUp()

                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                            if (!change.pressed) {
                                                change.consume()
                                                break
                                            }
                                            val delta = change.positionChange()
                                            if (delta != Offset.Zero) {
                                                change.consume()
                                                val upperVisualBound = (orderedCards.lastIndex.coerceAtLeast(0) * stepPx) + maxOvershootPx
                                                val nextTotalY = totalDragOffsetY + delta.y
                                                // Gently clamp totalDragOffsetY within stack bounds + soft rubber-band overshoot
                                                totalDragOffsetY = (dragStartSlotYPx + nextTotalY)
                                                    .coerceIn(-maxOvershootPx, upperVisualBound) - dragStartSlotYPx

                                                val canDropToOtherStacks = currentStacks.size > 1
                                                val railAllowancePx = if (canDropToOtherStacks) {
                                                    with(density) { 128.dp.toPx() }
                                                } else {
                                                    maxHorizontalDriftPx
                                                }
                                                rawDragOffsetX = (rawDragOffsetX + delta.x * if (canDropToOtherStacks) 0.85f else 0.28f)
                                                    .coerceIn(-railAllowancePx, railAllowancePx)
                                                dragTiltDegrees = ((delta.x * 0.14f) + (rawDragOffsetX / railAllowancePx) * 2.6f)
                                                    .coerceIn(-3.5f, 3.5f)

                                                // Check if finger is over a numbered stack pill on the Left/Right rail
                                                val pointerRoot = cardRootCoords?.takeIf { it.isAttached }?.localToRoot(change.position)
                                                val hitStackId = if (canDropToOtherStacks && pointerRoot != null) {
                                                    currentStackDropBounds.entries.firstOrNull { (stackId, rect) ->
                                                        stackId != currentActiveStackId && rect.inflate(railDropSlopPx).contains(pointerRoot)
                                                    }?.key
                                                } else {
                                                    null
                                                }
                                                if (hitStackId != currentHoveredDropStackId) {
                                                    currentOnHoveredDropStackChanged(hitStackId)
                                                    if (hitStackId != null) {
                                                        haptics?.cardSelect()
                                                    }
                                                }

                                                if (hitStackId == null) {
                                                    val currentVisualY = dragStartSlotYPx + totalDragOffsetY
                                                    var curIdx = orderedCards.indexOfFirst { it.id == card.id }
                                                    if (curIdx != -1) {
                                                        while ((currentVisualY - (curIdx * stepPx)) > stepPx * 0.52f && curIdx < orderedCards.lastIndex) {
                                                            val updated = orderedCards.toMutableList()
                                                            val moved = updated.removeAt(curIdx)
                                                            curIdx += 1
                                                            updated.add(curIdx, moved)
                                                            orderedCards = updated
                                                            haptics?.cardReorderTick()
                                                            onReorderingChanged(true, (curIdx + 1) to updated.size)
                                                        }
                                                        while ((currentVisualY - (curIdx * stepPx)) < -stepPx * 0.52f && curIdx > 0) {
                                                            val updated = orderedCards.toMutableList()
                                                            val moved = updated.removeAt(curIdx)
                                                            curIdx -= 1
                                                            updated.add(curIdx, moved)
                                                            orderedCards = updated
                                                            haptics?.cardReorderTick()
                                                            onReorderingChanged(true, (curIdx + 1) to updated.size)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } finally {
                                        val dropTargetStackId = currentHoveredDropStackId
                                        currentOnHoveredDropStackChanged(null)

                                        val finalOrder = orderedCards
                                        val finalIdx = finalOrder.indexOfFirst { it.id == card.id }.coerceAtLeast(0)
                                        val upperVisualBound = (finalOrder.lastIndex.coerceAtLeast(0) * stepPx) + maxOvershootPx
                                        val releaseVisualY = (dragStartSlotYPx + totalDragOffsetY).coerceIn(-maxOvershootPx, upperVisualBound)
                                        val releaseResidualY = releaseVisualY - (finalIdx * stepPx)
                                        val releaseX = rawDragOffsetX
                                        val orderChanged = finalOrder.map { it.id } != initialOrderIds

                                        settlingCardId = card.id
                                        draggingCardId = null
                                        totalDragOffsetY = 0f
                                        rawDragOffsetX = 0f
                                        dragTiltDegrees = 0f
                                        onReorderingChanged(false, null)

                                        if (dropTargetStackId != null && dropTargetStackId != currentActiveStackId) {
                                            val targetIdx = currentStacks.indexOfFirst { it.id == dropTargetStackId }
                                            val targetStack = currentStacks.getOrNull(targetIdx)
                                            haptics?.success()
                                            currentOnMoveCardToStack(card, dropTargetStackId)
                                            if (targetStack != null) {
                                                Toast.makeText(
                                                    context,
                                                    "Moved to #${targetIdx + 1} • ${targetStack.name}",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        } else {
                                            haptics?.cardDropSettle()
                                            if (orderChanged) {
                                                onReorderCards(finalOrder)
                                            }
                                        }

                                        coroutineScope.launch {
                                            settleOffsetY.snapTo(releaseResidualY)
                                            settleOffsetX.snapTo(releaseX)
                                            val jobY = launch {
                                                settleOffsetY.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = spring(
                                                        dampingRatio = 0.76f,
                                                        stiffness = Spring.StiffnessMedium
                                                    )
                                                )
                                            }
                                            val jobX = launch {
                                                settleOffsetX.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = spring(
                                                        dampingRatio = 0.76f,
                                                        stiffness = Spring.StiffnessMedium
                                                    )
                                                )
                                            }
                                            jobY.join()
                                            jobX.join()
                                            if (settlingCardId == card.id) {
                                                settlingCardId = null
                                            }
                                        }
                                    }
                                }
                            }
                            .graphicsLayer {
                                translationX = animatedTranslationX + liveExtraX
                                translationY = liveExtraY
                                alpha = slideAlpha * dragDimAlpha
                                scaleX = cardScale
                                scaleY = cardScale
                                rotationZ = animatedTilt
                                shadowElevation = animatedDragShadowPx
                                shape = RoundedCornerShape(18.dp)
                                clip = false
                            }
                    ) {
                        // Keep enableTiltSensor = true so holographic shine stays alive; clickableEnabled = false so unified gesture handles both tap and hold-to-drag cleanly
                        CreditCardItem(
                            card = card,
                            enableTiltSensor = !isBeingDragged,
                            clickableEnabled = false,
                            haptics = haptics,
                            modifier = if (animatedBorderAlpha > 0.01f) {
                                Modifier.border(
                                    width = 2.dp,
                                    color = primaryHighlightColor.copy(alpha = animatedBorderAlpha),
                                    shape = RoundedCornerShape(18.dp)
                                )
                            } else {
                                Modifier
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ================= SELECTED CARD DETAILS (Material 3 Tonal Card) =================
        AnimatedVisibility(
            visible = activeCard != null,
            enter = fadeIn(tween(240)) + expandVertically(tween(360, easing = smoothSlideEasing)),
            exit = fadeOut(tween(180)) + shrinkVertically(tween(320, easing = smoothSlideEasing))
        ) {
            if (activeCard != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { size ->
                            if (size.height > 0) {
                                onDetailsHeightChanged(size.height)
                            }
                        },
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        // Card Title & Issuer Header + Quick Actions (Copy replaces Favorite Star)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = activeCard.title.ifBlank { "Card Details" },
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${activeCard.bankOrIssuer.ifBlank { "Bank" }} • ${activeCard.cardType}",
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Copy Card Number Button (replaces favorite star mark)
                                FilledTonalIconButton(
                                    onClick = {
                                        haptics?.cardSelect()
                                        clipboardManager.setText(AnnotatedString(activeCard.cardNumber))
                                        Toast.makeText(context, "Card number copied", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(38.dp),
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copy Card Number",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                // Close / Deselect Details Button
                                FilledTonalIconButton(
                                    onClick = {
                                        haptics?.stackCollapse()
                                        onSelectCard(null)
                                    },
                                    modifier = Modifier.size(38.dp),
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close Details",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(14.dp))

                        // Card Number Row with Mask/Unmask and Copy
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "CARD NUMBER",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (isNumberRevealed) activeCard.cardNumber.ifBlank { "•••• •••• •••• ••••" } else activeCard.maskedNumber,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 14.sp,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            haptics?.cardSelect()
                                            isNumberRevealed = !isNumberRevealed
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isNumberRevealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (isNumberRevealed) "Hide" else "Show",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            haptics?.cardSelect()
                                            clipboardManager.setText(AnnotatedString(activeCard.cardNumber))
                                            Toast.makeText(context, "Card number copied", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Dedicated full-width Cardholder Name row (never truncated; auto-fits cleanly on one line)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_detail_holder_row")
                                .clickable {
                                    if (activeCard.cardholderName.isNotBlank()) {
                                        haptics?.cardSelect()
                                        clipboardManager.setText(AnnotatedString(activeCard.cardholderName))
                                        Toast.makeText(context, "Cardholder copied", Toast.LENGTH_SHORT).show()
                                    }
                                },
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "CARDHOLDER",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    if (activeCard.cardholderName.isNotBlank()) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy Cardholder Name",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                AutoFitSingleLineText(
                                    text = activeCard.cardholderName.ifBlank { "Not set" },
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    maxFontSize = 15.sp,
                                    minFontSize = 9.sp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Separate row for Expiry Date and CVV / CVC
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Expiry
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("card_detail_expiry_row")
                                    .clickable {
                                        if (activeCard.expiryDate.isNotBlank()) {
                                            haptics?.cardSelect()
                                            clipboardManager.setText(AnnotatedString(activeCard.expiryDate))
                                            Toast.makeText(context, "Expiry copied", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    Text(
                                        text = "EXPIRES",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = activeCard.expiryDate.ifBlank { "Not set" },
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 14.sp,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }

                            // CVV
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("card_detail_cvv_row")
                                    .clickable {
                                        if (activeCard.cvv.isNotBlank()) {
                                            haptics?.cardSelect()
                                            isCvvRevealed = !isCvvRevealed
                                            clipboardManager.setText(AnnotatedString(activeCard.cvv))
                                            Toast.makeText(context, "CVV copied", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    Text(
                                        text = "CVV / CVC",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = if (activeCard.cvv.isBlank()) "Not set" else if (isCvvRevealed) activeCard.cvv else "•••",
                                        color = if (isCvvRevealed && activeCard.cvv.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        fontSize = 14.sp,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // NFC Tag Telemetry if present
                        if (activeCard.nfcTagUid.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Sensors,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "NFC Tag UID: ${activeCard.nfcTagUid}",
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontSize = 11.sp,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Quick Edit, Move Stack & Delete actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    haptics?.cardSelect()
                                    onEditCard(activeCard)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("card_detail_edit_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Card & Artwork",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Edit Card",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            FilledTonalIconButton(
                                onClick = {
                                    haptics?.cardSelect()
                                    onRequestMoveDialog(activeCard)
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("card_detail_move_stack_button"),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SwapHoriz,
                                    contentDescription = "Move Card to Another Stack",
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            FilledTonalIconButton(
                                onClick = {
                                    haptics?.cardSelect()
                                    onDeleteCard(activeCard)
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("card_detail_remove_button"),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Remove Card",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Subtle "Slide up to show all cards" footer cue below card details
        if (activeCard != null) {
            Spacer(modifier = Modifier.height(16.dp))
            val pillScale by animateFloatAsState(
                targetValue = 1f + (slideUpProgress * 0.06f),
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "showAllPillScale"
            )
            Surface(
                onClick = {
                    haptics?.stackCollapse()
                    onSelectCard(null)
                },
                shape = CircleShape,
                color = if (slideUpProgress >= 0.95f) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (slideUpProgress >= 0.95f) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier
                    .testTag("show_all_cards_pill")
                    .graphicsLayer {
                        scaleX = pillScale
                        scaleY = pillScale
                        translationY = -(slideUpProgress * 12f)
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = "Show all cards",
                        tint = if (slideUpProgress >= 0.95f) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (slideUpProgress >= 0.95f) {
                            "Release to show all cards"
                        } else {
                            "Slide up to show all cards"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (slideUpProgress >= 0.95f) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }

        // Generous bottom clearance above system navigation bar so full details and bottom card scroll cleanly above the '+' circle
        Spacer(
            modifier = Modifier
                .navigationBarsPadding()
                .height(if (activeCard != null) 40.dp else 132.dp)
        )
    }
}

@Composable
private fun MergedAddCardOptionItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconContainerColor: Color,
    iconTint: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onClick() },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(42.dp),
                shape = CircleShape,
                color = iconContainerColor
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Single-line text that automatically scales down its font size when needed so the
 * full text (such as a long cardholder name) remains completely visible in one row without truncation.
 */
@Composable
private fun AutoFitSingleLineText(
    text: String,
    color: Color,
    style: TextStyle,
    maxFontSize: TextUnit,
    minFontSize: TextUnit,
    modifier: Modifier = Modifier
) {
    var currentFontSize by remember(text, maxFontSize) { mutableStateOf(maxFontSize) }
    var readyToDraw by remember(text, maxFontSize) { mutableStateOf(false) }

    Text(
        text = text,
        color = color,
        style = style.copy(
            fontSize = currentFontSize,
            letterSpacing = if (currentFontSize.value < 12f) (-0.2).sp else style.letterSpacing
        ),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        modifier = modifier.drawWithContent {
            if (readyToDraw) {
                drawContent()
            }
        },
        onTextLayout = { result ->
            if ((result.didOverflowWidth || result.hasVisualOverflow) && currentFontSize.value > minFontSize.value) {
                val nextSize = (currentFontSize.value * 0.92f).coerceAtLeast(minFontSize.value)
                currentFontSize = nextSize.sp
            } else {
                readyToDraw = true
            }
        }
    )
}


