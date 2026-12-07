package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Family
import com.example.ui.components.MemberAvatar
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.viewmodel.FamilyDashboardData
import com.example.util.Formatters

@Composable
fun FamilyTab(
  data: FamilyDashboardData,
  currentUserId: String,
  onEditFamilySettings: () -> Unit,
  onSwitchFamily: (String) -> Unit,
  onOpenCreateOrJoin: () -> Unit,
  onLeaveFamily: (String) -> Unit,
  onSignOut: () -> Unit,
  onShowMessage: (String) -> Unit,
) {
  val family = data.activeFamily ?: return
  val isOwner = family.ownerId == currentUserId
  val context = LocalContext.current
  var confirmLeave by remember { mutableStateOf(false) }
  var confirmSignOut by remember { mutableStateOf(false) }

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
          Text(
            text = "Gia đình & Thành viên",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          if (isOwner) {
            IconButton(
              onClick = onEditFamilySettings,
              modifier = Modifier.testTag("edit_family_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Chỉnh sửa thông tin gia đình",
              )
            }
          }
        }
      }

      item {
        Card(
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Text(
              text = family.name,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "${data.members.size} thành viên • Ngân sách ${Formatters.formatVnd(family.monthlyBudget)}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text(
                    text = "Mã mời thành viên",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                  Text(
                    text = family.inviteCode,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.testTag("family_invite_code_text"),
                  )
                }

                Row {
                  IconButton(
                    onClick = {
                      val clipboard =
                        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                      clipboard.setPrimaryClip(
                        ClipData.newPlainText("Mã mời Quỹ Gia Đình", family.inviteCode)
                      )
                      onShowMessage("Đã sao chép mã mời ${family.inviteCode}")
                    },
                    modifier = Modifier.testTag("copy_invite_code_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.ContentCopy,
                      contentDescription = "Sao chép mã mời",
                      tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                  }
                  IconButton(
                    onClick = {
                      val shareIntent =
                        Intent(Intent.ACTION_SEND).apply {
                          type = "text/plain"
                          putExtra(
                            Intent.EXTRA_TEXT,
                            "Tham gia quỹ \"${family.name}\" trên ứng dụng Quỹ Gia Đình với mã mời: ${family.inviteCode}",
                          )
                        }
                      context.startActivity(
                        Intent.createChooser(shareIntent, "Chia sẻ mã mời gia đình")
                      )
                    },
                    modifier = Modifier.testTag("share_invite_code_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Share,
                      contentDescription = "Chia sẻ mã mời",
                      tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                  }
                }
              }
            }
          }
        }
      }

      item {
        Text(
          text = "Đóng góp trong ${Formatters.formatMonthLabel(data.selectedMonthKey).lowercase()}",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }

      items(data.memberContributions, key = { it.member.userId }) { contribution ->
        val member = contribution.member
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            MemberAvatar(
              name = member.displayName,
              photoUrl = member.photoUrl,
              size = 44.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = member.displayName,
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                if (member.userId == currentUserId) {
                  Text(
                    text = " (Bạn)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
              Text(
                text = if (member.role == "OWNER") "Trưởng nhóm" else "Thành viên",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "-${Formatters.formatVnd(contribution.spentAmount)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = ExpenseCoral,
              )
              if (contribution.incomeAmount > 0L) {
                Text(
                  text = "+${Formatters.formatVnd(contribution.incomeAmount)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = IncomeEmerald,
                )
              }
            }
          }
        }
      }

      if (data.families.size > 1) {
        item {
          Text(
            text = "Chuyển đổi quỹ gia đình",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 6.dp),
          )
        }
        items(data.families, key = { it.id }) { fam: Family ->
          val isActive = fam.id == family.id
          Card(
            shape = RoundedCornerShape(16.dp),
            colors =
              CardDefaults.cardColors(
                containerColor =
                  if (isActive) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surface
              ),
            onClick = { if (!isActive) onSwitchFamily(fam.id) },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = fam.name,
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text = "Mã: ${fam.inviteCode}",
                  style = MaterialTheme.typography.bodySmall,
                )
              }
              if (isActive) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = "Đang chọn",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }

      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedButton(
            onClick = onOpenCreateOrJoin,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_or_join_family_button"),
          ) {
            Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Tạo mới hoặc tham gia gia đình khác")
          }

          if (!isOwner) {
            OutlinedButton(
              onClick = { confirmLeave = true },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("leave_family_button"),
            ) {
              Text("Rời khỏi quỹ gia đình này", color = ExpenseCoral)
            }
          }

          Button(
            onClick = { confirmSignOut = true },
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface,
              ),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.Logout,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Đăng xuất tài khoản Google")
          }
        }
      }
    }
  }

  if (confirmLeave) {
    AlertDialog(
      onDismissRequest = { confirmLeave = false },
      title = { Text("Rời khỏi quỹ gia đình?") },
      text = {
        Text("Bạn sẽ không còn xem hoặc ghi nhận chi tiêu trong \"${family.name}\" nữa.")
      },
      confirmButton = {
        Button(
          onClick = {
            confirmLeave = false
            onLeaveFamily(family.id)
          }
        ) {
          Text("Rời khỏi")
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmLeave = false }) { Text("Hủy") }
      },
    )
  }

  if (confirmSignOut) {
    AlertDialog(
      onDismissRequest = { confirmSignOut = false },
      title = { Text("Đăng xuất?") },
      text = { Text("Dữ liệu gia đình vẫn được lưu trữ an toàn khi bạn đăng nhập lại.") },
      confirmButton = {
        Button(
          onClick = {
            confirmSignOut = false
            onSignOut()
          }
        ) {
          Text("Đăng xuất")
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmSignOut = false }) { Text("Ở lại") }
      },
    )
  }
}
