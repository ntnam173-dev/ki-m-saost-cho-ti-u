package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CategoryBudget
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseTransaction
import com.example.data.model.Family
import com.example.data.model.FamilyMember
import com.example.data.model.TransactionType
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.parseExpenseCategory
import com.example.data.model.parseTransactionType
import com.example.data.repository.FamilyBudgetRepository
import com.example.util.Formatters
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import java.util.Calendar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CategoryBreakdownItem(
  val category: ExpenseCategory,
  val spentAmount: Long,
  val limitAmount: Long?,
) {
  val ratio: Float
    get() =
      if (limitAmount != null && limitAmount > 0L) {
        spentAmount.toFloat() / limitAmount.toFloat()
      } else {
        0f
      }
}

data class DailyBarPoint(
  val label: String,
  val amount: Long,
)

data class MemberContribution(
  val member: FamilyMember,
  val spentAmount: Long,
  val incomeAmount: Long,
)

data class FamilyDashboardData(
  val userProfile: UserProfile?,
  val families: List<Family>,
  val activeFamily: Family?,
  val members: List<FamilyMember>,
  val categoryBudgets: List<CategoryBudget>,
  val allExpenses: List<ExpenseTransaction>,
  val selectedMonthKey: String,
  val monthTransactions: List<ExpenseTransaction>,
  val totalExpense: Long,
  val totalIncome: Long,
  val categoryBreakdowns: List<CategoryBreakdownItem>,
  val alertCategories: List<CategoryBreakdownItem>,
  val dailySpendSeries: List<DailyBarPoint>,
  val memberContributions: List<MemberContribution>,
)

