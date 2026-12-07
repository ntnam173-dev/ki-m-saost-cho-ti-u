package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.ExpenseTransaction
import com.example.data.model.TransactionType
import com.example.data.model.categoryColor
import com.example.data.model.categoryIcon
import com.example.data.model.categoryLabel
import com.example.data.model.parseTransactionType
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.TerracottaSecondary
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.CategoryBreakdownItem
import com.example.ui.viewmodel.DailyBarPoint
import com.example.util.Formatters

@Composable
fun MonthSelectorBar(
  monthKey: String,
  onPreviousMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onCurrentMonth: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(50),
    color = MaterialTheme.colorScheme.surfaceVariant,
    modifier = modifier,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
    ) {
      IconButton(
        onClick = onPreviousMonth,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("prev_month_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
          contentDescription = "Tháng trước",
          tint = MaterialTheme.colorScheme.onSurface,
        )
      }
      Text(
        text = Formatters.formatMonthLabel(monthKey),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier =
          Modifier.clip(RoundedCornerShape(12.dp))
            .clickable { onCurrentMonth() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
      )
      IconButton(
        onClick = onNextMonth,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("next_month_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
          contentDescription = "Tháng sau",
          tint = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}

@Composable
fun MemberAvatar(
  name: String,
  photoUrl: String?,
  size: Dp = 36.dp,
  modifier: Modifier = Modifier,
) {
  val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "G"
  if (!photoUrl.isNullOrBlank()) {
    AsyncImage(
      model = photoUrl,
      contentDescription = "Ảnh đại diện $name",
      contentScale = ContentScale.Crop,
      modifier =
        modifier
          .size(size)
          .clip(CircleShape)
          .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
    )
  } else {
    Surface(
      shape = CircleShape,
      color = MaterialTheme.colorScheme.primaryContainer,
      modifier = modifier.size(size).border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Text(
          text = initial,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
      }
    }
  }
}

@Composable
fun HeroBudgetCard(
  familyName: String,
  totalExpense: Long,
  totalIncome: Long,
  monthlyBudget: Long,
  onEditBudgetClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val ratio =
    if (monthlyBudget > 0L) (totalExpense.toFloat() / monthlyBudget.toFloat()) else 0f
  val animatedProgress by animateFloatAsState(
    targetValue = ratio.coerceIn(0f, 1f),
    animationSpec = tween(durationMillis = 600),
    label = "budgetProgress",
  )
  val isOverBudget = monthlyBudget > 0L && totalExpense > monthlyBudget
  val isNearLimit = monthlyBudget > 0L && !isOverBudget && ratio >= 0.8f
  val remaining = monthlyBudget - totalExpense

  val barColor =
    when {
      isOverBudget -> Color(0xFFFFB4A9)
      isNearLimit -> Color(0xFFFFD166)
      else -> Color(0xFF95D5B2)
    }

  Card(
    shape = RoundedCornerShape(24.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .background(
            Brush.linearGradient(
              colors = listOf(EmeraldDeep, EmeraldPrimary, Color(0xFF1E7E53))
            )
          )
    ) {
      // Subtle atmospheric geometric circles drawn behind content
      Canvas(modifier = Modifier.matchParentSize()) {
        drawCircle(
          color = Color.White.copy(alpha = 0.06f),
          radius = size.height * 0.65f,
          center = Offset(size.width * 0.92f, size.height * 0.12f),
        )
        drawCircle(
          color = Color.White.copy(alpha = 0.04f),
          radius = size.height * 0.45f,
          center = Offset(size.width * 0.12f, size.height * 0.95f),
        )
      }

      Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = familyName,
              style = MaterialTheme.typography.labelLarge,
              color = Color.White.copy(alpha = 0.85f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Tổng chi tháng này",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.72f),
            )
          }
          Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.16f),
            modifier =
              Modifier.clip(RoundedCornerShape(50))
                .clickable { onEditBudgetClick() }
                .testTag("hero_edit_budget_chip"),
          ) {
            Text(
              text =
                if (monthlyBudget > 0L) {
                  "Mục tiêu: ${Formatters.formatCompactVnd(monthlyBudget)}"
                } else {
                  "Đặt ngân sách"
                },
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
          text = Formatters.formatVnd(totalExpense),
          style = MaterialTheme.typography.displaySmall,
          color = Color.White,
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (monthlyBudget > 0L) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.2f))
          ) {
            Box(
              modifier =
                Modifier.fillMaxWidth(animatedProgress)
                  .height(10.dp)
                  .clip(RoundedCornerShape(50))
                  .background(barColor)
            )
          }

          Spacer(modifier = Modifier.height(8.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text =
                if (isOverBudget) {
                  "Vượt ${Formatters.formatVnd(kotlin.math.abs(remaining))}"
                } else {
                  "Còn lại ${Formatters.formatVnd(remaining)}"
                },
              style = MaterialTheme.typography.labelMedium,
              color = if (isOverBudget) Color(0xFFFFCEC7) else Color.White.copy(alpha = 0.9f),
            )
            Text(
              text = "${(ratio * 100).toInt()}%",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White.copy(alpha = 0.13f),
            modifier = Modifier.weight(1f),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.ArrowDownward,
                contentDescription = null,
                tint = Color(0xFF95D5B2),
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text(
                  text = "Thu nhập",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.75f),
                )
                Text(
                  text = Formatters.formatCompactVnd(totalIncome),
                  style = MaterialTheme.typography.titleSmall,
                  color = Color.White,
                )
              }
            }
          }

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White.copy(alpha = 0.13f),
            modifier = Modifier.weight(1f),
          ) {
            val net = totalIncome - totalExpense
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.ArrowUpward,
                contentDescription = null,
                tint = if (net >= 0) Color(0xFF95D5B2) else Color(0xFFFFB4A9),
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text(
                  text = "Chênh lệch",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.75f),
                )
                Text(
                  text = (if (net > 0) "+" else "") + Formatters.formatCompactVnd(net),
                  style = MaterialTheme.typography.titleSmall,
                  color = Color.White,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun CategoryDonutChartCard(
  breakdowns: List<CategoryBreakdownItem>,
  totalExpense: Long,
  modifier: Modifier = Modifier,
) {
  val activeSlices = breakdowns.filter { it.spentAmount > 0L }
  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Text(
        text = "Cơ cấu chi tiêu",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(14.dp))

      if (activeSlices.isEmpty() || totalExpense <= 0L) {
        Text(
          text = "Chưa có khoản chi nào trong tháng này để vẽ biểu đồ.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(132.dp),
          ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
              val strokeWidth = 22.dp.toPx()
              var startAngle = -90f
              activeSlices.forEach { slice ->
                val sweep = (slice.spentAmount.toFloat() / totalExpense.toFloat()) * 360f
                val gap = if (activeSlices.size > 1) 3f else 0f
                drawArc(
                  color = slice.category.accentColor,
                  startAngle = startAngle,
                  sweepAngle = (sweep - gap).coerceAtLeast(1f),
                  useCenter = false,
                  style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                )
                startAngle += sweep
              }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = "${activeSlices.size} mục",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = Formatters.formatCompactVnd(totalExpense),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }

          Spacer(modifier = Modifier.width(16.dp))

          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            activeSlices.take(5).forEach { slice ->
              val pct = ((slice.spentAmount.toFloat() / totalExpense.toFloat()) * 100).toInt()
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f),
                ) {
                  Box(
                    modifier =
                      Modifier.size(10.dp)
                        .clip(CircleShape)
                        .background(slice.category.accentColor)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = slice.category.labelVi,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "$pct%",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun WeeklySpendBarChartCard(
  series: List<DailyBarPoint>,
  modifier: Modifier = Modifier,
) {
  val maxAmount = (series.maxOfOrNull { it.amount } ?: 0L).coerceAtLeast(1L)
  val barColor = TerracottaSecondary
  val trackColor = MaterialTheme.colorScheme.surfaceVariant

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Text(
        text = "Nhịp chi tiêu theo tuần",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth().height(130.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Bottom,
      ) {
        series.forEach { point ->
          val fraction = (point.amount.toFloat() / maxAmount.toFloat()).coerceIn(0f, 1f)
          Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = if (point.amount > 0L) Formatters.formatCompactVnd(point.amount) else "0",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
              modifier = Modifier.fillMaxWidth().weight(1f),
              contentAlignment = Alignment.BottomCenter,
            ) {
              Canvas(modifier = Modifier.fillMaxSize()) {
                val barW = size.width * 0.52f
                val left = (size.width - barW) / 2f
                drawRoundRect(
                  color = trackColor,
                  topLeft = Offset(left, 0f),
                  size = Size(barW, size.height),
                  cornerRadius = CornerRadius(12f, 12f),
                )
                if (point.amount > 0L) {
                  val fillH = (size.height * fraction).coerceAtLeast(12f)
                  drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, size.height - fillH),
                    size = Size(barW, fillH),
                    cornerRadius = CornerRadius(12f, 12f),
                  )
                }
              }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = point.label,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }
  }
}

@Composable
fun TransactionItemCard(
  transaction: ExpenseTransaction,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val txType = parseTransactionType(transaction.type)
  val catColor = categoryColor(transaction.type, transaction.category)
  val catIcon = categoryIcon(transaction.type, transaction.category)
  val catLabel = categoryLabel(transaction.type, transaction.category)
  val amountColor = if (txType == TransactionType.EXPENSE) ExpenseCoral else IncomeEmerald
  val signPrefix = if (txType == TransactionType.EXPENSE) "-" else "+"

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onClick)
        .testTag("transaction_card_${transaction.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = catColor.copy(alpha = 0.14f),
        modifier = Modifier.size(44.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = catIcon,
            contentDescription = catLabel,
            tint = catColor,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = transaction.title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "$catLabel • ${transaction.memberName}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (!transaction.note.isNullOrBlank()) {
          Text(
            text = transaction.note,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Spacer(modifier = Modifier.width(10.dp))

      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = "$signPrefix${Formatters.formatVnd(transaction.amount)}",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = amountColor,
        )
        Text(
          text = Formatters.formatTimeOnly(transaction.spentAtMillis),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun budgetProgressColor(ratio: Float): Color =
  when {
    ratio >= 1.0f -> ExpenseCoral
    ratio >= 0.85f -> WarningAmber
    ratio >= 0.65f -> AmberTertiary
    else -> EmeraldPrimary
  }
