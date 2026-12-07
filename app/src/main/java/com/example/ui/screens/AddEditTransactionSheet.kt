package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.data.model.ExpenseTransaction
import com.example.data.model.IncomeCategory
import com.example.data.model.TransactionType
import com.example.data.model.parseExpenseCategory
import com.example.data.model.parseIncomeCategory
import com.example.data.model.parseTransactionType
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTransactionSheet(
  existing: ExpenseTransaction?,
  canDelete: Boolean,
  isMutating: Boolean,
  onDismiss: () -> Unit,
  onSave: (
    type: TransactionType,
    amount: Long,
    categoryKey: String,
    title: String,
    note: String?,
    spentAtMillis: Long,
  ) -> Unit,
  onDelete: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var txType by remember(existing) {
    mutableStateOf(
      existing?.let { parseTransactionType(it.type) } ?: TransactionType.EXPENSE
    )
  }
  var amountDigits by remember(existing) {
    mutableStateOf(existing?.amount?.toString() ?: "")
  }
  var selectedExpenseCat by remember(existing) {
    mutableStateOf(
      if (existing != null && parseTransactionType(existing.type) == TransactionType.EXPENSE) {
        parseExpenseCategory(existing.category)
      } else {
        ExpenseCategory.FOOD
      }
    )
  }
  var selectedIncomeCat by remember(existing) {
    mutableStateOf(
      if (existing != null && parseTransactionType(existing.type) == TransactionType.INCOME) {
        parseIncomeCategory(existing.category)
      } else {
        IncomeCategory.SALARY
      }
    )
  }
  var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
  var note by remember(existing) { mutableStateOf(existing?.note ?: "") }
  var spentAtMillis by remember(existing) {
    mutableLongStateOf(existing?.spentAtMillis ?: System.currentTimeMillis())
  }
  var showDatePicker by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }

  val quickAmounts = listOf(50_000L, 100_000L, 200_000L, 500_000L, 1_000_000L)
  val parsedAmount = amountDigits.toLongOrNull() ?: 0L
  val isValid = parsedAmount in 1L..100_000_000_000L && title.trim().isNotEmpty()

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (existing == null) "Ghi giao dịch mới" else "Chỉnh sửa giao dịch",
          style = MaterialTheme.typography.titleLarge,
        )
        if (existing != null && canDelete) {
          IconButton(
            onClick = { showDeleteConfirm = true },
            modifier = Modifier.testTag("delete_transaction_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Delete,
              contentDescription = "Xóa giao dịch",
              tint = ExpenseCoral,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        TransactionType.entries.forEach { typeOption ->
          val selected = txType == typeOption
          val activeColor =
            if (typeOption == TransactionType.EXPENSE) ExpenseCoral else IncomeEmerald
          Surface(
            shape = RoundedCornerShape(14.dp),
            color =
              if (selected) activeColor.copy(alpha = 0.16f)
              else MaterialTheme.colorScheme.surfaceVariant,
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .clickable { txType = typeOption }
                .testTag("tx_type_${typeOption.name}"),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier.padding(vertical = 12.dp),
            ) {
              Text(
                text = typeOption.labelVi,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color =
                  if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      OutlinedTextField(
        value = amountDigits,
        onValueChange = { raw ->
          val digits = raw.filter { it.isDigit() }
          if (digits.length <= 11) amountDigits = digits
        },
        label = { Text("Số tiền (VNĐ)") },
        placeholder = { Text("Ví dụ: 150000") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        supportingText = {
          Text(
            text = if (parsedAmount > 0L) Formatters.formatVnd(parsedAmount) else "Nhập số tiền > 0",
            fontWeight = FontWeight.SemiBold,
          )
        },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("tx_amount_input"),
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        quickAmounts.forEach { add ->
          FilterChip(
            selected = false,
            onClick = {
              val next = (parsedAmount + add).coerceAtMost(100_000_000_000L)
              amountDigits = next.toString()
            },
            label = { Text("+${Formatters.formatCompactVnd(add)}") },
          )
        }
      }

      OutlinedTextField(
        value = title,
        onValueChange = { if (it.length <= 100) title = it },
        label = { Text("Nội dung") },
        placeholder = {
          Text(
            if (txType == TransactionType.EXPENSE) "Ví dụ: Đi chợ, Tiền điện, Đổ xăng..."
            else "Ví dụ: Lương tháng 12, Thưởng dự án..."
          )
        },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("tx_title_input"),
      )

      Text(
        text = "Hạng mục",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )

      if (txType == TransactionType.EXPENSE) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ExpenseCategory.entries.forEach { cat ->
            val selected = selectedExpenseCat == cat
            FilterChip(
              selected = selected,
              onClick = { selectedExpenseCat = cat },
              leadingIcon = {
                Icon(
                  imageVector = cat.icon,
                  contentDescription = null,
                  tint = if (selected) cat.accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              },
              label = { Text(cat.labelVi) },
            )
          }
        }
      } else {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          IncomeCategory.entries.forEach { cat ->
            val selected = selectedIncomeCat == cat
            FilterChip(
              selected = selected,
              onClick = { selectedIncomeCat = cat },
              leadingIcon = {
                Icon(
                  imageVector = cat.icon,
                  contentDescription = null,
                  tint = if (selected) cat.accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              },
              label = { Text(cat.labelVi) },
            )
          }
        }
      }

      OutlinedButton(
        onClick = { showDatePicker = true },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("tx_date_picker_button"),
      ) {
        Icon(imageVector = Icons.Rounded.CalendarToday, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Ngày giao dịch: ${Formatters.formatShortDate(spentAtMillis)}")
      }

      OutlinedTextField(
        value = note,
        onValueChange = { if (it.length <= 300) note = it },
        label = { Text("Ghi chú thêm (không bắt buộc)") },
        maxLines = 3,
        modifier = Modifier.fillMaxWidth().testTag("tx_note_input"),
      )

      if (existing != null && !canDelete) {
        Text(
          text = "Chỉ người tạo giao dịch hoặc trưởng nhóm mới có thể chỉnh sửa hoặc xóa.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Button(
        onClick = {
          val categoryKey =
            if (txType == TransactionType.EXPENSE) selectedExpenseCat.name
            else selectedIncomeCat.name
          onSave(
            txType,
            parsedAmount,
            categoryKey,
            title.trim(),
            note.trim().takeIf { it.isNotEmpty() },
            spentAtMillis,
          )
        },
        enabled = !isMutating && isValid && canDelete,
        shape = RoundedCornerShape(16.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor =
              if (txType == TransactionType.EXPENSE) MaterialTheme.colorScheme.primary
              else IncomeEmerald
          ),
        modifier =
          Modifier.fillMaxWidth()
            .height(52.dp)
            .padding(bottom = 8.dp)
            .testTag("tx_save_button"),
      ) {
        if (isMutating) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            color = MaterialTheme.colorScheme.onPrimary,
            strokeWidth = 2.dp,
          )
        } else {
          Text(
            text = if (existing == null) "Lưu giao dịch" else "Cập nhật giao dịch",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
    }
  }

  if (showDatePicker) {
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = spentAtMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { pickedUtcMidnight ->
              // Preserve current time-of-day offset or use noon to stay safely in local calendar day
              spentAtMillis = pickedUtcMidnight + 12L * 60L * 60L * 1000L
            }
            showDatePicker = false
          }
        ) {
          Text("Chọn")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) { Text("Hủy") }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Xóa giao dịch này?") },
      text = { Text("Hành động này không thể hoàn tác.") },
      confirmButton = {
        Button(
          onClick = {
            showDeleteConfirm = false
            onDelete()
          },
          colors = ButtonDefaults.buttonColors(containerColor = ExpenseCoral),
        ) {
          Text("Xóa")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) { Text("Hủy") }
      },
    )
  }
}
