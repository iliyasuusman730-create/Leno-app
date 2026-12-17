package com.example.viewmodel

import android.app.Activity
import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.LenoRepository
import com.example.data.entity.BlockReportEntity
import com.example.data.entity.ClassEntity
import com.example.data.entity.ClassQuestionEntity
import com.example.data.entity.EnrollmentEntity
import com.example.data.entity.FriendshipEntity
import com.example.data.entity.LessonEntity
import com.example.data.entity.MessageEntity
import com.example.data.entity.NotificationEntity
import com.example.data.entity.TeacherRoleEntity
import com.example.data.entity.UserEntity
import com.example.data.entity.UserSettingsEntity
import com.example.data.model.TeacherApplicationItem
import com.example.data.model.SupportChatItem
import com.example.data.model.SupportMessageItem
import com.example.data.model.CommunityComment
import com.example.data.model.CommunityHashtag
import com.example.data.model.CommunityParser
import com.example.data.model.CommunityPost
import com.example.data.model.CommunityReport
import com.example.data.model.CommunityRepost
import com.example.data.model.School
import com.example.data.model.SchoolComment
import com.example.data.model.SchoolPost
import com.example.data.model.UserFollowRecord
import com.example.data.service.FirebaseStorageService
import com.example.data.service.RemoteAccountService
import com.example.util.SecurityEvent
import com.example.util.ThemeMode
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class LenoViewModel @JvmOverloads constructor(
    application: Application = com.example.LenoApplication.instance ?: Application()
) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    val repository = LenoRepository(database, application)
    private val avatarStorageService = FirebaseStorageService()

    val currentUser: StateFlow<UserEntity?> = repository.currentUser.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val alternativeAccounts: StateFlow<List<UserEntity>> = currentUser
        .flatMapLatest { user ->
            repository.getAlternativeAccountsForUser(user)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _loggedOutEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val loggedOutEvent: SharedFlow<Unit> = _loggedOutEvent.asSharedFlow()

    private val _pendingOpenChatPartnerId = MutableStateFlow<String?>(null)
    val pendingOpenChatPartnerId: StateFlow<String?> = _pendingOpenChatPartnerId.asStateFlow()

    fun requestOpenChatFromNotification(partnerId: String) {
        if (partnerId.isNotBlank()) {
            _pendingOpenChatPartnerId.value = partnerId
        }
    }

    fun clearPendingOpenChat() {
        _pendingOpenChatPartnerId.value = null
    }

    private val _themeMode = MutableStateFlow<ThemeMode>(
        repository.sessionManager?.getThemeMode() ?: ThemeMode.LIGHT
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _isAppLocked = MutableStateFlow(false)
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    private val _isSecurityPinEnabled = MutableStateFlow(false)
    val isSecurityPinEnabled: StateFlow<Boolean> = _isSecurityPinEnabled.asStateFlow()

    private val _securityEvents = MutableStateFlow<List<SecurityEvent>>(emptyList())
    val securityEvents: StateFlow<List<SecurityEvent>> = _securityEvents.asStateFlow()

    private var interactiveSessionBypassLockUserId: String? = null
    private var hasCheckedStartupLockForUserId: String? = null

    private val listenersLock = Any()
    private var incomingMessagesListener: ListenerRegistration? = null
    private var sentReceiptsListener: ListenerRegistration? = null
    private var userChatsListener: ListenerRegistration? = null
    private var activeChatMessagesListener: ListenerRegistration? = null
    private var authStateListener: com.google.firebase.auth.FirebaseAuth.AuthStateListener? = null

    val allUsers: StateFlow<List<UserEntity>> = repository.allUsers.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allClasses: StateFlow<List<ClassEntity>> = repository.allClasses.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val publishedClasses: StateFlow<List<ClassEntity>> = repository.publishedClasses.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val lessonCountsByClass: StateFlow<Map<String, Int>> = repository.lessonCountsByClass.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentUserTeacherRole: StateFlow<TeacherRoleEntity?> = currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getTeacherRole(user.userId)
            else flowOf(null)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val pendingTeacherApplications: StateFlow<List<TeacherRoleEntity>> = repository
        .getPendingTeacherApplications()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun getTeacherRole(userId: String): Flow<TeacherRoleEntity?> = repository.getTeacherRole(userId)

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentUserEnrolledClasses: StateFlow<List<ClassEntity>> = currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getEnrolledClassesForStudent(user.userId)
            else flowOf(emptyList())
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentUserCreatedClasses: StateFlow<List<ClassEntity>> = currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getClassesByInstructor(user.userId)
            else flowOf(emptyList())
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _isFetchingUserData = MutableStateFlow(true)
    val isFetchingUserData: StateFlow<Boolean> = _isFetchingUserData.asStateFlow()

    private val _isFetchingChatMessages = MutableStateFlow(false)
    val isFetchingChatMessages: StateFlow<Boolean> = _isFetchingChatMessages.asStateFlow()

    // Real-Time 'teacher_applications' collection monitoring for Admins & Background Sync
    private val _teacherApplications = MutableStateFlow<List<TeacherApplicationItem>>(emptyList())
    val teacherApplications: StateFlow<List<TeacherApplicationItem>> = _teacherApplications.asStateFlow()

    private val _isMonitoringApplications = MutableStateFlow(false)
    val isMonitoringApplications: StateFlow<Boolean> = _isMonitoringApplications.asStateFlow()

    private var teacherApplicationsListener: ListenerRegistration? = null
    private var userDocumentListener: ListenerRegistration? = null
    private var classesListener: ListenerRegistration? = null
    private var enrollmentsListener: ListenerRegistration? = null
    private var notificationsListener: ListenerRegistration? = null
    private var allUsersListener: ListenerRegistration? = null
    private var activeChatPartnerListener: ListenerRegistration? = null
    private var activeChatTypingListener: ListenerRegistration? = null
    private var observedUserProfileListener: ListenerRegistration? = null
    private var observedProfileUserId: String? = null
    private var lessonProgressListener: ListenerRegistration? = null
    private var userCertificatesListener: ListenerRegistration? = null
    private var activeClassLessonsListener: ListenerRegistration? = null
    private var activeClassQuestionsListener: ListenerRegistration? = null
    private var activeClassEnrollmentsListener: ListenerRegistration? = null
    private var activeClassCertificatesListener: ListenerRegistration? = null
    private var observedClassroomId: String? = null
    private var adminDirectoryMonitorJob: Job? = null

    // Leno Community Real-Time State & Listeners
    private var communityPostsListener: ListenerRegistration? = null
    private var communityRepostsListener: ListenerRegistration? = null
    private var communityHashtagsListener: ListenerRegistration? = null
    private var communityCommentsListener: ListenerRegistration? = null
    private var communityReportsListener: ListenerRegistration? = null
    private var myFollowersListener: ListenerRegistration? = null
    private var myFollowingListener: ListenerRegistration? = null
    private var viewedFollowersListener: ListenerRegistration? = null
    private var viewedFollowingListener: ListenerRegistration? = null

    private val _communityPosts = MutableStateFlow<List<CommunityPost>>(emptyList())
    val communityPosts: StateFlow<List<CommunityPost>> = _communityPosts.asStateFlow()

    private val _communityReposts = MutableStateFlow<List<CommunityRepost>>(emptyList())
    val communityReposts: StateFlow<List<CommunityRepost>> = _communityReposts.asStateFlow()

    private val _communityFeedLimit = MutableStateFlow(50L)
    val communityFeedLimit: StateFlow<Long> = _communityFeedLimit.asStateFlow()

    private val _userProfilePosts = MutableStateFlow<List<CommunityPost>>(emptyList())
    val userProfilePosts: StateFlow<List<CommunityPost>> = _userProfilePosts.asStateFlow()

    private val _userProfileRepostedPosts = MutableStateFlow<List<Pair<CommunityRepost, CommunityPost>>>(emptyList())
    val userProfileRepostedPosts: StateFlow<List<Pair<CommunityRepost, CommunityPost>>> = _userProfileRepostedPosts.asStateFlow()

    private val _communityHashtags = MutableStateFlow<List<CommunityHashtag>>(emptyList())
    val communityHashtags: StateFlow<List<CommunityHashtag>> = _communityHashtags.asStateFlow()

    private val _likedPostIds = MutableStateFlow<Set<String>>(emptySet())
    val likedPostIds: StateFlow<Set<String>> = _likedPostIds.asStateFlow()

    private val _repostedPostIds = MutableStateFlow<Set<String>>(emptySet())
    val repostedPostIds: StateFlow<Set<String>> = _repostedPostIds.asStateFlow()

    private val _remoteHelpfulSolutionsCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val helpfulSolutionsCounts: StateFlow<Map<String, Int>> = combine(
        _communityPosts,
        _remoteHelpfulSolutionsCounts
    ) { posts, remoteCounts ->
        val feedCounts = CommunityParser.countHelpfulSolutionsBySolver(posts)
        if (remoteCounts.isEmpty()) {
            feedCounts
        } else {
            val merged = LinkedHashMap<String, Int>(feedCounts)
            remoteCounts.forEach { (uid, cnt) ->
                merged[uid] = maxOf(merged[uid] ?: 0, cnt)
            }
            merged
        }
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )

    private val _isLoadingCommunity = MutableStateFlow(false)
    val isLoadingCommunity: StateFlow<Boolean> = _isLoadingCommunity.asStateFlow()

    private val _isRefreshingCommunity = MutableStateFlow(false)
    val isRefreshingCommunity: StateFlow<Boolean> = _isRefreshingCommunity.asStateFlow()

    private val _communityError = MutableStateFlow<String?>(null)
    val communityError: StateFlow<String?> = _communityError.asStateFlow()

    private val _activeCommentsPostId = MutableStateFlow<String?>(null)
    val activeCommentsPostId: StateFlow<String?> = _activeCommentsPostId.asStateFlow()

    private val recordedPostViewIds: MutableSet<String> = java.util.Collections.synchronizedSet(mutableSetOf())

    private val _activePostComments = MutableStateFlow<List<CommunityComment>>(emptyList())
    val activePostComments: StateFlow<List<CommunityComment>> = _activePostComments.asStateFlow()

    private val _selectedHashtag = MutableStateFlow<String?>(null)
    val selectedHashtag: StateFlow<String?> = _selectedHashtag.asStateFlow()

    private val _communityReports = MutableStateFlow<List<CommunityReport>>(emptyList())
    val communityReports: StateFlow<List<CommunityReport>> = _communityReports.asStateFlow()

    private val _pendingCommunityPostId = MutableStateFlow<String?>(null)
    val pendingCommunityPostId: StateFlow<String?> = _pendingCommunityPostId.asStateFlow()

    private val _pendingOpenSchoolsDirectory = MutableStateFlow(false)
    val pendingOpenSchoolsDirectory: StateFlow<Boolean> = _pendingOpenSchoolsDirectory.asStateFlow()

    private val _myFollowers = MutableStateFlow<List<UserFollowRecord>>(emptyList())
    val myFollowers: StateFlow<List<UserFollowRecord>> = _myFollowers.asStateFlow()

    private val _myFollowing = MutableStateFlow<List<UserFollowRecord>>(emptyList())
    val myFollowing: StateFlow<List<UserFollowRecord>> = _myFollowing.asStateFlow()

    private val _viewedUserFollowers = MutableStateFlow<List<UserFollowRecord>>(emptyList())
    val viewedUserFollowers: StateFlow<List<UserFollowRecord>> = _viewedUserFollowers.asStateFlow()

    private val _viewedUserFollowing = MutableStateFlow<List<UserFollowRecord>>(emptyList())
    val viewedUserFollowing: StateFlow<List<UserFollowRecord>> = _viewedUserFollowing.asStateFlow()

    // Leno Schools Real-Time State & Listeners
    private var schoolsListener: ListenerRegistration? = null
    private var followedSchoolsListener: ListenerRegistration? = null
    private var activeSchoolPostsListener: ListenerRegistration? = null
    private var activeSchoolCommentsListener: ListenerRegistration? = null

    private val _schools = MutableStateFlow<List<School>>(emptyList())
    val schools: StateFlow<List<School>> = _schools.asStateFlow()

    private val _followedSchoolIds = MutableStateFlow<Set<String>>(emptySet())
    val followedSchoolIds: StateFlow<Set<String>> = _followedSchoolIds.asStateFlow()

    private val _isLoadingSchools = MutableStateFlow(false)
    val isLoadingSchools: StateFlow<Boolean> = _isLoadingSchools.asStateFlow()

    private val _activeSchoolId = MutableStateFlow<String?>(null)
    val activeSchoolId: StateFlow<String?> = _activeSchoolId.asStateFlow()

    private val _activeSchoolPosts = MutableStateFlow<List<SchoolPost>>(emptyList())
    val activeSchoolPosts: StateFlow<List<SchoolPost>> = _activeSchoolPosts.asStateFlow()

    private val _likedSchoolPostIds = MutableStateFlow<Set<String>>(emptySet())
    val likedSchoolPostIds: StateFlow<Set<String>> = _likedSchoolPostIds.asStateFlow()

    private val _activeSchoolCommentsPostId = MutableStateFlow<String?>(null)
    val activeSchoolCommentsPostId: StateFlow<String?> = _activeSchoolCommentsPostId.asStateFlow()

    private val _activeSchoolComments = MutableStateFlow<List<SchoolComment>>(emptyList())
    val activeSchoolComments: StateFlow<List<SchoolComment>> = _activeSchoolComments.asStateFlow()

    // Admin directory of all users for role management
    private val _adminDirectoryUsers = MutableStateFlow<List<UserEntity>>(emptyList())
    val adminDirectoryUsers: StateFlow<List<UserEntity>> = _adminDirectoryUsers.asStateFlow()

    val lessonSeenByMap: StateFlow<Map<String, Set<String>>> = repository.lessonSeenByMap


    val searchQuery = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class)
    val searchResults: StateFlow<List<UserEntity>> = combine(currentUser, searchQuery) { user, query ->
        Pair(user?.userId, query.trim())
    }.flatMapLatest { (myId, query) ->
        if (query.isBlank()) {
            flowOf(emptyList())
        } else {
            repository.searchUsers(query, myId ?: "")
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val contactsList: StateFlow<List<UserEntity>> = MutableStateFlow(emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val chatPartners: StateFlow<List<UserEntity>> = currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getChatPartnersForUser(user.userId)
            else flowOf(emptyList())
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun syncChatsAndMessages() {
        val uid = currentUser.value?.userId ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.syncAllUserChatsAndMessages(uid)
            } catch (e: Exception) {
                Log.w("LenoViewModel", "Error syncing chats and messages: ${e.message}")
            }
        }
    }

    val activeChatPartnerId = MutableStateFlow<String?>(null)

    private val _typingStatusMap = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val typingStatusMap: StateFlow<Map<String, Boolean>> = _typingStatusMap.asStateFlow()

    fun setUserTyping(partnerId: String, isTyping: Boolean) {
        val myId = currentUser.value?.userId ?: repository.getCurrentUserIdSync() ?: return
        if (partnerId.isBlank() || partnerId == myId || partnerId == LenoRepository.OFFICIAL_LENO_ID) return
        viewModelScope.launch {
            repository.setChatTypingStatus(myId, partnerId, isTyping)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeChatPartner: StateFlow<UserEntity?> = activeChatPartnerId
        .flatMapLatest { partnerId ->
            if (partnerId != null) repository.getUserById(partnerId)
            else flowOf(null)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeChatMessages: StateFlow<List<MessageEntity>> = combine(currentUser, activeChatPartnerId) { user, partnerId ->
        Pair(user?.userId, partnerId)
    }.flatMapLatest { (myId, partnerId) ->
        if (myId != null && partnerId != null) {
            repository.getMessagesBetween(myId, partnerId)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeChatFriendship: StateFlow<FriendshipEntity?> = combine(currentUser, activeChatPartnerId) { user, partnerId ->
        Pair(user?.userId, partnerId)
    }.flatMapLatest { (myId, partnerId) ->
        if (myId != null && partnerId != null) {
            repository.getFriendshipBetween(myId, partnerId)
        } else {
            flowOf(null)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val userSettings: StateFlow<UserSettingsEntity?> = currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getUserSettings(user.userId)
            else flowOf(null)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val blockedUsers: StateFlow<List<BlockReportEntity>> = currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getBlockedUsers(user.userId)
            else flowOf(emptyList())
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val userNotifications: StateFlow<List<NotificationEntity>> = currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getNotificationsForUser(user.userId)
            else flowOf(emptyList())
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val pendingRequests: StateFlow<List<FriendshipEntity>> = MutableStateFlow(emptyList())

    val pendingRequestUsers: StateFlow<List<UserEntity>> = MutableStateFlow(emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val unreadNotificationCount: StateFlow<Int> = currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getUnreadNotificationCount(user.userId)
            else flowOf(0)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val totalUnreadChatCount: StateFlow<Int> = currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getTotalUnreadChatCount(user.userId)
            else flowOf(0)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val unreadSenderIds: StateFlow<Set<String>> = currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getUnreadSenderIds(user.userId)
            else flowOf(emptySet())
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptySet()
        )

    val pinnedChatIds: StateFlow<Set<String>> = repository.pinnedChatIds
    val mutedChatIds: StateFlow<Set<String>> = repository.mutedChatIds
    val starredMessageIds: StateFlow<Set<String>> = repository.starredMessageIds
    val savedPostIds: StateFlow<Set<String>> = repository.savedPostIds
    val savedLessonIds: StateFlow<Set<String>> = repository.savedLessonIds

    @OptIn(ExperimentalCoroutinesApi::class)
    val lastMessageTimestamps: StateFlow<Map<String, Long>> = currentUser
        .flatMapLatest { user ->
            if (user != null) repository.getLastMessageTimestampsForUser(user.userId)
            else flowOf(emptyMap())
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    fun togglePinChat(partnerId: String): Boolean = repository.togglePinChat(partnerId)
    fun togglePinChatOutcome(partnerId: String): com.example.data.PinChatOutcome =
        repository.togglePinChatOutcome(partnerId)
    fun isChatPinned(partnerId: String): Boolean = repository.isChatPinned(partnerId)
    fun toggleMuteChat(partnerId: String): Boolean = repository.toggleMuteChat(partnerId)
    fun isChatMuted(partnerId: String): Boolean = repository.isChatMuted(partnerId)
    fun toggleSaveCommunityPost(postId: String): Boolean = repository.toggleSaveCommunityPost(postId)
    fun toggleSaveLesson(lessonId: String): Boolean = repository.toggleSaveLesson(lessonId)

    fun clearChatHistory(partnerId: String, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            val res = repository.clearChatHistory(partnerId)
            if (res.isSuccess) {
                onResult(true, "Chat history cleared")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Could not clear chat history.")
            }
        }
    }

    fun deleteConversation(partnerId: String, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            val res = repository.deleteConversation(partnerId)
            if (res.isSuccess) {
                onResult(true, "Conversation deleted")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Could not delete conversation.")
            }
        }
    }

    fun toggleStarMessage(messageId: String): Boolean = repository.toggleStarMessage(messageId)
    fun isMessageStarred(messageId: String): Boolean = repository.isMessageStarred(messageId)

    private val _notification = MutableStateFlow<String?>(null)
    val notification: StateFlow<String?> = _notification.asStateFlow()

    private val _isCloudAuthenticated = MutableStateFlow(false)
    val isCloudAuthenticated: StateFlow<Boolean> = _isCloudAuthenticated.asStateFlow()

    private val _isRestoringCloudSession = MutableStateFlow(false)
    val isRestoringCloudSession: StateFlow<Boolean> = _isRestoringCloudSession.asStateFlow()

    private var activityRef: java.lang.ref.WeakReference<Activity>? = null
    private var lastSilentRestoreAttemptMs: Long = 0L
    private var lastSilentRestoreUserId: String? = null
    private var lastSilentRestoreHadActivity: Boolean = false

    @Volatile
    private var isInteractiveGoogleAuthActive: Boolean = false

    fun setInteractiveGoogleAuthActive(active: Boolean, inAuthTransition: Boolean = active) {
        isInteractiveGoogleAuthActive = active
        repository.isAuthTransitionInProgress = inAuthTransition
    }

    // Real-time open support chats for Owner/Admin Console (requires cloud auth + admin/owner role)
    @OptIn(ExperimentalCoroutinesApi::class)
    val openSupportChats: StateFlow<List<SupportChatItem>> = combine(
        currentUser,
        isCloudAuthenticated
    ) { user, cloudAuth ->
        Pair(user, cloudAuth)
    }.flatMapLatest { (user, cloudAuth) ->
        if (user != null && cloudAuth && (user.isAdmin || user.isOwner)) {
            repository.listenToOpenSupportChats()
        } else {
            flowOf(emptyList())
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        repository.activeChatPartnerIdSupplier = { activeChatPartnerId.value }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                _isCloudAuthenticated.value = repository.isCloudAuthenticated()
                authStateListener = repository.registerAuthStateListener { authUid ->
                    viewModelScope.launch(Dispatchers.IO) {
                        try {
                            _isCloudAuthenticated.value = repository.isCloudAuthenticated()
                            if (!repository.isAuthTransitionInProgress && authUid != null) {
                                val activeUser = currentUser.value
                                if (activeUser == null || activeUser.userId != authUid) {
                                    repository.syncCurrentUserFromFirebase()
                                } else {
                                    attachCloudListenersForUser(activeUser)
                                }
                            }
                        } catch (e: Exception) {
                            Log.w("LenoViewModel", "Notice in authStateListener: ${e.message}")
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w("LenoViewModel", "Notice registering authStateListener: ${e.message}")
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                _isFetchingUserData.value = true
                repository.ensureOfficialLenoAccountCreated()
                repository.syncCurrentUserFromFirebase()
                delay(600)
                _isFetchingUserData.value = false
            } catch (e: Exception) {
                Log.w("LenoViewModel", "Notice in initial user sync: ${e.message}")
                _isFetchingUserData.value = false
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            currentUser
                .map { it?.isAdmin == true || it?.isOwner == true }
                .distinctUntilChanged()
                .collect { isAdminOrOwner ->
                    if (isAdminOrOwner && repository.isCloudAuthenticated()) {
                        startTeacherApplicationsMonitor()
                    }
                }
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                currentUser.distinctUntilChangedBy { it?.userId }.collect { user ->
                    _isCloudAuthenticated.value = repository.isCloudAuthenticated()
                    if (user != null) {
                        try {
                            val pinEnabled = repository.isSecurityPinEnabled(user.userId)
                            val events = repository.getSecurityEvents(user.userId)
                            _isSecurityPinEnabled.value = pinEnabled
                            _securityEvents.value = events
                            if (hasCheckedStartupLockForUserId != user.userId) {
                                hasCheckedStartupLockForUserId = user.userId
                                if (pinEnabled && interactiveSessionBypassLockUserId != user.userId) {
                                    _isAppLocked.value = true
                                }
                            }
                            if (user.recoveryCode.isBlank()) {
                                viewModelScope.launch(Dispatchers.IO) {
                                    repository.ensureRecoveryCodePresent(user.userId)
                                }
                            }

                            viewModelScope.launch(Dispatchers.IO) {
                                repository.ensureInitialOfficialMessageForUser(user.userId)
                            }
                            attachCloudListenersForUser(user)
                            if (!repository.isCloudAuthenticated() && user.googleEmail.isNotBlank()) {
                                tryRestoreGoogleCloudSessionSilently(user)
                            }
                        } catch (e: Exception) {
                            Log.w("LenoViewModel", "Notice syncing user resources: ${e.message}")
                        }
                    } else {
                        withContext(Dispatchers.Main.immediate) {
                            _isAppLocked.value = false
                            _isSecurityPinEnabled.value = false
                            _securityEvents.value = emptyList()
                            hasCheckedStartupLockForUserId = null
                            interactiveSessionBypassLockUserId = null
                            stopAdminDirectoryMonitor()
                            stopObservingUserProfile()
                            stopClassroomListeners()
                        }
                        synchronized(listenersLock) {
                            allUsersListener?.remove()
                            allUsersListener = null
                            classesListener?.remove()
                            classesListener = null
                            enrollmentsListener?.remove()
                            enrollmentsListener = null
                            notificationsListener?.remove()
                            notificationsListener = null
                            lessonProgressListener?.remove()
                            lessonProgressListener = null
                            userCertificatesListener?.remove()
                            userCertificatesListener = null
                            teacherApplicationsListener?.remove()
                            teacherApplicationsListener = null
                            _isMonitoringApplications.value = false
                            userDocumentListener?.remove()
                            userDocumentListener = null
                            incomingMessagesListener?.remove()
                            incomingMessagesListener = null
                            sentReceiptsListener?.remove()
                            sentReceiptsListener = null
                            userChatsListener?.remove()
                            userChatsListener = null
                            activeChatMessagesListener?.remove()
                            activeChatMessagesListener = null
                            activeChatPartnerListener?.remove()
                            activeChatPartnerListener = null
                            activeChatTypingListener?.remove()
                            activeChatTypingListener = null
                            stopCommunityListeners()
                        }
                        try {
                            repository.purgeDemoClasses()
                        } catch (_: Exception) {}
                    }
                }
            } catch (e: Exception) {
                Log.w("LenoViewModel", "Notice in currentUser collector: ${e.message}")
            }
        }
    }

    fun attachActivityAndRestoreCloudSync(activity: Activity) {
        activityRef = java.lang.ref.WeakReference(activity)
        val user = currentUser.value ?: return
        if (user.googleEmail.isNotBlank()) {
            tryRestoreGoogleCloudSessionSilently(user, activityOverride = activity)
        }
    }

    private fun tryRestoreGoogleCloudSessionSilently(
        user: UserEntity,
        activityOverride: Activity? = activityRef?.get(),
        forceRetry: Boolean = false
    ) {
        val linkedEmail = user.googleEmail.trim().lowercase()
        if (linkedEmail.isBlank() || !linkedEmail.contains("@")) return
        viewModelScope.launch(Dispatchers.IO) {
            if (repository.isCloudAuthenticated()) {
                _isCloudAuthenticated.value = true
                return@launch
            }
            val appContext = getApplication<Application>()
            if (!com.example.util.NetworkUtils.isNetworkAvailable(appContext)) return@launch
            if (isInteractiveGoogleAuthActive || _isRestoringCloudSession.value) return@launch

            val resolvedActivity = activityOverride ?: activityRef?.get()
            val hasActivityContext = resolvedActivity != null && !resolvedActivity.isFinishing && !resolvedActivity.isDestroyed
            val now = System.currentTimeMillis()
            if (!forceRetry &&
                lastSilentRestoreUserId == user.userId &&
                (now - lastSilentRestoreAttemptMs) < 15_000L &&
                (lastSilentRestoreHadActivity || !hasActivityContext)
            ) {
                return@launch
            }
            lastSilentRestoreUserId = user.userId
            lastSilentRestoreAttemptMs = now
            lastSilentRestoreHadActivity = hasActivityContext

            val targetContext: android.content.Context = if (hasActivityContext) resolvedActivity else appContext
            _isRestoringCloudSession.value = true
            com.example.util.GoogleAuthHelper.attemptAutoSignIn(
                context = targetContext,
                scope = viewModelScope,
                expectedEmail = linkedEmail,
                onAuthSuccess = { fbUser ->
                    viewModelScope.launch(Dispatchers.IO) {
                        try {
                            val active = currentUser.value ?: user
                            if (fbUser.uid != active.userId) {
                                val linkRes = repository.connectGoogleAccount(active.userId, fbUser)
                                val updated = linkRes.getOrNull() ?: active
                                _isCloudAuthenticated.value = repository.isCloudAuthenticated()
                                attachCloudListenersForUser(updated)
                            } else {
                                _isCloudAuthenticated.value = repository.isCloudAuthenticated()
                                attachCloudListenersForUser(active)
                                repository.syncAllRemoteUsersIntoRoom()
                                repository.syncAllUserChatsAndMessages(active.userId)
                            }
                        } catch (e: Exception) {
                            Log.w("LenoViewModel", "Notice restoring cloud session: ${e.message}")
                        } finally {
                            _isRestoringCloudSession.value = false
                        }
                    }
                },
                onUnauthenticated = {
                    _isRestoringCloudSession.value = false
                }
            )
        }
    }

    fun resumeGoogleSessionForCurrentUser(
        firebaseUser: com.google.firebase.auth.FirebaseUser,
        onResult: (Result<UserEntity>) -> Unit
    ) {
        val active = currentUser.value
        if (active == null) {
            completeGoogleSignIn(firebaseUser, onResult)
            return
        }
        val expected = active.googleEmail.trim().lowercase()
        val picked = com.example.util.GoogleAuthHelper.resolveFirebaseUserEmail(firebaseUser).orEmpty()
        if (expected.isNotBlank() && picked.isNotBlank() && !picked.equals(expected, ignoreCase = true)) {
            viewModelScope.launch {
                com.example.util.GoogleAuthHelper.signOut(getApplication(), clearCredentialState = false)
                _isCloudAuthenticated.value = false
                onResult(
                    Result.failure(
                        Exception("Please choose your connected Google account ($expected) to resume sync.")
                    )
                )
            }
            return
        }
        viewModelScope.launch {
            try {
                if (firebaseUser.uid != active.userId) {
                    val linkRes = repository.connectGoogleAccount(active.userId, firebaseUser)
                    val updated = linkRes.getOrNull()
                    _isCloudAuthenticated.value = repository.isCloudAuthenticated()
                    if (updated != null) {
                        refreshSecurityState(updated.userId)
                        attachCloudListenersForUser(updated)
                    }
                    onResult(linkRes)
                } else {
                    _isCloudAuthenticated.value = repository.isCloudAuthenticated()
                    attachCloudListenersForUser(active)
                    repository.syncAllRemoteUsersIntoRoom()
                    repository.syncAllUserChatsAndMessages(active.userId)
                    onResult(Result.success(active))
                }
            } finally {
                isInteractiveGoogleAuthActive = false
                repository.isAuthTransitionInProgress = false
            }
        }
    }

    private fun attachCloudListenersForUser(user: UserEntity) {
        if (!repository.isCloudAuthenticated()) {
            _isCloudAuthenticated.value = false
            return
        }
        _isCloudAuthenticated.value = true

        synchronized(listenersLock) {
            incomingMessagesListener?.remove()
            incomingMessagesListener = repository.remoteAccountService.listenToIncomingMessages(user.userId) { msg ->
                viewModelScope.launch(Dispatchers.IO) {
                    val isChatActive = activeChatPartnerId.value == msg.senderId
                    repository.handleIncomingMessage(msg, isChatActive)
                }
            }

            sentReceiptsListener?.remove()
            sentReceiptsListener = repository.remoteAccountService.listenToSentReceipts(user.userId) { msgId, status ->
                viewModelScope.launch(Dispatchers.IO) {
                    repository.handleSentReceipt(msgId, status, user.userId)
                }
            }

            userChatsListener?.remove()
            userChatsListener = repository.remoteAccountService.listenToUserChats(user.userId) { _, otherUserId ->
                viewModelScope.launch(Dispatchers.IO) {
                    repository.syncRemoteChatMessages(otherUserId)
                }
            }

            userDocumentListener?.remove()
            userDocumentListener = repository.listenToUserDocument(user.userId) { updatedRemoteUser ->
                viewModelScope.launch(Dispatchers.IO) {
                    repository.handleRemoteUserDocumentUpdate(updatedRemoteUser)
                }
            }

            classesListener?.remove()
            classesListener = repository.listenToRemoteClasses { }

            enrollmentsListener?.remove()
            enrollmentsListener = repository.listenToUserEnrollments(user.userId) { }

            notificationsListener?.remove()
            notificationsListener = repository.listenToUserNotifications(user.userId)

            lessonProgressListener?.remove()
            lessonProgressListener = repository.listenToUserLessonProgress(user.userId)

            userCertificatesListener?.remove()
            userCertificatesListener = repository.listenToUserCertificates(user.userId)

            allUsersListener?.remove()
            allUsersListener = repository.listenToAllUsers()

            startCommunityListeners(user)
        }

        viewModelScope.launch(Dispatchers.IO) {
            repository.syncFcmToken(user.userId)
            repository.syncAllRemoteUsersIntoRoom()
            repository.syncAllUserChatsAndMessages(user.userId)
            repository.syncClassesFromRemote()
            repository.syncEnrollmentsFromRemote(user.userId)
        }

        if (user.isAdmin || user.isOwner) {
            startTeacherApplicationsMonitor()
        }
    }

    fun showNotification(message: String) {
        _notification.value = message
    }

    fun clearNotification() {
        _notification.value = null
    }

    fun markChatRead(partnerId: String) {
        val myId = currentUser.value?.userId ?: repository.getCurrentUserIdSync() ?: return
        viewModelScope.launch {
            repository.markMessagesAsRead(myId, partnerId)
        }
    }

    fun openChat(partnerId: String) {
        activeChatPartnerId.value = partnerId
        repository.setActiveChatPartnerId(partnerId)
        _isFetchingChatMessages.value = false
        activeChatMessagesListener?.remove()
        activeChatMessagesListener = null
        activeChatPartnerListener?.remove()
        activeChatPartnerListener = null
        activeChatTypingListener?.remove()
        activeChatTypingListener = null
        val myId = currentUser.value?.userId ?: repository.getCurrentUserIdSync()

        if (myId != null) {
            viewModelScope.launch {
                repository.markMessagesAsRead(myId, partnerId)
            }
        }

        if (repository.isCloudAuthenticated()) {
            viewModelScope.launch {
                repository.fetchAndSyncUserProfile(partnerId)
            }

            if (partnerId != LenoRepository.OFFICIAL_LENO_ID) {
                activeChatPartnerListener = repository.listenToUserDocument(partnerId) { updatedPartner ->
                    viewModelScope.launch {
                        repository.handleRemoteUserDocumentUpdate(updatedPartner)
                    }
                }
            }

            if (myId != null && partnerId != LenoRepository.OFFICIAL_LENO_ID) {
                val chatId = repository.remoteAccountService.getChatId(myId, partnerId)
                activeChatTypingListener = repository.listenToChatTyping(myId, partnerId) { partnerIsTyping ->
                    _typingStatusMap.update { current ->
                        if (partnerIsTyping) current + (partnerId to true) else current - partnerId
                    }
                }
                activeChatMessagesListener = repository.remoteAccountService.listenToChatMessagesWithRemovals(chatId) { remoteMsgs, removedIds ->
                    viewModelScope.launch {
                        if (removedIds.isNotEmpty()) {
                            repository.deleteMessagesByIdsLocally(removedIds)
                        }
                        if (remoteMsgs.isNotEmpty()) {
                            val readMsgs = remoteMsgs.map { msg ->
                                if (msg.senderId != myId) msg.copy(status = "READ", read = true) else msg
                            }
                            repository.insertMessages(readMsgs)
                            remoteMsgs.forEach { msg ->
                                if (msg.senderId != myId && (!msg.isRead || !msg.status.equals("READ", ignoreCase = true))) {
                                    repository.updateMessageStatus(msg.messageId, "READ")
                                    repository.remoteAccountService.markMessageReadInRemote(chatId, msg.messageId, msg.senderId)
                                }
                            }
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            try {
                if (myId != null) {
                    repository.markMessagesAsRead(myId, partnerId)
                    kotlinx.coroutines.withTimeoutOrNull(10000L) {
                        repository.syncRemoteChatMessages(partnerId)
                    }
                    repository.markMessagesAsRead(myId, partnerId)
                }
            } catch (e: Exception) {
                Log.w("LenoViewModel", "Notice syncing chat: ${e.message}")
            } finally {
                _isFetchingChatMessages.value = false
            }
        }
    }

    fun refreshUserData() {
        viewModelScope.launch(Dispatchers.IO) {
            _isFetchingUserData.value = true
            repository.syncCurrentUserFromFirebase()
            val myId = currentUser.value?.userId ?: repository.sessionManager?.getActiveUserId()
            if (!myId.isNullOrBlank()) {
                repository.syncAllUserChatsAndMessages(myId)
            }
            repository.syncAllRemoteUsersIntoRoom()
            delay(600)
            _isFetchingUserData.value = false
        }
    }

    fun refreshChatMessages() {
        val partnerId = activeChatPartnerId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            _isFetchingChatMessages.value = true
            try {
                kotlinx.coroutines.withTimeoutOrNull(2000L) {
                    repository.syncRemoteChatMessages(partnerId)
                }
            } catch (e: Exception) {
                Log.w("LenoViewModel", "Error refreshing chat messages: ${e.message}")
            } finally {
                _isFetchingChatMessages.value = false
            }
        }
    }

    fun closeChat() {
        val prevPartner = activeChatPartnerId.value
        val myId = currentUser.value?.userId ?: repository.getCurrentUserIdSync()
        if (prevPartner != null && myId != null && prevPartner != LenoRepository.OFFICIAL_LENO_ID) {
            viewModelScope.launch {
                repository.setChatTypingStatus(myId, prevPartner, false)
            }
        }
        activeChatPartnerId.value = null
        repository.setActiveChatPartnerId(null)
        activeChatMessagesListener?.remove()
        activeChatMessagesListener = null
        activeChatPartnerListener?.remove()
        activeChatPartnerListener = null
        activeChatTypingListener?.remove()
        activeChatTypingListener = null
        _typingStatusMap.value = emptyMap()
    }

    fun setUserPresence(isOnline: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateUserPresence(isOnline)
        }
    }

    fun retrySendMessage(messageId: String) {
        viewModelScope.launch {
            repository.retrySendMessage(messageId)
        }
    }

    fun sendMessage(
        receiverId: String,
        text: String,
        imageUrl: String? = null,
        audioUrl: String? = null,
        audioDurationSeconds: Int = 0,
        replyToMessageId: String? = null,
        replyToText: String? = null,
        replyToSenderName: String? = null
    ) {
        val me = currentUser.value
        val myId = me?.userId ?: repository.getCurrentUserIdSync() ?: return
        if (me?.isRestricted == true) {
            showNotification("Your account has been restricted by administration.")
            return
        }
        if (text.isBlank() && imageUrl.isNullOrBlank() && audioUrl.isNullOrBlank()) return

        // Clear current user's typing status when message is sent
        setUserTyping(receiverId, false)

        viewModelScope.launch {
            repository.sendMessage(
                senderId = myId,
                receiverId = receiverId,
                text = text.trim(),
                imageUrl = imageUrl,
                audioUrl = audioUrl,
                audioDurationSeconds = audioDurationSeconds,
                replyToMessageId = replyToMessageId,
                replyToText = replyToText,
                replyToSenderName = replyToSenderName
            )
        }
    }

    fun reactToMessage(messageId: String, emoji: String) {
        viewModelScope.launch {
            repository.reactToMessage(messageId, emoji)
        }
    }

    fun editMessage(messageId: String, newText: String) {
        viewModelScope.launch {
            repository.editMessage(messageId, newText)
        }
    }

    suspend fun uploadChatImageFile(file: File, chatId: String = ""): String? {
        val lowData = userSettings.value?.lowDataMode == true
        val result = repository.uploadChatImageFile(file, chatId, lowDataMode = lowData)
        return result.getOrNull()
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch {
            repository.deleteMessage(messageId)
        }
    }

    fun sendFriendRequest(targetId: String, onComplete: () -> Unit = {}) {
        val myId = currentUser.value?.userId ?: return
        viewModelScope.launch {
            repository.sendFriendRequest(myId, targetId)
            showNotification("Connection request sent!")
            onComplete()
        }
    }

    fun acceptFriendRequest(requesterId: String, onComplete: () -> Unit = {}) {
        val myId = currentUser.value?.userId ?: return
        viewModelScope.launch {
            repository.acceptFriendRequest(myId, requesterId)
            showNotification("Connection request accepted! Added to contacts.")
            onComplete()
        }
    }

    fun declineFriendRequest(requesterId: String, onComplete: () -> Unit = {}) {
        val myId = currentUser.value?.userId ?: return
        viewModelScope.launch {
            repository.declineFriendRequest(myId, requesterId)
            showNotification("Connection request declined.")
            onComplete()
        }
    }

    fun unfollowUser(targetId: String, onComplete: () -> Unit = {}) {
        val myId = currentUser.value?.userId ?: return
        viewModelScope.launch {
            repository.unfollowUser(myId, targetId)
            showNotification("Contact removed.")
            onComplete()
        }
    }

    fun checkUsernameAvailable(
        username: String,
        excludeUserId: String? = null,
        onResult: (Result<Boolean>) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.checkUsernameAvailability(username, excludeUserId)
            onResult(res)
        }
    }

    fun suggestAvailableUsernames(
        displayName: String,
        email: String,
        excludeUserId: String? = null,
        count: Int = 2,
        onResult: (List<String>) -> Unit
    ) {
        viewModelScope.launch {
            val suggestions = repository.suggestAvailableUsernames(
                displayName = displayName,
                email = email,
                excludeUserId = excludeUserId,
                count = count
            )
            onResult(suggestions)
        }
    }

    fun registerWithLino(
        fullName: String,
        username: String,
        password: String,
        onResult: (Result<UserEntity>) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val res = repository.registerWithLino(
                    fullName = fullName,
                    username = username,
                    password = password
                )
                if (res.isSuccess) {
                    val u = res.getOrNull()
                    if (u != null) {
                        interactiveSessionBypassLockUserId = u.userId
                        hasCheckedStartupLockForUserId = u.userId
                        _isAppLocked.value = false
                        refreshSecurityState(u.userId)
                    }
                    showNotification("Welcome to Leno, ${u?.displayName ?: fullName}!")
                }
                onResult(res)
            } catch (e: Exception) {
                onResult(Result.failure(e))
            }
        }
    }

    fun switchToAccount(targetUserId: String, onResult: (Result<UserEntity>) -> Unit = {}) {
        viewModelScope.launch {
            try {
                val res = repository.switchToAccount(targetUserId)
                if (res.isSuccess) {
                    val u = res.getOrNull()
                    if (u != null) {
                        interactiveSessionBypassLockUserId = null
                        hasCheckedStartupLockForUserId = u.userId
                        val pinEnabled = repository.isSecurityPinEnabled(u.userId)
                        _isSecurityPinEnabled.value = pinEnabled
                        _isAppLocked.value = pinEnabled
                        _securityEvents.value = repository.getSecurityEvents(u.userId)
                        _isCloudAuthenticated.value = repository.isCloudAuthenticated()
                        if (!repository.isCloudAuthenticated() && u.googleEmail.isNotBlank()) {
                            tryRestoreGoogleCloudSessionSilently(u, forceRetry = true)
                        }
                    }
                    showNotification("Switched to @${u?.username ?: "user"} (${u?.displayName ?: ""})")
                }
                onResult(res)
            } catch (e: Exception) {
                onResult(Result.failure(e))
            }
        }
    }

    fun loginWithLino(identifier: String, password: String, targetUserId: String? = null, onResult: (Result<UserEntity>) -> Unit) {
        viewModelScope.launch {
            try {
                val res = repository.loginWithLino(identifier, password, targetUserId)
                if (res.isSuccess) {
                    val u = res.getOrNull()
                    if (u != null) {
                        interactiveSessionBypassLockUserId = u.userId
                        hasCheckedStartupLockForUserId = u.userId
                        _isAppLocked.value = false
                        refreshSecurityState(u.userId)
                        _isCloudAuthenticated.value = repository.isCloudAuthenticated()
                        if (!repository.isCloudAuthenticated() && u.googleEmail.isNotBlank()) {
                            tryRestoreGoogleCloudSessionSilently(u, forceRetry = true)
                        }
                    }
                    showNotification("Welcome back, ${u?.displayName ?: "User"}!")
                }
                onResult(res)
            } catch (e: Exception) {
                onResult(Result.failure(e))
            }
        }
    }

    fun searchUser(query: String, onResult: (Result<UserEntity>) -> Unit) {
        viewModelScope.launch {
            val res = repository.searchUserByLinoOrUsername(query)
            onResult(res)
        }
    }

    fun searchUserByPhone(phoneNumber: String, onResult: (Result<UserEntity>) -> Unit) {
        viewModelScope.launch {
            val result = repository.searchUserByPhone(phoneNumber)
            onResult(result)
        }
    }

    fun addNewContact(
        displayName: String,
        phoneNumber: String,
        username: String = "",
        email: String = "",
        onSuccess: (String) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val myId = currentUser.value?.userId ?: return
        viewModelScope.launch {
            val result = repository.addNewContact(myId, displayName, phoneNumber, username, email)
            result.onSuccess { contact ->
                showNotification("Added ${contact.displayName} to contacts!")
                onSuccess(contact.userId)
            }.onFailure { err ->
                val errorMsg = err.message ?: "Failed to add contact"
                showNotification(errorMsg)
                onError(errorMsg)
            }
        }
    }

    fun markNotificationAsRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationAsRead(id)
        }
    }

    fun markAllNotificationsAsRead() {
        val myId = currentUser.value?.userId ?: return
        viewModelScope.launch {
            repository.markAllNotificationsAsRead(myId)
            showNotification("All notifications marked as read")
        }
    }

    fun deleteNotification(id: String) {
        viewModelScope.launch {
            repository.deleteNotification(id)
        }
    }

    fun clearAllNotifications() {
        val myId = currentUser.value?.userId ?: return
        viewModelScope.launch {
            repository.clearAllNotifications(myId)
            showNotification("All notifications cleared")
        }
    }

    fun blockUser(targetId: String, reason: String? = null) {
        val myId = currentUser.value?.userId ?: return
        viewModelScope.launch {
            repository.blockUser(myId, targetId, reason)
            showNotification("User blocked")
        }
    }

    fun unblockUser(targetId: String) {
        val myId = currentUser.value?.userId ?: return
        viewModelScope.launch {
            repository.unblockUser(myId, targetId)
            showNotification("User unblocked")
        }
    }

    fun reportUser(targetId: String, reason: String) {
        val myId = currentUser.value?.userId ?: return
        viewModelScope.launch {
            repository.reportUser(myId, targetId, reason)
            showNotification("User reported. Thank you for keeping Leno safe!")
        }
    }

    fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        avatarUrl: String,
        statusMessage: String,
        phoneNumber: String = "",
        stateLocation: String? = null,
        studyTrack: String? = null,
        onComplete: (Result<UserEntity>) -> Unit = {}
    ) {
        val myId = currentUser.value?.userId ?: return
        viewModelScope.launch {
            val resolvedAvatar = resolveCrossDeviceAvatar(avatarUrl.trim(), myId)
            val result = repository.updateProfile(
                userId = myId,
                displayName = displayName,
                username = username,
                bio = bio,
                avatarUrl = resolvedAvatar,
                statusMessage = statusMessage,
                phoneNumber = phoneNumber,
                stateLocation = stateLocation,
                studyTrack = studyTrack
            )
            result.onSuccess {
                val msg = if (repository.isCloudAuthenticated()) {
                    "Profile updated successfully"
                } else if (!currentUser.value?.googleEmail.isNullOrBlank()) {
                    "Saved on this device. Resume Google sync in Settings to update across devices."
                } else {
                    "Saved on this device. Connect Google in Settings to sync across devices."
                }
                showNotification(msg)
                onComplete(result)
            }.onFailure { err ->
                val errorMsg = err.localizedMessage ?: "Failed to update profile"
                showNotification(errorMsg)
                onComplete(result)
            }
        }
    }

    private suspend fun resolveCrossDeviceAvatar(rawAvatar: String, userId: String): String {
        if (rawAvatar.isBlank() ||
            rawAvatar.startsWith("http://", ignoreCase = true) ||
            rawAvatar.startsWith("https://", ignoreCase = true) ||
            rawAvatar.startsWith("data:", ignoreCase = true) ||
            rawAvatar.startsWith("preset:", ignoreCase = true)
        ) {
            return rawAvatar
        }
        return try {
            val appCtx = getApplication<Application>()
            when {
                rawAvatar.startsWith("content://", ignoreCase = true) -> {
                    val uri = Uri.parse(rawAvatar)
                    val uploaded = avatarStorageService.uploadProfileAvatarUri(
                        uri = uri,
                        context = appCtx,
                        userId = userId
                    ).getOrNull()
                    if (!uploaded.isNullOrBlank()) {
                        uploaded
                    } else {
                        val copiedFile = File(appCtx.filesDir, "profile_avatar_${userId}_${System.currentTimeMillis()}.jpg")
                        val bytesCopied = appCtx.contentResolver.openInputStream(uri)?.use { input ->
                            copiedFile.outputStream().use { out -> input.copyTo(out) }
                        } ?: 0L
                        if (bytesCopied > 0L && copiedFile.exists() && copiedFile.length() > 0L) {
                            copiedFile.absolutePath
                        } else {
                            try { copiedFile.delete() } catch (_: Exception) {}
                            currentUser.value?.avatarUrl.orEmpty()
                        }
                    }
                }
                rawAvatar.startsWith("file://", ignoreCase = true) -> {
                    val file = Uri.parse(rawAvatar).path?.let { File(it) }
                    if (file != null && file.exists() && file.length() > 0L) {
                        avatarStorageService.uploadProfileAvatarFile(file, userId).getOrNull()
                            ?: file.absolutePath
                    } else {
                        currentUser.value?.avatarUrl.orEmpty()
                    }
                }
                else -> {
                    val localFile = File(rawAvatar)
                    if (localFile.exists() && localFile.length() > 0L) {
                        avatarStorageService.uploadProfileAvatarFile(localFile, userId).getOrNull()
                            ?: localFile.absolutePath
                    } else if (localFile.exists()) {
                        currentUser.value?.avatarUrl.orEmpty()
                    } else {
                        rawAvatar
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("LenoViewModel", "Failed to encode avatar for cross-device sync: ${e.message}")
            val fallbackFile = File(rawAvatar)
            if (fallbackFile.exists() && fallbackFile.length() > 0L) rawAvatar
            else currentUser.value?.avatarUrl.orEmpty()
        }
    }

    private suspend fun resolveCrossDeviceClassImage(rawImage: String, classId: String): String {
        if (rawImage.isBlank() ||
            rawImage.startsWith("http://", ignoreCase = true) ||
            rawImage.startsWith("https://", ignoreCase = true) ||
            rawImage.startsWith("data:", ignoreCase = true)
        ) {
            return rawImage
        }
        return try {
            when {
                rawImage.startsWith("content://", ignoreCase = true) -> {
                    avatarStorageService.uploadClassCoverUri(
                        uri = Uri.parse(rawImage),
                        context = getApplication(),
                        classId = classId
                    ).getOrNull() ?: ""
                }
                rawImage.startsWith("file://", ignoreCase = true) -> {
                    val file = Uri.parse(rawImage).path?.let { File(it) }
                    if (file != null && file.exists()) {
                        avatarStorageService.uploadClassCoverFile(file, classId).getOrNull() ?: ""
                    } else {
                        ""
                    }
                }
                else -> {
                    val localFile = File(rawImage)
                    if (localFile.exists()) {
                        avatarStorageService.uploadClassCoverFile(localFile, classId).getOrNull() ?: ""
                    } else {
                        rawImage
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("LenoViewModel", "Failed to upload class cover for cross-device sync: ${e.message}")
            ""
        }
    }

    fun fetchAndSyncUserProfile(userId: String) {
        viewModelScope.launch {
            repository.fetchAndSyncUserProfile(userId)
        }
    }

    fun toggleOnlineStatus(isOnline: Boolean) {
        val myId = currentUser.value?.userId ?: return
        viewModelScope.launch {
            repository.updateOnlineStatus(myId, isOnline)
        }
    }

    fun updateUserSettings(lowDataMode: Boolean, notificationsEnabled: Boolean, darkThemeEnabled: Boolean, muteOfficialLeno: Boolean = false) {
        val myId = currentUser.value?.userId ?: return
        viewModelScope.launch {
            repository.updateUserSettings(myId, lowDataMode, notificationsEnabled, darkThemeEnabled, muteOfficialLeno)
            if (_themeMode.value != ThemeMode.SYSTEM) {
                val newMode = if (darkThemeEnabled) ThemeMode.DARK else ThemeMode.LIGHT
                repository.sessionManager?.setThemeMode(newMode)
                _themeMode.value = newMode
            }
            showNotification("Settings updated")
        }
    }

    fun toggleLightDarkTheme(currentlyDark: Boolean) {
        setThemeMode(if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK)
    }

    fun setThemeMode(mode: ThemeMode) {
        repository.sessionManager?.setThemeMode(mode)
        _themeMode.value = mode
        val myId = currentUser.value?.userId
        if (myId != null) {
            viewModelScope.launch {
                val current = userSettings.value
                val isDark = when (mode) {
                    ThemeMode.DARK -> true
                    ThemeMode.LIGHT -> false
                    ThemeMode.SYSTEM -> false
                }
                repository.updateUserSettings(
                    userId = myId,
                    lowDataMode = current?.lowDataMode ?: false,
                    notificationsEnabled = current?.notificationsEnabled ?: true,
                    darkThemeEnabled = isDark,
                    muteOfficialLeno = current?.muteOfficialLeno ?: false
                )
            }
        }
    }

    fun changePassword(newPass: String, onComplete: (Result<Unit>) -> Unit) {
        val myId = currentUser.value?.userId ?: return
        viewModelScope.launch {
            val res = repository.changePassword(myId, newPass)
            if (res.isSuccess) {
                refreshSecurityState(myId)
                showNotification("Password updated successfully!")
            }
            onComplete(res)
        }
    }

    fun changePasswordVerified(
        currentPass: String,
        newPass: String,
        onComplete: (Result<Unit>) -> Unit
    ) {
        val myId = currentUser.value?.userId ?: run {
            onComplete(Result.failure(Exception("No active user logged in.")))
            return
        }
        viewModelScope.launch {
            val res = repository.changePasswordVerified(myId, currentPass, newPass)
            if (res.isSuccess) {
                refreshSecurityState(myId)
                showNotification("Password verified & updated ✓")
            }
            onComplete(res)
        }
    }

    fun regenerateRecoveryCode(onResult: (Result<String>) -> Unit = {}) {
        val myId = currentUser.value?.userId ?: run {
            onResult(Result.failure(Exception("No active user logged in.")))
            return
        }
        viewModelScope.launch {
            val res = repository.regenerateRecoveryCode(myId)
            if (res.isSuccess) {
                refreshSecurityState(myId)
                showNotification("New Backup Recovery Code generated ✓")
            }
            onResult(res)
        }
    }

    fun ensureRecoveryCode(onResult: (String?) -> Unit = {}) {
        val myId = currentUser.value?.userId ?: run {
            onResult(null)
            return
        }
        viewModelScope.launch {
            onResult(repository.ensureRecoveryCodePresent(myId))
        }
    }

    fun setSecurityPin(pin: String, onResult: (Result<Unit>) -> Unit = {}) {
        val myId = currentUser.value?.userId ?: run {
            onResult(Result.failure(Exception("No active user logged in.")))
            return
        }
        val res = repository.setSecurityPin(myId, pin)
        if (res.isSuccess) {
            refreshSecurityState(myId)
            showNotification("App Security PIN enabled ✓")
        }
        onResult(res)
    }

    fun disableSecurityPin(currentPin: String, onResult: (Result<Unit>) -> Unit = {}) {
        val myId = currentUser.value?.userId ?: run {
            onResult(Result.failure(Exception("No active user logged in.")))
            return
        }
        val res = repository.disableSecurityPin(myId, currentPin)
        if (res.isSuccess) {
            _isAppLocked.value = false
            refreshSecurityState(myId)
            showNotification("App Security PIN disabled")
        }
        onResult(res)
    }

    fun unlockAppWithPin(pin: String): Result<Unit> {
        val myId = currentUser.value?.userId
            ?: return Result.failure(Exception("No active user session."))
        val res = repository.verifySecurityPin(myId, pin)
        if (res.isSuccess) {
            _isAppLocked.value = false
            interactiveSessionBypassLockUserId = myId
        }
        return res
    }

    fun lockAppNow() {
        val myId = currentUser.value?.userId ?: return
        if (repository.isSecurityPinEnabled(myId)) {
            interactiveSessionBypassLockUserId = null
            _isAppLocked.value = true
        }
    }

    fun refreshSecurityState(userId: String? = currentUser.value?.userId) {
        if (userId.isNullOrBlank()) {
            _isSecurityPinEnabled.value = false
            _securityEvents.value = emptyList()
            return
        }
        _isSecurityPinEnabled.value = repository.isSecurityPinEnabled(userId)
        _securityEvents.value = repository.getSecurityEvents(userId)
    }

    fun registerUser(
        displayName: String,
        username: String,
        email: String,
        password: String,
        phoneNumber: String = "",
        avatarUrl: String,
        bio: String,
        onResult: (Result<UserEntity>) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.registerUser(
                displayName = displayName,
                username = username,
                email = email,
                password = password,
                phoneNumber = phoneNumber,
                avatarUrl = avatarUrl,
                bio = bio
            )
            if (res.isSuccess) {
                val u = res.getOrNull()
                if (u != null) {
                    interactiveSessionBypassLockUserId = u.userId
                    hasCheckedStartupLockForUserId = u.userId
                    _isAppLocked.value = false
                    refreshSecurityState(u.userId)
                }
                showNotification("Welcome to Leno, ${displayName.ifBlank { username }}!")
            }
            onResult(res)
        }
    }

    fun loginUser(identifier: String, password: String, onResult: (Result<UserEntity>) -> Unit) {
        viewModelScope.launch {
            val res = repository.loginUser(identifier, password)
            if (res.isSuccess) {
                val u = res.getOrNull()
                if (u != null) {
                    interactiveSessionBypassLockUserId = u.userId
                    hasCheckedStartupLockForUserId = u.userId
                    _isAppLocked.value = false
                    refreshSecurityState(u.userId)
                }
                showNotification("Welcome back!")
            }
            onResult(res)
        }
    }

    fun recoverAccount(
        identifier: String,
        verificationHint: String,
        newPassword: String,
        onResult: (Result<UserEntity>) -> Unit
    ) {
        viewModelScope.launch {
            val res = repository.recoverAccount(identifier, verificationHint, newPassword)
            if (res.isSuccess) {
                val u = res.getOrNull()
                if (u != null) {
                    interactiveSessionBypassLockUserId = u.userId
                    hasCheckedStartupLockForUserId = u.userId
                    _isAppLocked.value = false
                    refreshSecurityState(u.userId)
                }
                showNotification("Account recovered successfully! Password updated.")
            }
            onResult(res)
        }
    }

    fun resetPassword(identifier: String, newPassword: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = repository.resetPassword(identifier, newPassword)
            onResult(res)
            if (res.isSuccess) showNotification("Password reset link sent to your email.")
        }
    }

    fun sendOfficialAnnouncement(
        title: String,
        body: String,
        category: String,
        targetUserIds: List<String>,
        onResult: (Result<Int>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.sendOfficialAnnouncement(title, body, category, targetUserIds)
            onResult(result)
            result.onSuccess { count ->
                showNotification("Official announcement sent to $count users!")
            }.onFailure { err ->
                showNotification(err.message ?: "Failed to send announcement")
            }
        }
    }

    fun linkVerifiedGoogleAccount(
        firebaseUser: com.google.firebase.auth.FirebaseUser,
        onResult: (Result<UserEntity>) -> Unit
    ) {
        val uid = currentUser.value?.userId ?: run {
            onResult(Result.failure(Exception("No active user logged in.")))
            return
        }
        viewModelScope.launch {
            try {
                val res = repository.connectGoogleAccount(uid, firebaseUser)
                if (res.isSuccess) {
                    val updatedUser = res.getOrNull()
                    _isCloudAuthenticated.value = repository.isCloudAuthenticated()
                    refreshSecurityState(updatedUser?.userId ?: uid)
                    if (updatedUser != null) {
                        attachCloudListenersForUser(updatedUser)
                    }
                    showNotification("Account Protected: Verified Google account connected ✓")
                }
                onResult(res)
            } finally {
                isInteractiveGoogleAuthActive = false
                repository.isAuthTransitionInProgress = false
            }
        }
    }

    fun connectRecoveryEmail(recoveryEmail: String, onResult: (Result<UserEntity>) -> Unit) {
        val uid = currentUser.value?.userId ?: run {
            onResult(Result.failure(Exception("No active user logged in.")))
            return
        }
        viewModelScope.launch {
            val res = repository.connectRecoveryEmail(uid, recoveryEmail)
            if (res.isSuccess) {
                refreshSecurityState(uid)
                showNotification("Account Protected: Recovery email added ✓")
            }
            onResult(res)
        }
    }

    fun removeRecoveryMethod(methodType: String, onResult: (Result<UserEntity>) -> Unit) {
        val uid = currentUser.value?.userId ?: run {
            onResult(Result.failure(Exception("No active user logged in.")))
            return
        }
        viewModelScope.launch {
            val res = repository.removeRecoveryMethod(uid, methodType)
            if (res.isSuccess) {
                if (methodType.equals("GOOGLE", ignoreCase = true)) {
                    com.example.util.GoogleAuthHelper.clearCredentialStateOnly(getApplication())
                }
                refreshSecurityState(uid)
                showNotification("Recovery method removed.")
            }
            onResult(res)
        }
    }

    fun completeGoogleSignIn(
        firebaseUser: com.google.firebase.auth.FirebaseUser,
        onResult: (Result<UserEntity>) -> Unit
    ) {
        completeGoogleSignInWithStatus(firebaseUser) { res, _ ->
            onResult(res)
        }
    }

    fun completeGoogleSignInWithStatus(
        firebaseUser: com.google.firebase.auth.FirebaseUser,
        onResult: (Result<UserEntity>, Boolean) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val res = repository.loginWithAuthenticatedGoogleUser(firebaseUser)
                val isNewAccount = repository.lastGoogleSignInCreatedNewAccount
                if (res.isSuccess) {
                    val u = res.getOrNull()
                    _isCloudAuthenticated.value = repository.isCloudAuthenticated()
                    if (u != null) {
                        interactiveSessionBypassLockUserId = u.userId
                        hasCheckedStartupLockForUserId = u.userId
                        _isAppLocked.value = false
                        refreshSecurityState(u.userId)
                        attachCloudListenersForUser(u)
                    }
                    showNotification("Signed in with Google ✓")
                }
                onResult(res, isNewAccount)
            } finally {
                isInteractiveGoogleAuthActive = false
                repository.isAuthTransitionInProgress = false
            }
        }
    }

    fun deleteMyAccount(onResult: (Result<Unit>) -> Unit = {}) {
        closeChat()
        stopAdminDirectoryMonitor()
        allUsersListener?.remove()
        allUsersListener = null
        stopObservingUserProfile()
        stopClassroomListeners()
        stopCommunityListeners()
        stopSchoolListeners()
        searchQuery.value = ""
        _typingStatusMap.value = emptyMap()
        _isAppLocked.value = false
        _isSecurityPinEnabled.value = false
        _securityEvents.value = emptyList()
        interactiveSessionBypassLockUserId = null
        hasCheckedStartupLockForUserId = null
        lastSilentRestoreAttemptMs = 0L
        lastSilentRestoreUserId = null
        lastSilentRestoreHadActivity = false
        viewModelScope.launch {
            val res = repository.deleteOwnAccount()
            if (res.isSuccess) {
                com.example.util.GoogleAuthHelper.signOut(getApplication(), clearCredentialState = true)
                _isCloudAuthenticated.value = false
                _isRestoringCloudSession.value = false
                showNotification("Your account has been permanently deleted.")
                _loggedOutEvent.emit(Unit)
            }
            withContext(Dispatchers.Main) {
                onResult(res)
            }
        }
    }

    fun logout(onComplete: () -> Unit = {}) {
        val myId = currentUser.value?.userId ?: repository.getCurrentUserIdSync()
        closeChat()
        stopAdminDirectoryMonitor()
        allUsersListener?.remove()
        allUsersListener = null
        stopObservingUserProfile()
        stopClassroomListeners()
        stopCommunityListeners()
        stopSchoolListeners()
        searchQuery.value = ""
        _typingStatusMap.value = emptyMap()
        _isAppLocked.value = false
        _isSecurityPinEnabled.value = false
        _securityEvents.value = emptyList()
        interactiveSessionBypassLockUserId = null
        hasCheckedStartupLockForUserId = null
        lastSilentRestoreAttemptMs = 0L
        lastSilentRestoreUserId = null
        lastSilentRestoreHadActivity = false
        viewModelScope.launch {
            if (myId != null) {
                repository.logout(myId)
            } else {
                repository.clearCurrentSession()
            }
            com.example.util.GoogleAuthHelper.signOut(getApplication(), clearCredentialState = false)
            _isCloudAuthenticated.value = false
            _isRestoringCloudSession.value = false
            showNotification("Logged out")
            _loggedOutEvent.emit(Unit)
            withContext(Dispatchers.Main) {
                onComplete()
            }
        }
    }

    // ----------------------------------------------------
    // LENO EDUCATION ACTIONS
    // ----------------------------------------------------

    fun enrollInClass(classId: String, teacherUserId: String = "", onResult: (Boolean) -> Unit = {}) {
        val user = currentUser.value ?: return
        if (user.isRestricted) {
            onResult(false)
            return
        }
        val isTeacher = user.isTeacher || currentUserTeacherRole.value?.isApprovedTeacher == true
        if (isTeacher && teacherUserId.isNotBlank() && user.userId != teacherUserId && !user.isAdmin) {
            // A teacher cannot access or join another teacher's class
            onResult(false)
            return
        }
        viewModelScope.launch {
            val targetClass = repository.getClassByIdSync(classId)
            if (isTeacher && targetClass != null && targetClass.instructorUserId != user.userId && !user.isAdmin) {
                onResult(false)
                return@launch
            }
            val linoId = user.linoId.ifBlank { "LEN-${user.userId.replace("usr_", "").padEnd(8, '0').take(8).uppercase()}" }
            val success = repository.enrollInClass(user.userId, linoId, classId, teacherUserId)
            onResult(success)
        }
    }

    fun removeStudentFromClass(
        classId: String,
        studentUserId: String,
        studentName: String = "Student",
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val user = currentUser.value
        if (user == null) {
            onResult(false, "You must be signed in.")
            return
        }
        viewModelScope.launch {
            try {
                val success = repository.removeStudentFromClass(studentUserId, classId)
                if (success) {
                    onResult(true, "$studentName has been removed from the class.")
                } else {
                    onResult(false, "Could not remove student. Please try again.")
                }
            } catch (e: Exception) {
                onResult(false, "Error removing student: ${e.message}")
            }
        }
    }

    fun enrollStudentByTeacher(
        classId: String,
        studentUserId: String,
        studentLinoId: String,
        studentName: String = "Student",
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val user = currentUser.value
        if (user == null) {
            onResult(false, "You must be signed in.")
            return
        }
        viewModelScope.launch {
            try {
                val success = repository.enrollInClass(
                    studentUserId = studentUserId,
                    studentLinoId = studentLinoId,
                    classId = classId,
                    teacherUserId = user.userId
                )
                if (success) {
                    onResult(true, "$studentName added to class successfully! 🎓")
                } else {
                    onResult(false, "Could not add student to class.")
                }
            } catch (e: Exception) {
                onResult(false, "Error adding student: ${e.message}")
            }
        }
    }

    fun submitTeacherApplication(
        subject: String,
        teachingLevel: String,
        educationQualification: String,
        teachingExperience: String,
        teacherIntro: String,
        certificateDocumentName: String,
        sampleTeachingInfo: String = "",
        agreedToGuidelines: Boolean,
        onResult: (Boolean, String) -> Unit
    ) {
        val user = currentUser.value
        if (user == null) {
            onResult(false, "You must be signed in to apply.")
            return
        }
        if (user.isRestricted) {
            onResult(false, "Your account has been restricted by platform administration.")
            return
        }
        val cleanSubject = subject.trim().split(",").firstOrNull()?.trim().orEmpty()
        if (cleanSubject.isBlank()) {
            onResult(false, "Please select one subject (One Teacher = One Subject).")
            return
        }

        val currentRole = currentUserTeacherRole.value
        val hasPendingInList = _teacherApplications.value.any { it.userId == user.userId && it.isPending }
        if ((currentRole != null && currentRole.isPending) || hasPendingInList) {
            onResult(false, "You already have an application under review. You can only apply one time.")
            return
        }
        val isApprovedInList = _teacherApplications.value.any { it.userId == user.userId && it.isApproved }
        if ((currentRole != null && currentRole.isApprovedTeacher) || user.isTeacher || !user.assignedSubject.isNullOrBlank() || isApprovedInList) {
            val approvedSubj = user.effectiveSubject.ifBlank { currentRole?.effectiveApprovedSubject ?: "your approved subject" }
            onResult(false, "You are already an approved teacher for $approvedSubj. Each teacher is limited to one subject and one application.")
            return
        }
        val hasRejectedInList = _teacherApplications.value.any { it.userId == user.userId && (it.isRejected || it.status.equals("REJECTED", ignoreCase = true)) }
        if ((currentRole != null && (currentRole.isRejected || currentRole.status.equals("REJECTED", ignoreCase = true))) || hasRejectedInList || user.teacherStatus.equals("REJECTED", ignoreCase = true)) {
            onResult(false, "Teacher applications can only be submitted one time. Your previous application was already reviewed.")
            return
        }
        val hasAnyAppInList = _teacherApplications.value.any { it.userId == user.userId }
        if (hasAnyAppInList || (currentRole != null && !currentRole.isNotApplied)) {
            onResult(false, "You have already applied. Teacher applications are strictly limited to one time per teacher.")
            return
        }
        if (!agreedToGuidelines) {
            onResult(false, "You must agree to Leno's teacher guidelines.")
            return
        }
        if (educationQualification.isBlank()) {
            onResult(false, "Please enter your educational qualification.")
            return
        }
        if (teachingExperience.isBlank()) {
            onResult(false, "Please enter your teaching experience.")
            return
        }

        viewModelScope.launch {
            val photoRegex = Regex("""\[Photo:\s*([^\]]+)\]""", RegexOption.IGNORE_CASE)
            val fileRegex = Regex("""\[File:\s*([^\]|]+?)\s*\|\s*([^\]]+)\]""", RegexOption.IGNORE_CASE)

            val rawInput = certificateDocumentName.trim()
            val baseLabel = rawInput
                .replace(photoRegex, "")
                .replace(fileRegex, "")
                .replace(Regex("\\s{2,}"), " ")
                .trim()

            var resolvedPhotoUrl = photoRegex.find(rawInput)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            if (resolvedPhotoUrl.isNotBlank() &&
                !resolvedPhotoUrl.startsWith("http", ignoreCase = true) &&
                !resolvedPhotoUrl.startsWith("data:", ignoreCase = true)
            ) {
                val uploadResult = withContext(Dispatchers.IO) {
                    val localFile = File(resolvedPhotoUrl)
                    if (localFile.exists()) {
                        avatarStorageService.uploadTeacherCredentialFile(localFile, user.userId)
                    } else if (resolvedPhotoUrl.startsWith("content://", ignoreCase = true)) {
                        val appCtx = getApplication<Application>()
                        val tempFile = File(appCtx.cacheDir, "cred_upload_${System.currentTimeMillis()}.jpg")
                        try {
                            appCtx.contentResolver.openInputStream(Uri.parse(resolvedPhotoUrl))?.use { input ->
                                tempFile.outputStream().use { output -> input.copyTo(output) }
                            }
                        } catch (_: Exception) {
                        }
                        if (tempFile.exists() && tempFile.length() > 0L) {
                            avatarStorageService.uploadTeacherCredentialFile(tempFile, user.userId)
                        } else {
                            Result.failure(Exception("Could not read credential photo from device."))
                        }
                    } else {
                        Result.failure(Exception("Selected credential photo could not be found."))
                    }
                }
                resolvedPhotoUrl = uploadResult.getOrElse { err ->
                    onResult(false, err.message ?: "Failed to upload credential photo. Please choose a smaller photo and try again.")
                    return@launch
                }
            }

            val fileMatch = fileRegex.find(rawInput)
            val resolvedFileName = fileMatch?.groupValues?.getOrNull(1)?.trim().orEmpty()
            var resolvedFileUrl = fileMatch?.groupValues?.getOrNull(2)?.trim().orEmpty()
            if (resolvedFileUrl.isNotBlank() &&
                !resolvedFileUrl.startsWith("http", ignoreCase = true) &&
                !resolvedFileUrl.startsWith("data:", ignoreCase = true)
            ) {
                val uploadDocResult = withContext(Dispatchers.IO) {
                    val appCtx = getApplication<Application>()
                    val safeDisk = resolvedFileName.ifBlank { "credential.bin" }.replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val localFile = File(resolvedFileUrl)
                    if (localFile.exists() && localFile.canRead()) {
                        val mime = com.example.util.MediaSaveHelper.guessMimeType(resolvedFileName)
                        avatarStorageService.uploadTeacherCredentialDocument(
                            file = localFile,
                            originalFileName = resolvedFileName.ifBlank { localFile.name },
                            mimeType = mime,
                            userId = user.userId
                        )
                    } else if (resolvedFileUrl.startsWith("content://", ignoreCase = true)) {
                        val parsed = Uri.parse(resolvedFileUrl)
                        val detectedMime = com.example.util.MediaSaveHelper.guessMimeType(
                            resolvedFileName,
                            appCtx.contentResolver.getType(parsed)
                        )
                        val tempFile = File(appCtx.cacheDir, "cred_doc_${System.currentTimeMillis()}_$safeDisk")
                        try {
                            appCtx.contentResolver.openInputStream(parsed)?.use { input ->
                                tempFile.outputStream().use { output -> input.copyTo(output) }
                            }
                        } catch (_: Exception) {
                        }
                        if (tempFile.exists() && tempFile.length() > 0L) {
                            avatarStorageService.uploadTeacherCredentialDocument(
                                file = tempFile,
                                originalFileName = resolvedFileName.ifBlank { safeDisk },
                                mimeType = detectedMime,
                                userId = user.userId
                            )
                        } else {
                            Result.failure(Exception("Could not read selected credential file from device."))
                        }
                    } else {
                        Result.failure(Exception("Selected credential file could not be found."))
                    }
                }
                resolvedFileUrl = uploadDocResult.getOrElse { err ->
                    onResult(false, err.message ?: "Failed to upload credential file. Please attach a smaller document (< 320 KB) and try again.")
                    return@launch
                }
            }

            if (resolvedPhotoUrl.startsWith("data:", ignoreCase = true) &&
                resolvedFileUrl.startsWith("data:", ignoreCase = true) &&
                resolvedPhotoUrl.length + resolvedFileUrl.length > 700_000
            ) {
                onResult(false, "Combined credential photo and document exceed cloud size limit. Please attach a smaller file or only one.")
                return@launch
            }

            val resolvedCertDocName = buildString {
                val label = baseLabel.ifBlank {
                    when {
                        resolvedFileName.isNotBlank() -> resolvedFileName
                        resolvedPhotoUrl.isNotBlank() -> "Credential Document"
                        else -> ""
                    }
                }
                if (label.isNotBlank()) append(label)
                if (resolvedPhotoUrl.isNotBlank()) {
                    if (isNotEmpty()) append(" ")
                    append("[Photo: $resolvedPhotoUrl]")
                }
                if (resolvedFileName.isNotBlank() && resolvedFileUrl.isNotBlank()) {
                    if (isNotEmpty()) append(" ")
                    append("[File: $resolvedFileName | $resolvedFileUrl]")
                }
            }.trim()

            val application = TeacherRoleEntity(
                userId = user.userId,
                status = "PENDING",
                approvedSubject = cleanSubject,
                isTrustedTeacher = false,
                isContentCreator = currentUserTeacherRole.value?.isContentCreator == true,
                subjects = cleanSubject,
                teachingLevel = teachingLevel.trim().ifBlank { "All Levels" },
                educationQualification = educationQualification.trim(),
                teachingExperience = teachingExperience.trim(),
                teacherIntro = teacherIntro.trim(),
                certificateDocumentName = resolvedCertDocName,
                sampleTeachingInfo = sampleTeachingInfo.trim(),
                agreedToGuidelines = true,
                submittedAt = System.currentTimeMillis()
            )
            val res = repository.submitTeacherApplication(application)
            if (res.isSuccess) {
                val newAppItem = TeacherApplicationItem(
                    applicationId = user.userId,
                    applicantUid = user.userId,
                    lenoId = user.linoId,
                    fullName = user.displayName.ifBlank { user.username },
                    username = user.username,
                    subject = cleanSubject,
                    qualification = educationQualification.trim(),
                    experience = teachingExperience.trim(),
                    status = "PENDING",
                    submittedAt = application.submittedAt,
                    userId = user.userId,
                    applicantName = user.displayName.ifBlank { user.username },
                    applicantEmail = user.email,
                    applicantUsername = user.username,
                    applicantAvatarUrl = user.avatarUrl,
                    approvedSubject = cleanSubject,
                    teachingLevel = teachingLevel.trim().ifBlank { "All Levels" },
                    educationQualification = educationQualification.trim(),
                    teachingExperience = teachingExperience.trim(),
                    teacherIntro = teacherIntro.trim(),
                    certificateDocumentName = resolvedCertDocName
                )
                _teacherApplications.value = listOf(newAppItem) + _teacherApplications.value.filter { it.userId != user.userId }
                refreshTeacherApplications()
                onResult(true, "Teacher application submitted! Status: PENDING review.")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Failed to submit application.")
            }
        }
    }

    fun toggleContentCreator(isCreator: Boolean) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.toggleContentCreator(user.userId, isCreator)
        }
    }

    fun assignTeacherRole(
        userId: String,
        subject: String,
        isTrusted: Boolean = false,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            val res = repository.assignTeacherRole(userId, subject, isTrusted)
            if (res.isSuccess) {
                onResult(true, "Teacher role assigned successfully for subject: $subject")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Failed to assign teacher role.")
            }
        }
    }

    fun assignStudentRole(
        userId: String,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            val res = repository.assignStudentRole(userId)
            if (res.isSuccess) {
                onResult(true, "Role reverted to normal user.")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Failed to change role.")
            }
        }
    }

    /**
     * Starts active real-time monitoring of the Firestore 'teacher_applications' collection.
     */
    fun startTeacherApplicationsMonitor() {
        val user = currentUser.value
        if (user == null || (!user.isAdmin && !user.isOwner)) return
        if (!repository.isCloudAuthenticated()) return
        var hasReceivedSnapshot = false
        synchronized(listenersLock) {
            if (teacherApplicationsListener != null) return
            _isMonitoringApplications.value = true
            teacherApplicationsListener = repository.listenToTeacherApplications { list ->
                hasReceivedSnapshot = true
                _teacherApplications.value = list
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            val fetched = repository.fetchTeacherApplications()
            if (!hasReceivedSnapshot && fetched.isNotEmpty()) {
                _teacherApplications.value = fetched
            }
        }
    }

    fun refreshTeacherApplications() {
        viewModelScope.launch {
            val list = repository.fetchTeacherApplications()
            _teacherApplications.value = list
        }
    }

    /**
     * Admin approves application:
     * - Marks application 'APPROVED' in Firestore 'teacher_applications' collection
     * - Updates the user's document role to 'teacher' in Firestore
     * - Activates teacher privileges locally in Room
     */
    fun approveTeacherApplicationByAdmin(
        userId: String,
        subject: String,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val adminId = currentUser.value?.userId ?: "admin"
        viewModelScope.launch {
            val res = repository.approveTeacherApplicationByAdmin(userId, subject, adminId)
            if (res.isSuccess) {
                _teacherApplications.value = _teacherApplications.value.map { app ->
                    if (app.userId == userId) app.copy(
                        status = "APPROVED",
                        approvedSubject = subject,
                        reviewedAt = System.currentTimeMillis(),
                        reviewedBy = adminId
                    ) else app
                }
                onResult(true, "Application approved! User document role updated to 'teacher' in Firestore.")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Failed to approve application.")
            }
        }
    }

    /**
     * Admin rejects application:
     * - Marks application 'REJECTED' in Firestore 'teacher_applications' collection
     * - Updates user's document status in Firestore
     */
    fun rejectTeacherApplicationByAdmin(
        userId: String,
        reason: String = "Requirements not met",
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val adminId = currentUser.value?.userId ?: "admin"
        viewModelScope.launch {
            val res = repository.rejectTeacherApplicationByAdmin(userId, reason, adminId)
            if (res.isSuccess) {
                _teacherApplications.value = _teacherApplications.value.map { app ->
                    if (app.userId == userId) app.copy(
                        status = "REJECTED",
                        rejectionReason = reason,
                        reviewedAt = System.currentTimeMillis(),
                        reviewedBy = adminId
                    ) else app
                }
                onResult(true, "Application marked as rejected in Firestore.")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Failed to reject application.")
            }
        }
    }

    fun approveTeacherApplication(
        userId: String,
        subject: String,
        isTrusted: Boolean = false,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        approveTeacherApplicationByAdmin(userId, subject, onResult)
    }

    fun rejectTeacherApplication(
        userId: String,
        reason: String = "Requirements not met",
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        rejectTeacherApplicationByAdmin(userId, reason, onResult)
    }

    /**
     * Loads all registered users from Firestore & Room for admin role review and management.
     */
    fun loadAdminDirectoryUsers() {
        viewModelScope.launch {
            val users = repository.fetchAllUsersForAdmin()
            _adminDirectoryUsers.value = users
        }
    }

    fun startAdminDirectoryMonitor() {
        if (allUsersListener == null && repository.isCloudAuthenticated()) {
            allUsersListener = repository.listenToAllUsers()
        }
        if (adminDirectoryMonitorJob == null) {
            val ignoredUsernames = setOf("bello_maths", "ibrahim_quran", "fatima_english", "usman_skills", "jibril")
            adminDirectoryMonitorJob = viewModelScope.launch {
                allUsers.collect { users ->
                    val filtered = users
                        .filter {
                            it.userId.isNotBlank() &&
                                !it.userId.endsWith("_teacher") &&
                                it.userId != "user_len_50638964" &&
                                it.userId != "test_dummy_user_to_purge" &&
                                it.username.lowercase() !in ignoredUsernames
                        }
                        .distinctBy { it.userId }
                    if (filtered.isNotEmpty()) {
                        _adminDirectoryUsers.value = filtered
                    }
                }
            }
        }
        loadAdminDirectoryUsers()
    }

    fun stopAdminDirectoryMonitor() {
        adminDirectoryMonitorJob?.cancel()
        adminDirectoryMonitorJob = null
    }

    /**
     * Admin updates any user's role (not only teachers, but every user).
     * Triggers the update function to set role to 'teacher' or 'user' in their profile in Firestore and Room.
     */
    fun updateUserRoleByAdmin(
        userId: String,
        newRole: String, // "teacher" or "user"
        assignedSubject: String = "",
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val adminId = currentUser.value?.userId ?: "admin"
        viewModelScope.launch {
            val res = repository.updateUserRoleByAdmin(userId, newRole, assignedSubject, adminId)
            if (res.isSuccess) {
                _adminDirectoryUsers.value = _adminDirectoryUsers.value.map { u ->
                    if (u.userId == userId) {
                        val isTeacher = newRole.equals("teacher", ignoreCase = true)
                        u.copy(
                            role = if (isTeacher) "TEACHER" else "USER",
                            assignedSubject = if (isTeacher) assignedSubject else ""
                        )
                    } else u
                }
                val roleTitle = if (newRole.equals("teacher", ignoreCase = true)) "Teacher ($assignedSubject)" else "Standard User"
                onResult(true, "Role updated to $roleTitle in Firestore profile successfully.")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Failed to update user role.")
            }
        }
    }

    fun setUserRestricted(userId: String, isRestricted: Boolean, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            val res = repository.setUserRestricted(userId, isRestricted)
            _adminDirectoryUsers.value = _adminDirectoryUsers.value.map { u ->
                if (u.userId == userId) u.copy(isRestricted = isRestricted) else u
            }
            loadAdminDirectoryUsers()
            val msg = if (isRestricted) "User account has been restricted." else "User restriction has been lifted."
            onResult(true, msg)
        }
    }

    fun deleteUserByAdmin(userId: String, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            val res = repository.deleteUserByAdmin(userId)
            if (res.isSuccess) {
                _adminDirectoryUsers.value = _adminDirectoryUsers.value.filter { it.userId != userId }
                loadAdminDirectoryUsers()
                refreshTeacherApplications()
                onResult(true, "User account successfully deleted.")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Failed to delete user.")
            }
        }
    }

    fun getLessonsForClass(classId: String): Flow<List<LessonEntity>> =
        repository.getLessonsForClass(classId)

    fun createClass(
        title: String,
        subject: String,
        level: String,
        shortDescription: String,
        lessonContent: String = "",
        imageUrl: String = "",
        optionalImages: String = "",
        videoUrl: String = "",
        isPaid: Boolean = true,
        price: String = "₦1,500",
        schedule: String = "Self-paced",
        lessonType: String = "Text lesson",
        status: String = "PUBLISHED",
        onResult: (Boolean, String) -> Unit
    ) {
        val user = currentUser.value
        if (user == null) {
            onResult(false, "You must be logged in to create a class.")
            return
        }
        if (user.isRestricted) {
            onResult(false, "Your account is restricted. You cannot publish classes.")
            return
        }

        val role = currentUserTeacherRole.value
        val isUserApproved = user.isApprovedTeacher && !user.isPendingTeacher && !user.isRejectedTeacher
        val isRoleApproved = role != null && (role.isApprovedTeacher || role.status.equals("APPROVED", ignoreCase = true) || role.status.equals("Teacher", ignoreCase = true) || role.status.equals("Trusted Teacher", ignoreCase = true)) && !role.isPending && !role.isRejected
        val isApproved = isUserApproved || isRoleApproved || user.isAdmin
        if (!isApproved) {
            onResult(false, "Unauthorized: Users must become an approved Teacher before they can create a class. Please apply to become a Teacher from your Profile.")
            return
        }

        // ONE TEACHER = ONE SUBJECT: Locked strictly to approved subject
        val lockedSubject = if (user.effectiveSubject.isNotBlank()) user.effectiveSubject else (role?.effectiveApprovedSubject?.ifBlank { "Mathematics" } ?: "Mathematics")
        if (title.isBlank()) {
            onResult(false, "Please enter a class title.")
            return
        }
        if (shortDescription.isBlank()) {
            onResult(false, "Please enter a short description.")
            return
        }

        val hasVideo = videoUrl.isNotBlank() || lessonType.contains("video", ignoreCase = true)
        val linoId = user.linoId.ifBlank { "LEN-${user.userId.replace("usr_", "").padEnd(8, '0').take(8).uppercase()}" }
        val newClassId = "cls_${UUID.randomUUID().toString().take(8)}"

        val effectiveIsPaid = isPaid && !price.equals("FREE", ignoreCase = true) && !price.equals("Free", ignoreCase = true)
        val effectiveFee = if (effectiveIsPaid) {
            val clean = price.trim()
            if (clean.isBlank() || clean.equals("FREE", ignoreCase = true) || clean.equals("Free", ignoreCase = true)) {
                "₦1,500"
            } else if (clean.startsWith("₦") || clean.startsWith("N", ignoreCase = true)) {
                clean
            } else {
                "₦$clean"
            }
        } else {
            "Free"
        }

        val newClass = ClassEntity(
            classId = newClassId,
            title = title.trim(),
            subject = lockedSubject, // Strict enforcement of approved subject
            level = level.trim().ifBlank { "All Levels" },
            shortDescription = shortDescription.trim(),
            lessonContent = lessonContent.trim(),
            imageUrl = imageUrl.trim(),
            optionalImages = optionalImages.trim(),
            videoUrl = videoUrl.trim(),
            hasVideo = hasVideo,
            isPaid = effectiveIsPaid,
            price = effectiveFee,
            schedule = schedule.trim().ifBlank { "Self-paced" },
            lessonType = lessonType.trim(),
            instructorUserId = user.userId,
            instructorName = user.displayName.ifBlank { user.username },
            instructorUsername = user.username,
            instructorLinoId = linoId,
            instructorIsTeacher = true,
            instructorIsTrusted = role?.isTrustedTeacher == true,
            enrolledStudentsCount = 0,
            status = status,
            lessonCount = 0,
            createdAt = System.currentTimeMillis()
        )

        viewModelScope.launch {
            val resolvedCover = resolveCrossDeviceClassImage(imageUrl.trim(), newClassId)
            val finalClass = if (resolvedCover != newClass.imageUrl) {
                newClass.copy(imageUrl = resolvedCover)
            } else {
                newClass
            }
            val result = repository.createOrUpdateClass(finalClass)
            if (result.isSuccess) {
                // If initial lesson provided, insert it (addLessonToClass updates lessonCount cleanly)
                if (lessonContent.isNotBlank()) {
                    val lesson = LessonEntity(
                        lessonId = "les_${UUID.randomUUID().toString().take(8)}",
                        classId = newClassId,
                        title = "Lesson 1: Introduction",
                        orderIndex = 1,
                        summary = shortDescription.take(100),
                        content = lessonContent.trim()
                    )
                    repository.addLessonToClass(lesson, callerUserId = user.userId)
                }
                onResult(true, if (status == "DRAFT") "Class saved as Draft." else "Class published successfully!")
            } else {
                onResult(false, result.exceptionOrNull()?.message ?: "Failed to create class.")
            }
        }
    }

    fun updateClass(
        classId: String,
        title: String,
        shortDescription: String,
        level: String,
        isPaid: Boolean,
        price: String,
        schedule: String,
        lessonType: String,
        status: String,
        imageUrl: String = "",
        videoUrl: String = "",
        onResult: (Boolean, String) -> Unit
    ) {
        val user = currentUser.value
        if (user == null) {
            onResult(false, "You must be logged in to edit a class.")
            return
        }
        if (user.isRestricted) {
            onResult(false, "Your account is restricted from updating classes.")
            return
        }
        if (title.isBlank()) {
            onResult(false, "Please enter a class title.")
            return
        }
        if (shortDescription.isBlank()) {
            onResult(false, "Please enter a class description.")
            return
        }

        viewModelScope.launch {
            val targetClass = repository.getClassByIdSync(classId)
            if (targetClass == null) {
                onResult(false, "Class not found.")
                return@launch
            }
            if (targetClass.instructorUserId != user.userId && !user.isAdmin) {
                onResult(false, "Unauthorized: Only the teacher who published this class can edit it.")
                return@launch
            }

            val trimmedImage = imageUrl.trim()
            val resolvedCover = if (trimmedImage == targetClass.imageUrl) {
                trimmedImage
            } else {
                resolveCrossDeviceClassImage(trimmedImage, classId).ifBlank {
                    if (trimmedImage.isBlank()) "" else targetClass.imageUrl
                }
            }

            val result = repository.updateClassDetails(
                classId = classId,
                callerUserId = user.userId,
                title = title,
                shortDescription = shortDescription,
                level = level,
                isPaid = isPaid,
                price = price,
                schedule = schedule,
                lessonType = lessonType,
                status = status,
                imageUrl = resolvedCover,
                videoUrl = videoUrl
            )

            if (result.isSuccess) {
                onResult(true, "Class details updated successfully!")
            } else {
                onResult(false, result.exceptionOrNull()?.message ?: "Failed to update class.")
            }
        }
    }

    fun updateClassPinnedAnnouncement(
        classId: String,
        announcement: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val user = currentUser.value
        if (user == null) {
            onResult(false, "Please log in to update classroom notices.")
            return
        }
        if (user.isRestricted) {
            onResult(false, "Your account is restricted from updating notices.")
            return
        }
        viewModelScope.launch {
            val result = repository.updateClassPinnedAnnouncement(
                classId = classId,
                callerUserId = user.userId,
                announcement = announcement
            )
            if (result.isSuccess) {
                val msg = if (announcement.isBlank()) "Pinned notice cleared." else "Classroom notice pinned!"
                onResult(true, msg)
            } else {
                onResult(false, result.exceptionOrNull()?.message ?: "Unable to update notice.")
            }
        }
    }

    fun addLessonToClass(
        classId: String,
        title: String,
        content: String,
        summary: String = "",
        onResult: (Boolean, String) -> Unit
    ) {
        val user = currentUser.value
        if (user == null) {
            onResult(false, "You must be logged in.")
            return
        }
        if (user.isRestricted) {
            onResult(false, "Your account is restricted from adding lessons.")
            return
        }
        val role = currentUserTeacherRole.value
        val isApprovedTeacher = (role != null && role.isApprovedTeacher) || user.isTeacher
        if (!isApprovedTeacher && !user.isAdmin) {
            onResult(false, "Only approved Teachers can add lessons.")
            return
        }
        if (title.isBlank()) {
            onResult(false, "Please enter a lesson title.")
            return
        }
        if (content.isBlank()) {
            onResult(false, "Please enter lesson content.")
            return
        }

        viewModelScope.launch {
            val targetClass = repository.getClassByIdSync(classId)
            if (targetClass == null) {
                onResult(false, "Class not found.")
                return@launch
            }
            if (targetClass.instructorUserId != user.userId && !user.isAdmin) {
                onResult(false, "Unauthorized: You cannot create lessons in another teacher's class. Only the teacher who created this class can manage it.")
                return@launch
            }
            val existingLessons = repository.getLessonsForClassSync(classId)
            val orderIndex = existingLessons.size + 1
            val lesson = LessonEntity(
                lessonId = "les_${UUID.randomUUID().toString().take(8)}",
                classId = classId,
                title = title.trim(),
                orderIndex = orderIndex,
                summary = summary.ifBlank { content.take(80) },
                content = content.trim()
            )
            val res = repository.addLessonToClass(lesson, callerUserId = user.userId)
            if (res.isSuccess) {
                onResult(true, "Lesson published successfully!")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Failed to add lesson.")
            }
        }
    }

    fun updateLessonInClass(
        classId: String,
        lessonId: String,
        title: String,
        content: String,
        summary: String = "",
        onResult: (Boolean, String) -> Unit
    ) {
        val user = currentUser.value
        if (user == null) {
            onResult(false, "You must be logged in.")
            return
        }
        if (title.isBlank() || content.isBlank()) {
            onResult(false, "Title and content are required.")
            return
        }
        viewModelScope.launch {
            val existing = repository.getLessonsForClassSync(classId).firstOrNull { it.lessonId == lessonId }
            val updated = (existing ?: LessonEntity(
                lessonId = lessonId,
                classId = classId,
                title = title.trim(),
                content = content.trim()
            )).copy(
                title = title.trim(),
                content = content.trim(),
                summary = summary.ifBlank { content.take(80) }
            )
            val res = repository.updateLessonInClass(updated, callerUserId = user.userId)
            if (res.isSuccess) {
                onResult(true, "Lesson updated!")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Failed to update lesson.")
            }
        }
    }

    fun deleteLessonFromClass(
        classId: String,
        lessonId: String,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val user = currentUser.value
        if (user == null) {
            onResult(false, "You must be logged in.")
            return
        }
        viewModelScope.launch {
            val res = repository.deleteLessonFromClass(classId, lessonId, callerUserId = user.userId)
            if (res.isSuccess) {
                onResult(true, "Lesson deleted.")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Failed to delete lesson.")
            }
        }
    }

    fun markLessonSeen(context: android.content.Context, classId: String, lessonId: String) {
        val userId = currentUser.value?.userId ?: return
        if (userId.isBlank() || classId.isBlank() || lessonId.isBlank()) return
        com.example.util.LessonProgressManager.markLessonSeen(context, userId, classId, lessonId)
        viewModelScope.launch {
            repository.recordLessonSeen(classId, lessonId, userId)
        }
    }

    fun publishClassDraft(classId: String, onResult: (Boolean, String) -> Unit) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val res = repository.publishClassDraft(classId, user.userId)
            if (res.isSuccess) {
                onResult(true, "Class published successfully!")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Failed to publish class.")
            }
        }
    }

    fun deleteClass(classId: String, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteClass(classId)
            onResult(true)
        }
    }

    fun syncClassesFromRemote() {
        viewModelScope.launch {
            repository.syncClassesFromRemote()
            currentUser.value?.let { repository.syncEnrollmentsFromRemote(it.userId) }
        }
    }

    fun listenToClassLessons(classId: String, onLessons: (List<LessonEntity>) -> Unit): ListenerRegistration? =
        if (repository.isCloudAuthenticated()) repository.listenToClassLessons(classId, onLessons) else null

    fun startObservingUserProfile(userId: String) {
        if (userId.isBlank() || !repository.isCloudAuthenticated()) return
        if (observedProfileUserId != userId) {
            observedUserProfileListener?.remove()
            observedUserProfileListener = null
            viewedFollowersListener?.remove()
            viewedFollowersListener = null
            viewedFollowingListener?.remove()
            viewedFollowingListener = null
            _viewedUserFollowers.value = emptyList()
            _viewedUserFollowing.value = emptyList()
            observedProfileUserId = userId
        }
        if (userId != LenoRepository.OFFICIAL_LENO_ID && observedUserProfileListener == null) {
            observedUserProfileListener = repository.listenToUserDocument(userId) { updated ->
                viewModelScope.launch {
                    repository.handleRemoteUserDocumentUpdate(updated)
                }
            }
        }
        if (viewedFollowersListener == null) {
            viewedFollowersListener = repository.communityService.listenToFollowers(userId) { list ->
                _viewedUserFollowers.value = list
            }
        }
        if (viewedFollowingListener == null) {
            viewedFollowingListener = repository.communityService.listenToFollowing(userId) { list ->
                _viewedUserFollowing.value = list
            }
        }
    }

    fun stopObservingUserProfile() {
        observedUserProfileListener?.remove()
        observedUserProfileListener = null
        viewedFollowersListener?.remove()
        viewedFollowersListener = null
        viewedFollowingListener?.remove()
        viewedFollowingListener = null
        observedProfileUserId = null
        _viewedUserFollowers.value = emptyList()
        _viewedUserFollowing.value = emptyList()
    }

    fun startClassroomListeners(classId: String) {
        if (classId.isBlank() || !repository.isCloudAuthenticated()) return
        if (observedClassroomId == classId && activeClassLessonsListener != null) return
        stopClassroomListeners()
        observedClassroomId = classId
        activeClassLessonsListener = repository.listenToClassLessons(classId) { }
        activeClassQuestionsListener = repository.listenToClassQuestions(classId) { }
        activeClassEnrollmentsListener = repository.listenToClassEnrollments(classId)
        activeClassCertificatesListener = repository.listenToClassCertificates(classId)
    }

    fun stopClassroomListeners() {
        activeClassLessonsListener?.remove()
        activeClassLessonsListener = null
        activeClassQuestionsListener?.remove()
        activeClassQuestionsListener = null
        activeClassEnrollmentsListener?.remove()
        activeClassEnrollmentsListener = null
        activeClassCertificatesListener?.remove()
        activeClassCertificatesListener = null
        observedClassroomId = null
    }

    fun getQuestionsForClass(classId: String): Flow<List<ClassQuestionEntity>> =
        repository.getQuestionsForClass(classId)

    fun getEnrolledStudentsForClass(classId: String): Flow<List<UserEntity>> =
        repository.getEnrolledStudentsForClass(classId)

    fun askQuestionInClass(
        classId: String,
        questionText: String,
        audioUrl: String? = null,
        audioDurationSeconds: Int = 0,
        senderRole: String = "STUDENT",
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val user = currentUser.value ?: run {
            onResult(false, "User not signed in")
            return
        }
        viewModelScope.launch {
            val res = repository.askQuestionInClass(
                classId = classId,
                senderUserId = user.userId,
                senderName = user.displayName.ifBlank { user.linoId },
                senderLinoId = user.linoId,
                questionText = questionText,
                audioUrl = audioUrl,
                audioDurationSeconds = audioDurationSeconds,
                senderRole = senderRole
            )
            if (res.isSuccess) {
                val successMsg = if (senderRole.equals("TEACHER", true)) "Board message & voice note posted ✓" else "Question submitted successfully."
                onResult(true, successMsg)
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Failed to post question.")
            }
        }
    }

    fun answerQuestionInClass(
        classId: String = "",
        questionId: String,
        answerText: String,
        audioUrl: String? = null,
        audioDurationSeconds: Int = 0,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            val res = repository.answerQuestionInClass(
                classId = classId,
                questionId = questionId,
                answerText = answerText,
                audioUrl = audioUrl,
                audioDurationSeconds = audioDurationSeconds
            )
            if (res.isSuccess) {
                onResult(true, "Answer posted successfully.")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Failed to post answer.")
            }
        }
    }

    fun broadcastOfficialAnnouncement(
        title: String,
        body: String,
        category: String = "Announcement",
        imageUrl: String? = null,
        alsoPostToCommunity: Boolean = false,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            val res = repository.sendOfficialAnnouncement(
                title = title,
                body = body,
                category = category,
                targetUserIds = emptyList(),
                imageUrl = imageUrl
            )
            if (res.isSuccess) {
                val count = res.getOrDefault(0)
                var communitySuffix = ""
                if (alsoPostToCommunity) {
                    val adminUser = currentUser.value
                    if (adminUser != null && repository.isCloudAuthenticated()) {
                        val uploadedPhoto = if (!imageUrl.isNullOrBlank()) {
                            val localFile = File(imageUrl)
                            val uri = if (localFile.exists()) Uri.fromFile(localFile) else Uri.parse(imageUrl)
                            avatarStorageService.uploadCommunityPostImage(
                                uri = uri,
                                context = getApplication<Application>()
                            ).getOrDefault("")
                        } else {
                            ""
                        }
                        val cleanTag = category.replace(Regex("[^A-Za-z0-9]"), "")
                        val communityText = buildString {
                            append(title.trim())
                            append("\n\n")
                            append(body.trim())
                            append("\n\n#OfficialLeno")
                            if (cleanTag.isNotBlank()) {
                                append(" #")
                                append(cleanTag)
                            }
                        }
                        val knownUsers = (allUsers.value + chatPartners.value + listOf(adminUser))
                            .distinctBy { it.userId }
                        val postRes = repository.communityService.createPost(
                            author = adminUser,
                            text = communityText,
                            imageUrl = uploadedPhoto,
                            cachedUsers = knownUsers,
                            postType = CommunityPost.POST_TYPE_STANDARD,
                            helpTopic = "",
                            postAsOfficial = true
                        )
                        communitySuffix = if (postRes.isSuccess) {
                            " & published to Community as @leno"
                        } else {
                            " (Community mirror failed: ${postRes.exceptionOrNull()?.message ?: "try Community composer"})"
                        }
                    } else {
                        communitySuffix = " (Connect Google to also mirror to Community)"
                    }
                }
                onResult(true, "Broadcast sent to $count members as Official Leno$communitySuffix ✓")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Failed to broadcast announcement.")
            }
        }
    }

    fun getOrCreateSupportChat(
        userId: String,
        userName: String,
        onResult: (chatId: String) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.getOrCreateSupportChat(userId, userName)
            result.onSuccess { chat ->
                onResult(chat.chatId)
            }.onFailure {
                onResult("support_$userId")
            }
        }
    }

    fun listenToSupportMessages(chatId: String): Flow<List<SupportMessageItem>> {
        return repository.listenToSupportChatMessages(chatId)
    }

    fun sendSupportMessage(
        chatId: String,
        text: String,
        senderId: String,
        senderRole: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.sendSupportMessage(chatId, text, senderId, senderRole)
            onComplete()
        }
    }

    fun updateSupportChatStatus(chatId: String, status: String) {
        viewModelScope.launch {
            repository.updateSupportChatStatus(chatId, status)
        }
    }

    // ==========================================
    // LENO COMMUNITY ACTIONS & LISTENERS
    // ==========================================

    fun startCommunityListeners(userOverride: UserEntity? = currentUser.value) {
        val user = userOverride ?: return
        if (!repository.isCloudAuthenticated()) return

        _isLoadingCommunity.value = _communityPosts.value.isEmpty()
        _communityError.value = null

        synchronized(listenersLock) {
            communityPostsListener?.remove()
            communityPostsListener = repository.communityService.listenToPosts(
                limit = _communityFeedLimit.value,
                onUpdate = { posts ->
                    _communityPosts.value = posts
                    _isLoadingCommunity.value = false
                    _communityError.value = null
                    val uid = currentUser.value?.userId ?: user.userId
                    viewModelScope.launch(Dispatchers.IO) {
                        val liked = repository.communityService.fetchLikedPostIds(uid, posts.map { it.id })
                        _likedPostIds.value = liked
                    }
                },
                onError = { err ->
                    _isLoadingCommunity.value = false
                    _communityError.value = err
                }
            )
            if (communityPostsListener == null) {
                _isLoadingCommunity.value = false
            }

            communityRepostsListener?.remove()
            communityRepostsListener = repository.communityService.listenToReposts(limit = 100L) { reposts ->
                _communityReposts.value = reposts
            }

            communityHashtagsListener?.remove()
            communityHashtagsListener = repository.communityService.listenToHashtags(limit = 40L) { tags ->
                _communityHashtags.value = tags
            }

            if (user.isAdmin || user.isOwner) {
                communityReportsListener?.remove()
                communityReportsListener = repository.communityService.listenToOpenReports { reports ->
                    _communityReports.value = reports
                }
            }

            myFollowersListener?.remove()
            myFollowersListener = repository.communityService.listenToFollowers(user.userId) { list ->
                _myFollowers.value = list
            }

            myFollowingListener?.remove()
            myFollowingListener = repository.communityService.listenToFollowing(user.userId) { list ->
                _myFollowing.value = list
            }

            startSchoolListeners(user)
        }

        viewModelScope.launch(Dispatchers.IO) {
            val uid = currentUser.value?.userId ?: user.userId
            val reposted = repository.communityService.fetchRepostedPostIds(uid)
            _repostedPostIds.value = reposted
        }
    }

    private fun stopCommunityListeners() {
        synchronized(listenersLock) {
            communityPostsListener?.remove()
            communityPostsListener = null
            communityRepostsListener?.remove()
            communityRepostsListener = null
            communityHashtagsListener?.remove()
            communityHashtagsListener = null
            communityCommentsListener?.remove()
            communityCommentsListener = null
            communityReportsListener?.remove()
            communityReportsListener = null
            myFollowersListener?.remove()
            myFollowersListener = null
            myFollowingListener?.remove()
            myFollowingListener = null
            stopSchoolListeners()
        }
        _communityPosts.value = emptyList()
        _communityReposts.value = emptyList()
        _communityFeedLimit.value = 50L
        _userProfilePosts.value = emptyList()
        _userProfileRepostedPosts.value = emptyList()
        _communityHashtags.value = emptyList()
        _likedPostIds.value = emptySet()
        _repostedPostIds.value = emptySet()
        _remoteHelpfulSolutionsCounts.value = emptyMap()
        _activeCommentsPostId.value = null
        recordedPostViewIds.clear()
        _activePostComments.value = emptyList()
        _selectedHashtag.value = null
        _communityReports.value = emptyList()
        _myFollowers.value = emptyList()
        _myFollowing.value = emptyList()
        _isLoadingCommunity.value = false
        _isRefreshingCommunity.value = false
    }

    fun refreshCommunityFeed() {
        val user = currentUser.value ?: return
        if (!repository.isCloudAuthenticated()) {
            _communityError.value = communitySyncRequiredMessage("sync live Community posts")
            _isRefreshingCommunity.value = false
            return
        }
        _isRefreshingCommunity.value = true
        startCommunityListeners(user)
        viewModelScope.launch {
            kotlinx.coroutines.delay(550L)
            val deadline = System.currentTimeMillis() + 2500L
            while (_isLoadingCommunity.value && System.currentTimeMillis() < deadline) {
                kotlinx.coroutines.delay(100L)
            }
            _isRefreshingCommunity.value = false
        }
    }

    fun loadMoreCommunityPosts() {
        val user = currentUser.value ?: return
        if (!repository.isCloudAuthenticated()) return
        _communityFeedLimit.value += 50L
        synchronized(listenersLock) {
            communityPostsListener?.remove()
            communityPostsListener = repository.communityService.listenToPosts(
                limit = _communityFeedLimit.value,
                onUpdate = { posts ->
                    _communityPosts.value = posts
                    _isLoadingCommunity.value = false
                    _communityError.value = null
                    viewModelScope.launch(Dispatchers.IO) {
                        val liked = repository.communityService.fetchLikedPostIds(user.userId, posts.map { it.id })
                        _likedPostIds.value = liked
                    }
                },
                onError = { err ->
                    _isLoadingCommunity.value = false
                    _communityError.value = err
                }
            )
        }
    }

    private fun communitySyncRequiredMessage(actionLabel: String): String {
        val linkedEmail = currentUser.value?.googleEmail?.trim().orEmpty()
        return if (linkedEmail.isNotBlank()) {
            "Google ($linkedEmail) is connected. Tap Resume in Community to $actionLabel."
        } else {
            "Connect Google on your profile to $actionLabel."
        }
    }

    fun createCommunityPost(
        text: String,
        imageUri: Uri?,
        context: android.content.Context,
        postType: String = CommunityPost.POST_TYPE_STANDARD,
        helpTopic: String = "",
        postAsOfficial: Boolean = false,
        videoUri: Uri? = null,
        videoDurationSec: Int = 0,
        onResult: (Boolean, String) -> Unit
    ) {
        val author = currentUser.value ?: run {
            onResult(false, "Please sign in first.")
            return
        }
        if (postAsOfficial && !author.isAdmin && !author.isOwner &&
            !author.role.equals("ADMIN", ignoreCase = true) &&
            !author.role.equals("OWNER", ignoreCase = true)
        ) {
            onResult(false, "Only platform admins can publish as Official Leno.")
            return
        }
        if (!repository.isCloudAuthenticated()) {
            onResult(false, communitySyncRequiredMessage("publish to Community"))
            return
        }
        viewModelScope.launch {
            try {
                var uploadedUrl = ""
                if (imageUri != null) {
                    val uploadRes = avatarStorageService.uploadCommunityPostImage(
                        uri = imageUri,
                        context = context
                    )
                    if (uploadRes.isFailure) {
                        onResult(false, uploadRes.exceptionOrNull()?.message ?: "Could not upload selected photo.")
                        return@launch
                    }
                    uploadedUrl = uploadRes.getOrDefault("")
                }

                var uploadedVideoUrl = ""
                if (videoUri != null) {
                    val uploadVideoRes = avatarStorageService.uploadCommunityPostVideo(
                        uri = videoUri,
                        context = context
                    )
                    if (uploadVideoRes.isFailure) {
                        onResult(false, uploadVideoRes.exceptionOrNull()?.message ?: "Could not process selected video.")
                        return@launch
                    }
                    uploadedVideoUrl = uploadVideoRes.getOrDefault("")
                }

                val knownUsers = (allUsers.value + chatPartners.value + listOf(author))
                    .distinctBy { it.userId }

                val res = repository.communityService.createPost(
                    author = author,
                    text = text,
                    imageUrl = uploadedUrl,
                    cachedUsers = knownUsers,
                    postType = postType,
                    helpTopic = helpTopic,
                    postAsOfficial = postAsOfficial,
                    videoUrl = uploadedVideoUrl,
                    videoDurationSec = videoDurationSec
                )
                if (res.isSuccess) {
                    res.getOrNull()?.let { created ->
                        if (!postAsOfficial &&
                            (_userProfilePosts.value.any { it.authorId == created.authorId } || _userProfilePosts.value.isEmpty())
                        ) {
                            _userProfilePosts.value = (listOf(created) + _userProfilePosts.value)
                                .distinctBy { it.id }
                        }
                    }
                    val successMsg = when {
                        postAsOfficial -> "Published to Community as Official Leno (@leno)"
                        CommunityParser.normalizePostType(postType) == CommunityPost.POST_TYPE_HELP -> "Question posted to Ask & Solve"
                        else -> "Posted to Leno Community"
                    }
                    onResult(true, successMsg)
                } else {
                    onResult(false, res.exceptionOrNull()?.message ?: "Could not publish post.")
                }
            } catch (e: Exception) {
                onResult(false, e.message ?: "Failed to create post.")
            }
        }
    }

    fun editCommunityPost(
        post: CommunityPost,
        newText: String,
        newPostType: String = post.postType,
        newHelpTopic: String = post.helpTopic,
        onResult: (Boolean, String) -> Unit
    ) {
        val author = currentUser.value ?: run {
            onResult(false, "Please sign in first.")
            return
        }
        if (!repository.isCloudAuthenticated()) {
            onResult(false, communitySyncRequiredMessage("edit posts"))
            return
        }
        viewModelScope.launch {
            val knownUsers = (allUsers.value + chatPartners.value + listOf(author))
                .distinctBy { it.userId }
            val res = repository.communityService.editPost(
                post = post,
                author = author,
                newText = newText,
                cachedUsers = knownUsers,
                newPostType = newPostType,
                newHelpTopic = newHelpTopic
            )
            if (res.isSuccess) {
                res.getOrNull()?.let { updatedPost ->
                    _communityPosts.value = _communityPosts.value.map {
                        if (it.id == updatedPost.id) updatedPost else it
                    }
                    _userProfilePosts.value = _userProfilePosts.value.map {
                        if (it.id == updatedPost.id) updatedPost else it
                    }
                }
                onResult(true, "Post updated")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Could not update post.")
            }
        }
    }

    fun markCommentAsAcceptedSolution(
        post: CommunityPost,
        comment: CommunityComment,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val author = currentUser.value ?: run {
            onResult(false, "Please sign in first.")
            return
        }
        if (!repository.isCloudAuthenticated()) {
            onResult(false, communitySyncRequiredMessage("mark helpful solutions"))
            return
        }
        val canManageOfficial = post.authorId == LenoRepository.OFFICIAL_LENO_ID &&
            (author.isAdmin || author.isOwner || author.role.equals("ADMIN", true) || author.role.equals("OWNER", true))
        if (post.authorId != author.userId && !canManageOfficial) {
            onResult(false, "Only the question author can mark a helpful solution.")
            return
        }
        if (comment.authorId.isBlank() || comment.authorId == author.userId) {
            onResult(false, "Select another member's reply as the helpful solution.")
            return
        }

        val previousPost = post
        val now = System.currentTimeMillis()
        val optimisticPost = post.copy(
            postType = CommunityPost.POST_TYPE_HELP,
            helpTopic = CommunityParser.normalizeHelpTopic(post.helpTopic),
            helpStatus = CommunityPost.HELP_STATUS_SOLVED,
            acceptedCommentId = comment.id,
            acceptedSolverId = comment.authorId,
            acceptedSolverName = comment.authorName.ifBlank { comment.authorUsername },
            acceptedSolverUsername = comment.authorUsername,
            solvedAt = now,
            updatedAt = now
        )
        _communityPosts.value = _communityPosts.value.map { if (it.id == post.id) optimisticPost else it }
        _userProfilePosts.value = _userProfilePosts.value.map { if (it.id == post.id) optimisticPost else it }
        _userProfileRepostedPosts.value = _userProfileRepostedPosts.value.map { (rep, p) ->
            if (p.id == post.id) rep to optimisticPost else rep to p
        }

        viewModelScope.launch {
            val res = repository.communityService.markAcceptedSolution(post, comment, author)
            if (res.isSuccess) {
                val synced = res.getOrDefault(optimisticPost)
                _communityPosts.value = _communityPosts.value.map { if (it.id == synced.id) synced else it }
                _userProfilePosts.value = _userProfilePosts.value.map { if (it.id == synced.id) synced else it }
                _userProfileRepostedPosts.value = _userProfileRepostedPosts.value.map { (rep, p) ->
                    if (p.id == synced.id) rep to synced else rep to p
                }
                val solverCount = repository.communityService.fetchSolvedHelpsCountForUser(comment.authorId)
                if (solverCount > 0) {
                    _remoteHelpfulSolutionsCounts.value = _remoteHelpfulSolutionsCounts.value + (comment.authorId to solverCount)
                }
                onResult(true, "Marked @${comment.authorUsername} as Helpful Solution ✓")
            } else {
                _communityPosts.value = _communityPosts.value.map { if (it.id == previousPost.id) previousPost else it }
                _userProfilePosts.value = _userProfilePosts.value.map { if (it.id == previousPost.id) previousPost else it }
                _userProfileRepostedPosts.value = _userProfileRepostedPosts.value.map { (rep, p) ->
                    if (p.id == previousPost.id) rep to previousPost else rep to p
                }
                onResult(false, res.exceptionOrNull()?.message ?: "Could not mark helpful solution.")
            }
        }
    }

    fun clearAcceptedSolution(
        post: CommunityPost,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val author = currentUser.value ?: run {
            onResult(false, "Please sign in first.")
            return
        }
        if (!repository.isCloudAuthenticated()) {
            onResult(false, communitySyncRequiredMessage("reopen this question"))
            return
        }
        val previousPost = post
        val previousSolverId = post.acceptedSolverId
        val now = System.currentTimeMillis()
        val optimisticPost = post.copy(
            helpStatus = CommunityPost.HELP_STATUS_OPEN,
            acceptedCommentId = "",
            acceptedSolverId = "",
            acceptedSolverName = "",
            acceptedSolverUsername = "",
            solvedAt = 0L,
            updatedAt = now
        )
        _communityPosts.value = _communityPosts.value.map { if (it.id == post.id) optimisticPost else it }
        _userProfilePosts.value = _userProfilePosts.value.map { if (it.id == post.id) optimisticPost else it }
        _userProfileRepostedPosts.value = _userProfileRepostedPosts.value.map { (rep, p) ->
            if (p.id == post.id) rep to optimisticPost else rep to p
        }

        viewModelScope.launch {
            val res = repository.communityService.clearAcceptedSolution(post, author)
            if (res.isSuccess) {
                val synced = res.getOrDefault(optimisticPost)
                _communityPosts.value = _communityPosts.value.map { if (it.id == synced.id) synced else it }
                _userProfilePosts.value = _userProfilePosts.value.map { if (it.id == synced.id) synced else it }
                if (previousSolverId.isNotBlank()) {
                    val solverCount = repository.communityService.fetchSolvedHelpsCountForUser(previousSolverId)
                    _remoteHelpfulSolutionsCounts.value = _remoteHelpfulSolutionsCounts.value + (previousSolverId to solverCount)
                }
                onResult(true, "Question reopened for more answers")
            } else {
                _communityPosts.value = _communityPosts.value.map { if (it.id == previousPost.id) previousPost else it }
                _userProfilePosts.value = _userProfilePosts.value.map { if (it.id == previousPost.id) previousPost else it }
                _userProfileRepostedPosts.value = _userProfileRepostedPosts.value.map { (rep, p) ->
                    if (p.id == previousPost.id) rep to previousPost else rep to p
                }
                onResult(false, res.exceptionOrNull()?.message ?: "Could not reopen question.")
            }
        }
    }

    fun toggleCommunityLike(post: CommunityPost) {
        val user = currentUser.value ?: return
        if (!repository.isCloudAuthenticated()) {
            _notification.value = communitySyncRequiredMessage("like Community posts")
            return
        }
        val wasLiked = _likedPostIds.value.contains(post.id)
        // Optimistic update for snappy UI
        val nextLiked = !wasLiked
        _likedPostIds.value = if (nextLiked) _likedPostIds.value + post.id else _likedPostIds.value - post.id
        _communityPosts.value = _communityPosts.value.map { item ->
            if (item.id == post.id) {
                val nextCount = (item.likeCount + if (nextLiked) 1L else -1L).coerceAtLeast(0L)
                item.copy(likeCount = nextCount)
            } else item
        }
        _userProfilePosts.value = _userProfilePosts.value.map { item ->
            if (item.id == post.id) {
                val nextCount = (item.likeCount + if (nextLiked) 1L else -1L).coerceAtLeast(0L)
                item.copy(likeCount = nextCount)
            } else item
        }

        viewModelScope.launch {
            val res = repository.communityService.toggleLike(post, user, wasLiked)
            if (res.isFailure) {
                // Revert optimistic state on error
                _likedPostIds.value = if (wasLiked) _likedPostIds.value + post.id else _likedPostIds.value - post.id
                _communityPosts.value = _communityPosts.value.map { item ->
                    if (item.id == post.id) post else item
                }
                _userProfilePosts.value = _userProfilePosts.value.map { item ->
                    if (item.id == post.id) post else item
                }
                _notification.value = res.exceptionOrNull()?.message ?: "Could not update like."
            }
        }
    }

    fun toggleCommunityRepost(
        post: CommunityPost,
        onResult: ((Boolean, String) -> Unit)? = null
    ) {
        val user = currentUser.value ?: run {
            onResult?.invoke(false, "Please sign in first.")
            return
        }
        if (!repository.isCloudAuthenticated()) {
            val msg = communitySyncRequiredMessage("repost Community posts")
            _notification.value = msg
            onResult?.invoke(false, msg)
            return
        }
        val wasReposted = _repostedPostIds.value.contains(post.id)
        val nextReposted = !wasReposted
        val previousReposts = _communityReposts.value
        val previousProfileReposts = _userProfileRepostedPosts.value
        val repostDocId = com.example.data.service.CommunityService.buildRepostDocId(user.userId, post.id)

        _repostedPostIds.value = if (nextReposted) _repostedPostIds.value + post.id else _repostedPostIds.value - post.id
        _communityPosts.value = _communityPosts.value.map { item ->
            if (item.id == post.id) item.copy(repostCount = (item.repostCount + if (nextReposted) 1L else -1L).coerceAtLeast(0L)) else item
        }
        _userProfilePosts.value = _userProfilePosts.value.map { item ->
            if (item.id == post.id) item.copy(repostCount = (item.repostCount + if (nextReposted) 1L else -1L).coerceAtLeast(0L)) else item
        }
        _userProfileRepostedPosts.value = _userProfileRepostedPosts.value.map { (rep, p) ->
            if (p.id == post.id) rep to p.copy(repostCount = (p.repostCount + if (nextReposted) 1L else -1L).coerceAtLeast(0L)) else rep to p
        }
        if (nextReposted) {
            val optimisticRepost = CommunityRepost(
                id = repostDocId,
                postId = post.id,
                reposterId = user.userId,
                reposterName = user.displayName.ifBlank { user.username }.ifBlank { "Leno Member" },
                reposterUsername = user.username.ifBlank { user.userId },
                originalAuthorId = post.authorId,
                createdAt = System.currentTimeMillis()
            )
            _communityReposts.value = listOf(optimisticRepost) + previousReposts.filterNot {
                it.id == repostDocId || (it.reposterId == user.userId && it.postId == post.id)
            }
        } else {
            _communityReposts.value = previousReposts.filterNot {
                it.id == repostDocId || (it.reposterId == user.userId && it.postId == post.id)
            }
            _userProfileRepostedPosts.value = _userProfileRepostedPosts.value.filterNot { (rep, p) ->
                rep.reposterId == user.userId && p.id == post.id
            }
        }

        viewModelScope.launch {
            val res = repository.communityService.toggleRepost(post, user)
            if (res.isSuccess) {
                val nowReposted = res.getOrDefault(nextReposted)
                onResult?.invoke(true, if (nowReposted) "Reposted" else "Removed repost")
            } else {
                // Revert optimistic state on error
                _repostedPostIds.value = if (wasReposted) _repostedPostIds.value + post.id else _repostedPostIds.value - post.id
                _communityPosts.value = _communityPosts.value.map { item ->
                    if (item.id == post.id) post else item
                }
                _userProfilePosts.value = _userProfilePosts.value.map { item ->
                    if (item.id == post.id) post else item
                }
                _communityReposts.value = previousReposts
                _userProfileRepostedPosts.value = previousProfileReposts
                val err = res.exceptionOrNull()?.message ?: "Could not update repost."
                _notification.value = err
                onResult?.invoke(false, err)
            }
        }
    }

    fun recordCommunityPostView(postId: String) {
        if (postId.isBlank() || !repository.isCloudAuthenticated()) return
        if (!recordedPostViewIds.add(postId)) return
        viewModelScope.launch {
            val res = repository.communityService.recordPostView(postId)
            if (res.isSuccess) {
                if (res.getOrDefault(false)) {
                    _userProfilePosts.value = _userProfilePosts.value.map { item ->
                        if (item.id == postId) item.copy(viewCount = item.viewCount + 1L) else item
                    }
                }
            } else {
                recordedPostViewIds.remove(postId)
            }
        }
    }

    fun openCommentsForPost(postId: String) {
        if (postId.isBlank()) return
        _activeCommentsPostId.value = postId
        _activePostComments.value = emptyList()
        recordCommunityPostView(postId)
        communityCommentsListener?.remove()
        communityCommentsListener = repository.communityService.listenToComments(postId) { comments ->
            _activePostComments.value = comments
        }
    }

    fun closeCommentsSheet() {
        communityCommentsListener?.remove()
        communityCommentsListener = null
        _activeCommentsPostId.value = null
        _activePostComments.value = emptyList()
    }

    fun addCommunityComment(
        post: CommunityPost,
        text: String,
        replyTo: CommunityComment? = null,
        onResult: (Boolean, String) -> Unit
    ) {
        val author = currentUser.value ?: run {
            onResult(false, "Please sign in first.")
            return
        }
        if (!repository.isCloudAuthenticated()) {
            onResult(false, communitySyncRequiredMessage("comment on Community posts"))
            return
        }
        viewModelScope.launch {
            val knownUsers = (allUsers.value + chatPartners.value + listOf(author))
                .distinctBy { it.userId }
            val res = repository.communityService.addCommentOrReply(
                post = post,
                author = author,
                text = text,
                replyToComment = replyTo,
                cachedUsers = knownUsers
            )
            if (res.isSuccess) {
                onResult(true, if (replyTo != null) "Reply added" else "Comment added")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Could not add comment.")
            }
        }
    }

    fun deleteCommunityComment(
        postId: String,
        commentId: String,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            val res = repository.communityService.deleteComment(postId, commentId)
            if (res.isSuccess) {
                onResult(true, "Comment deleted")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Could not delete comment.")
            }
        }
    }

    fun deleteCommunityPost(
        post: CommunityPost,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val user = currentUser.value ?: run {
            onResult(false, "Sign in first.")
            return
        }
        if (!repository.isCloudAuthenticated()) {
            onResult(false, communitySyncRequiredMessage("delete posts"))
            return
        }
        viewModelScope.launch {
            val res = repository.communityService.deletePost(
                post = post,
                requesterId = user.userId,
                isAdmin = user.isAdmin || user.isOwner
            )
            if (res.isSuccess) {
                _communityPosts.value = _communityPosts.value.filterNot { it.id == post.id }
                _userProfilePosts.value = _userProfilePosts.value.filterNot { it.id == post.id }
                if (_activeCommentsPostId.value == post.id) {
                    closeCommentsSheet()
                }
                onResult(true, "Post deleted")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "You can only delete your own posts.")
            }
        }
    }

    fun reportCommunityPost(
        post: CommunityPost,
        reason: String,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val user = currentUser.value ?: run {
            onResult(false, "Sign in first.")
            return
        }
        if (!repository.isCloudAuthenticated()) {
            onResult(false, communitySyncRequiredMessage("submit a report"))
            return
        }
        viewModelScope.launch {
            val res = repository.communityService.reportPost(post, user, reason)
            if (res.isSuccess) {
                onResult(true, "Report submitted to Leno moderation.")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Could not submit report.")
            }
        }
    }

    fun openHashtagFeed(rawTag: String) {
        val norm = CommunityParser.normalizeTag(rawTag)
        if (norm.isNotBlank()) {
            _selectedHashtag.value = norm
        }
    }

    fun closeHashtagFeed() {
        _selectedHashtag.value = null
    }

    fun requestOpenCommunityPost(postId: String) {
        if (postId.isNotBlank()) {
            _pendingCommunityPostId.value = postId
        }
    }

    fun clearPendingCommunityPost() {
        _pendingCommunityPostId.value = null
    }

    fun requestOpenSchoolsDirectory() {
        _pendingOpenSchoolsDirectory.value = true
    }

    fun clearPendingOpenSchoolsDirectory() {
        _pendingOpenSchoolsDirectory.value = false
    }

    fun resolveCommunityPostForDeepLink(postId: String, onResult: (CommunityPost?) -> Unit) {
        val existing = _communityPosts.value.firstOrNull { it.id == postId }
        if (existing != null) {
            onResult(existing)
            return
        }
        viewModelScope.launch {
            val fetched = repository.communityService.fetchPostById(postId)
            if (fetched != null) {
                if (_communityPosts.value.none { it.id == fetched.id }) {
                    _communityPosts.value = (listOf(fetched) + _communityPosts.value).distinctBy { it.id }
                }
            }
            onResult(fetched)
        }
    }

    fun loadCommunityPostsForUser(userId: String) {
        if (userId.isBlank()) {
            _userProfilePosts.value = emptyList()
            _userProfileRepostedPosts.value = emptyList()
            return
        }
        val localFiltered = _communityPosts.value.filter { it.authorId == userId }
        _userProfilePosts.value = localFiltered
        val localPostsMap = _communityPosts.value.associateBy { it.id }
        _userProfileRepostedPosts.value = _communityReposts.value
            .filter { it.reposterId == userId }
            .mapNotNull { rep -> localPostsMap[rep.postId]?.let { rep to it } }
            .sortedByDescending { it.first.createdAt }

        if (!repository.isCloudAuthenticated()) return
        viewModelScope.launch {
            val remote = repository.communityService.fetchPostsByAuthor(userId, 20L)
            val merged = (remote + _communityPosts.value.filter { it.authorId == userId })
                .distinctBy { it.id }
                .sortedByDescending { it.createdAt }
            _userProfilePosts.value = merged

            val remoteReposts = repository.communityService.fetchRepostsByUser(userId, 20L)
            val mergedReposts = (remoteReposts + _communityReposts.value.filter { it.reposterId == userId })
                .distinctBy { it.id.ifBlank { "${it.reposterId}_${it.postId}" } }
                .sortedByDescending { it.createdAt }
            val knownPostsMap = _communityPosts.value.associateBy { it.id }.toMutableMap()
            val resolvedReposts = mergedReposts.mapNotNull { rep ->
                val targetPost = knownPostsMap[rep.postId]
                    ?: repository.communityService.fetchPostById(rep.postId)?.also { knownPostsMap[it.id] = it }
                targetPost?.let { rep to it }
            }
            _userProfileRepostedPosts.value = resolvedReposts

            val uid = currentUser.value?.userId
            val allLoadedPostIds = (merged.map { it.id } + resolvedReposts.map { it.second.id }).distinct()
            if (!uid.isNullOrBlank() && allLoadedPostIds.isNotEmpty()) {
                val liked = repository.communityService.fetchLikedPostIds(uid, allLoadedPostIds)
                _likedPostIds.value = _likedPostIds.value + liked
            }
            val remoteSolvedCount = repository.communityService.fetchSolvedHelpsCountForUser(userId)
            _remoteHelpfulSolutionsCounts.value = _remoteHelpfulSolutionsCounts.value + (userId to remoteSolvedCount)
        }
    }

    fun resolveUserIdForMention(
        username: String,
        mentionUids: List<String> = emptyList(),
        mentionUsernames: List<String> = emptyList(),
        onResolved: (String?) -> Unit
    ) {
        val targetLower = username.trim().removePrefix("@").lowercase()
        if (targetLower.isBlank()) {
            onResolved(null)
            return
        }
        val idx = mentionUsernames.indexOfFirst { it.equals(targetLower, ignoreCase = true) }
        if (idx >= 0 && idx < mentionUids.size && mentionUids[idx].isNotBlank()) {
            onResolved(mentionUids[idx])
            return
        }
        val localMatch = allUsers.value.firstOrNull {
            it.username.equals(targetLower, ignoreCase = true)
        } ?: chatPartners.value.firstOrNull {
            it.username.equals(targetLower, ignoreCase = true)
        }
        if (localMatch != null) {
            onResolved(localMatch.userId)
            return
        }
        viewModelScope.launch {
            val resolved = repository.communityService.resolveVerifiedMentionsWithRemoteFallback(
                text = "@$targetLower",
                cachedUsers = allUsers.value
            ).firstOrNull()
            onResolved(resolved?.userId)
        }
    }

    fun resolveCommunityReport(
        report: CommunityReport,
        dismissOnly: Boolean,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            val res = repository.communityService.resolveReport(report, dismissOnly)
            if (res.isSuccess) {
                onResult(true, if (dismissOnly) "Report dismissed" else "Post removed")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Failed to update report.")
            }
        }
    }

    fun toggleFollowUser(
        targetUser: UserEntity,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val curr = currentUser.value ?: run {
            onResult(false, "Please sign in first.")
            return
        }
        if (curr.userId == targetUser.userId || targetUser.userId.isBlank()) {
            onResult(false, "Cannot follow this account.")
            return
        }
        if (!repository.isCloudAuthenticated()) {
            val msg = communitySyncRequiredMessage("follow users on Leno")
            _notification.value = msg
            onResult(false, msg)
            return
        }

        val docId = com.example.data.service.CommunityService.buildFollowDocId(curr.userId, targetUser.userId)
        val prevFollowing = _myFollowing.value
        val prevViewedFollowers = _viewedUserFollowers.value
        val wasFollowing = prevFollowing.any { it.followedId == targetUser.userId }
        val now = System.currentTimeMillis()

        val optimisticRecord = UserFollowRecord(
            id = docId,
            followerId = curr.userId,
            followedId = targetUser.userId,
            followerName = curr.displayName.ifBlank { curr.username },
            followerUsername = curr.username,
            followerAvatarUrl = curr.avatarUrl,
            followerRole = CommunityParser.resolveAuthorRole(curr),
            followerIsVerified = curr.hasVerifiedBadge,
            followedName = targetUser.displayName.ifBlank { targetUser.username },
            followedUsername = targetUser.username,
            followedAvatarUrl = targetUser.avatarUrl,
            followedRole = CommunityParser.resolveAuthorRole(targetUser),
            followedIsVerified = targetUser.hasVerifiedBadge,
            createdAt = now
        )

        if (wasFollowing) {
            _myFollowing.value = prevFollowing.filterNot { it.followedId == targetUser.userId }
            if (observedProfileUserId == targetUser.userId) {
                _viewedUserFollowers.value = prevViewedFollowers.filterNot { it.followerId == curr.userId }
            }
        } else {
            _myFollowing.value = listOf(optimisticRecord) + prevFollowing.filterNot { it.followedId == targetUser.userId }
            if (observedProfileUserId == targetUser.userId) {
                _viewedUserFollowers.value = listOf(optimisticRecord) + prevViewedFollowers.filterNot { it.followerId == curr.userId }
            }
        }

        viewModelScope.launch {
            val res = repository.communityService.toggleFollow(curr, targetUser)
            if (res.isSuccess) {
                val nowFollowing = res.getOrDefault(!wasFollowing)
                onResult(
                    true,
                    if (nowFollowing) "Following @${targetUser.username}" else "Unfollowed @${targetUser.username}"
                )
            } else {
                _myFollowing.value = prevFollowing
                if (observedProfileUserId == targetUser.userId) {
                    _viewedUserFollowers.value = prevViewedFollowers
                }
                val err = res.exceptionOrNull()?.message ?: "Could not update follow status."
                _notification.value = err
                onResult(false, err)
            }
        }
    }

    // ==========================================
    // LENO SCHOOLS ACTIONS & LISTENERS
    // ==========================================

    fun startSchoolListeners(userOverride: UserEntity? = currentUser.value) {
        val user = userOverride ?: return
        if (!repository.isCloudAuthenticated() && !repository.remoteAccountService.isRunningInTestMode()) return

        _isLoadingSchools.value = _schools.value.isEmpty()

        synchronized(listenersLock) {
            schoolsListener?.remove()
            schoolsListener = repository.schoolService.listenToSchools(
                limit = 100L,
                onUpdate = { list ->
                    _schools.value = list
                    _isLoadingSchools.value = false
                },
                onError = {
                    _isLoadingSchools.value = false
                }
            )
            if (schoolsListener == null) {
                _isLoadingSchools.value = false
            }

            followedSchoolsListener?.remove()
            followedSchoolsListener = repository.schoolService.listenToFollowedSchoolIds(user.userId) { ids ->
                _followedSchoolIds.value = ids
            }
        }
    }

    private fun stopSchoolListeners() {
        synchronized(listenersLock) {
            schoolsListener?.remove()
            schoolsListener = null
            followedSchoolsListener?.remove()
            followedSchoolsListener = null
            activeSchoolPostsListener?.remove()
            activeSchoolPostsListener = null
            activeSchoolCommentsListener?.remove()
            activeSchoolCommentsListener = null
        }
        _schools.value = emptyList()
        _followedSchoolIds.value = emptySet()
        _isLoadingSchools.value = false
        _activeSchoolId.value = null
        _activeSchoolPosts.value = emptyList()
        _likedSchoolPostIds.value = emptySet()
        _activeSchoolCommentsPostId.value = null
        _activeSchoolComments.value = emptyList()
    }

    fun openSchoolDetail(schoolId: String) {
        if (schoolId.isBlank()) return
        _activeSchoolId.value = schoolId
        _activeSchoolPosts.value = emptyList()
        _activeSchoolCommentsPostId.value = null
        _activeSchoolComments.value = emptyList()
        activeSchoolPostsListener?.remove()
        activeSchoolPostsListener = repository.schoolService.listenToSchoolPosts(schoolId) { posts ->
            _activeSchoolPosts.value = posts
            val uid = currentUser.value?.userId
            if (!uid.isNullOrBlank() && posts.isNotEmpty()) {
                viewModelScope.launch {
                    val liked = repository.schoolService.fetchLikedSchoolPostIds(
                        userId = uid,
                        schoolId = schoolId,
                        postIds = posts.map { it.id }
                    )
                    _likedSchoolPostIds.value = _likedSchoolPostIds.value + liked
                }
            }
        }
    }

    fun closeSchoolDetail() {
        activeSchoolPostsListener?.remove()
        activeSchoolPostsListener = null
        activeSchoolCommentsListener?.remove()
        activeSchoolCommentsListener = null
        _activeSchoolId.value = null
        _activeSchoolPosts.value = emptyList()
        _activeSchoolCommentsPostId.value = null
        _activeSchoolComments.value = emptyList()
    }

    fun createSchool(
        name: String,
        description: String,
        category: String,
        stateLocation: String,
        city: String,
        avatarUri: Uri?,
        fallbackAvatarUrl: String,
        pinnedNotice: String,
        context: android.content.Context,
        onResult: (Boolean, String, School?) -> Unit
    ) {
        val owner = currentUser.value ?: run {
            onResult(false, "Please sign in first.", null)
            return
        }
        if (!repository.isCloudAuthenticated() && !repository.remoteAccountService.isRunningInTestMode()) {
            onResult(false, communitySyncRequiredMessage("create a school"), null)
            return
        }
        viewModelScope.launch {
            try {
                var finalAvatar = fallbackAvatarUrl
                if (avatarUri != null) {
                    val uploadRes = avatarStorageService.uploadCommunityPostImage(
                        uri = avatarUri,
                        context = context,
                        postId = "school_${System.currentTimeMillis()}"
                    )
                    if (uploadRes.isFailure) {
                        onResult(false, uploadRes.exceptionOrNull()?.message ?: "Could not upload school logo.", null)
                        return@launch
                    }
                    finalAvatar = uploadRes.getOrDefault(fallbackAvatarUrl)
                }

                val res = repository.schoolService.createSchool(
                    owner = owner,
                    name = name,
                    description = description,
                    category = category,
                    stateLocation = stateLocation,
                    city = city,
                    avatarUrl = finalAvatar,
                    pinnedNotice = pinnedNotice
                )
                if (res.isSuccess) {
                    val created = res.getOrNull()
                    if (created != null) {
                        _schools.value = (listOf(created) + _schools.value).distinctBy { it.schoolId }
                    }
                    onResult(true, "School created", created)
                } else {
                    onResult(false, res.exceptionOrNull()?.message ?: "Could not create school.", null)
                }
            } catch (e: Exception) {
                onResult(false, e.message ?: "Failed to create school.", null)
            }
        }
    }

    fun updateSchool(
        school: School,
        name: String,
        description: String,
        category: String,
        stateLocation: String,
        city: String,
        avatarUri: Uri?,
        fallbackAvatarUrl: String,
        pinnedNotice: String,
        context: android.content.Context,
        onResult: (Boolean, String) -> Unit
    ) {
        val actor = currentUser.value ?: run {
            onResult(false, "Please sign in first.")
            return
        }
        if (!repository.isCloudAuthenticated() && !repository.remoteAccountService.isRunningInTestMode()) {
            onResult(false, communitySyncRequiredMessage("update school details"))
            return
        }
        viewModelScope.launch {
            try {
                var finalAvatar = fallbackAvatarUrl
                if (avatarUri != null) {
                    val uploadRes = avatarStorageService.uploadCommunityPostImage(
                        uri = avatarUri,
                        context = context,
                        postId = "school_${school.schoolId}"
                    )
                    if (uploadRes.isFailure) {
                        onResult(false, uploadRes.exceptionOrNull()?.message ?: "Could not upload school logo.")
                        return@launch
                    }
                    finalAvatar = uploadRes.getOrDefault(fallbackAvatarUrl)
                }

                val res = repository.schoolService.updateSchool(
                    school = school,
                    actorId = actor.userId,
                    isAdmin = actor.isAdmin || actor.isOwner,
                    name = name,
                    description = description,
                    category = category,
                    stateLocation = stateLocation,
                    city = city,
                    avatarUrl = finalAvatar,
                    pinnedNotice = pinnedNotice
                )
                if (res.isSuccess) {
                    res.getOrNull()?.let { updated ->
                        _schools.value = _schools.value.map {
                            if (it.schoolId == updated.schoolId) updated else it
                        }
                    }
                    onResult(true, "School details updated")
                } else {
                    onResult(false, res.exceptionOrNull()?.message ?: "Could not update school.")
                }
            } catch (e: Exception) {
                onResult(false, e.message ?: "Could not update school.")
            }
        }
    }

    fun updateSchoolTeachers(
        school: School,
        teacherIds: List<String>,
        onResult: (Boolean, String) -> Unit
    ) {
        val actor = currentUser.value ?: run {
            onResult(false, "Please sign in first.")
            return
        }
        if (!repository.isCloudAuthenticated() && !repository.remoteAccountService.isRunningInTestMode()) {
            onResult(false, communitySyncRequiredMessage("manage school teachers"))
            return
        }
        viewModelScope.launch {
            val res = repository.schoolService.updateSchoolTeachers(
                school = school,
                actorId = actor.userId,
                isAdmin = actor.isAdmin || actor.isOwner,
                teacherIds = teacherIds
            )
            if (res.isSuccess) {
                res.getOrNull()?.let { updated ->
                    _schools.value = _schools.value.map {
                        if (it.schoolId == updated.schoolId) updated else it
                    }
                }
                onResult(true, "School teachers updated")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Could not update teachers.")
            }
        }
    }

    fun deleteSchool(
        school: School,
        onResult: (Boolean, String) -> Unit
    ) {
        val actor = currentUser.value ?: run {
            onResult(false, "Please sign in first.")
            return
        }
        if (!repository.isCloudAuthenticated() && !repository.remoteAccountService.isRunningInTestMode()) {
            onResult(false, communitySyncRequiredMessage("delete this school"))
            return
        }
        viewModelScope.launch {
            val res = repository.schoolService.deleteSchool(
                school = school,
                actorId = actor.userId,
                isAdmin = actor.isAdmin || actor.isOwner
            )
            if (res.isSuccess) {
                _schools.value = _schools.value.filterNot { it.schoolId == school.schoolId }
                _followedSchoolIds.value = _followedSchoolIds.value - school.schoolId
                if (_activeSchoolId.value == school.schoolId) {
                    closeSchoolDetail()
                }
                onResult(true, "School deleted")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Could not delete school.")
            }
        }
    }

    fun reportSchool(
        school: School,
        reason: String,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val user = currentUser.value ?: run {
            onResult(false, "Please sign in first.")
            return
        }
        if (!repository.isCloudAuthenticated() && !repository.remoteAccountService.isRunningInTestMode()) {
            onResult(false, communitySyncRequiredMessage("report a public school"))
            return
        }
        viewModelScope.launch {
            val res = repository.schoolService.reportSchool(school, user, reason)
            if (res.isSuccess) {
                onResult(true, "Report submitted to Leno moderation.")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Could not submit report.")
            }
        }
    }

    fun toggleFollowSchool(
        school: School,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val user = currentUser.value ?: run {
            onResult(false, "Please sign in first.")
            return
        }
        if (!repository.isCloudAuthenticated() && !repository.remoteAccountService.isRunningInTestMode()) {
            val msg = communitySyncRequiredMessage("follow schools")
            _notification.value = msg
            onResult(false, msg)
            return
        }
        val wasFollowing = _followedSchoolIds.value.contains(school.schoolId)
        val nextFollowing = !wasFollowing
        val prevFollowed = _followedSchoolIds.value
        val prevSchools = _schools.value

        _followedSchoolIds.value = if (nextFollowing) prevFollowed + school.schoolId else prevFollowed - school.schoolId
        _schools.value = prevSchools.map { item ->
            if (item.schoolId == school.schoolId) {
                item.copy(followerCount = (item.followerCount + if (nextFollowing) 1L else -1L).coerceAtLeast(0L))
            } else item
        }

        viewModelScope.launch {
            val res = repository.schoolService.toggleFollowSchool(user, school)
            if (res.isSuccess) {
                val nowFollowing = res.getOrDefault(nextFollowing)
                onResult(
                    true,
                    if (nowFollowing) "Following ${school.name}" else "Unfollowed ${school.name}"
                )
            } else {
                _followedSchoolIds.value = prevFollowed
                _schools.value = prevSchools
                val err = res.exceptionOrNull()?.message ?: "Could not update school follow status."
                _notification.value = err
                onResult(false, err)
            }
        }
    }

    fun createSchoolPost(
        school: School,
        text: String,
        imageUri: Uri?,
        shareToCommunity: Boolean = true,
        context: android.content.Context,
        onResult: (Boolean, String) -> Unit
    ) {
        val author = currentUser.value ?: run {
            onResult(false, "Please sign in first.")
            return
        }
        if (!repository.isCloudAuthenticated() && !repository.remoteAccountService.isRunningInTestMode()) {
            onResult(false, communitySyncRequiredMessage("post school updates"))
            return
        }
        viewModelScope.launch {
            try {
                var uploadedUrl = ""
                if (imageUri != null) {
                    val uploadRes = avatarStorageService.uploadCommunityPostImage(
                        uri = imageUri,
                        context = context,
                        postId = "spost_${school.schoolId}_${System.currentTimeMillis()}"
                    )
                    if (uploadRes.isFailure) {
                        onResult(false, uploadRes.exceptionOrNull()?.message ?: "Could not upload update photo.")
                        return@launch
                    }
                    uploadedUrl = uploadRes.getOrDefault("")
                }
                val res = repository.schoolService.createSchoolPost(
                    school = school,
                    author = author,
                    text = text,
                    imageUrl = uploadedUrl
                )
                if (res.isSuccess) {
                    res.getOrNull()?.let { created ->
                        if (_activeSchoolId.value == school.schoolId) {
                            _activeSchoolPosts.value = (listOf(created) + _activeSchoolPosts.value).distinctBy { it.id }
                        }
                        _schools.value = _schools.value.map { item ->
                            if (item.schoolId == school.schoolId) item.copy(postCount = item.postCount + 1L) else item
                        }
                    }

                    if (shareToCommunity) {
                        try {
                            val knownUsers = (allUsers.value + chatPartners.value + listOf(author)).distinctBy { it.userId }
                            val commRes = repository.communityService.createPost(
                                author = author,
                                text = text,
                                imageUrl = uploadedUrl,
                                cachedUsers = knownUsers,
                                postType = CommunityPost.POST_TYPE_STANDARD,
                                schoolId = school.schoolId,
                                schoolName = school.name
                            )
                            if (commRes.isSuccess) {
                                commRes.getOrNull()?.let { commPost ->
                                    _communityPosts.value = (listOf(commPost) + _communityPosts.value).distinctBy { it.id }
                                }
                            }
                        } catch (e: Exception) {
                            Log.w("LenoViewModel", "Community mirror of school update notice: ${e.message}")
                        }
                    }

                    onResult(true, if (shareToCommunity) "School update posted & shared to Community timeline!" else "School update posted")
                } else {
                    onResult(false, res.exceptionOrNull()?.message ?: "Could not post school update.")
                }
            } catch (e: Exception) {
                onResult(false, e.message ?: "Failed to post school update.")
            }
        }
    }

    fun deleteSchoolPost(
        school: School,
        post: SchoolPost,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val actor = currentUser.value ?: run {
            onResult(false, "Please sign in first.")
            return
        }
        if (!repository.isCloudAuthenticated() && !repository.remoteAccountService.isRunningInTestMode()) {
            onResult(false, communitySyncRequiredMessage("delete school updates"))
            return
        }
        viewModelScope.launch {
            val res = repository.schoolService.deleteSchoolPost(
                school = school,
                post = post,
                actorId = actor.userId,
                isAdmin = actor.isAdmin || actor.isOwner
            )
            if (res.isSuccess) {
                _activeSchoolPosts.value = _activeSchoolPosts.value.filterNot { it.id == post.id }
                _schools.value = _schools.value.map { item ->
                    if (item.schoolId == school.schoolId) {
                        item.copy(postCount = (item.postCount - 1L).coerceAtLeast(0L))
                    } else item
                }
                if (_activeSchoolCommentsPostId.value == post.id) {
                    closeSchoolPostComments()
                }
                onResult(true, "Update deleted")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Could not delete update.")
            }
        }
    }

    fun toggleSchoolPostLike(schoolId: String, post: SchoolPost) {
        val user = currentUser.value ?: return
        if (!repository.isCloudAuthenticated() && !repository.remoteAccountService.isRunningInTestMode()) {
            _notification.value = communitySyncRequiredMessage("like school updates")
            return
        }
        val wasLiked = _likedSchoolPostIds.value.contains(post.id)
        val nextLiked = !wasLiked
        _likedSchoolPostIds.value = if (nextLiked) _likedSchoolPostIds.value + post.id else _likedSchoolPostIds.value - post.id
        _activeSchoolPosts.value = _activeSchoolPosts.value.map { item ->
            if (item.id == post.id) {
                item.copy(likeCount = (item.likeCount + if (nextLiked) 1L else -1L).coerceAtLeast(0L))
            } else item
        }
        viewModelScope.launch {
            val res = repository.schoolService.toggleSchoolPostLike(schoolId, post, user)
            if (res.isFailure) {
                _likedSchoolPostIds.value = if (wasLiked) _likedSchoolPostIds.value + post.id else _likedSchoolPostIds.value - post.id
                _activeSchoolPosts.value = _activeSchoolPosts.value.map { item ->
                    if (item.id == post.id) post else item
                }
                _notification.value = res.exceptionOrNull()?.message ?: "Could not update like."
            }
        }
    }

    fun openSchoolPostComments(schoolId: String, postId: String) {
        if (schoolId.isBlank() || postId.isBlank()) return
        _activeSchoolCommentsPostId.value = postId
        _activeSchoolComments.value = emptyList()
        activeSchoolCommentsListener?.remove()
        activeSchoolCommentsListener = repository.schoolService.listenToSchoolComments(schoolId, postId) { list ->
            _activeSchoolComments.value = list
        }
    }

    fun closeSchoolPostComments() {
        activeSchoolCommentsListener?.remove()
        activeSchoolCommentsListener = null
        _activeSchoolCommentsPostId.value = null
        _activeSchoolComments.value = emptyList()
    }

    fun addSchoolComment(
        school: School,
        post: SchoolPost,
        text: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val author = currentUser.value ?: run {
            onResult(false, "Please sign in first.")
            return
        }
        if (!repository.isCloudAuthenticated() && !repository.remoteAccountService.isRunningInTestMode()) {
            onResult(false, communitySyncRequiredMessage("comment on school updates"))
            return
        }
        viewModelScope.launch {
            val res = repository.schoolService.addSchoolComment(school, post, author, text)
            if (res.isSuccess) {
                val created = res.getOrNull()
                if (created != null && _activeSchoolCommentsPostId.value == post.id) {
                    _activeSchoolComments.value = (_activeSchoolComments.value + created).distinctBy { it.id }
                }
                _activeSchoolPosts.value = _activeSchoolPosts.value.map { item ->
                    if (item.id == post.id) item.copy(commentCount = item.commentCount + 1L) else item
                }
                onResult(true, "Comment added")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Could not add comment.")
            }
        }
    }

    fun deleteSchoolComment(
        school: School,
        postId: String,
        comment: SchoolComment,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val actor = currentUser.value ?: run {
            onResult(false, "Please sign in first.")
            return
        }
        if (!repository.isCloudAuthenticated() && !repository.remoteAccountService.isRunningInTestMode()) {
            onResult(false, communitySyncRequiredMessage("delete comments"))
            return
        }
        viewModelScope.launch {
            val res = repository.schoolService.deleteSchoolComment(
                school = school,
                postId = postId,
                comment = comment,
                actorId = actor.userId,
                isAdmin = actor.isAdmin || actor.isOwner
            )
            if (res.isSuccess) {
                _activeSchoolComments.value = _activeSchoolComments.value.filterNot { it.id == comment.id }
                _activeSchoolPosts.value = _activeSchoolPosts.value.map { item ->
                    if (item.id == postId) item.copy(commentCount = (item.commentCount - 1L).coerceAtLeast(0L)) else item
                }
                onResult(true, "Comment deleted")
            } else {
                onResult(false, res.exceptionOrNull()?.message ?: "Could not delete comment.")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        repository.unregisterAuthStateListener(authStateListener)
        authStateListener = null
        incomingMessagesListener?.remove()
        sentReceiptsListener?.remove()
        userChatsListener?.remove()
        activeChatMessagesListener?.remove()
        activeChatPartnerListener?.remove()
        activeChatTypingListener?.remove()
        userDocumentListener?.remove()
        teacherApplicationsListener?.remove()
        classesListener?.remove()
        enrollmentsListener?.remove()
        notificationsListener?.remove()
        lessonProgressListener?.remove()
        userCertificatesListener?.remove()
        allUsersListener?.remove()
        allUsersListener = null
        stopAdminDirectoryMonitor()
        stopObservingUserProfile()
        stopClassroomListeners()
        stopCommunityListeners()
        stopSchoolListeners()
    }
}
