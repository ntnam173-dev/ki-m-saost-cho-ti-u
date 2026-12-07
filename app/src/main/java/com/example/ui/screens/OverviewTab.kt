package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ExpenseTransaction
import com.example.ui.components.CategoryDonutChartCard
import com.example.ui.components.HeroBudgetCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.TransactionItemCard
import com.example.ui.components.WeeklySpendBarChartCard
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.FamilyDashboardData
import com.example.util.Formatters

@Composable
fun OverviewTab(
  data: FamilyDashboardData,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onCurrentMonth: () -> Unit,
  onEditFamilyBudget: () -> Unit,
  onViewAllTransactions: () -> Unit,
  onViewBudgets: () -> Unit,
  onTransactionClick: (ExpenseTransaction) -> Unit,
) {
  val family = data.activeFamily ?: return
  val recentTx = data.monthTransactions.take(5)

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          MonthSelectorBar(
            monthKey = data.selectedMonthKey,
            onPreviousMonth = onPreviousMonth,
            onNextMonth = onNextMonth,
            onCurrentMonth = onCurrentMonth,
          )

          Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
            data.members.take(4).forEach { member ->
              MemberAvatar(
                name = member.displayName,
                photoUrl = member.photoUrl,
                size = 34.dp,
              )
            }
          }
        }
      }

      item {
        HeroBudgetCard(
          familyName = family.name,
          totalExpense = data.totalExpense,
          totalIncome = data.totalIncome,
          monthlyBudget = family.monthlyBudget,
          onEditBudgetClick = onEditFamilyBudget,
        )
      }

      if (data.alertCategories.isNotEmpty()) {
        item {
          Card(
            shape = RoundedCornerShape(18.dp),
            colors =
              CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer
              ),
            onClick = onViewBudgets,
            modifier = Modifier.fillMaxWidth().testTag("budget_alert_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = "Cảnh báo hạn mức",
                tint = WarningAmber,
                modifier = Modifier.size(24.dp),
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Cảnh báo vượt / sắp chạm hạn mức",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                val names =
                  data.alertCategories.joinToString(", ") {
                    "${it.category.labelVi} (${(it.ratio * 100).toInt()}%)"
                  }
                Text(
                  text = names,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
              }
            }
          }
        }
      }

      item {
        CategoryDonutChartCard(
          breakdowns = data.categoryBreakdowns,
          totalExpense = data.totalExpense,
        )
      }

      item {
        WeeklySpendBarChartCard(series = data.dailySpendSeries)
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Giao dịch gần đây",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
          )
          TextButton(
            onClick = onViewAllTransactions,
            modifier = Modifier.testTag("view_all_transactions_button"),
          ) {
            Text("Xem tất cả")
          }
        }
      }

      if (recentTx.isEmpty()) {
        item {
          Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Image(
                painter = painterResource(id = R.drawable.img_empty_expenses),
                contentDescription = "Chưa có giao dịch",
                contentScale = ContentScale.Crop,
                modifier =
                  Modifier.fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(16.dp)),
              )
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = "Tháng ${Formatters.formatMonthLabel(data.selectedMonthKey).lowercase()} chưa có giao dịch",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Nhấn nút + bên dưới để ghi lại khoản chi tiêu hoặc thu nhập đầu tiên của gia đình.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(recentTx, key = { it.id }) { tx ->
          TransactionItemCard(
            transaction = tx,
            onClick = { onTransactionClick(tx) },
          )
        }
      }
    }
  }
}
