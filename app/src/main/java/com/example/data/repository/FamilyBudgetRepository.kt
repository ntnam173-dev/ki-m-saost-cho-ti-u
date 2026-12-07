package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.CategoryBudget
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseTransaction
import com.example.data.model.Family
import com.example.data.model.FamilyMember
import com.example.data.model.TransactionType
import com.example.data.model.UserProfile
import com.example.util.Formatters
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FamilyBudgetRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("Người dùng cần đăng nhập Google trước khi truy cập dữ liệu.")

  private fun generateInviteCode(): String {
    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    return (1..6).map { chars.random() }.joinToString("")
  }

  private fun <T> Flow<T>.logFirestoreStreamErrors(
    uid: String,
    opType: OperationType,
    path: String,
  ): Flow<T> = catch { error ->
    val firestoreError =
      generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val exceptionToLog = firestoreError ?: (error as? Exception)
    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
      handleFirestoreError(exceptionToLog, opType, path)
    }
    throw error
  }

  suspend fun ensureUserProfile(firebaseUser: FirebaseUser): Result<UserProfile> {
    val uid = firebaseUser.uid
    val path = "users/$uid"
    return try {
      val docRef = db.collection("users").document(uid)
      val snap = docRef.get().await()
      val safeName =
        (firebaseUser.displayName?.trim()?.takeIf { it.isNotEmpty() }
          ?: firebaseUser.email?.substringBefore("@")?.takeIf { it.isNotEmpty() }
          ?: "Thành viên").take(60)
      val safeEmail = firebaseUser.email?.trim()?.take(120)
      val safePhoto = firebaseUser.photoUrl?.toString()?.take(500)

      if (!snap.exists()) {
        val payload =
          mutableMapOf<String, Any>(
            "userId" to uid,
            "displayName" to safeName,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        if (!safeEmail.isNullOrBlank()) payload["email"] = safeEmail
        if (!safePhoto.isNullOrBlank()) payload["photoUrl"] = safePhoto
        docRef.set(payload).await()
      } else {
        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (snap.getString("displayName") != safeName) updates["displayName"] = safeName
        if (!safeEmail.isNullOrBlank() && snap.getString("email") != safeEmail) {
          updates["email"] = safeEmail
        }
        if (!safePhoto.isNullOrBlank() && snap.getString("photoUrl") != safePhoto) {
          updates["photoUrl"] = safePhoto
        }
        if (updates.size > 1) {
          docRef.update(updates).await()
        }
      }

      val fresh =
        docRef
          .get()
          .await()
          .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: UserProfile(userId = uid, displayName = safeName, email = safeEmail, photoUrl = safePhoto)
      Result.success(fresh)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
    require(uid.isNotBlank()) { "User ID must not be blank" }
    val path = "users/$uid"
    emitAll(
      db.collection("users")
        .document(uid)
        .snapshots()
        .map { snapshot ->
          snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .logFirestoreStreamErrors(uid, OperationType.GET, path)
    )
  }

  fun observeUserFamilies(uid: String): Flow<List<Family>> = flow {
    require(uid.isNotBlank()) { "User ID must not be blank" }
    val path = "families"
    emitAll(
      db.collection("families")
        .whereArrayContains("memberUids", uid)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(Family::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .logFirestoreStreamErrors(uid, OperationType.LIST, path)
    )
  }

  fun observeFamily(familyId: String): Flow<Family?> = flow {
    val uid = requireUserId()
    val path = "families/$familyId"
    emitAll(
      db.collection("families")
        .document(familyId)
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(Family::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .logFirestoreStreamErrors(uid, OperationType.GET, path)
    )
  }

  fun observeFamilyMembers(familyId: String): Flow<List<FamilyMember>> = flow {
    val uid = requireUserId()
    val path = "families/$familyId/members"
    emitAll(
      db.collection("families")
        .document(familyId)
        .collection("members")
        .whereArrayContains("memberUids", uid)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            FamilyMember::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .logFirestoreStreamErrors(uid, OperationType.LIST, path)
    )
  }

  fun observeCategoryBudgets(familyId: String): Flow<List<CategoryBudget>> = flow {
    val uid = requireUserId()
    val path = "families/$familyId/categoryBudgets"
    emitAll(
      db.collection("families")
        .document(familyId)
        .collection("categoryBudgets")
        .whereArrayContains("memberUids", uid)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            CategoryBudget::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .logFirestoreStreamErrors(uid, OperationType.LIST, path)
    )
  }

  fun observeExpenses(familyId: String): Flow<List<ExpenseTransaction>> = flow {
    val uid = requireUserId()
    val path = "families/$familyId/expenses"
    emitAll(
      db.collection("families")
        .document(familyId)
        .collection("expenses")
        .whereArrayContains("memberUids", uid)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            ExpenseTransaction::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .logFirestoreStreamErrors(uid, OperationType.LIST, path)
    )
  }

  suspend fun createFamily(
    name: String,
    monthlyBudget: Long,
    displayName: String,
    photoUrl: String?,
  ): Result<String> {
    var path = "families"
    return try {
      val uid = requireUserId()
      val trimmedName = name.trim().take(60)
      require(trimmedName.isNotEmpty()) { "Tên gia đình không được để trống" }
      require(monthlyBudget in 0L..100_000_000_000L) { "Ngân sách tháng không hợp lệ" }
      val safeDisplayName = displayName.trim().ifEmpty { "Thành viên" }.take(60)

      val familyRef = db.collection("families").document()
      val familyId = familyRef.id
      path = familyRef.path

      // Find an unused 6-char invite code
      var inviteCode = generateInviteCode()
      for (attempt in 0 until 5) {
        val existingInvite = db.collection("familyInvites").document(inviteCode).get().await()
        if (!existingInvite.exists()) break
        inviteCode = generateInviteCode()
      }

      val inviteRef = db.collection("familyInvites").document(inviteCode)
      val memberRef = familyRef.collection("members").document(uid)
      val userRef = db.collection("users").document(uid)

      val batch = db.batch()
      batch.set(
        familyRef,
        mapOf(
          "ownerId" to uid,
          "name" to trimmedName,
          "inviteCode" to inviteCode,
          "monthlyBudget" to monthlyBudget,
          "memberUids" to listOf(uid),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        inviteRef,
        mapOf(
          "familyId" to familyId,
          "familyName" to trimmedName,
          "ownerId" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      val memberPayload =
        mapOf(
            "userId" to uid,
            "familyId" to familyId,
            "displayName" to safeDisplayName,
            "photoUrl" to photoUrl?.take(500),
            "role" to "OWNER",
            "memberUids" to listOf(uid),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          .filterValues { it != null }
      batch.set(memberRef, memberPayload)
      batch.update(
        userRef,
        mapOf(
          "activeFamilyId" to familyId,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()

      // Seed starter category budgets when a positive monthly budget is set
      if (monthlyBudget > 0L) {
        val starterLimits =
          listOf(
            ExpenseCategory.FOOD to (monthlyBudget * 35 / 100).coerceAtLeast(100_000L),
            ExpenseCategory.UTILITIES to (monthlyBudget * 15 / 100).coerceAtLeast(100_000L),
            ExpenseCategory.TRANSPORT to (monthlyBudget * 15 / 100).coerceAtLeast(100_000L),
            ExpenseCategory.SHOPPING to (monthlyBudget * 15 / 100).coerceAtLeast(100_000L),
          )
        val seedBatch = db.batch()
        starterLimits.forEach { (category, limit) ->
          val catRef = familyRef.collection("categoryBudgets").document(category.name)
          seedBatch.set(
            catRef,
            mapOf(
              "familyId" to familyId,
              "ownerId" to uid,
              "category" to category.name,
              "limitAmount" to limit,
              "memberUids" to listOf(uid),
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
        seedBatch.commit().await()
      }

      Result.success(familyId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun joinFamilyByInviteCode(
    rawInviteCode: String,
    displayName: String,
    photoUrl: String?,
  ): Result<String> {
    var path = "familyInvites"
    return try {
      val uid = requireUserId()
      val code = rawInviteCode.trim().uppercase()
      require(code.matches(Regex("^[A-Z0-9]{6}$"))) {
        "Mã mời phải gồm đúng 6 ký tự chữ in hoa hoặc số"
      }
      val safeDisplayName = displayName.trim().ifEmpty { "Thành viên" }.take(60)

      path = "familyInvites/$code"
      val inviteSnap = db.collection("familyInvites").document(code).get().await()
      if (!inviteSnap.exists()) {
        return Result.failure(IllegalArgumentException("Không tìm thấy gia đình với mã mời \"$code\"."))
      }
      val familyId =
        inviteSnap.getString("familyId")?.takeIf { it.isNotBlank() }
          ?: return Result.failure(IllegalStateException("Mã mời không hợp lệ."))

      path = "families/$familyId"
      val familyRef = db.collection("families").document(familyId)

      // Check if user is already a member via user-scoped list query
      val alreadyMember =
        db.collection("families")
          .whereArrayContains("memberUids", uid)
          .get()
          .await()
          .documents
          .any { it.id == familyId }

      if (!alreadyMember) {
        familyRef
          .update(
            mapOf(
              "memberUids" to FieldValue.arrayUnion(uid),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }

      // Now user is in memberUids and can read the family document for the full memberUids list
      val familySnap = familyRef.get().await()
      val family =
        familySnap.toObject(Family::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          ?: return Result.failure(IllegalStateException("Không thể tải thông tin gia đình."))

      val memberRef = familyRef.collection("members").document(uid)
      val memberSnap = memberRef.get().await()
      val batch = db.batch()
      if (!memberSnap.exists()) {
        val role = if (family.ownerId == uid) "OWNER" else "MEMBER"
        val memberPayload =
          mapOf(
              "userId" to uid,
              "familyId" to familyId,
              "displayName" to safeDisplayName,
              "photoUrl" to photoUrl?.take(500),
              "role" to role,
              "memberUids" to family.memberUids,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
            .filterValues { it != null }
        batch.set(memberRef, memberPayload)
      }
      batch.update(
        db.collection("users").document(uid),
        mapOf(
          "activeFamilyId" to familyId,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()

      Result.success(familyId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun switchActiveFamily(familyId: String): Result<Unit> {
    val uid = auth.currentUser?.uid ?: "unauthenticated"
    val path = "users/$uid"
    return try {
      val verifiedUid = requireUserId()
      require(familyId.isNotBlank())
      db.collection("users")
        .document(verifiedUid)
        .update(
          mapOf(
            "activeFamilyId" to familyId,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateFamilySettings(
    familyId: String,
    name: String,
    monthlyBudget: Long,
    inviteCode: String,
  ): Result<Unit> {
    val path = "families/$familyId"
    return try {
      requireUserId()
      val trimmedName = name.trim().take(60)
      require(trimmedName.isNotEmpty()) { "Tên gia đình không được để trống" }
      require(monthlyBudget in 0L..100_000_000_000L) { "Ngân sách tháng không hợp lệ" }

      val batch = db.batch()
      batch.update(
        db.collection("families").document(familyId),
        mapOf(
          "name" to trimmedName,
          "monthlyBudget" to monthlyBudget,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      if (inviteCode.matches(Regex("^[A-Z0-9]{6}$"))) {
        batch.update(
          db.collection("familyInvites").document(inviteCode),
          mapOf(
            "familyName" to trimmedName,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun upsertCategoryBudget(
    familyId: String,
    category: ExpenseCategory,
    limitAmount: Long,
    memberUids: List<String>,
    isExisting: Boolean,
  ): Result<Unit> {
    val path = "families/$familyId/categoryBudgets/${category.name}"
    return try {
      val uid = requireUserId()
      require(limitAmount in 1L..100_000_000_000L) { "Hạn mức phải lớn hơn 0" }
      val docRef =
        db.collection("families")
          .document(familyId)
          .collection("categoryBudgets")
          .document(category.name)

      if (isExisting) {
        docRef
          .update(
            mapOf(
              "limitAmount" to limitAmount,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .set(
            mapOf(
              "familyId" to familyId,
              "ownerId" to uid,
              "category" to category.name,
              "limitAmount" to limitAmount,
              "memberUids" to memberUids.ifEmpty { listOf(uid) },
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(
        e,
        if (isExisting) OperationType.UPDATE else OperationType.CREATE,
        path,
      )
      Result.failure(e)
    }
  }

  suspend fun deleteCategoryBudget(familyId: String, category: ExpenseCategory): Result<Unit> {
    val path = "families/$familyId/categoryBudgets/${category.name}"
    return try {
      requireUserId()
      db.collection("families")
        .document(familyId)
        .collection("categoryBudgets")
        .document(category.name)
        .delete()
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun addExpense(
    familyId: String,
    memberName: String,
    memberPhotoUrl: String?,
    type: TransactionType,
    amount: Long,
    categoryKey: String,
    title: String,
    note: String?,
    spentAtMillis: Long,
    memberUids: List<String>,
  ): Result<Unit> {
    var path = "families/$familyId/expenses"
    return try {
      val uid = requireUserId()
      val trimmedTitle = title.trim().take(100)
      require(trimmedTitle.isNotEmpty()) { "Vui lòng nhập nội dung giao dịch" }
      require(amount in 1L..100_000_000_000L) { "Số tiền phải lớn hơn 0" }
      require(spentAtMillis > 0L) { "Ngày giao dịch không hợp lệ" }

      val docRef = db.collection("families").document(familyId).collection("expenses").document()
      path = docRef.path

      val monthKey = Formatters.monthKeyFromMillis(spentAtMillis)
      val safeMemberName = memberName.trim().ifEmpty { "Thành viên" }.take(60)
      val safeNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(300)
      val safeMembers =
        if (uid in memberUids) memberUids else (memberUids + uid).distinct().take(15)

      val payload =
        mapOf(
            "familyId" to familyId,
            "userId" to uid,
            "memberName" to safeMemberName,
            "memberPhotoUrl" to memberPhotoUrl?.take(500),
            "type" to type.name,
            "amount" to amount,
            "category" to categoryKey,
            "title" to trimmedTitle,
            "note" to safeNote,
            "spentAtMillis" to spentAtMillis,
            "monthKey" to monthKey,
            "memberUids" to safeMembers,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          .filterValues { it != null }

      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateExpense(
    familyId: String,
    expenseId: String,
    type: TransactionType,
    amount: Long,
    categoryKey: String,
    title: String,
    note: String?,
    spentAtMillis: Long,
  ): Result<Unit> {
    val path = "families/$familyId/expenses/$expenseId"
    return try {
      requireUserId()
      require(expenseId.isNotBlank())
      val trimmedTitle = title.trim().take(100)
      require(trimmedTitle.isNotEmpty()) { "Vui lòng nhập nội dung giao dịch" }
      require(amount in 1L..100_000_000_000L) { "Số tiền phải lớn hơn 0" }
      require(spentAtMillis > 0L) { "Ngày giao dịch không hợp lệ" }

      val monthKey = Formatters.monthKeyFromMillis(spentAtMillis)
      val trimmedNote = note?.trim()?.take(300)
      val noteField: Any =
        if (trimmedNote.isNullOrEmpty()) FieldValue.delete() else trimmedNote

      db.collection("families")
        .document(familyId)
        .collection("expenses")
        .document(expenseId)
        .update(
          mapOf(
            "type" to type.name,
            "amount" to amount,
            "category" to categoryKey,
            "title" to trimmedTitle,
            "note" to noteField,
            "spentAtMillis" to spentAtMillis,
            "monthKey" to monthKey,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteExpense(familyId: String, expenseId: String): Result<Unit> {
    val path = "families/$familyId/expenses/$expenseId"
    return try {
      requireUserId()
      require(expenseId.isNotBlank())
      db.collection("families")
        .document(familyId)
        .collection("expenses")
        .document(expenseId)
        .delete()
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun leaveFamily(familyId: String): Result<Unit> {
    val path = "families/$familyId"
    return try {
      val uid = requireUserId()
      val familyRef = db.collection("families").document(familyId)
      val batch = db.batch()
      batch.update(
        familyRef,
        mapOf(
          "memberUids" to FieldValue.arrayRemove(uid),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.delete(familyRef.collection("members").document(uid))
      batch.update(
        db.collection("users").document(uid),
        mapOf(
          "activeFamilyId" to FieldValue.delete(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun syncMemberUidsIfNeeded(
    family: Family,
    members: List<FamilyMember>,
    budgets: List<CategoryBudget>,
    expenses: List<ExpenseTransaction>,
  ) {
    val uid = auth.currentUser?.uid ?: return
    val targetUids = family.memberUids
    if (targetUids.isEmpty() || uid !in targetUids) return

    val outOfSyncMembers = members.filter { it.memberUids.toSet() != targetUids.toSet() }
    val outOfSyncBudgets = budgets.filter { it.memberUids.toSet() != targetUids.toSet() }
    val outOfSyncExpenses = expenses.filter { it.memberUids.toSet() != targetUids.toSet() }
    if (outOfSyncMembers.isEmpty() && outOfSyncBudgets.isEmpty() && outOfSyncExpenses.isEmpty()) {
      return
    }

    try {
      val familyRef = db.collection("families").document(family.id)
      val ops = mutableListOf<com.google.firebase.firestore.DocumentReference>()
      outOfSyncMembers.forEach { ops.add(familyRef.collection("members").document(it.id)) }
      outOfSyncBudgets.forEach { ops.add(familyRef.collection("categoryBudgets").document(it.id)) }
      outOfSyncExpenses.forEach { ops.add(familyRef.collection("expenses").document(it.id)) }

      ops.chunked(400).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { ref ->
          batch.update(
            ref,
            mapOf(
              "memberUids" to targetUids,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
        batch.commit().await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "families/${family.id}")
    }
  }
}
