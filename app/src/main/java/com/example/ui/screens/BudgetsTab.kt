package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ExpenseCategory
import com.example.data.model.Family
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.budgetProgressColor
import com.example.ui.theme.ExpenseCoral
import com.example.ui.viewmodel.CategoryBreakdownItem
import com.example.ui.viewmodel.FamilyDashboardData
import com.example.util.Formatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetsTab(
  data: FamilyDashboardData,
  isOwner: Boolean,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onCurrentMonth: () -> Unit,
  onEditMonthlyBudget: () -> Unit,
  onSaveCategoryBudget: (Family, ExpenseCategory, Long, Boolean) -> Unit,
  onDeleteCategoryBudget: (String, ExpenseCategory) -> Unit,
) {
  val family = data.activeFamily ?: return
  var editingItem by remember { mutableStateOf<CategoryBreakdownItem?>(null) }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Hạn mức chi tiêu",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          MonthSelectorBar(
            monthKey = data.selectedMonthKey,
            onPreviousMonth = onPreviousMonth,
            onNextMonth = onNextMonth,
            onCurrentMonth = onCurrentMonth,
          )
        }
      }

      item {
        val monthlyBudget = family.monthlyBudget
        val ratio =
          if (monthlyBudget > 0L) (data.totalExpense.toFloat() / monthlyBudget.toFloat()) else 0f
        Card(
          shape = RoundedCornerShape(22.dp),
          colors =
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = "Ngân sách tổng cả tháng",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                  text =
                    if (monthlyBudget > 0L) Formatters.formatVnd(monthlyBudget)
                    else "Chưa đặt mục tiêu",
                  style = MaterialTheme.typography.headlineSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
              if (isOwner) {
                IconButton(
                  onClick = onEditMonthlyBudget,
                  modifier = Modifier.testTag("edit_monthly_budget_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Chỉnh sửa ngân sách tháng",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
              }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text =
                "Đã chi ${Formatters.formatVnd(data.totalExpense)}" +
                  if (monthlyBudget > 0L) " (${(ratio * 100).toInt()}%)" else "",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      }

      item {
        Text(
          text = "Hạn mức theo từng hạng mục",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.padding(top = 4.dp),
        )
      }

      items(data.categoryBreakdowns, key = { it.category.name }) { item ->
        CategoryBudgetRowCard(
          item = item,
          onEditClick = { editingItem = item },
        )
      }
    }
  }

  editingItem?.let { target ->
    var amountInput by remember(target) {
      mutableStateOf(target.limitAmount?.toString() ?: "3000000")
    }
    val presets = listOf(1_000_000L, 2_000_000L, 3_000_000L, 5_000_000L, 8_000_000L)

    AlertDialog(
      onDismissRequest = { editingItem = null },
      title = { Text("Hạn mức ${target.category.labelVi}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(
            text = "Đã chi trong tháng: ${Formatters.formatVnd(target.spentAmount)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = amountInput,
            onValueChange = { raw ->
              val digits = raw.filter { it.isDigit() }
              if (digits.length <= 11) amountInput = digits
            },
            label = { Text("Hạn mức tháng (VNĐ)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            supportingText = {
              val v = amountInput.toLongOrNull() ?: 0L
              Text(Formatters.formatVnd(v))
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("category_budget_amount_input"),
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            presets.forEach { p ->
              FilterChip(
                selected = amountInput.toLongOrNull() == p,
                onClick = { amountInput = p.toString() },
                label = { Text(Formatters.formatCompactVnd(p)) },
              )
            }
          }
          if (target.limitAmount != null) {
            OutlinedButton(
              onClick = {
                onDeleteCategoryBudget(family.id, target.category)
                editingItem = null
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Gỡ hạn mức này", color = ExpenseCoral)
            }
          }
        }
      },
      confirmButton = {
        val parsed = amountInput.toLongOrNull() ?: 0L
        Button(
          onClick = {
            if (parsed > 0L) {
              onSaveCategoryBudget(
                family,
                target.category,
                parsed,
                target.limitAmount != null,
              )
              editingItem = null
            }
          },
          enabled = parsed > 0L,
          modifier = Modifier.testTag("save_category_budget_button"),
        ) {
          Text("Lưu")
        }
      },
      dismissButton = {
        TextButton(onClick = { editingItem = null }) { Text("Hủy") }
      },
    )
  }
}

@Composable
private fun CategoryBudgetRowCard(
  item: CategoryBreakdownItem,
  onEditClick: () -> Unit,
) {
  val limit = item.limitAmount
  val ratio = item.ratio
  val barColor = budgetProgressColor(ratio)

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    onClick = onEditClick,
    modifier = Modifier.fillMaxWidth().testTag("budget_category_card_${item.category.name}"),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = item.category.accentColor.copy(alpha = 0.14f),
          modifier = Modifier.size(40.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = item.category.icon,
              contentDescription = item.category.labelVi,
              tint = item.category.accentColor,
              modifier = Modifier.size(20.dp),
            )
          }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = item.category.labelVi,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text =
              if (limit != null) {
                "${Formatters.formatVnd(item.spentAmount)} / ${Formatters.formatVnd(limit)}"
              } else {
                "Đã chi: ${Formatters.formatVnd(item.spentAmount)} • Chưa đặt hạn mức"
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (limit != null) {
          Surface(
            shape = RoundedCornerShape(50),
            color = barColor.copy(alpha = 0.14f),
          ) {
            Text(
              text = "${(ratio * 100).toInt()}%",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = barColor,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        } else {
          Text(
            text = "Đặt mức",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      if (limit != null) {
        Spacer(modifier = Modifier.height(10.dp))
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(8.dp)
              .clip(RoundedCornerShape(50))
              .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth(ratio.coerceIn(0f, 1f))
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(barColor)
          )
        }
      }
    }
  }
}
