package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.ExpenseTransaction
import com.example.data.model.Family
import com.example.data.model.UiState
import com.example.data.repository.FamilyBudgetRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.signOutUser
import com.example.ui.screens.AddEditTransactionSheet
import com.example.ui.screens.BudgetsTab
import com.example.ui.screens.FamilyOnboardingScreen
import com.example.ui.screens.FamilyTab
import com.example.ui.screens.OverviewTab
import com.example.ui.screens.TransactionsTab
import com.example.ui.theme.QuyGiaDinhTheme
import com.example.ui.viewmodel.FamilyBudgetViewModel
import com.example.util.Formatters
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class AppTab(
  val labelVi: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val tag: String,
) {
  OVERVIEW("Tổng quan", Icons.Rounded.Home, Icons.Outlined.Home, "nav_overview"),
  TRANSACTIONS("Giao dịch", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_transactions"),
  BUDGETS("Hạn mức", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_budgets"),
  FAMILY("Gia đình", Icons.Rounded.Group, Icons.Outlined.Group, "nav_family"),
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      QuyGiaDinhTheme {
        AppContent()
      }
    }
  }
}

@Composable
fun AppContent() {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
  var isCheckingAutoSignIn by remember { mutableStateOf(Firebase.auth.currentUser == null) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  LaunchedEffect(Unit) {
    if (Firebase.auth.currentUser == null) {
      attemptAutoSignIn(
        context = context,
        credentialManager = credentialManager,
        onAuthSuccess = {
          currentUser = Firebase.auth.currentUser
          isCheckingAutoSignIn = false
        },
        onUnauthenticated = { isCheckingAutoSignIn = false },
        scope = scope,
      )
    } else {
      isCheckingAutoSignIn = false
    }
  }

  val signedInUser = currentUser
  if (signedInUser == null) {
    if (isCheckingAutoSignIn) {
      Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
      ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
      }
    } else {
      AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    }
  } else {
    key(signedInUser.uid) {
      AuthenticatedApp(
        firebaseUser = signedInUser,
        onSignOut = {
          signOutUser(credentialManager = credentialManager, scope = scope) {
            currentUser = null
          }
        },
      )
    }
  }
}

