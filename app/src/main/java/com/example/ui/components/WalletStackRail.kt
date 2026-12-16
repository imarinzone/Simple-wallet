package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.filled.KeyboardDoubleArrowRight
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CardEntity
import com.example.data.StackEntity
import com.example.data.StackPurpose
import com.example.data.StackRailSide
import com.example.security.HapticsHelper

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

/**
 * Vertical numbered stack rail anchored on the Left or Right edge of the Wallet Home screen.
 * Each stack displays its 1-based number, category icon, and card count, and doubles as a
 * magnetic drop zone when holding and dragging a card from the active deck.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WalletStackRail(
    stacks: List<StackEntity>,
    activeStackId: Long,
    cardCountsByStack: Map<Long, Int>,
    railSide: StackRailSide,
    isCardDragging: Boolean,
    hoveredDropStackId: Long?,
    onSelectStack: (Long) -> Unit,
    onManageStack: (StackEntity) -> Unit,
    onAddStack: () -> Unit,
    onToggleRailSide: () -> Unit,
    onStackBoundsChanged: (Long, Rect) -> Unit,
    haptics: HapticsHelper? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .width(60.dp)
            .fillMaxHeight()
            .navigationBarsPadding()
            .padding(
                start = if (railSide == StackRailSide.LEFT) 6.dp else 2.dp,
                end = if (railSide == StackRailSide.RIGHT) 6.dp else 2.dp,
                top = 6.dp,
                bottom = 92.dp
            )
            .testTag("wallet_stack_rail"),
        shape = RoundedCornerShape(24.dp),
        color = if (isCardDragging) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (isCardDragging) 1.5.dp else 1.dp,
            color = if (isCardDragging) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Dock Side Switch Button (Left <-> Right)
            IconButton(
                onClick = {
                    haptics?.cardSelect()
                    onToggleRailSide()
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("toggle_stack_rail_side_button")
            ) {
                Icon(
                    imageVector = if (railSide == StackRailSide.LEFT) {
                        Icons.Default.KeyboardDoubleArrowRight
                    } else {
                        Icons.Default.KeyboardDoubleArrowLeft
                    },
                    contentDescription = if (railSide == StackRailSide.LEFT) {
                        "Move stack rail to right"
                    } else {
                        "Move stack rail to left"
                    },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Scrollable Numbered Stack List
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
            ) {
                stacks.forEachIndexed { index, stack ->
                    val stackNumber = index + 1
                    val isSelected = stack.id == activeStackId
                    val isDropTarget = hoveredDropStackId == stack.id && !isSelected
                    val cardCount = cardCountsByStack[stack.id] ?: 0
                    val purpose = StackPurpose.fromKey(stack.iconKey)

                    val pillScale by animateFloatAsState(
                        targetValue = when {
                            isDropTarget -> 1.12f
                            isSelected -> 1.02f
                            else -> 1f
                        },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "stackPillScale_${stack.id}"
                    )

                    val containerColor by animateColorAsState(
                        targetValue = when {
                            isDropTarget -> MaterialTheme.colorScheme.primary
                            isSelected -> MaterialTheme.colorScheme.primaryContainer
                            isCardDragging -> MaterialTheme.colorScheme.surfaceContainerHighest
                            else -> MaterialTheme.colorScheme.surfaceContainer
                        },
                        label = "stackPillColor_${stack.id}"
                    )

                    val contentColor by animateColorAsState(
                        targetValue = when {
                            isDropTarget -> MaterialTheme.colorScheme.onPrimary
                            isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        label = "stackPillText_${stack.id}"
                    )

                    Box(
                        modifier = Modifier
                            .size(width = 48.dp, height = 58.dp)
                            .onGloballyPositioned { coords ->
                                onStackBoundsChanged(stack.id, coords.boundsInRoot())
                            }
                            .graphicsLayer {
                                scaleX = pillScale
                                scaleY = pillScale
                            }
                            .clip(RoundedCornerShape(16.dp))
                            .background(containerColor)
                            .border(
                                width = if (isDropTarget || isSelected) 1.5.dp else 1.dp,
                                color = when {
                                    isDropTarget -> MaterialTheme.colorScheme.primary
                                    isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                },
                                shape = RoundedCornerShape(16.dp)
                            )
                            .combinedClickable(
                                onClick = {
                                    if (isSelected) {
                                        haptics?.cardSelect()
                                        onManageStack(stack)
                                    } else {
                                        haptics?.cardSelect()
                                        onSelectStack(stack.id)
                                    }
                                },
                                onLongClick = {
                                    haptics?.cardPickUp()
                                    onManageStack(stack)
                                }
                            )
                            .testTag("stack_rail_item_$stackNumber"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "$stackNumber",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = contentColor
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = stackPurposeIcon(purpose),
                                    contentDescription = stack.name,
                                    tint = contentColor.copy(alpha = 0.85f),
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "$cardCount",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = contentColor.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Add New Stack Button
            IconButton(
                onClick = {
                    haptics?.cardSelect()
                    onAddStack()
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("add_stack_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Create New Stack",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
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
                    text = "Quick Label & Purpose",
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
