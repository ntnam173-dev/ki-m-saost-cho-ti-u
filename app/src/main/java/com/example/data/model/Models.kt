package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

enum class TransactionType(val labelVi: String) {
  EXPENSE("Chi tiêu"),
  INCOME("Thu nhập"),
}

enum class ExpenseCategory(
  val labelVi: String,
  val icon: ImageVector,
  val colorHex: Long,
) {
  FOOD("Ăn uống", Icons.Rounded.Restaurant, 0xFFD96B43),
  HOUSING("Nhà ở", Icons.Rounded.Home, 0xFF2B7A78),
  UTILITIES("Hóa đơn & Điện nước", Icons.Rounded.Bolt, 0xFFE9A825),
  TRANSPORT("Di chuyển", Icons.Rounded.DirectionsCar, 0xFF3A7CA5),
  EDUCATION("Giáo dục", Icons.Rounded.School, 0xFF6B5B95),
  HEALTH("Sức khỏe", Icons.Rounded.Favorite, 0xFFC94C4C),
  SHOPPING("Mua sắm", Icons.Rounded.ShoppingBag, 0xFFD97757),
  ENTERTAINMENT("Giải trí", Icons.Rounded.SportsEsports, 0xFF457B9D),
  OTHER("Chi khác", Icons.Rounded.MoreHoriz, 0xFF6D7B75);

  val accentColor: Color
    get() = Color(colorHex)
}

enum class IncomeCategory(
  val labelVi: String,
  val icon: ImageVector,
  val colorHex: Long,
) {
  SALARY("Lương", Icons.Rounded.Work, 0xFF146C43),
  BONUS("Thưởng", Icons.Rounded.Payments, 0xFF2D936C),
  BUSINESS("Kinh doanh", Icons.Rounded.Storefront, 0xFF3B8EA5),
  GIFT("Quà tặng / Biếu", Icons.Rounded.CardGiftcard, 0xFFE09F3E),
  OTHER_INCOME("Thu khác", Icons.Rounded.AccountBalanceWallet, 0xFF52796F);

  val accentColor: Color
    get() = Color(colorHex)
}

fun parseTransactionType(raw: String): TransactionType =
  enumValues<TransactionType>().firstOrNull { it.name == raw } ?: TransactionType.EXPENSE

fun parseExpenseCategory(raw: String): ExpenseCategory =
  enumValues<ExpenseCategory>().firstOrNull { it.name == raw } ?: ExpenseCategory.OTHER

fun parseIncomeCategory(raw: String): IncomeCategory =
  enumValues<IncomeCategory>().firstOrNull { it.name == raw } ?: IncomeCategory.OTHER_INCOME

fun categoryLabel(typeRaw: String, categoryRaw: String): String =
  when (parseTransactionType(typeRaw)) {
    TransactionType.EXPENSE -> parseExpenseCategory(categoryRaw).labelVi
    TransactionType.INCOME -> parseIncomeCategory(categoryRaw).labelVi
  }

fun categoryIcon(typeRaw: String, categoryRaw: String): ImageVector =
  when (parseTransactionType(typeRaw)) {
    TransactionType.EXPENSE -> parseExpenseCategory(categoryRaw).icon
    TransactionType.INCOME -> parseIncomeCategory(categoryRaw).icon
  }

fun categoryColor(typeRaw: String, categoryRaw: String): Color =
  when (parseTransactionType(typeRaw)) {
    TransactionType.EXPENSE -> parseExpenseCategory(categoryRaw).accentColor
    TransactionType.INCOME -> parseIncomeCategory(categoryRaw).accentColor
  }

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val email: String? = null,
  val photoUrl: String? = null,
  val activeFamilyId: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Family(
  @DocumentId val id: String = "",
  val ownerId: String = "",
  val name: String = "",
  val inviteCode: String = "",
  val monthlyBudget: Long = 0L,
  val memberUids: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FamilyMember(
  @DocumentId val id: String = "",
  val userId: String = "",
  val familyId: String = "",
  val displayName: String = "",
  val photoUrl: String? = null,
  val role: String = "MEMBER",
  val memberUids: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CategoryBudget(
  @DocumentId val id: String = "",
  val familyId: String = "",
  val ownerId: String = "",
  val category: String = ExpenseCategory.FOOD.name,
  val limitAmount: Long = 0L,
  val memberUids: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ExpenseTransaction(
  @DocumentId val id: String = "",
  val familyId: String = "",
  val userId: String = "",
  val memberName: String = "",
  val memberPhotoUrl: String? = null,
  val type: String = TransactionType.EXPENSE.name,
  val amount: Long = 0L,
  val category: String = ExpenseCategory.FOOD.name,
  val title: String = "",
  val note: String? = null,
  val spentAtMillis: Long = 0L,
  val monthKey: String = "",
  val memberUids: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)
