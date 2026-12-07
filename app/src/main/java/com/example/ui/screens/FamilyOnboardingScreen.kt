package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddHome
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.util.Formatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FamilyOnboardingScreen(
  userName: String,
  isMutating: Boolean,
  onCreateFamily: (name: String, monthlyBudget: Long) -> Unit,
  onJoinFamily: (inviteCode: String) -> Unit,
  onSignOut: () -> Unit,
  onCancelIfOptional: (() -> Unit)? = null,
) {
  val firstName = userName.trim().split(" ").lastOrNull()?.ifEmpty { "Bạn" } ?: "Bạn"
  var familyName by remember { mutableStateOf("Gia đình $firstName") }
  var budgetInput by remember { mutableStateOf("20000000") }
  var inviteCodeInput by remember { mutableStateOf("") }
  var selectedMode by remember { mutableStateOf(0) } // 0 = create, 1 = join

  val presetBudgets = listOf(10_000_000L, 15_000_000L, 20_000_000L, 30_000_000L, 50_000_000L)

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .safeDrawingPadding(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .widthIn(max = 560.dp)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Chào $firstName!",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Bắt đầu bằng cách tạo quỹ mới hoặc tham gia cùng người thân.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (onCancelIfOptional == null) {
          IconButton(
            onClick = onSignOut,
            modifier = Modifier.testTag("onboarding_sign_out_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.Logout,
              contentDescription = "Đăng xuất",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color =
            if (selectedMode == 0) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant,
          modifier =
            Modifier.weight(1f)
              .clickable { selectedMode = 0 }
              .testTag("mode_create_family_tab"),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(14.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.AddHome,
              contentDescription = null,
              tint =
                if (selectedMode == 0) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Tạo quỹ mới",
              style = MaterialTheme.typography.titleSmall,
              color =
                if (selectedMode == 0) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(16.dp),
          color =
            if (selectedMode == 1) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant,
          modifier =
            Modifier.weight(1f)
              .clickable { selectedMode = 1 }
              .testTag("mode_join_family_tab"),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(14.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.GroupAdd,
              contentDescription = null,
              tint =
                if (selectedMode == 1) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Nhập mã mời",
              style = MaterialTheme.typography.titleSmall,
              color =
                if (selectedMode == 1) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(20.dp))

      if (selectedMode == 0) {
        Card(
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(20.dp)) {
            Text(
              text = "Thông tin quỹ gia đình",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
              value = familyName,
              onValueChange = { if (it.length <= 60) familyName = it },
              label = { Text("Tên gia đình") },
              placeholder = { Text("Ví dụ: Gia đình An & Bình") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("create_family_name_input"),
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
              value = budgetInput,
              onValueChange = { raw ->
                val digits = raw.filter { it.isDigit() }
                if (digits.length <= 11) budgetInput = digits
              },
              label = { Text("Ngân sách chi tiêu tháng (VNĐ)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              supportingText = {
                val parsed = budgetInput.toLongOrNull() ?: 0L
                Text("Mục tiêu: ${Formatters.formatVnd(parsed)}")
              },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("create_family_budget_input"),
            )

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              presetBudgets.forEach { preset ->
                FilterChip(
                  selected = budgetInput.toLongOrNull() == preset,
                  onClick = { budgetInput = preset.toString() },
                  label = { Text(Formatters.formatCompactVnd(preset)) },
                )
              }
            }

            Spacer(modifier = Modifier.height(18.dp))

            val parsedBudget = budgetInput.toLongOrNull() ?: 0L
            Button(
              onClick = { onCreateFamily(familyName, parsedBudget) },
              enabled = !isMutating && familyName.isNotBlank(),
              shape = RoundedCornerShape(14.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .height(50.dp)
                  .testTag("create_family_submit_button"),
            ) {
              if (isMutating) {
                CircularProgressIndicator(
                  modifier = Modifier.size(20.dp),
                  color = MaterialTheme.colorScheme.onPrimary,
                  strokeWidth = 2.dp,
                )
              } else {
                Text(
                  text = "Tạo quỹ gia đình",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      } else {
        Card(
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(20.dp)) {
            Text(
              text = "Tham gia quỹ gia đình hiện có",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text =
                "Nhập mã mời 6 ký tự từ người tạo quỹ gia đình để cùng xem và ghi nhận chi tiêu.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
              value = inviteCodeInput,
              onValueChange = { raw ->
                val cleaned = raw.uppercase().filter { it.isLetterOrDigit() }.take(6)
                inviteCodeInput = cleaned
              },
              label = { Text("Mã mời 6 ký tự") },
              placeholder = { Text("Ví dụ: GD8492") },
              keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("join_family_code_input"),
            )

            Spacer(modifier = Modifier.height(18.dp))

            Button(
              onClick = { onJoinFamily(inviteCodeInput) },
              enabled = !isMutating && inviteCodeInput.length == 6,
              shape = RoundedCornerShape(14.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .height(50.dp)
                  .testTag("join_family_submit_button"),
            ) {
              if (isMutating) {
                CircularProgressIndicator(
                  modifier = Modifier.size(20.dp),
                  color = MaterialTheme.colorScheme.onPrimary,
                  strokeWidth = 2.dp,
                )
              } else {
                Text(
                  text = "Tham gia gia đình",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }

      if (onCancelIfOptional != null) {
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(
          onClick = onCancelIfOptional,
          modifier = Modifier.fillMaxWidth().height(48.dp),
          shape = RoundedCornerShape(14.dp),
        ) {
          Text("Quay lại")
        }
      }
    }
  }
}