@Composable
private fun AuthenticatedApp(
  firebaseUser: FirebaseUser,
  onSignOut: () -> Unit,
) {
  val uid = firebaseUser.uid
  val displayName =
    firebaseUser.displayName?.trim()?.takeIf { it.isNotEmpty() }
      ?: firebaseUser.email?.substringBefore("@")?.takeIf { it.isNotEmpty() }
      ?: "Thành viên"
  val photoUrl = firebaseUser.photoUrl?.toString()

  val viewModel: FamilyBudgetViewModel =
    viewModel(
      key = uid,
      factory =
        viewModelFactory {
          initializer {
            val app =
              checkNotNull(this[APPLICATION_KEY]) {
                "APPLICATION_KEY missing from CreationExtras"
              }
            val databaseId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            FamilyBudgetViewModel(
              repository = FamilyBudgetRepository(db),
              currentUserId = uid,
              currentUserName = displayName,
              currentUserPhotoUrl = photoUrl,
              firebaseUser = firebaseUser,
            )
          }
        },
    )

  val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
  val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  LaunchedEffect(viewModel) {
    viewModel.events.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  var selectedTab by rememberSaveable { mutableStateOf(AppTab.OVERVIEW) }
  var showTransactionSheet by remember { mutableStateOf(false) }
  var editingTransaction by remember { mutableStateOf<ExpenseTransaction?>(null) }
  var showEditFamilyDialog by remember { mutableStateOf(false) }
  var showCreateOrJoinOverlay by remember { mutableStateOf(false) }

  if (showCreateOrJoinOverlay) {
    BackHandler { showCreateOrJoinOverlay = false }
  } else if (selectedTab != AppTab.OVERVIEW) {
    BackHandler { selectedTab = AppTab.OVERVIEW }
  }

  when (val state = dashboardState) {
    is UiState.Loading -> {
      Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Box(
          modifier = Modifier.fillMaxSize().padding(padding),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = "Đang tải quỹ gia đình...",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    is UiState.Error -> {
      Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Box(
          modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "Không thể kết nối dữ liệu",
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = state.message,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onSignOut) {
              Text("Đăng xuất và thử lại")
            }
          }
        }
      }
    }

    is UiState.Success -> {
      val data = state.data
      val activeFamily = data.activeFamily

      if (activeFamily == null || showCreateOrJoinOverlay) {
        Scaffold(
          snackbarHost = { SnackbarHost(snackbarHostState) },
          contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { innerPadding ->
          Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            FamilyOnboardingScreen(
              userName = displayName,
              isMutating = isMutating,
              onCreateFamily = { name, budget ->
                viewModel.createFamily(name, budget)
                showCreateOrJoinOverlay = false
              },
              onJoinFamily = { code ->
                viewModel.joinFamily(code)
                showCreateOrJoinOverlay = false
              },
              onSignOut = onSignOut,
              onCancelIfOptional =
                if (activeFamily != null) {
                  { showCreateOrJoinOverlay = false }
                } else null,
            )
          }
        }
      } else {
        val isOwner = activeFamily.ownerId == uid

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
          val isExpandedLayout = maxWidth >= 600.dp

          Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
              if (!isExpandedLayout) {
                NavigationBar(windowInsets = WindowInsets.navigationBars) {
                  AppTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    NavigationBarItem(
                      selected = selected,
                      onClick = { selectedTab = tab },
                      icon = {
                        Icon(
                          imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                          contentDescription = tab.labelVi,
                        )
                      },
                      label = { Text(tab.labelVi) },
                      modifier = Modifier.testTag(tab.tag),
                    )
                  }
                }
              }
            },
            floatingActionButton = {
              if (selectedTab == AppTab.OVERVIEW || selectedTab == AppTab.TRANSACTIONS) {
                if (isExpandedLayout) {
                  ExtendedFloatingActionButton(
                    onClick = {
                      editingTransaction = null
                      showTransactionSheet = true
                    },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Ghi thu/chi") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_add_transaction"),
                  )
                } else {
                  FloatingActionButton(
                    onClick = {
                      editingTransaction = null
                      showTransactionSheet = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("fab_add_transaction"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Add,
                      contentDescription = "Ghi giao dịch mới",
                    )
                  }
                }
              }
            },
          ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
              if (isExpandedLayout) {
                NavigationRail(modifier = Modifier.fillMaxHeight()) {
                  Spacer(modifier = Modifier.height(12.dp))
                  AppTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    NavigationRailItem(
                      selected = selected,
                      onClick = { selectedTab = tab },
                      icon = {
                        Icon(
                          imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                          contentDescription = tab.labelVi,
                        )
                      },
                      label = { Text(tab.labelVi) },
                      modifier = Modifier.testTag(tab.tag),
                    )
                  }
                }
              }

              Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                when (selectedTab) {
                  AppTab.OVERVIEW ->
                    OverviewTab(
                      data = data,
                      onPreviousMonth = { viewModel.shiftMonth(-1) },
                      onNextMonth = { viewModel.shiftMonth(1) },
                      onCurrentMonth = { viewModel.resetToCurrentMonth() },
                      onEditFamilyBudget = {
                        if (isOwner) showEditFamilyDialog = true
                        else selectedTab = AppTab.BUDGETS
                      },
                      onViewAllTransactions = { selectedTab = AppTab.TRANSACTIONS },
                      onViewBudgets = { selectedTab = AppTab.BUDGETS },
                      onTransactionClick = { tx ->
                        editingTransaction = tx
                        showTransactionSheet = true
                      },
                    )

                  AppTab.TRANSACTIONS ->
                    TransactionsTab(
                      data = data,
                      onPreviousMonth = { viewModel.shiftMonth(-1) },
                      onNextMonth = { viewModel.shiftMonth(1) },
                      onCurrentMonth = { viewModel.resetToCurrentMonth() },
                      onTransactionClick = { tx ->
                        editingTransaction = tx
                        showTransactionSheet = true
                      },
                    )

                  AppTab.BUDGETS ->
                    BudgetsTab(
                      data = data,
                      isOwner = isOwner,
                      onPreviousMonth = { viewModel.shiftMonth(-1) },
                      onNextMonth = { viewModel.shiftMonth(1) },
                      onCurrentMonth = { viewModel.resetToCurrentMonth() },
                      onEditMonthlyBudget = { showEditFamilyDialog = true },
                      onSaveCategoryBudget = { fam, cat, limit, isExisting ->
                        viewModel.saveCategoryBudget(fam, cat, limit, isExisting)
                      },
                      onDeleteCategoryBudget = { famId, cat ->
                        viewModel.deleteCategoryBudget(famId, cat)
                      },
                    )

                  AppTab.FAMILY ->
                    FamilyTab(
                      data = data,
                      currentUserId = uid,
                      onEditFamilySettings = { showEditFamilyDialog = true },
                      onSwitchFamily = { famId -> viewModel.switchFamily(famId) },
                      onOpenCreateOrJoin = { showCreateOrJoinOverlay = true },
                      onLeaveFamily = { famId -> viewModel.leaveFamily(famId) },
                      onSignOut = onSignOut,
                      onShowMessage = { msg ->
                        scope.launch {
                          snackbarHostState.currentSnackbarData?.dismiss()
                          snackbarHostState.showSnackbar(msg)
                        }
                      },
                    )
                }
              }
            }
          }
        }

        if (showTransactionSheet) {
          val tx = editingTransaction
          val canModify = tx == null || tx.userId == uid || isOwner
          AddEditTransactionSheet(
            existing = tx,
            canDelete = canModify,
            isMutating = isMutating,
            onDismiss = {
              showTransactionSheet = false
              editingTransaction = null
            },
            onSave = { type, amount, categoryKey, title, note, spentAtMillis ->
              if (tx != null && !canModify) {
                return@AddEditTransactionSheet
              }
              viewModel.saveTransaction(
                family = activeFamily,
                existingExpenseId = tx?.id,
                type = type,
                amount = amount,
                categoryKey = categoryKey,
                title = title,
                note = note,
                spentAtMillis = spentAtMillis,
                onDone = {
                  showTransactionSheet = false
                  editingTransaction = null
                },
              )
            },
            onDelete = {
              if (tx != null && canModify) {
                viewModel.deleteTransaction(
                  familyId = activeFamily.id,
                  expenseId = tx.id,
                  onDone = {
                    showTransactionSheet = false
                    editingTransaction = null
                  },
                )
              }
            },
          )
        }

        if (showEditFamilyDialog) {
          EditFamilySettingsDialog(
            family = activeFamily,
            onDismiss = { showEditFamilyDialog = false },
            onSave = { newName, newBudget ->
              viewModel.updateFamilySettings(activeFamily, newName, newBudget)
              showEditFamilyDialog = false
            },
          )
        }
      }
    }
  }
}

@Composable
private fun EditFamilySettingsDialog(
  family: Family,
  onDismiss: () -> Unit,
  onSave: (String, Long) -> Unit,
) {
  var name by remember(family) { mutableStateOf(family.name) }
  var budget by remember(family) { mutableStateOf(family.monthlyBudget.toString()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Cài đặt quỹ gia đình") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { if (it.length <= 60) name = it },
          label = { Text("Tên gia đình") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("edit_family_name_input"),
        )
        OutlinedTextField(
          value = budget,
          onValueChange = { raw ->
            val digits = raw.filter { it.isDigit() }
            if (digits.length <= 11) budget = digits
          },
          label = { Text("Ngân sách chi tiêu tháng (VNĐ)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          supportingText = {
            Text(Formatters.formatVnd(budget.toLongOrNull() ?: 0L))
          },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("edit_family_budget_input"),
        )
      }
    },
    confirmButton = {
      val parsedBudget = budget.toLongOrNull() ?: 0L
      Button(
        onClick = { onSave(name, parsedBudget) },
        enabled = name.isNotBlank(),
        modifier = Modifier.testTag("save_family_settings_button"),
      ) {
        Text("Lưu")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Hủy") }
    },
  )
}
