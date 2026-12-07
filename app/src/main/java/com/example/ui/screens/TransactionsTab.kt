package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseTransaction
import com.example.data.model.TransactionType
import com.example.data.model.parseTransactionType
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.TransactionItemCard
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.viewmodel.FamilyDashboardData
import com.example.util.Formatters

@Composable
fun TransactionsTab(
  data: FamilyDashboardData,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onCurrentMonth: () -> Unit,
  onTransactionClick: (ExpenseTransaction) -> Unit,
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedType by remember { mutableStateOf<TransactionType?>(null) }
  var selectedCategory by remember { mutableStateOf<ExpenseCategory?>(null) }
  var selectedMemberUid by remember { mutableStateOf<String?>(null) }

  val filtered =
    remember(data.monthTransactions, searchQuery, selectedType, selectedCategory, selectedMemberUid) {
      data.monthTransactions.filter { tx ->
        val matchesSearch =
          searchQuery.isBlank() ||
            tx.title.contains(searchQuery, ignoreCase = true) ||
            (tx.note?.contains(searchQuery, ignoreCase = true) == true) ||
            tx.memberName.contains(searchQuery, ignoreCase = true)
        val matchesType = selectedType == null || parseTransactionType(tx.type) == selectedType
        val matchesCat = selectedCategory == null || tx.category == selectedCategory!!.name
        val matchesMember = selectedMemberUid == null || tx.userId == selectedMemberUid
        matchesSearch && matchesType && matchesCat && matchesMember
      }
    }

  val groupedByDay =
    remember(filtered) {
      filtered.groupBy { Formatters.formatDayKey(it.spentAtMillis) }.entries.toList()
    }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Sổ giao dịch",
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
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Tìm theo tên khoản chi, ghi chú, thành viên...") },
          leadingIcon = {
            Icon(imageVector = Icons.Rounded.Search, contentDescription = "Tìm kiếm")
          },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }) {
                Icon(imageVector = Icons.Rounded.Close, contentDescription = "Xóa tìm kiếm")
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().testTag("transactions_search_input"),
        )
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = selectedType == null && selectedCategory == null && selectedMemberUid == null,
            onClick = {
              selectedType = null
              selectedCategory = null
              selectedMemberUid = null
            },
            label = { Text("Tất cả") },
          )
          FilterChip(
            selected = selectedType == TransactionType.EXPENSE,
            onClick = {
              selectedType = if (selectedType == TransactionType.EXPENSE) null else TransactionType.EXPENSE
            },
            label = { Text("Chi tiêu") },
          )
          FilterChip(
            selected = selectedType == TransactionType.INCOME,
            onClick = {
              selectedType = if (selectedType == TransactionType.INCOME) null else TransactionType.INCOME
              if (selectedType == TransactionType.INCOME) selectedCategory = null
            },
            label = { Text("Thu nhập") },
          )
          if (data.members.size > 1) {
            data.members.forEach { member ->
              FilterChip(
                selected = selectedMemberUid == member.userId,
                onClick = {
                  selectedMemberUid = if (selectedMemberUid == member.userId) null else member.userId
                },
                label = { Text(member.displayName) },
              )
            }
          }
        }
      }

      if (selectedType != TransactionType.INCOME) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ExpenseCategory.entries.forEach { cat ->
              FilterChip(
                selected = selectedCategory == cat,
                onClick = {
                  selectedCategory = if (selectedCategory == cat) null else cat
                },
                label = { Text(cat.labelVi) },
              )
            }
          }
        }
      }

      if (groupedByDay.isEmpty()) {
        item {
          Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(22.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Image(
                painter = painterResource(id = R.drawable.img_empty_expenses),
                contentDescription = "Danh sách giao dịch trống",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(16.dp)),
              )
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = "Không có giao dịch nào phù hợp",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Hãy thử đổi bộ lọc hoặc nhấn + để thêm giao dịch mới cho gia đình.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        groupedByDay.forEach { (dayKey, dayList) ->
          val sampleMillis = dayList.first().spentAtMillis
          val dayExpense =
            dayList
              .filter { parseTransactionType(it.type) == TransactionType.EXPENSE }
              .sumOf { it.amount }
          val dayIncome =
            dayList
              .filter { parseTransactionType(it.type) == TransactionType.INCOME }
              .sumOf { it.amount }

          item(key = "header_$dayKey") {
            Row(
              modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = Formatters.formatDayHeader(sampleMillis),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (dayIncome > 0L) {
                  Text(
                    text = "+${Formatters.formatCompactVnd(dayIncome)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = IncomeEmerald,
                  )
                }
                if (dayExpense > 0L) {
                  Text(
                    text = "-${Formatters.formatCompactVnd(dayExpense)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ExpenseCoral,
                  )
                }
              }
            }
          }

          items(dayList, key = { it.id }) { tx ->
            TransactionItemCard(
              transaction = tx,
              onClick = { onTransactionClick(tx) },
            )
          }
        }
      }
    }
  }
}
