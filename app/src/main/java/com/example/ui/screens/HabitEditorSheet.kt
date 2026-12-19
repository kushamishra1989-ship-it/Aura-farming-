package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Habit
import com.example.data.HabitAccent
import com.example.data.HabitCategory
import com.example.data.HabitDifficulty
import com.example.ui.components.LiquidButtonStyle
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.theme.GlassBase
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.OledBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HabitEditorSheet(
    editingHabit: Habit?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        category: HabitCategory,
        difficulty: HabitDifficulty,
        xpValue: Int,
        accent: HabitAccent,
        targetPerWeek: Int,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(editingHabit) { mutableStateOf(editingHabit?.title ?: "") }
    var category by remember(editingHabit) { mutableStateOf(editingHabit?.categoryEnum ?: HabitCategory.FOCUS) }
    var difficulty by remember(editingHabit) { mutableStateOf(editingHabit?.difficultyEnum ?: HabitDifficulty.CORE) }
    var accent by remember(editingHabit) { mutableStateOf(editingHabit?.accentEnum ?: HabitAccent.CYAN) }
    var targetPerWeek by remember(editingHabit) { mutableIntStateOf(editingHabit?.targetPerWeek?.toInt() ?: 7) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GlassBase,
        scrimColor = OledBlack.copy(alpha = 0.72f),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (editingHabit == null) "New Habit" else "Edit Habit",
                    style = MaterialTheme.typography.headlineLarge,
                )
                LiquidGlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close editor",
                    onClick = onDismiss,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 60) title = it },
                label = { Text("Habit name") },
                placeholder = { Text("e.g. Morning workout") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent.color,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = GlassElevated.copy(alpha = 0.7f),
                    unfocusedContainerColor = GlassElevated.copy(alpha = 0.45f),
                    focusedLabelColor = accent.color,
                    unfocusedLabelColor = TextMuted,
                    cursorColor = accent.color,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_title_input"),
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text("Rank XP Tier", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HabitDifficulty.entries.forEach { diff ->
                    val selected = diff == difficulty
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("diff_${diff.name.lowercase()}")
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) accent.color.copy(alpha = 0.22f) else GlassElevated.copy(alpha = 0.55f))
                            .border(
                                width = if (selected) 1.2.dp else 0.75.dp,
                                color = if (selected) accent.color else Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(18.dp),
                            )
                            .clickable { difficulty = diff },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = diff.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (selected) TextPrimary else TextSecondary,
                                ),
                            )
                            Text(
                                text = "+${diff.defaultXp} XP",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (selected) accent.color else TextMuted,
                                ),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text("Category", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HabitCategory.entries.forEach { cat ->
                    val selected = cat == category
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) Color.White.copy(alpha = 0.2f) else GlassElevated.copy(alpha = 0.5f))
                            .border(
                                width = if (selected) 1.dp else 0.75.dp,
                                color = if (selected) Color.White.copy(alpha = 0.68f) else Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp),
                            )
                            .clickable { category = cat }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = if (selected) TextPrimary else TextSecondary,
                            ),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text("Glass Accent", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                HabitAccent.entries.forEach { item ->
                    val selected = item == accent
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { accent = item },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(item.color)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) Color.White else Color.Transparent,
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = item.label, tint = OledBlack, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Weekly Target", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    Text("$targetPerWeek days / week", style = MaterialTheme.typography.bodySmall)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiquidGlassIconButton(
                        icon = Icons.Rounded.Remove,
                        contentDescription = "Decrease weekly target",
                        onClick = { if (targetPerWeek > 1) targetPerWeek-- },
                    )
                    Text(
                        text = "$targetPerWeek",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    LiquidGlassIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "Increase weekly target",
                        onClick = { if (targetPerWeek < 7) targetPerWeek++ },
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            LiquidGlassButton(
                onClick = {
                    onSave(
                        title,
                        category,
                        difficulty,
                        difficulty.defaultXp,
                        accent,
                        targetPerWeek,
                    )
                },
                style = LiquidButtonStyle.PEARL,
                isLoading = isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("save_habit_button"),
                contentPadding = PaddingValues(horizontal = 24.dp),
            ) {
                Text(
                    text = if (editingHabit == null) "Add Habit" else "Save Changes",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = OledBlack,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