@OptIn(ExperimentalCoroutinesApi::class)
class FamilyBudgetViewModel(
  private val repository: FamilyBudgetRepository,
  private val currentUserId: String,
  private val currentUserName: String,
  private val currentUserPhotoUrl: String?,
  firebaseUser: FirebaseUser,
) : ViewModel() {

  private val _selectedMonthKey = MutableStateFlow(Formatters.currentMonthKey())
  val selectedMonthKey: StateFlow<String> = _selectedMonthKey.asStateFlow()

  private val _isMutating = MutableStateFlow(false)
  val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

  private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val events = _events.asSharedFlow()

  init {
    viewModelScope.launch {
      repository.ensureUserProfile(firebaseUser).onFailure { error ->
        _events.tryEmit(error.localizedMessage ?: "Không thể đồng bộ hồ sơ người dùng.")
      }
    }
  }

  private fun <T> Flow<T>.unwrapFirestoreErrors(
    contextLabel: String
  ): Flow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $contextLabel", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Không thể tải $contextLabel"))
      }

  private val userProfileFlow: Flow<UserProfile?> = repository.observeUserProfile(currentUserId)

  private val familiesFlow: Flow<List<Family>> = repository.observeUserFamilies(currentUserId)

  private val activeFamilyFlow: Flow<Pair<UserProfile?, List<Family>>> =
    combine(userProfileFlow, familiesFlow) { profile, families -> profile to families }

  private val resolvedActiveFamilyIdFlow: Flow<String?> =
    activeFamilyFlow
      .map { (profile, families) ->
        val preferred = profile?.activeFamilyId
        if (preferred != null && families.any { it.id == preferred }) {
          preferred
        } else {
          families.firstOrNull()?.id
        }
      }
      .distinctUntilChanged()

  private data class FamilyScopedStreams(
    val members: List<FamilyMember>,
    val budgets: List<CategoryBudget>,
    val expenses: List<ExpenseTransaction>,
  )

  private val familyScopedStreamsFlow: Flow<FamilyScopedStreams> =
    resolvedActiveFamilyIdFlow.flatMapLatest { familyId ->
      if (familyId.isNullOrBlank()) {
        flowOf(FamilyScopedStreams(emptyList(), emptyList(), emptyList()))
      } else {
        combine(
          repository.observeFamilyMembers(familyId),
          repository.observeCategoryBudgets(familyId),
          repository.observeExpenses(familyId),
        ) { members, budgets, expenses ->
          FamilyScopedStreams(members = members, budgets = budgets, expenses = expenses)
        }
      }
    }

  val dashboardState: StateFlow<UiState<FamilyDashboardData>> =
    combine(
        activeFamilyFlow,
        familyScopedStreamsFlow,
        _selectedMonthKey,
      ) { (profile, families), scoped, monthKey ->
        val activeFamily =
          profile?.activeFamilyId?.let { id -> families.firstOrNull { it.id == id } }
            ?: families.firstOrNull()

        if (activeFamily != null) {
          viewModelScope.launch {
            repository.syncMemberUidsIfNeeded(
              family = activeFamily,
              members = scoped.members,
              budgets = scoped.budgets,
              expenses = scoped.expenses,
            )
          }
        }

        val monthTx =
          scoped.expenses
            .filter { it.monthKey == monthKey }
            .sortedByDescending { it.spentAtMillis }

        val monthExpensesOnly =
          monthTx.filter { parseTransactionType(it.type) == TransactionType.EXPENSE }
        val monthIncomeOnly =
          monthTx.filter { parseTransactionType(it.type) == TransactionType.INCOME }

        val totalExpense = monthExpensesOnly.sumOf { it.amount }
        val totalIncome = monthIncomeOnly.sumOf { it.amount }

        val budgetMap = scoped.budgets.associateBy { parseExpenseCategory(it.category) }
        val spentByCategory =
          monthExpensesOnly
            .groupBy { parseExpenseCategory(it.category) }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        val breakdowns =
          ExpenseCategory.entries
            .map { cat ->
              CategoryBreakdownItem(
                category = cat,
                spentAmount = spentByCategory[cat] ?: 0L,
                limitAmount = budgetMap[cat]?.limitAmount,
              )
            }
            .sortedWith(
              compareByDescending<CategoryBreakdownItem> { it.spentAmount }
                .thenByDescending { it.limitAmount ?: 0L }
            )

        val alertCategories =
          breakdowns.filter { item ->
            val limit = item.limitAmount
            limit != null && limit > 0L && item.spentAmount.toFloat() / limit.toFloat() >= 0.85f
          }

        val dailySeries = buildDailySeries(monthKey, monthExpensesOnly)

        val memberContributions =
          scoped.members.map { member ->
            val memTx = monthTx.filter { it.userId == member.userId }
            MemberContribution(
              member = member,
              spentAmount =
                memTx
                  .filter { parseTransactionType(it.type) == TransactionType.EXPENSE }
                  .sumOf { it.amount },
              incomeAmount =
                memTx
                  .filter { parseTransactionType(it.type) == TransactionType.INCOME }
                  .sumOf { it.amount },
            )
          }

        FamilyDashboardData(
          userProfile = profile,
          families = families,
          activeFamily = activeFamily,
          members = scoped.members,
          categoryBudgets = scoped.budgets,
          allExpenses = scoped.expenses.sortedByDescending { it.spentAtMillis },
          selectedMonthKey = monthKey,
          monthTransactions = monthTx,
          totalExpense = totalExpense,
          totalIncome = totalIncome,
          categoryBreakdowns = breakdowns,
          alertCategories = alertCategories,
          dailySpendSeries = dailySeries,
          memberContributions = memberContributions,
        )
      }
      .unwrapFirestoreErrors("dữ liệu chi tiêu gia đình")
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  private fun buildDailySeries(
    monthKey: String,
    monthExpenses: List<ExpenseTransaction>,
  ): List<DailyBarPoint> {
    // 4 weekly buckets across the selected month (Tuần 1..4) for clear comparative bar visualization
    val buckets = LongArray(4)
    val cal = Calendar.getInstance()
    monthExpenses.forEach { tx ->
      cal.timeInMillis = tx.spentAtMillis
      val day = cal.get(Calendar.DAY_OF_MONTH)
      val idx =
        when {
          day <= 7 -> 0
          day <= 14 -> 1
          day <= 21 -> 2
          else -> 3
        }
      buckets[idx] += tx.amount
    }
    return listOf(
      DailyBarPoint("Tuần 1", buckets[0]),
      DailyBarPoint("Tuần 2", buckets[1]),
      DailyBarPoint("Tuần 3", buckets[2]),
      DailyBarPoint("Tuần 4", buckets[3]),
    )
  }

  fun shiftMonth(delta: Int) {
    _selectedMonthKey.value = Formatters.shiftMonthKey(_selectedMonthKey.value, delta)
  }

  fun resetToCurrentMonth() {
    _selectedMonthKey.value = Formatters.currentMonthKey()
  }

  fun createFamily(name: String, monthlyBudget: Long) {
    if (_isMutating.value) return
    viewModelScope.launch {
      _isMutating.value = true
      val res =
        repository.createFamily(
          name = name,
          monthlyBudget = monthlyBudget,
          displayName = currentUserName,
          photoUrl = currentUserPhotoUrl,
        )
      _isMutating.value = false
      res.fold(
        onSuccess = { _events.tryEmit("Đã tạo quỹ gia đình thành công!") },
        onFailure = { _events.tryEmit(it.localizedMessage ?: "Không thể tạo gia đình.") },
      )
    }
  }

  fun joinFamily(inviteCode: String) {
    if (_isMutating.value) return
    viewModelScope.launch {
      _isMutating.value = true
      val res =
        repository.joinFamilyByInviteCode(
          rawInviteCode = inviteCode,
          displayName = currentUserName,
          photoUrl = currentUserPhotoUrl,
        )
      _isMutating.value = false
      res.fold(
        onSuccess = { _events.tryEmit("Đã tham gia quỹ gia đình!") },
        onFailure = { _events.tryEmit(it.localizedMessage ?: "Không thể tham gia gia đình.") },
      )
    }
  }

  fun switchFamily(familyId: String) {
    viewModelScope.launch {
      repository.switchActiveFamily(familyId).onFailure {
        _events.tryEmit(it.localizedMessage ?: "Không thể chuyển gia đình.")
      }
    }
  }

  fun updateFamilySettings(
    family: Family,
    newName: String,
    newBudget: Long,
  ) {
    if (_isMutating.value) return
    viewModelScope.launch {
      _isMutating.value = true
      val res =
        repository.updateFamilySettings(
          familyId = family.id,
          name = newName,
          monthlyBudget = newBudget,
          inviteCode = family.inviteCode,
        )
      _isMutating.value = false
      res.fold(
        onSuccess = { _events.tryEmit("Đã cập nhật cài đặt quỹ gia đình.") },
        onFailure = { _events.tryEmit(it.localizedMessage ?: "Không thể cập nhật cài đặt.") },
      )
    }
  }

  fun saveCategoryBudget(
    family: Family,
    category: ExpenseCategory,
    limitAmount: Long,
    isExisting: Boolean,
  ) {
    if (_isMutating.value) return
    viewModelScope.launch {
      _isMutating.value = true
      val res =
        repository.upsertCategoryBudget(
          familyId = family.id,
          category = category,
          limitAmount = limitAmount,
          memberUids = family.memberUids,
          isExisting = isExisting,
        )
      _isMutating.value = false
      res.fold(
        onSuccess = { _events.tryEmit("Đã lưu hạn mức ${category.labelVi}.") },
        onFailure = { _events.tryEmit(it.localizedMessage ?: "Không thể lưu hạn mức.") },
      )
    }
  }

  fun deleteCategoryBudget(familyId: String, category: ExpenseCategory) {
    if (_isMutating.value) return
    viewModelScope.launch {
      _isMutating.value = true
      val res = repository.deleteCategoryBudget(familyId, category)
      _isMutating.value = false
      res.fold(
        onSuccess = { _events.tryEmit("Đã xóa hạn mức ${category.labelVi}.") },
        onFailure = { _events.tryEmit(it.localizedMessage ?: "Không thể xóa hạn mức.") },
      )
    }
  }

  fun saveTransaction(
    family: Family,
    existingExpenseId: String?,
    type: TransactionType,
    amount: Long,
    categoryKey: String,
    title: String,
    note: String?,
    spentAtMillis: Long,
    onDone: () -> Unit,
  ) {
    if (_isMutating.value) return
    viewModelScope.launch {
      _isMutating.value = true
      val res =
        if (existingExpenseId == null) {
          repository.addExpense(
            familyId = family.id,
            memberName = currentUserName,
            memberPhotoUrl = currentUserPhotoUrl,
            type = type,
            amount = amount,
            categoryKey = categoryKey,
            title = title,
            note = note,
            spentAtMillis = spentAtMillis,
            memberUids = family.memberUids,
          )
        } else {
          repository.updateExpense(
            familyId = family.id,
            expenseId = existingExpenseId,
            type = type,
            amount = amount,
            categoryKey = categoryKey,
            title = title,
            note = note,
            spentAtMillis = spentAtMillis,
          )
        }
      _isMutating.value = false
      res.fold(
        onSuccess = {
          _selectedMonthKey.value = Formatters.monthKeyFromMillis(spentAtMillis)
          _events.tryEmit(
            if (existingExpenseId == null) "Đã ghi giao dịch mới." else "Đã cập nhật giao dịch."
          )
          onDone()
        },
        onFailure = { _events.tryEmit(it.localizedMessage ?: "Không thể lưu giao dịch.") },
      )
    }
  }

  fun deleteTransaction(familyId: String, expenseId: String, onDone: () -> Unit) {
    if (_isMutating.value) return
    viewModelScope.launch {
      _isMutating.value = true
      val res = repository.deleteExpense(familyId, expenseId)
      _isMutating.value = false
      res.fold(
        onSuccess = {
          _events.tryEmit("Đã xóa giao dịch.")
          onDone()
        },
        onFailure = { _events.tryEmit(it.localizedMessage ?: "Không thể xóa giao dịch.") },
      )
    }
  }

  fun leaveFamily(familyId: String) {
    if (_isMutating.value) return
    viewModelScope.launch {
      _isMutating.value = true
      val res = repository.leaveFamily(familyId)
      _isMutating.value = false
      res.fold(
        onSuccess = { _events.tryEmit("Bạn đã rời khỏi quỹ gia đình.") },
        onFailure = { _events.tryEmit(it.localizedMessage ?: "Không thể rời khỏi gia đình.") },
      )
    }
  }

  private companion object {
    const val TAG = "FamilyBudgetVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
