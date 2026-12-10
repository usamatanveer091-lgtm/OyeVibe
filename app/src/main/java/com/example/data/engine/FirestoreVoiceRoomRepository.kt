package com.example.data.engine

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CoinPackage
import com.example.data.model.DepositCurrency
import com.example.data.model.DepositPaymentConfig
import com.example.data.model.DepositRequest
import com.example.data.model.DepositStatus
import com.example.data.model.DirectChatThread
import com.example.data.model.DirectMessage
import com.example.data.model.GiftTier
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LeaderboardPeriod
import com.example.data.model.LeaderboardTab
import com.example.data.model.MessageType
import com.example.data.model.PaymentMethod
import com.example.data.model.RoomCategory
import com.example.data.model.RoomMessage
import com.example.data.model.RoomTag
import com.example.data.model.RoomWallpaper
import com.example.data.model.SpeakerSeat
import com.example.data.model.UserProfile
import com.example.data.model.VirtualGift
import com.example.data.model.VoiceRoom
import com.example.data.model.WatchPlatform
import com.example.data.model.WithdrawPreset
import com.example.data.model.WithdrawRequest
import com.example.data.model.WithdrawStatus
import com.example.data.model.calculateWithdrawPkr
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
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
import java.security.MessageDigest
import java.util.UUID

sealed interface UserAccountLoadState {
  data object Loading : UserAccountLoadState
  data object NeedsOnboarding : UserAccountLoadState
  data class Ready(val profile: UserProfile, val dailyBonusDay: String?) : UserAccountLoadState
  data class Error(val message: String) : UserAccountLoadState
}

data class PublicCreatorMetrics(
  val profile: UserProfile,
  val coinsSpent: Int,
  val diamondsEarned: Int,
)

class FirestoreVoiceRoomRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  companion object {
    const val ADMIN_EMAIL = "tigergrajpoot7866@gmail.com"
    private const val MAX_ROOMS_FEED = 60L
    private const val MAX_ROOM_MESSAGES = 80L
    private const val MAX_PUBLIC_CREATORS = 100L
    private const val MAX_FOLLOWING = 500L
    private const val MAX_MY_REQUESTS = 40L
    private const val MAX_ADMIN_QUEUE = 100L
    private const val MAX_DIRECT_CHATS = 50L
    private const val MAX_DIRECT_MESSAGES = 100L
  }

  private fun newestFirstId(prefix: String): String {
    val invertedTs = (9_999_999_999_999L - System.currentTimeMillis())
      .coerceAtLeast(0L)
      .toString()
      .padStart(13, '0')
    val rand = UUID.randomUUID().toString().replace("-", "").take(10)
    return "${prefix}_${invertedTs}_$rand"
  }

  private fun hashRoomPasscode(roomId: String, rawPasscode: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
      .digest("$roomId:${rawPasscode.trim()}".toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }

  fun verifyRoomPasscode(room: VoiceRoom, candidate: String): Boolean {
    val stored = room.password ?: return true
    val cleanCandidate = candidate.trim()
    if (cleanCandidate.isEmpty()) return false
    return if (stored.length == 64 && stored.all { it in '0'..'9' || it in 'a'..'f' }) {
      val actual = hashRoomPasscode(room.id, cleanCandidate)
      stored.equals(actual, ignoreCase = true)
    } else {
      cleanCandidate == stored
    }
  }

  fun isCurrentUserAdmin(): Boolean {
    val user = auth.currentUser ?: return false
    return user.isEmailVerified && user.email.equals(ADMIN_EMAIL, ignoreCase = true)
  }

  private fun requireUserId(): String {
    return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  fun observeUserAccount(userId: String): Flow<UserAccountLoadState> = flow {
    if (userId.isBlank()) {
      emit(UserAccountLoadState.NeedsOnboarding)
      return@flow
    }
    val path = "users/$userId"
    emitAll(
      db.collection("users").document(userId)
        .snapshots()
        .map { snapshot ->
          if (!snapshot.exists()) {
            UserAccountLoadState.NeedsOnboarding
          } else {
            val data = snapshot.data ?: emptyMap()
            val profile = mapToUserProfile(snapshot.id, data)
            val bonusDay = data["dailyBonusDay"] as? String
            UserAccountLoadState.Ready(profile, bonusDay)
          }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          emit(UserAccountLoadState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load profile"))
        }
    )
  }

  fun observeRooms(currentUserId: String): Flow<List<VoiceRoom>> = flow {
    if (currentUserId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "rooms"
    emitAll(
      db.collection(path)
        .whereEqualTo("active", true)
        .limit(MAX_ROOMS_FEED)
        .snapshots()
        .map { snapshot ->
          snapshot.documents.mapNotNull { doc ->
            mapToVoiceRoom(doc)
          }.sortedByDescending { it.listenerCount }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == currentUserId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeRoom(roomId: String, currentUserId: String): Flow<VoiceRoom?> = flow {
    if (roomId.isBlank() || currentUserId.isBlank()) {
      emit(null)
      return@flow
    }
    val path = "rooms/$roomId"
    emitAll(
      db.collection("rooms").document(roomId)
        .snapshots()
        .map { doc ->
          if (!doc.exists() || doc.getBoolean("active") != true) null
          else mapToVoiceRoom(doc)
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == currentUserId) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  fun observeRoomMessages(roomId: String, currentUserId: String): Flow<List<RoomMessage>> = flow {
    if (roomId.isBlank() || currentUserId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "rooms/$roomId/messages"
    emitAll(
      db.collection("rooms").document(roomId).collection("messages")
        .whereEqualTo("roomActive", true)
        .limit(MAX_ROOM_MESSAGES)
        .snapshots()
        .map { snapshot ->
          snapshot.documents.map { doc ->
            val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
              ?: Timestamp.now()
            val rawType = doc.getString("type") ?: "CHAT"
            val msgType = enumValues<MessageType>().firstOrNull { it.name == rawType } ?: MessageType.CHAT
            RoomMessage(
              id = doc.id,
              senderName = doc.getString("senderName") ?: "User",
              senderLevel = (doc.getLong("senderLevel") ?: 1L).toInt(),
              text = doc.getString("text") ?: "",
              type = msgType,
              giftEmoji = doc.getString("giftEmoji"),
              giftName = doc.getString("giftName"),
              timestampMs = ts.toDate().time,
            )
          }.sortedBy { it.timestampMs }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == currentUserId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observePublicCreators(currentUserId: String): Flow<List<PublicCreatorMetrics>> = flow {
    if (currentUserId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "public_profiles"
    emitAll(
      db.collection(path)
        .whereEqualTo("publicVisible", true)
        .limit(MAX_PUBLIC_CREATORS)
        .snapshots()
        .map { snapshot ->
          snapshot.documents.map { doc ->
            val data = doc.data ?: emptyMap()
            PublicCreatorMetrics(
              profile = UserProfile(
                id = doc.id,
                name = doc.getString("name") ?: "Creator",
                handle = doc.getString("handle") ?: "@user",
                bio = "",
                level = (data["level"] as? Number)?.toInt() ?: 1,
                avatarEmoji = doc.getString("avatarEmoji") ?: "🎙️",
                gradientStartHex = (data["gradientStartHex"] as? Number)?.toLong() ?: 0xFF06B6D4,
                gradientEndHex = (data["gradientEndHex"] as? Number)?.toLong() ?: 0xFFEC4899,
                followersCount = 0,
                followingCount = 0,
                coinsBalance = 0,
                diamondsBalance = (data["diamondsEarned"] as? Number)?.toInt() ?: 0,
                isHostVerified = doc.getBoolean("hostVerified") ?: false,
              ),
              coinsSpent = (data["coinsSpent"] as? Number)?.toInt() ?: 0,
              diamondsEarned = (data["diamondsEarned"] as? Number)?.toInt() ?: 0,
            )
          }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == currentUserId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeFollowingIds(userId: String): Flow<Set<String>> = flow {
    if (userId.isBlank()) {
      emit(emptySet())
      return@flow
    }
    val path = "users/$userId/following"
    emitAll(
      db.collection("users").document(userId).collection("following")
        .limit(MAX_FOLLOWING)
        .snapshots()
        .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun createUserAccount(
    name: String,
    handle: String,
    bio: String,
    avatarEmoji: String,
    gradientStartHex: Long,
    gradientEndHex: Long,
  ): Result<Unit> {
    val cleanName = name.trim().take(30).ifEmpty { "OyeVibe User" }
    val cleanHandle = handle.trim().let { if (it.startsWith("@")) it else "@$it" }
      .replace(" ", "")
      .take(24)
      .ifEmpty { "@oyevibe" }
    val cleanBio = bio.trim().take(160).ifEmpty { "Ready to vibe on OyeVibe 🎙️" }
    val cleanEmoji = avatarEmoji.trim().take(12).ifEmpty { "😎" }

    var docPath = "users/unauthenticated"
    return try {
      val uid = requireUserId()
      docPath = "users/$uid"
      val userPayload = mapOf(
        "userId" to uid,
        "name" to cleanName,
        "handle" to cleanHandle,
        "bio" to cleanBio,
        "avatarEmoji" to cleanEmoji,
        "gradientStartHex" to gradientStartHex,
        "gradientEndHex" to gradientEndHex,
        "level" to 1L,
        "followersCount" to 0L,
        "followingCount" to 0L,
        "coinsBalance" to 0L,
        "diamondsBalance" to 0L,
        "hostVerified" to false,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      val publicPayload = mapOf(
        "userId" to uid,
        "name" to cleanName,
        "handle" to cleanHandle,
        "avatarEmoji" to cleanEmoji,
        "gradientStartHex" to gradientStartHex,
        "gradientEndHex" to gradientEndHex,
        "level" to 1L,
        "coinsSpent" to 0L,
        "diamondsEarned" to 0L,
        "hostVerified" to false,
        "publicVisible" to true,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      val batch = db.batch()
      batch.set(db.collection("users").document(uid), userPayload)
      batch.set(db.collection("public_profiles").document(uid), publicPayload)
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateUserProfile(
    name: String,
    bio: String,
    avatarEmoji: String,
  ): Result<Unit> {
    val cleanName = name.trim().take(30)
    if (cleanName.length < 2) {
      return Result.failure(IllegalArgumentException("Display name must be at least 2 characters"))
    }
    val cleanBio = bio.trim().take(160)
    val cleanEmoji = avatarEmoji.trim().take(12).ifEmpty { "😎" }

    var docPath = "users/unauthenticated"
    return try {
      val uid = requireUserId()
      docPath = "users/$uid"
      val batch = db.batch()
      batch.update(
        db.collection("users").document(uid),
        mapOf(
          "name" to cleanName,
          "bio" to cleanBio,
          "avatarEmoji" to cleanEmoji,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.update(
        db.collection("public_profiles").document(uid),
        mapOf(
          "name" to cleanName,
          "avatarEmoji" to cleanEmoji,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  fun getCoinPackages(): List<CoinPackage> = listOf(
    CoinPackage("pkg_1k", coins = 1000, pricePkr = 200, currency = DepositCurrency.COINS),
    CoinPackage("pkg_3k", coins = 3000, pricePkr = 500, currency = DepositCurrency.COINS, bonusLabel = "Popular"),
    CoinPackage("pkg_7k", coins = 7000, pricePkr = 1000, currency = DepositCurrency.COINS, bonusLabel = "+1,000 Bonus"),
    CoinPackage("pkg_15k", coins = 15000, pricePkr = 2000, currency = DepositCurrency.COINS, bonusLabel = "Best Value"),
    CoinPackage("pkg_d250", coins = 250, pricePkr = 200, currency = DepositCurrency.DIAMONDS),
    CoinPackage("pkg_d750", coins = 750, pricePkr = 500, currency = DepositCurrency.DIAMONDS, bonusLabel = "Popular"),
    CoinPackage("pkg_d1800", coins = 1800, pricePkr = 1000, currency = DepositCurrency.DIAMONDS, bonusLabel = "+300 Bonus"),
    CoinPackage("pkg_d4000", coins = 4000, pricePkr = 2000, currency = DepositCurrency.DIAMONDS, bonusLabel = "Best Value"),
  )

  fun observeDepositConfig(currentUserId: String): Flow<DepositPaymentConfig> = flow {
    if (currentUserId.isBlank()) {
      emit(DepositPaymentConfig())
      return@flow
    }
    val path = "app_config/deposit_methods"
    emitAll(
      db.collection("app_config").document("deposit_methods")
        .snapshots()
        .map { snapshot ->
          if (!snapshot.exists()) {
            DepositPaymentConfig()
          } else {
            DepositPaymentConfig(
              jazzcashTitle = snapshot.getString("jazzcashTitle") ?: "",
              jazzcashNumber = snapshot.getString("jazzcashNumber") ?: "",
              easypaisaTitle = snapshot.getString("easypaisaTitle") ?: "",
              easypaisaNumber = snapshot.getString("easypaisaNumber") ?: "",
              whatsappSupportNumber = snapshot.getString("whatsappSupportNumber") ?: "",
              instructions = snapshot.getString("instructions")
                ?: DepositPaymentConfig().instructions,
            )
          }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == currentUserId) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          emit(DepositPaymentConfig())
        }
    )
  }

  suspend fun saveDepositConfig(config: DepositPaymentConfig): Result<Unit> {
    val path = "app_config/deposit_methods"
    return try {
      requireUserId()
      db.collection("app_config").document("deposit_methods").set(
        mapOf(
          "jazzcashTitle" to config.jazzcashTitle.trim().take(60),
          "jazzcashNumber" to config.jazzcashNumber.trim().take(24),
          "easypaisaTitle" to config.easypaisaTitle.trim().take(60),
          "easypaisaNumber" to config.easypaisaNumber.trim().take(24),
          "whatsappSupportNumber" to config.whatsappSupportNumber.trim().take(24),
          "instructions" to config.instructions.trim().take(300)
            .ifEmpty { DepositPaymentConfig().instructions },
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  fun observeMyDepositRequests(userId: String): Flow<List<DepositRequest>> = flow {
    if (userId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "deposit_requests"
    emitAll(
      db.collection(path)
        .whereEqualTo("userId", userId)
        .limit(MAX_MY_REQUESTS)
        .snapshots()
        .map { snapshot ->
          snapshot.documents.mapNotNull(::mapToDepositRequest)
            .sortedByDescending { it.createdAtMs }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeAllDepositRequestsForAdmin(currentUserId: String): Flow<List<DepositRequest>> = flow {
    if (currentUserId.isBlank() || !isCurrentUserAdmin()) {
      emit(emptyList())
      return@flow
    }
    val path = "deposit_requests"
    emitAll(
      db.collection(path)
        .limit(MAX_ADMIN_QUEUE)
        .snapshots()
        .map { snapshot ->
          snapshot.documents.mapNotNull(::mapToDepositRequest)
            .sortedWith(
              compareBy<DepositRequest> { it.status != DepositStatus.PENDING }
                .thenByDescending { it.createdAtMs }
            )
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == currentUserId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun submitDepositRequest(
    user: UserProfile,
    coinPackage: CoinPackage,
    method: PaymentMethod,
    senderPhone: String,
    transactionId: String,
  ): Result<Unit> {
    val cleanPhone = senderPhone.trim().take(20)
    val cleanTid = transactionId.trim().take(40)
    if (cleanPhone.length < 7) {
      return Result.failure(IllegalArgumentException("Enter a valid sender phone number (at least 7 digits)."))
    }
    if (cleanTid.length < 4) {
      return Result.failure(IllegalArgumentException("Enter a valid Transaction ID / TID (at least 4 characters)."))
    }
    val reqId = newestFirstId("dep")
    val docPath = "deposit_requests/$reqId"
    return try {
      val uid = requireUserId()
      check(uid == user.id) { "Signed-in user mismatch" }
      val safeHandle = user.handle.trim().take(24).let { if (it.length >= 2) it else "@oyevibe" }
      val payload = mapOf(
        "userId" to uid,
        "userName" to user.name.take(30).ifEmpty { "OyeVibe User" },
        "userHandle" to safeHandle,
        "method" to method.name,
        "currencyType" to coinPackage.currency.name,
        "coinsAmount" to coinPackage.coins.toLong(),
        "pkrAmount" to coinPackage.pricePkr.toLong(),
        "senderPhone" to cleanPhone,
        "transactionId" to cleanTid,
        "status" to DepositStatus.PENDING.name,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      db.collection("deposit_requests").document(reqId).set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun reviewDepositRequest(
    request: DepositRequest,
    approve: Boolean,
    adminNote: String = "",
  ): Result<Unit> {
    val docPath = "deposit_requests/${request.id}"
    return try {
      requireUserId()
      val batch = db.batch()
      val status = if (approve) DepositStatus.APPROVED.name else DepositStatus.REJECTED.name
      val currencyLabel = request.currency.label
      val cleanNote = adminNote.trim().take(120)
        .ifEmpty { if (approve) "Verified & $currencyLabel Added" else "Payment not verified" }
      batch.update(
        db.collection("deposit_requests").document(request.id),
        mapOf(
          "status" to status,
          "adminNote" to cleanNote,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      if (approve) {
        val balanceField = if (request.currency == DepositCurrency.DIAMONDS) {
          "diamondsBalance"
        } else {
          "coinsBalance"
        }
        batch.update(
          db.collection("users").document(request.userId),
          mapOf(
            balanceField to FieldValue.increment(request.coinsAmount.toLong()),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  private fun mapToDepositRequest(doc: DocumentSnapshot): DepositRequest? {
    val data = doc.data ?: return null
    val userId = data["userId"] as? String ?: return null
    val rawMethod = data["method"] as? String ?: "JAZZCASH"
    val method = enumValues<PaymentMethod>().firstOrNull { it.name == rawMethod } ?: PaymentMethod.JAZZCASH
    val rawCurrency = data["currencyType"] as? String ?: "COINS"
    val currency = enumValues<DepositCurrency>().firstOrNull { it.name == rawCurrency } ?: DepositCurrency.COINS
    val rawStatus = data["status"] as? String ?: "PENDING"
    val status = enumValues<DepositStatus>().firstOrNull { it.name == rawStatus } ?: DepositStatus.PENDING
    val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      ?: Timestamp.now()
    return DepositRequest(
      id = doc.id,
      userId = userId,
      userName = data["userName"] as? String ?: "User",
      userHandle = data["userHandle"] as? String ?: "@user",
      method = method,
      currency = currency,
      coinsAmount = (data["coinsAmount"] as? Number)?.toInt() ?: 0,
      pkrAmount = (data["pkrAmount"] as? Number)?.toInt() ?: 0,
      senderPhone = data["senderPhone"] as? String ?: "",
      transactionId = data["transactionId"] as? String ?: "",
      status = status,
      adminNote = data["adminNote"] as? String,
      createdAtMs = ts.toDate().time,
    )
  }

  fun getWithdrawPresets(): List<WithdrawPreset> = listOf(
    WithdrawPreset("wd_d250", amount = 250, pkrAmount = calculateWithdrawPkr(250, DepositCurrency.DIAMONDS), currency = DepositCurrency.DIAMONDS),
    WithdrawPreset("wd_d500", amount = 500, pkrAmount = calculateWithdrawPkr(500, DepositCurrency.DIAMONDS), currency = DepositCurrency.DIAMONDS),
    WithdrawPreset("wd_d1000", amount = 1000, pkrAmount = calculateWithdrawPkr(1000, DepositCurrency.DIAMONDS), currency = DepositCurrency.DIAMONDS),
    WithdrawPreset("wd_d2500", amount = 2500, pkrAmount = calculateWithdrawPkr(2500, DepositCurrency.DIAMONDS), currency = DepositCurrency.DIAMONDS),
    WithdrawPreset("wd_c500", amount = 500, pkrAmount = calculateWithdrawPkr(500, DepositCurrency.COINS), currency = DepositCurrency.COINS),
    WithdrawPreset("wd_c1500", amount = 1500, pkrAmount = calculateWithdrawPkr(1500, DepositCurrency.COINS), currency = DepositCurrency.COINS),
    WithdrawPreset("wd_c3000", amount = 3000, pkrAmount = calculateWithdrawPkr(3000, DepositCurrency.COINS), currency = DepositCurrency.COINS),
    WithdrawPreset("wd_c7000", amount = 7000, pkrAmount = calculateWithdrawPkr(7000, DepositCurrency.COINS), currency = DepositCurrency.COINS),
  )

  fun observeMyWithdrawRequests(userId: String): Flow<List<WithdrawRequest>> = flow {
    if (userId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "withdraw_requests"
    emitAll(
      db.collection(path)
        .whereEqualTo("userId", userId)
        .limit(MAX_MY_REQUESTS)
        .snapshots()
        .map { snapshot ->
          snapshot.documents.mapNotNull(::mapToWithdrawRequest)
            .sortedByDescending { it.createdAtMs }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeAllWithdrawRequestsForAdmin(currentUserId: String): Flow<List<WithdrawRequest>> = flow {
    if (currentUserId.isBlank() || !isCurrentUserAdmin()) {
      emit(emptyList())
      return@flow
    }
    val path = "withdraw_requests"
    emitAll(
      db.collection(path)
        .limit(MAX_ADMIN_QUEUE)
        .snapshots()
        .map { snapshot ->
          snapshot.documents.mapNotNull(::mapToWithdrawRequest)
            .sortedWith(
              compareBy<WithdrawRequest> { it.status != WithdrawStatus.PENDING }
                .thenByDescending { it.createdAtMs }
            )
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == currentUserId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun submitWithdrawRequest(
    user: UserProfile,
    currency: DepositCurrency,
    amount: Int,
    method: PaymentMethod,
    accountTitle: String,
    accountNumber: String,
  ): Result<Int> {
    val minAmount = if (currency == DepositCurrency.DIAMONDS) 250 else 500
    val cleanTitle = accountTitle.trim().take(60)
    val cleanNumber = accountNumber.trim().take(24)
    if (amount < minAmount || amount > 1_000_000) {
      return Result.failure(IllegalArgumentException("Minimum ${currency.label} withdraw is $minAmount."))
    }
    if (cleanTitle.length < 2) {
      return Result.failure(IllegalArgumentException("Enter the account holder name (at least 2 characters)."))
    }
    if (cleanNumber.length < 7) {
      return Result.failure(IllegalArgumentException("Enter a valid ${method.displayName} number (at least 7 digits)."))
    }
    val pkrAmount = calculateWithdrawPkr(amount, currency)
    if (pkrAmount < 50) {
      return Result.failure(IllegalArgumentException("Minimum payout is Rs. 50."))
    }
    val reqId = newestFirstId("wd")
    val docPath = "withdraw_requests/$reqId"
    return try {
      val uid = requireUserId()
      check(uid == user.id) { "Signed-in user mismatch" }
      val safeHandle = user.handle.trim().take(24).let { if (it.length >= 2) it else "@oyevibe" }
      val balanceField = if (currency == DepositCurrency.DIAMONDS) "diamondsBalance" else "coinsBalance"
      val userRef = db.collection("users").document(uid)
      val withdrawRef = db.collection("withdraw_requests").document(reqId)

      db.runTransaction { tx ->
        val userSnap = tx.get(userRef)
        val liveBalance = (userSnap.get(balanceField) as? Number)?.toLong() ?: 0L
        if (liveBalance < amount.toLong()) {
          throw IllegalStateException("Insufficient ${currency.label} balance ($liveBalance available).")
        }
        tx.update(
          userRef,
          mapOf(
            balanceField to (liveBalance - amount.toLong()),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.set(
          withdrawRef,
          mapOf(
            "userId" to uid,
            "userName" to user.name.take(30).ifEmpty { "OyeVibe User" },
            "userHandle" to safeHandle,
            "method" to method.name,
            "currencyType" to currency.name,
            "amount" to amount.toLong(),
            "pkrAmount" to pkrAmount.toLong(),
            "accountTitle" to cleanTitle,
            "accountNumber" to cleanNumber,
            "status" to WithdrawStatus.PENDING.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()

      Result.success(pkrAmount)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun reviewWithdrawRequest(
    request: WithdrawRequest,
    approve: Boolean,
    adminNote: String = "",
  ): Result<Unit> {
    val docPath = "withdraw_requests/${request.id}"
    return try {
      requireUserId()
      val batch = db.batch()
      val status = if (approve) WithdrawStatus.APPROVED.name else WithdrawStatus.REJECTED.name
      val cleanNote = adminNote.trim().take(120)
        .ifEmpty {
          if (approve) "Paid Rs. ${request.pkrAmount} via ${request.method.displayName}"
          else "Rejected & ${request.amount} ${request.currency.label} refunded"
        }
      batch.update(
        db.collection("withdraw_requests").document(request.id),
        mapOf(
          "status" to status,
          "adminNote" to cleanNote,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      if (!approve) {
        val balanceField = if (request.currency == DepositCurrency.DIAMONDS) {
          "diamondsBalance"
        } else {
          "coinsBalance"
        }
        batch.update(
          db.collection("users").document(request.userId),
          mapOf(
            balanceField to FieldValue.increment(request.amount.toLong()),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  private fun mapToWithdrawRequest(doc: DocumentSnapshot): WithdrawRequest? {
    val data = doc.data ?: return null
    val userId = data["userId"] as? String ?: return null
    val rawMethod = data["method"] as? String ?: "JAZZCASH"
    val method = enumValues<PaymentMethod>().firstOrNull { it.name == rawMethod } ?: PaymentMethod.JAZZCASH
    val rawCurrency = data["currencyType"] as? String ?: "DIAMONDS"
    val currency = enumValues<DepositCurrency>().firstOrNull { it.name == rawCurrency } ?: DepositCurrency.DIAMONDS
    val rawStatus = data["status"] as? String ?: "PENDING"
    val status = enumValues<WithdrawStatus>().firstOrNull { it.name == rawStatus } ?: WithdrawStatus.PENDING
    val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      ?: Timestamp.now()
    return WithdrawRequest(
      id = doc.id,
      userId = userId,
      userName = data["userName"] as? String ?: "User",
      userHandle = data["userHandle"] as? String ?: "@user",
      method = method,
      currency = currency,
      amount = (data["amount"] as? Number)?.toInt() ?: 0,
      pkrAmount = (data["pkrAmount"] as? Number)?.toInt() ?: 0,
      accountTitle = data["accountTitle"] as? String ?: "",
      accountNumber = data["accountNumber"] as? String ?: "",
      status = status,
      adminNote = data["adminNote"] as? String,
      createdAtMs = ts.toDate().time,
    )
  }

  suspend fun createRoom(
    host: UserProfile,
    title: String,
    category: RoomCategory,
    wallpaper: RoomWallpaper,
    isPrivate: Boolean,
    password: String,
  ): Result<String> {
    val rawTitle = title.trim().take(60)
    val cleanTitle = if (rawTitle.length >= 2) rawTitle else "${host.name}'s Voice Party".take(60).padEnd(2, '!')
    val roomId = "room_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    val code = (100000..999999).random().toString()
    val docPath = "rooms/$roomId"

    return try {
      val uid = requireUserId()
      check(uid == host.id) { "Signed-in user mismatch" }
      val seats = (0..8).map { idx ->
        if (idx == 0) {
          seatToMap(
            SpeakerSeat(
              seatNumber = 0,
              occupant = host,
              isMuted = true,
              isSpeaking = false,
              isLocked = false,
              audioLevel = 0f,
            )
          )
        } else {
          seatToMap(SpeakerSeat(seatNumber = idx))
        }
      }

      val cleanPasscode = if (isPrivate) {
        val rawPass = password.trim().take(12).ifEmpty { "1234" }
        hashRoomPasscode(roomId, rawPass)
      } else null
      val payload = mapOf(
        "hostId" to uid,
        "hostName" to host.name.take(30),
        "hostHandle" to host.handle.take(24),
        "hostEmoji" to host.avatarEmoji.take(12),
        "hostLevel" to host.level.toLong(),
        "hostGradientStartHex" to host.gradientStartHex,
        "hostGradientEndHex" to host.gradientEndHex,
        "roomCode" to code,
        "title" to cleanTitle,
        "category" to category.name,
        "tag" to RoomTag.LIVE.name,
        "wallpaperId" to wallpaper.id,
        "announcement" to "You are live on Stage! Tap any seat to join or lock it.",
        "privateRoom" to isPrivate,
        "passcode" to cleanPasscode,
        "active" to true,
        "listenerCount" to 1L,
        "seats" to seats,
        "audience" to emptyList<Map<String, Any>>(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null } as Map<String, Any>

      val msgId = newestFirstId("m")
      val sysMsg = mapOf(
        "roomId" to roomId,
        "roomActive" to true,
        "senderId" to uid,
        "senderName" to host.name.take(30),
        "senderLevel" to host.level.toLong(),
        "text" to "Room created! Share ID #$code with friends.",
        "type" to MessageType.SYSTEM.name,
        "createdAt" to FieldValue.serverTimestamp(),
      )

      val batch = db.batch()
      batch.set(db.collection("rooms").document(roomId), payload)
      batch.set(
        db.collection("rooms").document(roomId).collection("messages").document(msgId),
        sysMsg,
      )
      batch.commit().await()
      Result.success(roomId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun enterRoom(room: VoiceRoom, user: UserProfile): Result<Unit> {
    val docPath = "rooms/${room.id}"
    return try {
      val uid = requireUserId()
      val isHost = room.host.id == uid
      val alreadySeated = room.seats.any { it.occupant?.id == uid }
      val alreadyAudience = room.audience.any { it.id == uid }

      val updatedAudience = if (isHost || alreadySeated || alreadyAudience) {
        room.audience
      } else {
        (listOf(user) + room.audience).take(30)
      }
      val newCount = if (isHost || alreadySeated || alreadyAudience) {
        room.listenerCount
      } else {
        room.listenerCount + 1
      }

      val batch = db.batch()
      batch.update(
        db.collection("rooms").document(room.id),
        mapOf(
          "audience" to updatedAudience.map(::audienceUserToMap),
          "listenerCount" to newCount.toLong(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      if (!isHost) {
        val msgId = newestFirstId("m")
        batch.set(
          db.collection("rooms").document(room.id).collection("messages").document(msgId),
          mapOf(
            "roomId" to room.id,
            "roomActive" to true,
            "senderId" to uid,
            "senderName" to user.name.take(30),
            "senderLevel" to user.level.toLong(),
            "text" to "${user.name} joined the room",
            "type" to MessageType.SYSTEM.name,
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun leaveRoom(room: VoiceRoom, userId: String): Result<Unit> {
    val docPath = "rooms/${room.id}"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      if (room.host.id == uid) {
        // Host closes room when exiting
        db.collection("rooms").document(room.id).update(
          mapOf(
            "active" to false,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        val updatedSeats = room.seats.map { seat ->
          if (seat.occupant?.id == uid && !seat.isHostSeat) {
            seat.copy(occupant = null, isMuted = false, isSpeaking = false, audioLevel = 0f)
          } else seat
        }
        val updatedAudience = room.audience.filterNot { it.id == uid }
        db.collection("rooms").document(room.id).update(
          mapOf(
            "seats" to updatedSeats.map(::seatToMap),
            "audience" to updatedAudience.map(::audienceUserToMap),
            "listenerCount" to (room.listenerCount - 1).coerceAtLeast(1).toLong(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateRoomSeatsAndAudience(
    roomId: String,
    seats: List<SpeakerSeat>,
    audience: List<UserProfile>,
    listenerCount: Int,
    systemAnnouncement: Pair<UserProfile, String>? = null,
  ): Result<Unit> {
    val docPath = "rooms/$roomId"
    return try {
      val uid = requireUserId()
      val batch = db.batch()
      batch.update(
        db.collection("rooms").document(roomId),
        mapOf(
          "seats" to seats.map(::seatToMap),
          "audience" to audience.take(30).map(::audienceUserToMap),
          "listenerCount" to listenerCount.coerceAtLeast(1).toLong(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      if (systemAnnouncement != null) {
        val (sender, text) = systemAnnouncement
        val msgId = newestFirstId("m")
        batch.set(
          db.collection("rooms").document(roomId).collection("messages").document(msgId),
          mapOf(
            "roomId" to roomId,
            "roomActive" to true,
            "senderId" to uid,
            "senderName" to sender.name.take(30),
            "senderLevel" to sender.level.toLong(),
            "text" to text.take(240),
            "type" to MessageType.SYSTEM.name,
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateRoomWatchParty(
    roomId: String,
    platform: WatchPlatform,
    url: String,
    title: String,
    user: UserProfile,
  ): Result<Unit> {
    val docPath = "rooms/$roomId"
    return try {
      val uid = requireUserId()
      val cleanUrl = if (platform == WatchPlatform.NONE) "" else url.trim().take(300)
      val cleanTitle = if (platform == WatchPlatform.NONE) "" else title.trim().take(100).ifEmpty { "${platform.label} Watch Party" }
      val startedBy = if (platform == WatchPlatform.NONE) "" else user.name.take(40)
      val batch = db.batch()
      batch.update(
        db.collection("rooms").document(roomId),
        mapOf(
          "watchPlatform" to platform.name,
          "watchUrl" to cleanUrl,
          "watchTitle" to cleanTitle,
          "watchStartedBy" to startedBy,
          "watchUpdatedAtMs" to System.currentTimeMillis(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      val msgId = newestFirstId("m")
      val sysText = if (platform == WatchPlatform.NONE) {
        "${user.name} ended Watch Party"
      } else {
        "${platform.badgeEmoji} ${user.name} started ${platform.label}: $cleanTitle"
      }
      batch.set(
        db.collection("rooms").document(roomId).collection("messages").document(msgId),
        mapOf(
          "roomId" to roomId,
          "roomActive" to true,
          "senderId" to uid,
          "senderName" to user.name.take(30),
          "senderLevel" to user.level.toLong(),
          "text" to sysText.take(240),
          "type" to MessageType.SYSTEM.name,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  fun deterministicChatId(uidA: String, uidB: String): String {
    return listOf(uidA, uidB).sorted().joinToString("_")
  }

  fun observeMyDirectChats(userId: String): Flow<List<DirectChatThread>> = flow {
    if (userId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "chats"
    emitAll(
      db.collection(path)
        .whereArrayContains("participants", userId)
        .limit(MAX_DIRECT_CHATS)
        .snapshots()
        .map { snapshot ->
          snapshot.documents.mapNotNull { doc ->
            val data = doc.data ?: return@mapNotNull null
            val u1 = data["user1Id"] as? String ?: return@mapNotNull null
            val u1Name = data["user1Name"] as? String ?: "Friend"
            val u1Emoji = data["user1Emoji"] as? String ?: "😎"
            val u2 = data["user2Id"] as? String ?: return@mapNotNull null
            val u2Name = data["user2Name"] as? String ?: "Friend"
            val u2Emoji = data["user2Emoji"] as? String ?: "😎"
            val isMeUser1 = u1 == userId
            val ts = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
              ?: Timestamp.now()
            DirectChatThread(
              chatId = doc.id,
              friendId = if (isMeUser1) u2 else u1,
              friendName = if (isMeUser1) u2Name else u1Name,
              friendEmoji = if (isMeUser1) u2Emoji else u1Emoji,
              lastMessage = data["lastMessage"] as? String ?: "",
              lastSenderId = data["lastSenderId"] as? String ?: "",
              updatedAtMs = ts.toDate().time,
            )
          }.sortedByDescending { it.updatedAtMs }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeDirectMessages(chatId: String, currentUserId: String): Flow<List<DirectMessage>> = flow {
    if (chatId.isBlank() || currentUserId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "chats/$chatId/messages"
    emitAll(
      db.collection("chats").document(chatId).collection("messages")
        .whereArrayContains("participants", currentUserId)
        .limit(MAX_DIRECT_MESSAGES)
        .snapshots()
        .map { snapshot ->
          snapshot.documents.map { doc ->
            val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
              ?: Timestamp.now()
            DirectMessage(
              id = doc.id,
              chatId = chatId,
              senderId = doc.getString("senderId") ?: "",
              senderName = doc.getString("senderName") ?: "User",
              text = doc.getString("text") ?: "",
              timestampMs = ts.toDate().time,
            )
          }.sortedBy { it.timestampMs }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == currentUserId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun sendDirectMessage(
    sender: UserProfile,
    friendId: String,
    friendName: String,
    friendEmoji: String,
    text: String,
  ): Result<Unit> {
    val clean = text.trim().take(500)
    if (clean.isEmpty() || friendId.isBlank() || friendId == sender.id) {
      return Result.success(Unit)
    }
    val chatId = deterministicChatId(sender.id, friendId)
    val docPath = "chats/$chatId"
    return try {
      val uid = requireUserId()
      check(uid == sender.id) { "Signed-in user mismatch" }
      val participants = listOf(uid, friendId).sorted()
      val isMeUser1 = participants[0] == uid
      val chatRef = db.collection("chats").document(chatId)
      val existingChat = chatRef.get().await()
      val msgId = newestFirstId("dm")
      val batch = db.batch()
      val preview = clean.take(240)
      if (!existingChat.exists()) {
        batch.set(
          chatRef,
          mapOf(
            "participants" to participants,
            "user1Id" to participants[0],
            "user1Name" to (if (isMeUser1) sender.name else friendName).take(30).ifEmpty { "Friend" },
            "user1Emoji" to (if (isMeUser1) sender.avatarEmoji else friendEmoji).take(12).ifEmpty { "😎" },
            "user2Id" to participants[1],
            "user2Name" to (if (isMeUser1) friendName else sender.name).take(30).ifEmpty { "Friend" },
            "user2Emoji" to (if (isMeUser1) friendEmoji else sender.avatarEmoji).take(12).ifEmpty { "😎" },
            "lastMessage" to preview,
            "lastSenderId" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      } else {
        batch.update(
          chatRef,
          mapOf(
            "lastMessage" to preview,
            "lastSenderId" to uid,
            (if (isMeUser1) "user1Name" else "user2Name") to sender.name.take(30).ifEmpty { "Friend" },
            (if (isMeUser1) "user1Emoji" else "user2Emoji") to sender.avatarEmoji.take(12).ifEmpty { "😎" },
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.set(
        chatRef.collection("messages").document(msgId),
        mapOf(
          "chatId" to chatId,
          "participants" to participants,
          "senderId" to uid,
          "senderName" to sender.name.take(30).ifEmpty { "Friend" },
          "text" to clean,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun spendCoinsForArcadeChips(coinsCost: Int): Result<Unit> {
    if (coinsCost <= 0) return Result.success(Unit)
    var docPath = "users/unauthenticated"
    return try {
      val uid = requireUserId()
      docPath = "users/$uid"
      db.collection("users").document(uid).update(
        mapOf(
          "coinsBalance" to FieldValue.increment(-coinsCost.toLong()),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun sendChatMessage(
    roomId: String,
    sender: UserProfile,
    text: String,
  ): Result<Unit> {
    val clean = text.trim().take(240)
    if (clean.isEmpty()) return Result.success(Unit)
    val msgId = newestFirstId("m")
    val docPath = "rooms/$roomId/messages/$msgId"

    return try {
      val uid = requireUserId()
      db.collection("rooms").document(roomId).collection("messages").document(msgId).set(
        mapOf(
          "roomId" to roomId,
          "roomActive" to true,
          "senderId" to uid,
          "senderName" to sender.name.take(30),
          "senderLevel" to sender.level.toLong(),
          "text" to clean,
          "type" to MessageType.CHAT.name,
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun sendGift(
    roomId: String,
    sender: UserProfile,
    recipient: UserProfile,
    gift: VirtualGift,
    msgId: String = newestFirstId("m"),
  ): Result<Unit> {
    val docPath = "rooms/$roomId/messages/$msgId"

    return try {
      val uid = requireUserId()
      check(uid == sender.id)
      val diamondGain = (gift.costCoins / 4).coerceAtLeast(1).toLong()

      val batch = db.batch()
      val senderUpdates = mutableMapOf<String, Any>(
        "coinsBalance" to FieldValue.increment(-gift.costCoins.toLong()),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (recipient.id.isBlank() || recipient.id == uid) {
        senderUpdates["diamondsBalance"] = FieldValue.increment(diamondGain)
      }
      batch.update(db.collection("users").document(uid), senderUpdates)
      batch.update(
        db.collection("public_profiles").document(uid),
        mapOf(
          "coinsSpent" to FieldValue.increment(gift.costCoins.toLong()),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      if (recipient.id.isNotBlank() && recipient.id != uid) {
        batch.update(
          db.collection("public_profiles").document(recipient.id),
          mapOf(
            "diamondsEarned" to FieldValue.increment(diamondGain),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.set(
        db.collection("rooms").document(roomId).collection("messages").document(msgId),
        mapOf(
          "roomId" to roomId,
          "roomActive" to true,
          "senderId" to uid,
          "senderName" to sender.name.take(30),
          "senderLevel" to sender.level.toLong(),
          "text" to "sent ${gift.name} to ${recipient.name}".take(240),
          "type" to MessageType.GIFT.name,
          "giftEmoji" to gift.emoji.take(12),
          "giftName" to gift.name.take(40),
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun toggleFollow(
    targetUser: UserProfile,
    currentlyFollowing: Boolean,
  ): Result<Unit> {
    var docPath = "users/unauthenticated/following/${targetUser.id}"
    return try {
      val uid = requireUserId()
      if (targetUser.id.isBlank() || targetUser.id == uid) return Result.success(Unit)
      docPath = "users/$uid/following/${targetUser.id}"
      val followRef = db.collection("users").document(uid).collection("following").document(targetUser.id)
      val userRef = db.collection("users").document(uid)
      val userSnap = userRef.get().await()
      val currentFollowingCount = (userSnap.getLong("followingCount") ?: 0L).coerceAtLeast(0L)

      val batch = db.batch()
      if (currentlyFollowing) {
        batch.delete(followRef)
        batch.update(
          userRef,
          mapOf(
            "followingCount" to (currentFollowingCount - 1L).coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      } else {
        batch.set(
          followRef,
          mapOf(
            "userId" to uid,
            "targetUserId" to targetUser.id,
            "targetName" to targetUser.name.take(30),
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        batch.update(
          userRef,
          mapOf(
            "followingCount" to (currentFollowingCount + 1L),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  fun getGiftCatalog(): List<VirtualGift> = listOf(
    VirtualGift("g_rose", "Neon Rose", "🌹", 10, GiftTier.COMMON, 0xFFEC4899, "Sweet opening vibe"),
    VirtualGift("g_mic", "Golden Mic", "🎤", 50, GiftTier.COMMON, 0xFF06B6D4, "Boost the stage speaker"),
    VirtualGift("g_heart", "Cyber Heart", "💖", 120, GiftTier.RARE, 0xFFF43F5E, "Pure room love & sparks"),
    VirtualGift("g_falcon", "Cyber Falcon", "🦅", 300, GiftTier.RARE, 0xFF38BDF8, "Supersonic wing strike!"),
    VirtualGift("g_car", "Supercar VIP", "🏎️", 500, GiftTier.RARE, 0xFF22D3EE, "Grand turbo stage drift!"),
    VirtualGift("g_crown", "Royal Crown", "👑", 1000, GiftTier.LEGENDARY, 0xFFFBBF24, "Crown the stage ruler!"),
    VirtualGift(
      id = "g_lion_gold",
      name = "Golden Lion",
      emoji = "🦁",
      costCoins = 2000,
      tier = GiftTier.LEGENDARY,
      accentColorHex = 0xFFF59E0B,
      tagline = "Roar of the Golden King!",
      artworkRes = R.drawable.gift_golden_lion_1796651296619,
      isLionGift = true,
    ),
    VirtualGift("g_rocket", "Cosmic Jet", "🚀", 2500, GiftTier.LEGENDARY, 0xFFA855F7, "Supernova full-stage blast!"),
    VirtualGift("g_dragon", "Neon Dragon", "🐉", 5000, GiftTier.LEGENDARY, 0xFF10B981, "Emerald Dragon breathes fire!"),
    VirtualGift("g_yacht", "Luxury Yacht", "🛥️", 7500, GiftTier.MYTHIC, 0xFF06B6D4, "VIP ocean cruiser arrival!"),
    VirtualGift(
      id = "g_lion_emperor",
      name = "Emperor Lion",
      emoji = "🦁",
      costCoins = 10000,
      tier = GiftTier.MYTHIC,
      accentColorHex = 0xFFD946EF,
      tagline = "Supreme Cosmic Lion Entrance!",
      artworkRes = R.drawable.gift_emperor_lion_1796651296638,
      isLionGift = true,
    ),
    VirtualGift("g_palace", "Galaxy Palace", "🏰", 20000, GiftTier.MYTHIC, 0xFFFBBF24, "Royal Universe Takeover!"),
  )

  fun buildLeaderboard(
    creators: List<PublicCreatorMetrics>,
    tab: LeaderboardTab,
    period: LeaderboardPeriod,
  ): List<LeaderboardEntry> {
    val sorted = when (tab) {
      LeaderboardTab.TOP_GIFTERS -> creators.sortedByDescending { it.coinsSpent }
      LeaderboardTab.TOP_HOSTS -> creators.sortedByDescending { it.diamondsEarned }
    }
    return sorted.mapIndexed { idx, item ->
      val score = if (tab == LeaderboardTab.TOP_GIFTERS) item.coinsSpent else item.diamondsEarned
      val label = if (tab == LeaderboardTab.TOP_GIFTERS) "Coins Sent (${period.label})" else "Diamonds (${period.label})"
      LeaderboardEntry(
        rank = idx + 1,
        user = item.profile,
        score = score,
        metricLabel = label,
      )
    }
  }

  private fun mapToUserProfile(docId: String, data: Map<String, Any>): UserProfile {
    return UserProfile(
      id = docId,
      name = data["name"] as? String ?: "OyeVibe User",
      handle = data["handle"] as? String ?: "@oyevibe",
      bio = data["bio"] as? String ?: "",
      level = (data["level"] as? Number)?.toInt() ?: 1,
      avatarEmoji = data["avatarEmoji"] as? String ?: "😎",
      gradientStartHex = (data["gradientStartHex"] as? Number)?.toLong() ?: 0xFF06B6D4,
      gradientEndHex = (data["gradientEndHex"] as? Number)?.toLong() ?: 0xFFEC4899,
      followersCount = (data["followersCount"] as? Number)?.toInt() ?: 0,
      followingCount = (data["followingCount"] as? Number)?.toInt() ?: 0,
      coinsBalance = (data["coinsBalance"] as? Number)?.toInt() ?: 0,
      diamondsBalance = (data["diamondsBalance"] as? Number)?.toInt() ?: 0,
      isHostVerified = data["hostVerified"] as? Boolean ?: false,
    )
  }

  @Suppress("UNCHECKED_CAST")
  private fun mapToVoiceRoom(doc: DocumentSnapshot): VoiceRoom? {
    val data = doc.data ?: return null
    val hostId = data["hostId"] as? String ?: return null
    val host = UserProfile(
      id = hostId,
      name = data["hostName"] as? String ?: "Host",
      handle = data["hostHandle"] as? String ?: "@host",
      bio = "",
      level = (data["hostLevel"] as? Number)?.toInt() ?: 1,
      avatarEmoji = data["hostEmoji"] as? String ?: "🎙️",
      gradientStartHex = (data["hostGradientStartHex"] as? Number)?.toLong() ?: 0xFFEC4899,
      gradientEndHex = (data["hostGradientEndHex"] as? Number)?.toLong() ?: 0xFFA855F7,
      followersCount = 0,
      followingCount = 0,
      coinsBalance = 0,
      diamondsBalance = 0,
      isHostVerified = true,
    )

    val rawCat = data["category"] as? String ?: "MUSIC"
    val category = enumValues<RoomCategory>().firstOrNull { it.name == rawCat } ?: RoomCategory.MUSIC

    val rawTag = data["tag"] as? String ?: "LIVE"
    val tag = enumValues<RoomTag>().firstOrNull { it.name == rawTag } ?: RoomTag.LIVE

    val rawWp = data["wallpaperId"] as? String ?: RoomWallpaper.NEON_LOUNGE.id
    val wallpaper = RoomWallpaper.entries.firstOrNull { it.id == rawWp } ?: RoomWallpaper.NEON_LOUNGE

    val rawSeats = (data["seats"] as? List<Map<String, Any?>>).orEmpty()
    val seats = if (rawSeats.size == 9) {
      rawSeats.map { s ->
        val occId = (s["occupantId"] as? String).orEmpty()
        val occupant = if (occId.isNotBlank()) {
          UserProfile(
            id = occId,
            name = s["occupantName"] as? String ?: "Speaker",
            handle = "",
            bio = "",
            level = (s["occupantLevel"] as? Number)?.toInt() ?: 1,
            avatarEmoji = s["occupantEmoji"] as? String ?: "🎙️",
            gradientStartHex = (s["gradientStartHex"] as? Number)?.toLong() ?: 0xFF06B6D4,
            gradientEndHex = (s["gradientEndHex"] as? Number)?.toLong() ?: 0xFFEC4899,
            followersCount = 0,
            followingCount = 0,
            coinsBalance = 0,
            diamondsBalance = 0,
          )
        } else null
        SpeakerSeat(
          seatNumber = (s["seatNumber"] as? Number)?.toInt() ?: 0,
          occupant = occupant,
          isMuted = s["muted"] as? Boolean ?: false,
          isSpeaking = s["speaking"] as? Boolean ?: false,
          isLocked = s["locked"] as? Boolean ?: false,
          audioLevel = if (s["speaking"] as? Boolean == true) 0.55f else 0f,
        )
      }
    } else {
      (0..8).map { idx ->
        if (idx == 0) SpeakerSeat(0, occupant = host, isSpeaking = true)
        else SpeakerSeat(idx)
      }
    }

    val rawAudience = (data["audience"] as? List<Map<String, Any?>>).orEmpty()
    val audience = rawAudience.mapNotNull { a ->
      val uid = (a["userId"] as? String).orEmpty()
      if (uid.isBlank()) null
      else UserProfile(
        id = uid,
        name = a["name"] as? String ?: "Listener",
        handle = "",
        bio = "",
        level = (a["level"] as? Number)?.toInt() ?: 1,
        avatarEmoji = a["avatarEmoji"] as? String ?: "🎧",
        gradientStartHex = (a["gradientStartHex"] as? Number)?.toLong() ?: 0xFFA855F7,
        gradientEndHex = (a["gradientEndHex"] as? Number)?.toLong() ?: 0xFF06B6D4,
        followersCount = 0,
        followingCount = 0,
        coinsBalance = 0,
        diamondsBalance = 0,
      )
    }

    val rawWatchPlatform = data["watchPlatform"] as? String ?: "NONE"
    val watchPlatform = enumValues<WatchPlatform>().firstOrNull { it.name == rawWatchPlatform } ?: WatchPlatform.NONE

    return VoiceRoom(
      id = doc.id,
      roomCode = data["roomCode"] as? String ?: "100000",
      title = data["title"] as? String ?: "Voice Room",
      category = category,
      tag = tag,
      host = host,
      wallpaper = wallpaper,
      listenerCount = (data["listenerCount"] as? Number)?.toInt() ?: 1,
      isPrivate = data["privateRoom"] as? Boolean ?: false,
      password = data["passcode"] as? String,
      seats = seats,
      audience = audience,
      messages = emptyList(),
      announcement = data["announcement"] as? String ?: "Welcome!",
      watchPlatform = watchPlatform,
      watchUrl = data["watchUrl"] as? String ?: "",
      watchTitle = data["watchTitle"] as? String ?: "",
      watchStartedBy = data["watchStartedBy"] as? String ?: "",
      watchUpdatedAtMs = (data["watchUpdatedAtMs"] as? Number)?.toLong() ?: 0L,
    )
  }

  private fun seatToMap(seat: SpeakerSeat): Map<String, Any> = mapOf(
    "seatNumber" to seat.seatNumber.toLong(),
    "occupantId" to (seat.occupant?.id ?: ""),
    "occupantName" to (seat.occupant?.name ?: ""),
    "occupantEmoji" to (seat.occupant?.avatarEmoji ?: ""),
    "occupantLevel" to (seat.occupant?.level?.toLong() ?: 0L),
    "gradientStartHex" to (seat.occupant?.gradientStartHex ?: 0xFF06B6D4),
    "gradientEndHex" to (seat.occupant?.gradientEndHex ?: 0xFFEC4899),
    "muted" to seat.isMuted,
    "speaking" to seat.isSpeaking,
    "locked" to seat.isLocked,
  )

  private fun audienceUserToMap(user: UserProfile): Map<String, Any> = mapOf(
    "userId" to user.id,
    "name" to user.name.take(30),
    "avatarEmoji" to user.avatarEmoji.take(12),
    "gradientStartHex" to user.gradientStartHex,
    "gradientEndHex" to user.gradientEndHex,
    "level" to user.level.toLong(),
  )
}
