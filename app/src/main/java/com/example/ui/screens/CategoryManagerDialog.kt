package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.local.CategoryEntity
import com.example.ui.theme.MagicBorderSubtle
import com.example.ui.theme.MagicCardElevated
import com.example.ui.theme.MagicCardSlate
import com.example.ui.theme.MagicCyanGlow
import com.example.ui.theme.MagicDeepNavy
import com.example.ui.theme.MagicElectricBlue
import com.example.ui.theme.MagicPurple
import com.example.ui.theme.MagicSurfaceNavy
import com.example.ui.theme.MagicTextMuted
import com.example.ui.theme.MagicTextPrimary
import com.example.ui.theme.MagicTextSecondary
import com.example.ui.theme.MagicWarning

@Composable
fun CategoryManagerDialog(
    categories: List<CategoryEntity>,
    channelCounts: Map<String, Int>,
    searchQuery: String,
    isTv: Boolean,
    onSearchChange: (String) -> Unit,
    onTogglePin: (CategoryEntity) -> Unit,
    onToggleHidden: (CategoryEntity) -> Unit,
    onMoveUp: (CategoryEntity) -> Unit,
    onMoveDown: (CategoryEntity) -> Unit,
    onResetOrder: () -> Unit,
    onDismiss: () -> Unit
) {
    val trimmedQuery = searchQuery.trim()
    val filtered = remember(categories, trimmedQuery) {
        if (trimmedQuery.isEmpty()) categories
        else categories.filter { it.name.contains(trimmedQuery, ignoreCase = true) }
    }
    val canReorder = trimmedQuery.isEmpty()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(if (isTv) 0.72f else 0.94f)
                .fillMaxHeight(if (isTv) 0.88f else 0.86f)
                .widthIn(max = 760.dp)
                .testTag("bouquet_manager_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MagicDeepNavy,
            border = BorderStroke(1.dp, MagicBorderSubtle)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.bouquet_manager_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MagicTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.bouquet_manager_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MagicTextSecondary
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.bouquet_search_hint)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MagicTextMuted
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier.testTag("btn_clear_bouquet_search")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = stringResource(R.string.action_clear),
                                    tint = MagicTextMuted
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MagicElectricBlue,
                        unfocusedBorderColor = MagicBorderSubtle,
                        focusedContainerColor = MagicSurfaceNavy,
                        unfocusedContainerColor = MagicSurfaceNavy,
                        focusedTextColor = MagicTextPrimary,
                        unfocusedTextColor = MagicTextPrimary,
                        focusedPlaceholderColor = MagicTextMuted,
                        unfocusedPlaceholderColor = MagicTextMuted
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_bouquet_search")
                )

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.bouquet_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MagicTextMuted
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(
                            items = filtered,
                            key = { _, item -> item.categoryId }
                        ) { index, category ->
                            val canMoveUp = canReorder &&
                                index > 0 &&
                                filtered[index - 1].isPinned == category.isPinned
                            val canMoveDown = canReorder &&
                                index < filtered.lastIndex &&
                                filtered[index + 1].isPinned == category.isPinned

                            BouquetRow(
                                category = category,
                                position = index + 1,
                                channelCount = channelCounts[category.categoryId] ?: 0,
                                canMoveUp = canMoveUp,
                                canMoveDown = canMoveDown,
                                onTogglePin = { onTogglePin(category) },
                                onMoveUp = { onMoveUp(category) },
                                onMoveDown = { onMoveDown(category) },
                                onToggleHidden = { onToggleHidden(category) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onResetOrder,
                        border = BorderStroke(1.dp, MagicBorderSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_reset_bouquet_order")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MagicTextSecondary
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.bouquet_reset_order),
                            color = MagicTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = MagicElectricBlue),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_bouquet_done")
                    ) {
                        Text(
                            text = stringResource(R.string.bouquet_done),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BouquetRow(
    category: CategoryEntity,
    position: Int,
    channelCount: Int,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onTogglePin: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleHidden: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (category.isHidden) 0.58f else 1f)
            .testTag("bouquet_row_${category.categoryId}"),
        shape = RoundedCornerShape(14.dp),
        color = when {
            category.isPinned -> MagicCardElevated
            else -> MagicCardSlate.copy(alpha = 0.85f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (category.isPinned) MagicPurple.copy(alpha = 0.7f) else MagicBorderSubtle
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .background(
                        color = if (category.isPinned) MagicPurple.copy(alpha = 0.24f) else MagicSurfaceNavy,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = position.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (category.isPinned) MagicCyanGlow else MagicTextSecondary,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MagicTextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.live_channels_count, channelCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MagicTextMuted
                    )
                    if (category.isPinned) {
                        Text(
                            text = "• ${stringResource(R.string.bouquet_badge_pinned)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MagicCyanGlow,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (category.isHidden) {
                        Text(
                            text = "• ${stringResource(R.string.bouquet_badge_hidden)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MagicWarning,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            IconButton(
                onClick = onTogglePin,
                modifier = Modifier.testTag("btn_pin_${category.categoryId}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = stringResource(
                        if (category.isPinned) R.string.bouquet_unpin else R.string.bouquet_pin
                    ),
                    tint = if (category.isPinned) MagicCyanGlow else MagicTextMuted
                )
            }

            IconButton(
                onClick = onMoveUp,
                enabled = canMoveUp,
                modifier = Modifier.testTag("btn_up_${category.categoryId}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowUpward,
                    contentDescription = stringResource(R.string.bouquet_move_up),
                    tint = if (canMoveUp) MagicTextPrimary else MagicTextMuted.copy(alpha = 0.35f)
                )
            }

            IconButton(
                onClick = onMoveDown,
                enabled = canMoveDown,
                modifier = Modifier.testTag("btn_down_${category.categoryId}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowDownward,
                    contentDescription = stringResource(R.string.bouquet_move_down),
                    tint = if (canMoveDown) MagicTextPrimary else MagicTextMuted.copy(alpha = 0.35f)
                )
            }

            IconButton(
                onClick = onToggleHidden,
                modifier = Modifier.testTag("btn_hide_${category.categoryId}")
            ) {
                Icon(
                    imageVector = if (category.isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = stringResource(
                        if (category.isHidden) R.string.bouquet_show else R.string.bouquet_hide
                    ),
                    tint = if (category.isHidden) MagicWarning else MagicTextSecondary
                )
            }
        }
    }
}
