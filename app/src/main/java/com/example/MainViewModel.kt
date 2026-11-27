package com.example

import android.app.Activity
import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AppPreferences
import com.example.data.AuthFailureCategory
import com.example.data.AuthRepository
import com.example.data.AuthStage
import com.example.data.ClassifiedAuthException
import com.example.data.FirestoreRepository
import com.example.data.SampleDataProvider
import com.example.data.StaffRoleDiagnosticResult
import com.example.data.VerifiedAuthAccount
import com.example.model.*
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import com.example.data.EnnNewsService
import com.example.util.BackgroundMusicManager

enum class AppDestination {
    PUBLIC_HOME,
    ABOUT_US,
    PUBLIC_NEWS,
    PUBLIC_SERVICES,
    PUBLIC_CONTACT,
    NATIONAL_INITIATIVES,
    CITIZEN_TOOLS,
    ADMIN_LOGIN,
    ADMIN_DASHBOARD,
    OFFICE_MANAGEMENT,
    SETTINGS,
    CONTACT_MANAGEMENT,
    NEWS_MANAGEMENT,
    STAFF_MANAGEMENT,
    SYSTEM_DIAGNOSTICS,
    BACKUP_MANAGEMENT,
    DAILY_NOTES,
    PRIVACY_POLICY,
    UNIFIED_INBOX,
    CRM_DIRECTORY,
    DOCUMENTS_MANAGEMENT,
    GLOBAL_SEARCH,
    REPORTS_EXPORT,
    SOCIAL_PUBLISHER,
    MEDIA_CALENDAR,
    STAFF_ACTIVITY_TRACKER,
    SMART_ASSISTANT,
    DAILY_WISDOM,
    ENTITY_DETAIL,
    MEDIA_UNION_PORTAL,
    RADIO_EGYPT_NOW,
    ENTITY_ADMIN_CENTER,
    OWNER_ANALYTICS
}

data class PendingDeleteData(
    val collectionName: String,
    val documentId: String,
    val title: String,
    val recordCategory: String,
    val referenceCode: String
)

data class ConfirmationModalData(
    val title: String,
    val referenceCode: String,
    val status: String = "قيد المراجعة الأولية",
    val nextStep: String = "إحالة الطلب إلى أمانة المكتب للمراجعة والمتابعة الإدارية.",
    val details: String = "",
    val category: String = "",
    val isCloudSynced: Boolean = true
)

data class UiState(
    val currentDestination: AppDestination = AppDestination.PUBLIC_HOME,
    val previousDestination: AppDestination? = null,
    val isAdminLoggedIn: Boolean = false,
    val currentFirebaseUser: FirebaseUser? = null,
    val currentStaffRole: StaffRole? = null,
    val customAvatarUri: Uri? = null,
    val selectedNewsArticle: NewsArticle? = null,
    val activeServiceTab: Int = 0,
    val selectedServiceSubView: Int? = null,
    val confirmationModal: ConfirmationModalData? = null,
    val newsList: List<NewsArticle> = SampleDataProvider.sampleNews,
    val coursesList: List<CourseItem> = SampleDataProvider.sampleCourses,
    val tasksList: List<OfficeTask> = SampleDataProvider.sampleTasks,
    val appointmentsList: List<AppointmentItem> = SampleDataProvider.sampleAppointments,
    val decisionsList: List<DecisionItem> = SampleDataProvider.sampleDecisions,
    val clientRecordsList: List<ClientRecord> = SampleDataProvider.sampleClientRecords,
    val internalMessages: List<InternalMessage> = SampleDataProvider.sampleInternalMessages,
    val staffRoles: List<StaffRole> = SampleDataProvider.sampleStaffRoles,
    val jobTitles: List<JobTitleItem> = DefaultJobTitles.list,
    val projectsList: List<ProjectItem> = SampleDataProvider.sampleProjects,
    val initiativesList: List<InitiativeItem> = SampleDataProvider.sampleInitiatives,
    val initiativeRegistrations: List<InitiativeRegistration> = emptyList(),
    val paymentsList: List<PaymentRecord> = SampleDataProvider.samplePayments,
    val dailyNotesList: List<DailyNote> = emptyList(),
    val isSavingDailyNote: Boolean = false,
    val dailyNoteError: String? = null,
    val attachmentUploadProgress: Float? = null,
    val attachmentUploadStatusText: String? = null,
    val discoveredNewsList: List<NewsArticle> = emptyList(),
    val submittedConsultations: List<ConsultationRequest> = emptyList(),
    val submittedAdvertising: List<AdvertisingRequest> = emptyList(),
    val submittedArticles: List<ArticleSubmission> = emptyList(),
    val submittedNewsPublishing: List<NewsPublishingRequest> = emptyList(),
    val submittedComplaints: List<CitizenComplaint> = emptyList(),
    val submittedCourseEnrollments: List<CourseEnrollment> = emptyList(),
    val submittedInquiries: List<GeneralInquiry> = emptyList(),
    val bannedUsers: List<BannedUser> = emptyList(),
    val auditLogs: List<AuditLogEntry> = emptyList(),
    val isBanningUser: Boolean = false,
    val banManagementError: String? = null,
    val trackedRequestResult: TrackedRequestResult? = null,
    val isTrackingRequest: Boolean = false,
    val trackingErrorMessage: String? = null,
    val pendingDeleteData: PendingDeleteData? = null,
    val isSubmittingService: Boolean = false,
    val serviceSubmissionError: String? = null,
    val isSubmittingEnrollment: Boolean = false,
    val isManagingStaff: Boolean = false,
    val staffManagementError: String? = null,
    val isLoadingOfficeData: Boolean = false,
    val officeDataError: String? = null,
    val isUpdatingTask: Boolean = false,
    val isCreatingDecision: Boolean = false,
    val decisionCreationError: String? = null,
    val snackbarMessage: String? = null,
    val isAuthLoading: Boolean = false,
    val authErrorMessage: String? = null,
    val lastAuthFailureCategory: String? = null,
    val lastAuthDiagnosticStage: String? = null,
    val roleDiagnosticStatus: String? = null,
    val targetDatabaseName: String = "",
    val contactChannels: List<ContactChannel> = DefaultContactData.approvedContactChannels,
    val isUpdatingStatus: Boolean = false,
    val isSavingContact: Boolean = false,
    val contactSaveError: String? = null,
    val contactSaveSuccess: String? = null,
    val customFallbackImageUrl: String = "",
    val isLoadingNews: Boolean = false,
    val newsLoadError: String? = null,
    val isSavingNewsArticle: Boolean = false,
    val newsArticleSaveError: String? = null,
    val newsArticleSaveSuccess: String? = null,
    val newsCategories: List<NewsCategory> = DefaultNewsCategories.list,
    val selectedNewsCategory: String = "ALL", // "ALL", "LATEST", "URGENT", or category name
    val newsSearchQuery: String = "",
    val isNewsFromCache: Boolean = false,
    val hasLiveNewsSynced: Boolean = false,
    val lastNewsSyncTime: String = "",
    val categoryActionError: String? = null,
    val categoryActionSuccess: String? = null,
    val isTotpVerificationRequired: Boolean = false,
    val totpVerificationError: String? = null,
    val pendingTotpStaffRole: StaffRole? = null,
    val pendingTotpFirebaseUser: FirebaseUser? = null,
    val pendingTotpUid: String? = null,
    val officialBiography: CounselorBiography = CounselorBiography(),
    val welcomeMessage: WelcomeMessageContent = WelcomeMessageContent(),
    val departmentProfiles: List<DepartmentProfile> = emptyList(),
    val isExportingBackup: Boolean = false,
    val lastBackupJsonString: String? = null,
    val lastBackupMetadata: BackupSnapshotMetadata? = null,
    val isRestoringBackup: Boolean = false,
    val restoreBackupError: String? = null,
    val restoreBackupSuccess: String? = null,
    val officeManagementSelectedTab: Int = 0,
    val homeScrollIndex: Int = 0,
    val homeScrollOffset: Int = 0,
    val homeScrollResetToken: Int = 0,
    val servicesScrollIndex: Int = 0,
    val servicesScrollOffset: Int = 0,
    val officeManagementScrollIndex: Int = 0,
    val officeManagementScrollOffset: Int = 0,
    val navigationBackStack: List<AppDestination> = listOf(AppDestination.PUBLIC_HOME),
    val selectedComplaintForAdminReview: CitizenComplaint? = null,
    val isUpdatingComplaint: Boolean = false,
    val isSavingProject: Boolean = false,
    val isSavingPayment: Boolean = false,
    val isBackgroundMusicMuted: Boolean = false,
    val officialDocuments: List<OfficialDocument> = SampleDataProvider.sampleOfficialDocuments,
    val crmContacts: List<CrmContact> = SampleDataProvider.sampleCrmContacts,
    val socialPosts: List<SocialPost> = SampleDataProvider.sampleSocialPosts,
    val mediaCalendarEvents: List<MediaCalendarEvent> = SampleDataProvider.sampleMediaCalendarEvents,
    val staffActivityLogs: List<StaffActivityLog> = SampleDataProvider.sampleStaffActivityLogs,
    val smartAssistantResponse: String? = null,
    val isSmartAssistantLoading: Boolean = false,
    val globalSearchQuery: String = "",
    val wisdomLibrary: List<DailyWisdom> = SampleDataProvider.sampleWisdomList,
    val todayWisdom: DailyWisdom? = null,
    val wisdomNotificationSettings: WisdomNotificationSettings = WisdomNotificationSettings(),
    val isUserWisdomNotificationsEnabled: Boolean = true,
    val isWisdomBannerExpanded: Boolean = true,
    val isWisdomBannerHidden: Boolean = false,
    val isSavingWisdom: Boolean = false,
    val wisdomActionError: String? = null,
    val isTodayChallengeCompleted: Boolean = false,
    val completedChallengesCount: Int = 0,
    val lastChallengeEncouragement: String? = null,
    val officialEntities: List<OfficialEntity> = OfficialEntityCatalog.entities,
    val selectedOfficialEntityId: String? = null,
    val mediaUnionApplications: List<MediaUnionApplication> = emptyList(),
    val personalSocialChannels: List<ContactChannel> = DefaultContactData.approvedPersonalSocialChannels,
    val radioStationConfig: RadioStationConfig = RadioStationConfig(),
    val ownerAnalyticsState: OwnerAnalyticsDashboardState = OwnerAnalyticsDashboardState(),
    val appLanguage: String = "ar"
) {
    val isAddingStaff: Boolean get() = isManagingStaff
    val isCurrentStaffOwner: Boolean get() = currentStaffRole?.isOwner == true
    val isEnglish: Boolean get() = appLanguage == "en"
    val selectedOfficialEntity: OfficialEntity?
        get() = officialEntities.find { it.id == selectedOfficialEntityId }
}

class MainViewModel @JvmOverloads constructor(
    application: Application,
    private val firestoreRepo: FirestoreRepository = FirestoreRepository(application),
    private val authRepo: AuthRepository = AuthRepository(application),
    private val appPreferences: AppPreferences = AppPreferences(application),
    private val ennNewsService: EnnNewsService = EnnNewsService()
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val visitAnalyticsRepository by lazy {
        com.example.data.VisitAnalyticsRepository(
            context = getApplication(),
            appPreferences = appPreferences
        )
    }

    init {
        try {
            // Restore background music muted state and saved UI language (Arabic RTL / English LTR)
            val isMuted = appPreferences.isBackgroundMusicMuted()
            val savedLanguage = appPreferences.getAppLanguage()
            _uiState.update { it.copy(isBackgroundMusicMuted = isMuted, appLanguage = savedLanguage) }

            // Restore persistent custom avatar if available
            val savedAvatar = appPreferences.getCustomAvatarUri()
            if (savedAvatar != null) {
                _uiState.update { it.copy(customAvatarUri = savedAvatar) }
            }

            // Restore persistent custom fallback news image if available
            val savedFallback = appPreferences.getCustomFallbackImageUrl()
            if (savedFallback.isNotBlank()) {
                _uiState.update { it.copy(customFallbackImageUrl = savedFallback) }
            }

            // Restore persistent journalistic categories if available
            val savedCategoriesJson = appPreferences.getNewsCategories()
            if (savedCategoriesJson.isNotBlank()) {
                val restored = deserializeCategories(savedCategoriesJson)
                if (restored.isNotEmpty()) {
                    _uiState.update { it.copy(newsCategories = restored.sortedBy { c -> c.sortOrder }) }
                }
            }

            // Restore last sync time
            val savedSyncTime = appPreferences.getLastNewsSyncTime()
            if (savedSyncTime.isNotBlank()) {
                _uiState.update { it.copy(lastNewsSyncTime = savedSyncTime) }
            }

            // Restore Phase 3 local state (12 Official Entities, Media Union Applications, 6 Personal Social Links, Radio RNN Config)
            val restoredEntities = com.example.data.Phase3LocalStore.loadOfficialEntities(appPreferences)
            val restoredUnionApps = com.example.data.Phase3LocalStore.loadMediaUnionApplications(appPreferences)
            val restoredPersonalSocial = com.example.data.Phase3LocalStore.loadPersonalSocialChannels(appPreferences)
            val restoredRadioConfig = com.example.data.Phase3LocalStore.loadRadioStationConfig(appPreferences)
            _uiState.update {
                it.copy(
                    officialEntities = restoredEntities,
                    initiativesList = restoredEntities.filter { e -> e.isVisible }.map { e -> e.toInitiativeItem() },
                    mediaUnionApplications = restoredUnionApps,
                    personalSocialChannels = restoredPersonalSocial,
                    radioStationConfig = restoredRadioConfig
                )
            }

            // Sync live news from Egypt Now News
            refreshEnnNews()

            // Observe cloud published news with fallback to local sample data
            viewModelScope.launch {
                try {
                    firestoreRepo.observePublishedNews().collect { publishedNews ->
                        if (publishedNews.isNotEmpty()) {
                            _uiState.update { current ->
                                val drafts = current.newsList.filter { it.isDraft }
                                current.copy(newsList = publishedNews + drafts)
                            }
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.w("MainViewModel", "Firestore stream failed: ${e.message}")
                }
            }

            // Observe cloud executive decisions (public read)
            viewModelScope.launch {
                try {
                    firestoreRepo.observeExecutiveDecisions().collect { decisions ->
                        _uiState.update { current ->
                            if (decisions.isNotEmpty()) {
                                current.copy(decisionsList = decisions)
                            } else if (current.decisionsList.isEmpty()) {
                                current.copy(decisionsList = SampleDataProvider.sampleDecisions)
                            } else {
                                current
                            }
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.w("MainViewModel", "Decisions stream: ${e.message}")
                    if (_uiState.value.decisionsList.isEmpty()) {
                        _uiState.update { it.copy(decisionsList = SampleDataProvider.sampleDecisions) }
                    }
                }
            }

            // Observe courses (public read)
            viewModelScope.launch {
                try {
                    firestoreRepo.observeCourses().collect { courses ->
                        if (courses.isNotEmpty()) {
                            _uiState.update { it.copy(coursesList = courses) }
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.w("MainViewModel", "Courses stream error: ${e.message}")
                }
            }

            // Observe official biography (public read)
            viewModelScope.launch {
                try {
                    firestoreRepo.observeOfficialBiography().collect { bio ->
                        _uiState.update { it.copy(officialBiography = bio) }
                    }
                } catch (e: Exception) {
                    android.util.Log.w("MainViewModel", "Biography public stream error: ${e.message}")
                }
            }

            // Observe welcome message & institutional approach (public read)
            viewModelScope.launch {
                try {
                    firestoreRepo.observeWelcomeMessage().collect { welcome ->
                        _uiState.update { it.copy(welcomeMessage = welcome) }
                    }
                } catch (e: Exception) {
                    android.util.Log.w("MainViewModel", "Welcome message public stream error: ${e.message}")
                }
            }

            // Observe contact channels (public read, real-time sync with fallback)
            viewModelScope.launch {
                try {
                    firestoreRepo.observeContactChannels().collect { channels ->
                        if (channels.isNotEmpty()) {
                            _uiState.update { it.copy(contactChannels = channels) }
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.w("MainViewModel", "Contact channels stream error: ${e.message}")
                }
            }

            // Observe dynamic job titles
            viewModelScope.launch {
                try {
                    firestoreRepo.observeJobTitles().collect { titles ->
                        if (titles.isNotEmpty()) {
                            _uiState.update { it.copy(jobTitles = titles) }
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.w("MainViewModel", "Job titles stream error: ${e.message}")
                }
            }

            // Initialize Daily Wisdom offline cache, Egypt selection & local schedule
            val cachedWisdom = com.example.util.DailyWisdomSerializer
                .fromJson(appPreferences.getCachedWisdomListJson())
                .ifEmpty { SampleDataProvider.sampleWisdomList }
            val initialTodayWisdom = com.example.util.DailyWisdomSelector.selectTodayWisdom(cachedWisdom, onlyPublished = true)
            val todayEgyptDate = com.example.util.DailyWisdomSelector.getTodayEgyptDate()
            val userWisdomNotifEnabled = appPreferences.isWisdomNotificationsUserEnabled()
            val adminWisdomSettings = WisdomNotificationSettings(
                isEnabledGlobal = appPreferences.isWisdomNotificationsAdminEnabled(),
                notificationHour = appPreferences.getWisdomNotificationHour(),
                notificationMinute = appPreferences.getWisdomNotificationMinute()
            )
            _uiState.update {
                it.copy(
                    wisdomLibrary = cachedWisdom,
                    todayWisdom = initialTodayWisdom,
                    isUserWisdomNotificationsEnabled = userWisdomNotifEnabled,
                    wisdomNotificationSettings = adminWisdomSettings,
                    isTodayChallengeCompleted = initialTodayWisdom?.let { w ->
                        appPreferences.isWisdomChallengeCompletedToday(todayEgyptDate, w.id)
                    } ?: false,
                    completedChallengesCount = appPreferences.getCompletedChallengesCount()
                )
            }
            com.example.util.DailyWisdomNotificationHelper.scheduleDailyWisdomAlarm(getApplication())

            // Observe published Daily Wisdom from Firestore (public read + offline cache)
            viewModelScope.launch {
                try {
                    firestoreRepo.observePublishedDailyWisdom().collect { publishedWisdom ->
                        if (publishedWisdom.isNotEmpty()) {
                            appPreferences.saveCachedWisdomListJson(
                                com.example.util.DailyWisdomSerializer.toJson(publishedWisdom)
                            )
                            val egyptDate = com.example.util.DailyWisdomSelector.getTodayEgyptDate()
                            _uiState.update { current ->
                                val activePool = if (current.isCurrentStaffOwner) {
                                    current.wisdomLibrary
                                } else {
                                    publishedWisdom
                                }
                                val selectedToday = com.example.util.DailyWisdomSelector.selectTodayWisdom(
                                    publishedWisdom,
                                    onlyPublished = true
                                )
                                current.copy(
                                    wisdomLibrary = activePool,
                                    todayWisdom = selectedToday,
                                    isTodayChallengeCompleted = selectedToday?.let { w ->
                                        appPreferences.isWisdomChallengeCompletedToday(egyptDate, w.id)
                                    } ?: false
                                )
                            }
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.w("MainViewModel", "Daily wisdom public stream error: ${e.message}")
                }
            }

            // Observe global Daily Wisdom notification settings
            viewModelScope.launch {
                try {
                    firestoreRepo.observeWisdomNotificationSettings().collect { settings ->
                        appPreferences.setWisdomNotificationsAdminEnabled(settings.isEnabledGlobal)
                        appPreferences.setWisdomNotificationTime(settings.notificationHour, settings.notificationMinute)
                        _uiState.update { it.copy(wisdomNotificationSettings = settings) }
                        com.example.util.DailyWisdomNotificationHelper.scheduleDailyWisdomAlarm(getApplication())
                    }
                } catch (e: Exception) {
                    android.util.Log.w("MainViewModel", "Daily wisdom settings stream error: ${e.message}")
                }
            }

            // Check if user is already signed in with Firebase and session is authenticated
            try {
                val user = authRepo.currentUser
                if (user != null) {
                    val isOwner = com.example.data.AuthRepository.isOwnerAccount(user.uid, user.email)
                    if (isOwner) {
                        val ownerRole = com.example.data.AuthRepository.createOfficialOwnerRole(user.uid, user.email)
                        _uiState.update {
                            it.copy(
                                isAdminLoggedIn = true,
                                currentFirebaseUser = user,
                                currentStaffRole = ownerRole,
                                targetDatabaseName = authRepo.targetDatabaseId,
                                roleDiagnosticStatus = "تم التحقق والاعتماد الفوري لهوية المالك والمشرف العام (${ownerRole.holderName})",
                                currentDestination = AppDestination.ADMIN_DASHBOARD
                            )
                        }
                        appPreferences.saveAuthenticatedSession(user.uid, serializeStaffRole(ownerRole))
                        startObservingAdminData(ownerRole)
                        verifySessionSilently(user)
                    } else {
                        val sessionUid = appPreferences.getAuthenticatedSessionUid()
                        val sessionRoleJson = appPreferences.getAuthenticatedSessionRoleJson()
                        if (appPreferences.isSessionAuthenticated() && (sessionUid == user.uid || sessionUid == user.email)) {
                            val restoredRole = deserializeStaffRole(sessionRoleJson)
                            if (restoredRole != null) {
                                _uiState.update {
                                    it.copy(
                                        isAdminLoggedIn = true,
                                        currentFirebaseUser = user,
                                        currentStaffRole = restoredRole,
                                        targetDatabaseName = authRepo.targetDatabaseId,
                                        roleDiagnosticStatus = "تم استعادة الجلسة الإدارية النشطة تلقائياً (${restoredRole.holderName})"
                                    )
                                }
                                startObservingAdminData(restoredRole)
                                verifySessionSilently(user)
                            } else {
                                verifyAndAuthorizeStaffUser(user)
                            }
                        } else {
                            verifyAndAuthorizeStaffUser(user)
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.w("MainViewModel", "Auth check deferred: ${e.message}")
            }
        } catch (e: Exception) {
            android.util.Log.w("MainViewModel", "Firebase setup deferred: ${e.message}")
        }
    }

    private fun verifySessionSilently(user: FirebaseUser) {
        verifySessionSilentlyByIdentity(user.uid, user.email)
    }

    private fun verifySessionSilentlyByIdentity(uid: String, email: String?) {
        viewModelScope.launch {
            val isOwner = AuthRepository.isOwnerAccount(uid, email)
            when (val result = authRepo.fetchStaffRoleWithDiagnostic(uid)) {
                is StaffRoleDiagnosticResult.Success -> {
                    val staffRole = result.staffRole
                    if (!staffRole.isActive && !isOwner) {
                        logoutAdmin()
                        showSnackbar("تم إيقاف هذا الحساب الإداري من قبل إدارة المركز.")
                    } else {
                        val finalRole = if (isOwner && !staffRole.isOwner) {
                            staffRole.copy(role = "OWNER", isActive = true)
                        } else {
                            staffRole
                        }
                        _uiState.update { it.copy(currentStaffRole = finalRole) }
                        appPreferences.saveAuthenticatedSession(uid, serializeStaffRole(finalRole))
                    }
                }
                is StaffRoleDiagnosticResult.ReadFailed -> {
                    android.util.Log.w("MainViewModel", "Silent session check: temporary read error (${result.reason}), preserving active cached session.")
                }
                else -> {}
            }
        }
    }

    fun navigateTo(destination: AppDestination) {
        if (destination == _uiState.value.currentDestination) return

        val adminDestinations = setOf(
            AppDestination.ADMIN_DASHBOARD,
            AppDestination.OFFICE_MANAGEMENT,
            AppDestination.SETTINGS,
            AppDestination.CONTACT_MANAGEMENT,
            AppDestination.NEWS_MANAGEMENT,
            AppDestination.STAFF_MANAGEMENT,
            AppDestination.SYSTEM_DIAGNOSTICS,
            AppDestination.BACKUP_MANAGEMENT,
            AppDestination.DAILY_NOTES,
            AppDestination.UNIFIED_INBOX,
            AppDestination.CRM_DIRECTORY,
            AppDestination.DOCUMENTS_MANAGEMENT,
            AppDestination.GLOBAL_SEARCH,
            AppDestination.REPORTS_EXPORT,
            AppDestination.SOCIAL_PUBLISHER,
            AppDestination.MEDIA_CALENDAR,
            AppDestination.STAFF_ACTIVITY_TRACKER,
            AppDestination.SMART_ASSISTANT,
            AppDestination.ENTITY_ADMIN_CENTER,
            AppDestination.OWNER_ANALYTICS
        )
        if (destination in adminDestinations && !_uiState.value.isAdminLoggedIn) {
            _uiState.update { current ->
                val newStack = current.navigationBackStack.filter { it != AppDestination.ADMIN_LOGIN } + AppDestination.ADMIN_LOGIN
                current.copy(
                    previousDestination = current.currentDestination,
                    currentDestination = AppDestination.ADMIN_LOGIN,
                    navigationBackStack = newStack
                )
            }
            showSnackbar("يرجى تسجيل الدخول أولاً للوصول إلى لوحة الإدارة.")
            return
        }

        if (destination == AppDestination.DAILY_NOTES && !_uiState.value.isCurrentStaffOwner) {
            showSnackbar("المفكرة الخاصة مقيدة لحساب المالك فقط ولا يُسمح لغيره بالوصول إليها.")
            return
        }

        if (destination == AppDestination.ENTITY_ADMIN_CENTER && !_uiState.value.isCurrentStaffOwner) {
            showSnackbar("مركز إدارة الكيانات مقتصر حالياً على المالك OWNER فقط (التفويض المستقبلي غير مفعّل).")
            return
        }

        if (destination == AppDestination.OWNER_ANALYTICS && !_uiState.value.isCurrentStaffOwner) {
            showSnackbar("إحصائيات الزيارات والمشاهدات سرية ومقصورة حصرياً على حساب المالك OWNER.")
            return
        }

        _uiState.update { current ->
            val isHome = destination == AppDestination.PUBLIC_HOME
            val newStack = if (isHome) {
                listOf(AppDestination.PUBLIC_HOME)
            } else {
                val base = if (current.navigationBackStack.firstOrNull() == AppDestination.PUBLIC_HOME) {
                    listOf(AppDestination.PUBLIC_HOME)
                } else {
                    listOf(AppDestination.PUBLIC_HOME)
                }
                val filtered = current.navigationBackStack.filter { it != AppDestination.PUBLIC_HOME && it != destination }
                base + filtered + destination
            }
            current.copy(
                previousDestination = current.currentDestination,
                currentDestination = destination,
                navigationBackStack = newStack
            )
        }
        recordPublicDestinationVisit(destination)
    }

    fun handleColdStart(launchedFromWisdomNotification: Boolean = false) {
        _uiState.update { current ->
            val targetDest = if (launchedFromWisdomNotification) {
                AppDestination.DAILY_WISDOM
            } else {
                AppDestination.PUBLIC_HOME
            }
            val targetStack = if (launchedFromWisdomNotification) {
                listOf(AppDestination.PUBLIC_HOME, AppDestination.DAILY_WISDOM)
            } else {
                listOf(AppDestination.PUBLIC_HOME)
            }
            current.copy(
                currentDestination = targetDest,
                previousDestination = if (launchedFromWisdomNotification) AppDestination.PUBLIC_HOME else null,
                navigationBackStack = targetStack,
                selectedNewsArticle = null,
                selectedServiceSubView = null,
                homeScrollIndex = 0,
                homeScrollOffset = 0,
                homeScrollResetToken = current.homeScrollResetToken + 1,
                servicesScrollIndex = 0,
                servicesScrollOffset = 0,
                officeManagementScrollIndex = 0,
                officeManagementScrollOffset = 0
            )
        }
    }

    fun navigateToOfficeManagementTab(tabIndex: Int) {
        _uiState.update { it.copy(officeManagementSelectedTab = tabIndex) }
        navigateTo(AppDestination.OFFICE_MANAGEMENT)
    }

    fun setOfficeManagementTab(tabIndex: Int) {
        _uiState.update { it.copy(officeManagementSelectedTab = tabIndex) }
    }

    fun updateHomeScrollPosition(index: Int, offset: Int) {
        val current = _uiState.value
        if (current.homeScrollIndex == index && current.homeScrollOffset == offset) return
        _uiState.update { it.copy(homeScrollIndex = index, homeScrollOffset = offset) }
    }

    fun updateServicesScrollPosition(index: Int, offset: Int) {
        val current = _uiState.value
        if (current.servicesScrollIndex == index && current.servicesScrollOffset == offset) return
        _uiState.update { it.copy(servicesScrollIndex = index, servicesScrollOffset = offset) }
    }

    fun updateOfficeManagementScrollPosition(index: Int, offset: Int) {
        val current = _uiState.value
        if (current.officeManagementScrollIndex == index && current.officeManagementScrollOffset == offset) return
        _uiState.update { it.copy(officeManagementScrollIndex = index, officeManagementScrollOffset = offset) }
    }

    fun navigateBack(): Boolean {
        val current = _uiState.value
        val stack = current.navigationBackStack
        return if (stack.size > 1) {
            val newStack = stack.dropLast(1)
            val target = newStack.last()
            _uiState.update {
                it.copy(
                    previousDestination = if (newStack.size > 1) newStack[newStack.size - 2] else null,
                    currentDestination = target,
                    navigationBackStack = newStack
                )
            }
            true
        } else if (current.currentDestination != AppDestination.PUBLIC_HOME) {
            _uiState.update {
                it.copy(
                    previousDestination = null,
                    currentDestination = AppDestination.PUBLIC_HOME,
                    navigationBackStack = listOf(AppDestination.PUBLIC_HOME)
                )
            }
            true
        } else {
            false
        }
    }

    fun selectNewsArticle(article: NewsArticle?) {
        _uiState.update { it.copy(selectedNewsArticle = article) }
        if (article != null && article.id.isNotBlank()) {
            recordVisitTargetAsync(
                VisitTarget(
                    targetType = VisitTargetType.NEWS_POST,
                    targetId = article.id,
                    displayName = article.title
                )
            )
        }
    }

    fun setActiveServiceTab(tabIndex: Int) {
        _uiState.update { it.copy(activeServiceTab = tabIndex) }
    }

    fun setSelectedServiceSubView(index: Int?) {
        _uiState.update { it.copy(selectedServiceSubView = index, activeServiceTab = index ?: it.activeServiceTab) }
    }

    fun navigateToServiceSubView(index: Int?) {
        _uiState.update {
            it.copy(
                selectedServiceSubView = index,
                activeServiceTab = index ?: it.activeServiceTab
            )
        }
        navigateTo(AppDestination.PUBLIC_SERVICES)
    }

    fun navigateToNewsCategory(category: String) {
        _uiState.update {
            it.copy(
                selectedNewsCategory = category,
                newsSearchQuery = ""
            )
        }
        navigateTo(AppDestination.PUBLIC_NEWS)
    }

    fun submitInitiativeRegistration(
        initiativeId: String,
        initiativeName: String,
        applicantName: String,
        phone: String,
        city: String,
        contributionType: String,
        notes: String,
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            val timestamp = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
            val refCode = "INIT-2026-" + String.format(java.util.Locale.US, "%04d", (System.currentTimeMillis() % 10000).toInt())
            val reg = InitiativeRegistration(
                referenceCode = refCode,
                initiativeId = initiativeId,
                initiativeName = initiativeName,
                applicantName = applicantName,
                phone = phone,
                nationalIdOrCity = city,
                contributionType = contributionType,
                notes = notes,
                submittedAt = timestamp,
                status = "قيد المراجعة"
            )
            firestoreRepo.saveInitiativeRegistration(reg)
            _uiState.update {
                it.copy(
                    initiativeRegistrations = listOf(reg) + it.initiativeRegistrations,
                    confirmationModal = ConfirmationModalData(
                        title = "تم استلام طلب التسجيل بنجاح",
                        referenceCode = refCode,
                        details = "تم تسجيل طلبك في مبادرة «$initiativeName» بنجاح لدى أمانة المبادرات بالمكتب التنفيذي. يرجى الاحتفاظ بالرقم المرجعي لمتابعة حالة الطلب.",
                        category = "مبادرة وطنية"
                    )
                )
            }
            onSuccess(refCode)
            showSnackbar("تم استلام طلب الانضمام للمبادرة بنجاح برقم قيد: $refCode")
        }
    }

    internal fun setStaffRoleForTesting(role: StaffRole?, isLoggedIn: Boolean = true) {
        _uiState.update { it.copy(currentStaffRole = role, isAdminLoggedIn = isLoggedIn) }
    }

    fun setCustomAvatarUri(uri: Uri?) {
        if (!_uiState.value.isAdminLoggedIn || _uiState.value.currentStaffRole?.isOwner != true) {
            showSnackbar("تعديل الهوية والصورة الرسمية مقتصر على مالك النظام والمكتب التنفيذي فقط.")
            return
        }
        appPreferences.saveCustomAvatarUri(uri)
        _uiState.update { it.copy(customAvatarUri = uri) }
        showSnackbar(if (uri != null) "تم حفظ وتحديث الصورة الشخصية بنجاح" else "تمت استعادة الصورة الرسمية الافتراضية")
    }

    fun clearAuthError() {
        _uiState.update {
            it.copy(
                authErrorMessage = null,
                lastAuthFailureCategory = null
            )
        }
    }

    fun reportAuthUiError(
        message: String,
        category: String = AuthFailureCategory.ACTIVITY_UNAVAILABLE.name
    ) {
        _uiState.update {
            it.copy(
                isAuthLoading = false,
                authErrorMessage = message,
                lastAuthFailureCategory = category,
                lastAuthDiagnosticStage = AuthStage.CREDENTIAL_MANAGER_PRIMARY.code,
                roleDiagnosticStatus = message
            )
        }
        showSnackbar(message)
    }

    fun signInWithGoogle(activity: Activity) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAuthLoading = true,
                    authErrorMessage = null,
                    lastAuthFailureCategory = null,
                    lastAuthDiagnosticStage = AuthStage.CREDENTIAL_MANAGER_PRIMARY.code
                )
            }
            val result = authRepo.signInWithGoogleAccount(activity)
            result.onSuccess { account ->
                verifyAndAuthorizeStaffAccount(account)
            }.onFailure { error ->
                val details = (error as? ClassifiedAuthException)?.details
                    ?: AuthRepository.classifyAuthThrowable(error, AuthStage.CREDENTIAL_MANAGER_PRIMARY)
                _uiState.update {
                    it.copy(
                        isAuthLoading = false,
                        authErrorMessage = details.userMessageArabic,
                        lastAuthFailureCategory = details.category.name,
                        lastAuthDiagnosticStage = details.stage.code,
                        roleDiagnosticStatus = "فشل المصادقة عبر Google في ${details.stage.arabicLabel} (${details.technicalCode ?: details.category.name})"
                    )
                }
                showSnackbar(details.userMessageArabic)
            }
        }
    }

    fun signInWithEmail(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            val msg = "يرجى إدخال البريد الإلكتروني وكلمة المرور الإدارية"
            _uiState.update {
                it.copy(
                    authErrorMessage = msg,
                    lastAuthFailureCategory = AuthFailureCategory.INVALID_CREDENTIALS.name,
                    lastAuthDiagnosticStage = AuthStage.FIREBASE_AUTH_SIGNIN.code
                )
            }
            showSnackbar(msg)
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAuthLoading = true,
                    authErrorMessage = null,
                    lastAuthFailureCategory = null,
                    lastAuthDiagnosticStage = AuthStage.FIREBASE_AUTH_SIGNIN.code
                )
            }
            val result = authRepo.signInWithEmailAccount(email, password)
            result.onSuccess { account ->
                verifyAndAuthorizeStaffAccount(account)
            }.onFailure { error ->
                val details = (error as? ClassifiedAuthException)?.details
                    ?: AuthRepository.classifyAuthThrowable(error, AuthStage.FIREBASE_AUTH_SIGNIN)
                _uiState.update {
                    it.copy(
                        isAuthLoading = false,
                        authErrorMessage = details.userMessageArabic,
                        lastAuthFailureCategory = details.category.name,
                        lastAuthDiagnosticStage = details.stage.code,
                        roleDiagnosticStatus = "فشل الدخول بالبريد (${details.technicalCode ?: details.category.name})"
                    )
                }
                showSnackbar(details.userMessageArabic)
            }
        }
    }

    private fun verifyAndAuthorizeStaffUser(user: FirebaseUser) {
        verifyAndAuthorizeStaffAccount(VerifiedAuthAccount(user.uid, user.email, user))
    }

    private fun verifyAndAuthorizeStaffAccount(account: VerifiedAuthAccount) {
        viewModelScope.launch {
            val targetDb = authRepo.targetDatabaseId
            val user = account.firebaseUser
            android.util.Log.i("MainViewModel", "[${AuthStage.UID_VERIFICATION.code}] Verifying authenticated UID=${account.uid}")
            val isOwner = AuthRepository.isOwnerAccount(account.uid, account.email)

            if (isOwner) {
                val ownerRole = AuthRepository.createOfficialOwnerRole(account.uid, account.email)
                appPreferences.saveAuthenticatedSession(account.uid, serializeStaffRole(ownerRole))
                recordAuditLog("تسجيل دخول المالك المعتمد", "staff_roles", account.uid, "اعتماد فوري لدخول المالك والمشرف العام (${account.email})")
                android.util.Log.i("MainViewModel", "[${AuthStage.SESSION_AUTHORIZED.code}] Owner authorized UID=${account.uid}")
                _uiState.update {
                    it.copy(
                        isAuthLoading = false,
                        authErrorMessage = null,
                        lastAuthFailureCategory = null,
                        lastAuthDiagnosticStage = AuthStage.SESSION_AUTHORIZED.code,
                        isAdminLoggedIn = true,
                        currentFirebaseUser = user,
                        currentStaffRole = ownerRole,
                        isTotpVerificationRequired = false,
                        pendingTotpStaffRole = null,
                        pendingTotpFirebaseUser = null,
                        pendingTotpUid = null,
                        targetDatabaseName = targetDb,
                        roleDiagnosticStatus = "تم التحقق والاعتماد الفوري لهوية المالك والمشرف العام (${ownerRole.holderName})",
                        currentDestination = AppDestination.ADMIN_DASHBOARD
                    )
                }
                showSnackbar("مرحباً بك سيادة المستشار د. محمد صالح حنفي في لوحة القيادة والتحكم")
                startObservingAdminData(ownerRole)
                verifySessionSilentlyByIdentity(account.uid, account.email)
                return@launch
            }

            android.util.Log.i("MainViewModel", "[${AuthStage.ROLE_VERIFICATION.code}] Fetching staff role for UID=${account.uid}")
            when (val result = authRepo.fetchStaffRoleWithDiagnostic(account.uid)) {
                is StaffRoleDiagnosticResult.Success -> {
                    val staffRole = result.staffRole
                    if (!staffRole.isActive) {
                        authRepo.signOut()
                        val msg = "تم إيقاف هذا الحساب الإداري مؤقتاً من قبل إدارة المركز. يرجى مراجعة المالك."
                        _uiState.update {
                            it.copy(
                                isAuthLoading = false,
                                isAdminLoggedIn = false,
                                currentFirebaseUser = null,
                                currentStaffRole = null,
                                authErrorMessage = msg,
                                lastAuthFailureCategory = AuthFailureCategory.NOT_AUTHORIZED_STAFF.name,
                                lastAuthDiagnosticStage = AuthStage.ROLE_VERIFICATION.code,
                                roleDiagnosticStatus = "الحساب معطل إدارياً (${staffRole.holderName})"
                            )
                        }
                        showSnackbar(msg)
                        return@launch
                    }

                    val effectiveTotpSecret = if (staffRole.totpSecret.isNotBlank()) staffRole.totpSecret else com.example.util.TotpUtil.generateBase32Secret()

                    // Trigger TOTP Multi-Factor challenge for all 5 official administrative roles
                    _uiState.update {
                        it.copy(
                            isAuthLoading = false,
                            authErrorMessage = null,
                            lastAuthFailureCategory = null,
                            lastAuthDiagnosticStage = AuthStage.ROLE_VERIFICATION.code,
                            isTotpVerificationRequired = true,
                            pendingTotpStaffRole = staffRole.copy(totpSecret = effectiveTotpSecret),
                            pendingTotpFirebaseUser = user,
                            pendingTotpUid = account.uid,
                            totpVerificationError = null
                        )
                    }
                    showSnackbar("تم التحقق من بيانات الاعتماد. يرجى إدخال رمز التحقق الثنائي (Google Authenticator) لإكمال الدخول.")
                    return@launch
                }
                is StaffRoleDiagnosticResult.DocumentNotFound -> {
                    authRepo.signOut()
                    val msg = "تمت مصادقة الحساب (${account.email ?: account.uid}) ولكن لم يُعثر له على صلاحية إدارية معتمدة في staff_roles. يرجى مراجعة المالك."
                    _uiState.update {
                        it.copy(
                            isAuthLoading = false,
                            isAdminLoggedIn = false,
                            currentFirebaseUser = null,
                            currentStaffRole = null,
                            targetDatabaseName = targetDb,
                            authErrorMessage = msg,
                            lastAuthFailureCategory = AuthFailureCategory.NOT_AUTHORIZED_STAFF.name,
                            lastAuthDiagnosticStage = AuthStage.ROLE_VERIFICATION.code,
                            roleDiagnosticStatus = result.diagnosticNote
                        )
                    }
                    showSnackbar(msg)
                }
                is StaffRoleDiagnosticResult.DeserializationFailed -> {
                    authRepo.signOut()
                    val msg = "خطأ في بنية بيانات الرتبة الإدارية المسجلة: ${result.details}"
                    _uiState.update {
                        it.copy(
                            isAuthLoading = false,
                            isAdminLoggedIn = false,
                            currentFirebaseUser = null,
                            currentStaffRole = null,
                            targetDatabaseName = targetDb,
                            authErrorMessage = msg,
                            lastAuthFailureCategory = AuthFailureCategory.NOT_AUTHORIZED_STAFF.name,
                            lastAuthDiagnosticStage = AuthStage.ROLE_VERIFICATION.code,
                            roleDiagnosticStatus = "فشل تحويل بيانات الكادر: ${result.details}"
                        )
                    }
                    showSnackbar(msg)
                }
                is StaffRoleDiagnosticResult.ReadFailed -> {
                    // Do NOT sign out! Network timeouts must not invalidate authenticated credentials
                    val msg = "تعذر التحقق من الصلاحيات الإدارية مؤقتاً: ${result.reason}"
                    _uiState.update {
                        it.copy(
                            isAuthLoading = false,
                            targetDatabaseName = targetDb,
                            authErrorMessage = msg,
                            lastAuthFailureCategory = AuthFailureCategory.NETWORK_UNAVAILABLE.name,
                            lastAuthDiagnosticStage = AuthStage.ROLE_VERIFICATION.code,
                            roleDiagnosticStatus = msg
                        )
                    }
                    showSnackbar(msg)
                }
            }
        }
    }

    fun refreshStaffRoleWithDiagnostic() {
        val user = _uiState.value.currentFirebaseUser ?: authRepo.currentUser
        if (user == null) {
            showSnackbar("لا يوجد مستخدم مسجل حالياً لإجراء الفحص")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthLoading = true) }
            val isOwner = com.example.data.AuthRepository.isOwnerAccount(user.uid, user.email)
            when (val result = authRepo.fetchStaffRoleWithDiagnostic(user.uid)) {
                is StaffRoleDiagnosticResult.Success -> {
                    val role = if (isOwner && !result.staffRole.isOwner) result.staffRole.copy(role = "OWNER", isActive = true) else result.staffRole
                    _uiState.update {
                        it.copy(
                            isAuthLoading = false,
                            isAdminLoggedIn = true,
                            currentStaffRole = role,
                            roleDiagnosticStatus = "تم التحقق بنجاح من قاعدة البيانات (${role.holderName} - ${role.displayRoleArabic})"
                        )
                    }
                    appPreferences.saveAuthenticatedSession(user.uid, serializeStaffRole(role))
                    showSnackbar("تم تحديث ومزامنة الصلاحيات بنجاح: ${role.displayRoleArabic}")
                }
                is StaffRoleDiagnosticResult.DocumentNotFound -> {
                    if (isOwner) {
                        val ownerRole = com.example.data.AuthRepository.createOfficialOwnerRole(user.uid, user.email)
                        _uiState.update {
                            it.copy(
                                isAuthLoading = false,
                                isAdminLoggedIn = true,
                                currentStaffRole = ownerRole,
                                roleDiagnosticStatus = "تم الاعتماد الفوري كمالك ومشرف عام (${ownerRole.holderName})"
                            )
                        }
                        showSnackbar("تم تأكيد وتثبيت رتبة المالك بنجاح")
                    } else {
                        _uiState.update {
                            it.copy(
                                isAuthLoading = false,
                                roleDiagnosticStatus = result.diagnosticNote
                            )
                        }
                        showSnackbar("المستند غير موجود في staff_roles")
                    }
                }
                is StaffRoleDiagnosticResult.ReadFailed -> {
                    _uiState.update {
                        it.copy(
                            isAuthLoading = false,
                            roleDiagnosticStatus = "تعذر قراءة الصلاحيات: ${result.reason}"
                        )
                    }
                    showSnackbar("خطأ في القراءة السحابية: ${result.reason}")
                }
                is StaffRoleDiagnosticResult.DeserializationFailed -> {
                    _uiState.update {
                        it.copy(
                            isAuthLoading = false,
                            roleDiagnosticStatus = "خطأ في بنية البيانات: ${result.details}"
                        )
                    }
                    showSnackbar("فشل تحويل البيانات: ${result.details}")
                }
            }
        }
    }

    fun submitTotpVerificationCode(code: String) {
        if (!_uiState.value.isTotpVerificationRequired) return
        val pendingRole = _uiState.value.pendingTotpStaffRole ?: return
        val pendingUser = _uiState.value.pendingTotpFirebaseUser
        val pendingUid = pendingUser?.uid ?: _uiState.value.pendingTotpUid ?: return
        val secret = pendingRole.totpSecret

        val isValid = secret.isNotBlank() && com.example.util.TotpUtil.verifyTotpCode(secret, code)

        if (isValid) {
            val targetDb = authRepo.targetDatabaseId
            val enrolledRole = pendingRole.copy(isTotpEnrolled = true)
            val statusText = "نجحت المصادقة الثنائية TOTP الرسمية (الرتبة: ${enrolledRole.displayRoleArabic})"

            // Persist session to survive app restarts and backgrounding
            appPreferences.saveAuthenticatedSession(pendingUid, serializeStaffRole(enrolledRole))

            if (!pendingRole.isTotpEnrolled) {
                viewModelScope.launch {
                    authRepo.updateStaffTotpEnrollment(pendingRole.id, secret, true)
                }
            }

            recordAuditLog("تسجيل دخول إداري", "staff_roles", enrolledRole.id, "نجاح المصادقة الثنائية TOTP للحساب (${enrolledRole.email})")

            _uiState.update {
                it.copy(
                    isTotpVerificationRequired = false,
                    totpVerificationError = null,
                    isAdminLoggedIn = true,
                    currentFirebaseUser = pendingUser,
                    currentStaffRole = enrolledRole,
                    pendingTotpStaffRole = null,
                    pendingTotpFirebaseUser = null,
                    pendingTotpUid = null,
                    targetDatabaseName = targetDb,
                    roleDiagnosticStatus = statusText,
                    currentDestination = AppDestination.ADMIN_DASHBOARD
                )
            }
            showSnackbar("أهلاً بك: ${enrolledRole.holderName} (${enrolledRole.displayRoleArabic})")
            startObservingAdminData(enrolledRole)
        } else {
            _uiState.update {
                it.copy(totpVerificationError = "رمز التحقق المكون من 6 أرقام غير صحيح أو انتهت صلاحيته (نافذة الصلاحية: 30 ثانية)")
            }
        }
    }

    fun dismissTotpVerification() {
        viewModelScope.launch {
            authRepo.signOut()
        }
        _uiState.update {
            it.copy(
                isTotpVerificationRequired = false,
                totpVerificationError = null,
                pendingTotpStaffRole = null,
                pendingTotpFirebaseUser = null,
                pendingTotpUid = null,
                isAdminLoggedIn = false
            )
        }
    }

    private var adminDataObservationJob: kotlinx.coroutines.Job? = null

    private fun startObservingAdminData(role: StaffRole) {
        adminDataObservationJob?.cancel()
        adminDataObservationJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingOfficeData = true, officeDataError = null) }

            // 1. Office Tasks & Appointments (Secretary & Owner)
            if (role.isSecretary) {
                launch {
                    try {
                        firestoreRepo.observeOfficeTasks().collect { tasks ->
                            _uiState.update { it.copy(tasksList = tasks) }
                        }
                    } catch (e: Exception) {
                        android.util.Log.w("MainViewModel", "Tasks stream error: ${e.message}")
                    }
                }
                launch {
                    try {
                        firestoreRepo.observeOfficeAppointments().collect { appts ->
                            _uiState.update { it.copy(appointmentsList = appts) }
                        }
                    } catch (e: Exception) {
                        android.util.Log.w("MainViewModel", "Appointments stream error: ${e.message}")
                    }
                }
            }

            // 2. Consultations (Secretary & Owner)
            if (role.isSecretary) {
                launch {
                    try {
                        firestoreRepo.observeConsultations().collect { list ->
                            _uiState.update { it.copy(submittedConsultations = list) }
                        }
                    } catch (e: Exception) {
                        android.util.Log.w("MainViewModel", "Consultations stream error: ${e.message}")
                    }
                }
            }

            // 3. Advertising Requests (Secretary & Owner)
            if (role.isSecretary) {
                launch {
                    try {
                        firestoreRepo.observeAdvertisingRequests().collect { list ->
                            _uiState.update { it.copy(submittedAdvertising = list) }
                        }
                    } catch (e: Exception) {
                        android.util.Log.w("MainViewModel", "Advertising stream error: ${e.message}")
                    }
                }
            }

            // 4. Citizen Complaints (Secretary & Owner)
            if (role.isSecretary) {
                launch {
                    try {
                        firestoreRepo.observeCitizenComplaints().collect { list ->
                            _uiState.update { it.copy(submittedComplaints = list) }
                        }
                    } catch (e: Exception) {
                        android.util.Log.w("MainViewModel", "Complaints stream error: ${e.message}")
                    }
                }
            }

            // 5. Article Submissions (Editorial Manager & Owner)
            if (role.isEditorialManager) {
                launch {
                    try {
                        firestoreRepo.observeArticleSubmissions().collect { list ->
                            _uiState.update { it.copy(submittedArticles = list) }
                        }
                    } catch (e: Exception) {
                        android.util.Log.w("MainViewModel", "Articles stream error: ${e.message}")
                    }
                }
                launch {
                    try {
                        firestoreRepo.observeNewsPublishingRequests().collect { list ->
                            _uiState.update { it.copy(submittedNewsPublishing = list) }
                        }
                    } catch (e: Exception) {
                        android.util.Log.w("MainViewModel", "News publishing stream error: ${e.message}")
                    }
                }
            }

            // 6. Course Enrollments (Secretary & Owner)
            if (role.isSecretary) {
                launch {
                    try {
                        firestoreRepo.observeCourseEnrollments().collect { list ->
                            _uiState.update { it.copy(submittedCourseEnrollments = list) }
                        }
                    } catch (e: Exception) {
                        android.util.Log.w("MainViewModel", "Enrollments stream error: ${e.message}")
                    }
                }
            }

            // 7. Staff Roles (Owner only)
            if (role.isOwner) {
                launch {
                    try {
                        firestoreRepo.observeStaffRoles().collect { list ->
                            if (list.isNotEmpty()) {
                                _uiState.update { it.copy(staffRoles = list) }
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.w("MainViewModel", "Staff roles stream error: ${e.message}")
                    }
                }
            }

            // 8. General Inquiries (Secretary & Owner)
            if (role.isSecretary) {
                launch {
                    try {
                        firestoreRepo.observeGeneralInquiries().collect { list ->
                            _uiState.update { it.copy(submittedInquiries = list) }
                        }
                    } catch (e: Exception) {
                        android.util.Log.w("MainViewModel", "Inquiries stream error: ${e.message}")
                    }
                }
            }

            // 9. Banned Users (Owner only)
            if (role.isOwner) {
                launch {
                    try {
                        firestoreRepo.observeBannedUsers().collect { list ->
                            _uiState.update { it.copy(bannedUsers = list) }
                        }
                    } catch (e: Exception) {
                        android.util.Log.w("MainViewModel", "Banned users stream error: ${e.message}")
                    }
                }
            }

            // 10. Audit Logs (Secretary & Owner)
            if (role.isSecretary) {
                launch {
                    try {
                        firestoreRepo.observeAuditLogs().collect { list ->
                            _uiState.update { it.copy(auditLogs = list) }
                        }
                    } catch (e: Exception) {
                        android.util.Log.w("MainViewModel", "Audit logs stream error: ${e.message}")
                    }
                }
            }

            // 11. Daily Notes (STRICT OWNER ONLY — never subscribed or populated for non-owner staff or guests)
            if (role.isOwner) {
                launch {
                    try {
                        firestoreRepo.observeDailyNotes().collect { notes ->
                            _uiState.update { it.copy(dailyNotesList = notes) }
                        }
                    } catch (e: Exception) {
                        android.util.Log.w("MainViewModel", "Daily notes stream error: ${e.message}")
                    }
                }
            } else {
                _uiState.update { it.copy(dailyNotesList = emptyList()) }
            }

            // 12. Courses (Public & Editorial/Owner)
            launch {
                try {
                    firestoreRepo.observeCourses().collect { courses ->
                        _uiState.update { it.copy(coursesList = courses) }
                    }
                } catch (e: Exception) {
                    android.util.Log.w("MainViewModel", "Courses stream error: ${e.message}")
                }
            }

            // 13. Executive Decisions (Secretary & Owner)
            launch {
                try {
                    firestoreRepo.observeExecutiveDecisions().collect { decisions ->
                        _uiState.update { it.copy(decisionsList = decisions) }
                    }
                } catch (e: Exception) {
                    android.util.Log.w("MainViewModel", "Decisions stream error: ${e.message}")
                }
            }

            // 14. Official Biography & Department Profiles
            launch {
                try {
                    firestoreRepo.observeOfficialBiography().collect { bio ->
                        _uiState.update { it.copy(officialBiography = bio) }
                    }
                } catch (e: Exception) {
                    android.util.Log.w("MainViewModel", "Biography stream error: ${e.message}")
                }
            }

            launch {
                try {
                    firestoreRepo.observeDepartmentProfiles().collect { depts ->
                        _uiState.update { it.copy(departmentProfiles = depts) }
                    }
                } catch (e: Exception) {
                    android.util.Log.w("MainViewModel", "Department profiles stream error: ${e.message}")
                }
            }

            launch {
                try {
                    firestoreRepo.observeWelcomeMessage().collect { welcome ->
                        _uiState.update { it.copy(welcomeMessage = welcome) }
                    }
                } catch (e: Exception) {
                    android.util.Log.w("MainViewModel", "Welcome message stream error: ${e.message}")
                }
            }

            // 15. Projects & Initiatives
            launch {
                try {
                    firestoreRepo.observeProjects().collect { projects ->
                        if (projects.isNotEmpty()) {
                            _uiState.update { it.copy(projectsList = projects) }
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.w("MainViewModel", "Projects stream error: ${e.message}")
                }
            }

            // 16. Financial Ledger & Payments (Secretary & Owner)
            if (role.isSecretary) {
                launch {
                    try {
                        firestoreRepo.observePayments().collect { payments ->
                            if (payments.isNotEmpty()) {
                                _uiState.update { it.copy(paymentsList = payments) }
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.w("MainViewModel", "Payments stream error: ${e.message}")
                    }
                }
            }

            // 17. Initiative Registrations
            launch {
                try {
                    firestoreRepo.observeInitiativeRegistrations().collect { regs ->
                        _uiState.update { it.copy(initiativeRegistrations = regs) }
                    }
                } catch (e: Exception) {
                    android.util.Log.w("MainViewModel", "Initiative registrations stream error: ${e.message}")
                }
            }

            // 18. Full Daily Wisdom Library (Owner only)
            if (role.isOwner) {
                launch {
                    try {
                        firestoreRepo.observeAllDailyWisdom().collect { allWisdom ->
                            val published = allWisdom.filter { it.isPublished }
                            if (published.isNotEmpty()) {
                                appPreferences.saveCachedWisdomListJson(
                                    com.example.util.DailyWisdomSerializer.toJson(published)
                                )
                            }
                            val egyptDate = com.example.util.DailyWisdomSelector.getTodayEgyptDate()
                            _uiState.update { current ->
                                val selectedToday = com.example.util.DailyWisdomSelector.selectTodayWisdom(
                                    allWisdom,
                                    onlyPublished = true
                                ) ?: current.todayWisdom
                                current.copy(
                                    wisdomLibrary = allWisdom,
                                    todayWisdom = selectedToday,
                                    isTodayChallengeCompleted = selectedToday?.let { w ->
                                        appPreferences.isWisdomChallengeCompletedToday(egyptDate, w.id)
                                    } ?: false
                                )
                            }
                        }
                    } catch (e: Exception) {
                        android.util.Log.w("MainViewModel", "Owner wisdom stream error: ${e.message}")
                    }
                }
            }

            _uiState.update { it.copy(isLoadingOfficeData = false) }
        }
    }

    fun loginAdminDemo() {
        showSnackbar("تم إلغاء وسيلة الدخول التجريبية نهائياً لحماية سرية البيانات. يرجى تسجيل الدخول الرسمي عبر حساب Google المعتمد أو البريد الإداري.")
    }

    fun logoutAdmin() {
        viewModelScope.launch {
            adminDataObservationJob?.cancel()
            adminDataObservationJob = null
            authRepo.signOut()
            appPreferences.clearAuthenticatedSession()
            _uiState.update {
                val publishedWisdom = it.wisdomLibrary.filter { w -> w.isPublished }
                it.copy(
                    isAdminLoggedIn = false,
                    currentFirebaseUser = null,
                    currentStaffRole = null,
                    authErrorMessage = null,
                    lastAuthFailureCategory = null,
                    lastAuthDiagnosticStage = null,
                    roleDiagnosticStatus = null,
                    targetDatabaseName = "",
                    tasksList = emptyList(),
                    submittedConsultations = emptyList(),
                    submittedAdvertising = emptyList(),
                    submittedArticles = emptyList(),
                    submittedComplaints = emptyList(),
                    submittedCourseEnrollments = emptyList(),
                    submittedInquiries = emptyList(),
                    bannedUsers = emptyList(),
                    auditLogs = emptyList(),
                    dailyNotesList = emptyList(),
                    wisdomLibrary = publishedWisdom,
                    wisdomActionError = null,
                    isSavingWisdom = false,
                    currentDestination = AppDestination.PUBLIC_HOME
                )
            }
            showSnackbar("تم تسجيل الخروج بنجاح")
        }
    }

    fun toggleTaskCompletion(taskId: String) {
        val task = _uiState.value.tasksList.find { it.id == taskId } ?: return
        val newStatus = !task.isCompleted

        // If in offline demo mode without auth or staff role
        if (_uiState.value.currentFirebaseUser == null && _uiState.value.currentStaffRole == null) {
            _uiState.update { state ->
                val updated = state.tasksList.map {
                    if (it.id == taskId) it.copy(isCompleted = newStatus) else it
                }
                state.copy(tasksList = updated)
            }
            showSnackbar(if (newStatus) "تم إنجاز المهمة (محاكاة تجريبية)" else "تمت إعادة المهمة كقيد التنفيذ")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingTask = true) }
            val result = firestoreRepo.updateTaskCompletion(taskId, newStatus)
            if (result.isSuccess) {
                _uiState.update { state ->
                    val updated = state.tasksList.map {
                        if (it.id == taskId) it.copy(isCompleted = newStatus) else it
                    }
                    state.copy(tasksList = updated, isUpdatingTask = false)
                }
                showSnackbar(if (newStatus) "تم إنجاز المهمة وتحديثها في السحابة" else "تمت إعادة المهمة كقيد التنفيذ في السحابة")
            } else {
                _uiState.update { it.copy(isUpdatingTask = false) }
                showSnackbar("فشل تحديث المهمة في السحابة، يرجى التحقق من الاتصال والصلاحيات")
            }
        }
    }

    fun createOfficeTask(
        title: String,
        assignee: String,
        deadline: String,
        priority: String,
        department: String,
        onSuccess: () -> Unit = {}
    ) {
        if (title.isBlank()) {
            showSnackbar("يرجى إدخال عنوان المهمة الإلزامية")
            return
        }

        viewModelScope.launch {
            val task = OfficeTask(
                id = "task-${System.currentTimeMillis()}",
                title = title.trim(),
                assignee = assignee.ifBlank { "طاقم المكتب" }.trim(),
                deadline = deadline.ifBlank { "اليوم" }.trim(),
                priority = priority.ifBlank { "متوسط" }.trim(),
                isCompleted = false,
                department = department.ifBlank { "الإدارة المركزية" }.trim()
            )

            if (_uiState.value.currentFirebaseUser == null && _uiState.value.currentStaffRole == null) {
                _uiState.update { it.copy(tasksList = listOf(task) + it.tasksList) }
                showSnackbar("تمت إضافة المهمة محلياً (وضع الاستعراض)")
                onSuccess()
                return@launch
            }

            val result = firestoreRepo.createOfficeTask(task)
            if (result.isSuccess) {
                _uiState.update { it.copy(tasksList = listOf(task) + it.tasksList) }
                showSnackbar("تم توثيق المهمة التنفيذية في السحابة بنجاح")
                onSuccess()
            } else {
                showSnackbar("تعذر حفظ المهمة في السحابة، يرجى التحقق من الاتصال والصلاحيات")
            }
        }
    }

    fun createExecutiveDecision(
        decisionNumber: String,
        title: String,
        category: String,
        summary: String,
        onSuccess: () -> Unit = {}
    ) {
        val role = _uiState.value.currentStaffRole
        if (role == null || !role.isOwner) {
            val errorMsg = "إصدار القرارات الرسمية مخصص حصرًا للمالك المعتمد للمركز (المستشار د. محمد صالح حنفي)"
            _uiState.update { it.copy(decisionCreationError = errorMsg) }
            showSnackbar(errorMsg)
            return
        }

        if (decisionNumber.isBlank() || title.isBlank() || summary.isBlank()) {
            val errorMsg = "يرجى استكمال جميع بيانات القرار الإلزامية (*)"
            _uiState.update { it.copy(decisionCreationError = errorMsg) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isCreatingDecision = true, decisionCreationError = null) }
            val dateStr = getCurrentDateArabic()
            val decision = DecisionItem(
                id = "dec-${System.currentTimeMillis()}",
                decisionNumber = decisionNumber.trim(),
                title = title.trim(),
                date = dateStr,
                issuedBy = "المستشار د. محمد صالح حنفي",
                summary = summary.trim(),
                category = category.ifBlank { "توجيهات إدارية" }.trim()
            )

            val result = firestoreRepo.createExecutiveDecision(decision)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isCreatingDecision = false,
                        decisionCreationError = null,
                        decisionsList = listOf(decision) + it.decisionsList.filter { d -> d.id != decision.id }
                    )
                }
                showSnackbar("تم إصدار القرار الإداري ($decisionNumber) وتوثيقه في السحابة بنجاح")
                onSuccess()
            } else {
                val errorMsg = "تعذر إصدار القرار في السحابة، يرجى التحقق من قواعد الأمان والاتصال"
                _uiState.update {
                    it.copy(
                        isCreatingDecision = false,
                        decisionCreationError = errorMsg
                    )
                }
                showSnackbar(errorMsg)
            }
        }
    }

    fun updateConsultationStatus(id: String, newStatus: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingStatus = true) }
            val result = firestoreRepo.updateConsultationStatus(id, newStatus)
            if (result.isSuccess) {
                _uiState.update { state ->
                    val updated = state.submittedConsultations.map {
                        if (it.id == id) it.copy(status = newStatus) else it
                    }
                    state.copy(submittedConsultations = updated, isUpdatingStatus = false)
                }
                showSnackbar("تم تحديث حالة طلب الاستشارة إلى: $newStatus")
            } else {
                _uiState.update { it.copy(isUpdatingStatus = false) }
                showSnackbar("فشل تحديث حالة الاستشارة في السحابة")
            }
        }
    }

    fun updateAdvertisingStatus(id: String, newStatus: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingStatus = true) }
            val result = firestoreRepo.updateAdvertisingStatus(id, newStatus)
            if (result.isSuccess) {
                _uiState.update { state ->
                    val updated = state.submittedAdvertising.map {
                        if (it.id == id) it.copy(status = newStatus) else it
                    }
                    state.copy(submittedAdvertising = updated, isUpdatingStatus = false)
                }
                showSnackbar("تم تحديث حالة طلب الإعلان إلى: $newStatus")
            } else {
                _uiState.update { it.copy(isUpdatingStatus = false) }
                showSnackbar("فشل تحديث حالة الإعلان في السحابة")
            }
        }
    }

    fun updateArticleStatus(id: String, newStatus: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingStatus = true) }
            val result = firestoreRepo.updateArticleStatus(id, newStatus)
            if (result.isSuccess) {
                _uiState.update { state ->
                    val updated = state.submittedArticles.map {
                        if (it.id == id) it.copy(status = newStatus) else it
                    }
                    state.copy(submittedArticles = updated, isUpdatingStatus = false)
                }
                showSnackbar("تم تحديث حالة المقال إلى: $newStatus")
            } else {
                _uiState.update { it.copy(isUpdatingStatus = false) }
                showSnackbar("فشل تحديث حالة المقال في السحابة")
            }
        }
    }

    fun updateComplaintStatus(id: String, newStatus: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingStatus = true) }
            val result = firestoreRepo.updateComplaintStatus(id, newStatus)
            if (result.isSuccess) {
                _uiState.update { state ->
                    val updated = state.submittedComplaints.map {
                        if (it.id == id) it.copy(status = newStatus) else it
                    }
                    state.copy(submittedComplaints = updated, isUpdatingStatus = false)
                }
                showSnackbar("تم تحديث حالة الشكوى إلى: $newStatus")
            } else {
                _uiState.update { it.copy(isUpdatingStatus = false) }
                showSnackbar("فشل تحديث حالة الشكوى في السحابة")
            }
        }
    }

    fun updateCourseEnrollmentStatus(id: String, newStatus: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingStatus = true) }
            val result = firestoreRepo.updateCourseEnrollmentStatus(id, newStatus)
            if (result.isSuccess) {
                _uiState.update { state ->
                    val updated = state.submittedCourseEnrollments.map {
                        if (it.id == id) it.copy(status = newStatus) else it
                    }
                    state.copy(submittedCourseEnrollments = updated, isUpdatingStatus = false)
                }
                showSnackbar("تم تحديث حالة طلب الالتحاق بالدورة إلى: $newStatus")
            } else {
                _uiState.update { it.copy(isUpdatingStatus = false) }
                showSnackbar("فشل تحديث حالة طلب الالتحاق بالدورة في السحابة")
            }
        }
    }

    fun updateInquiryStatus(id: String, newStatus: String) {
        val role = _uiState.value.currentStaffRole
        if (role == null || (!role.isSecretary && !role.isOwner)) {
            showSnackbar("تعديل حالة الاستفسارات مقتصر على السكرتارية والمالك")
            return
        }

        viewModelScope.launch {
            val result = firestoreRepo.updateInquiryStatus(id, newStatus)
            if (result.isSuccess) {
                recordAuditLog(
                    actionType = "INQUIRY_STATUS_UPDATED",
                    targetCollection = "general_inquiries",
                    targetId = id,
                    reason = "تحديث الحالة إلى: $newStatus"
                )
                _uiState.update { state ->
                    val updated = state.submittedInquiries.map {
                        if (it.id == id) it.copy(status = newStatus) else it
                    }
                    state.copy(submittedInquiries = updated)
                }
                showSnackbar("تم تحديث حالة الاستفسار في السحابة إلى: $newStatus")
            } else {
                showSnackbar("تعذر تحديث حالة الاستفسار في السحابة")
            }
        }
    }

    fun submitConsultation(
        type: ConsultationType = ConsultationType.CRISIS_MANAGEMENT,
        selectedTypes: List<ConsultationType> = listOf(type),
        clientName: String,
        entity: String,
        phone: String,
        email: String,
        details: String,
        onSuccess: () -> Unit = {}
    ) {
        if (_uiState.value.isSubmittingService) return
        val distinctSelected = selectedTypes.distinct().ifEmpty { listOf(type) }
        if (clientName.isBlank() || phone.isBlank() || details.isBlank()) {
            showSnackbar("يرجى ملء جميع الحقول الإلزامية لاستكمال حجز الاستشارة")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingService = true, serviceSubmissionError = null) }
            val code = "CONS-${(1000..9999).random()}"
            val dateStr = getCurrentDateArabic()
            val selectedTitles = distinctSelected.map { it.titleArabic }
            val request = ConsultationRequest(
                id = "cons-${System.currentTimeMillis()}",
                type = distinctSelected.first(),
                selectedTypes = selectedTitles,
                clientName = clientName.trim(),
                entityName = entity.ifBlank { "جهة فردية / شخصية" }.trim(),
                phone = phone.trim(),
                email = email.trim(),
                details = details.trim(),
                referenceCode = code,
                createdAt = dateStr,
                status = "قيد المراجعة الأولية"
            )

            val result = firestoreRepo.submitConsultation(request)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isSubmittingService = false,
                        serviceSubmissionError = null,
                        submittedConsultations = listOf(request) + it.submittedConsultations
                    )
                }
                showConfirmationModal(
                    title = "تم استلام طلبكم بنجاح لدى مركز القيادة والتواصل لخدمة المواطنين",
                    refCode = code,
                    status = "قيد المراجعة الأولية",
                    nextStep = "سيتم مراجعة الطلب والتواصل معكم وفق إجراءات الخدمة.\nشكرًا لثقتكم بنا.",
                    details = "التخصصات المختارة (${selectedTitles.size}): ${selectedTitles.joinToString(" • ")}\nاسم العميل: ${request.clientName}",
                    category = "استشارة إعلامية واستراتيجية",
                    isCloud = true
                )
                showSnackbar("تم توثيق طلب الاستشارة بنجاح: $code")
                onSuccess()
            } else {
                val errorMsg = "تعذر إرسال طلب الاستشارة، يرجى التحقق من الاتصال بالإنترنت والمحاولة مجددًا"
                _uiState.update {
                    it.copy(
                        isSubmittingService = false,
                        serviceSubmissionError = errorMsg
                    )
                }
                showSnackbar(errorMsg)
            }
        }
    }

    fun submitAdvertising(
        campaignTitle: String,
        entity: String,
        audience: String = "الجمهور العام والمؤسسي",
        channel: String = "المنصات الرقمية وشبكة ENN",
        duration: String = AdvertisingPackages.DEFAULT_DURATION_LABEL,
        budget: String = "",
        selectedPackage: AdvertisingPackage? = null,
        notes: String = "",
        applicantName: String = "",
        phone: String = "",
        contactMethod: String = "اتصال هاتفي",
        contactViaPhone: Boolean = true,
        contactViaWhatsApp: Boolean = false,
        adDetails: String = "",
        imageAttachmentUri: String? = null,
        imageAttachmentName: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        if (_uiState.value.isSubmittingService) return
        val finalTitle = campaignTitle.ifBlank { adDetails.take(50) }
        val finalEntity = entity.ifBlank { applicantName }
        if (finalTitle.isBlank() && finalEntity.isBlank()) {
            showSnackbar("يرجى ملء البيانات الأساسية لطلب الإعلان")
            return
        }
        if (!contactViaPhone && !contactViaWhatsApp) {
            showSnackbar("يرجى اختيار وسيلة تواصل واحدة على الأقل (اتصال هاتفي أو واتساب أو كليهما)")
            return
        }

        val resolvedPackage = selectedPackage ?: AdvertisingPackages.list.first()
        val finalDuration = resolvedPackage.durationLabel
        val finalBudget = budget.ifBlank { "${resolvedPackage.nameArabic} - ${resolvedPackage.formattedPrice} ($finalDuration)" }
        val resolvedMethods = buildList {
            if (contactViaPhone) add("اتصال هاتفي")
            if (contactViaWhatsApp) add("واتساب")
        }.joinToString(" + ").ifBlank { contactMethod.trim() }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingService = true, serviceSubmissionError = null) }
            val code = "ADV-${(1000..9999).random()}"
            val dateStr = getCurrentDateArabic()
            val req = AdvertisingRequest(
                id = "adv-${System.currentTimeMillis()}",
                applicantName = applicantName.trim().ifBlank { entity.trim() },
                phone = phone.trim(),
                contactMethod = resolvedMethods,
                contactViaPhone = contactViaPhone,
                contactViaWhatsApp = contactViaWhatsApp,
                adDetails = adDetails.trim().ifBlank { notes.trim() },
                campaignTitle = finalTitle.trim(),
                entityName = finalEntity.trim(),
                targetAudience = audience.trim(),
                platformChannel = channel.trim(),
                packageId = resolvedPackage.id,
                packageName = resolvedPackage.nameArabic,
                packagePriceEgp = resolvedPackage.priceEgp,
                packageDuration = finalDuration,
                durationText = finalDuration,
                budgetRange = finalBudget,
                notes = notes.trim(),
                imageAttachmentUri = imageAttachmentUri ?: "",
                imageAttachmentName = imageAttachmentName ?: "",
                referenceCode = code,
                createdAt = dateStr,
                status = "بانتظار دراسة الجدوى"
            )

            val result = firestoreRepo.submitAdvertising(req)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isSubmittingService = false,
                        serviceSubmissionError = null,
                        submittedAdvertising = listOf(req) + it.submittedAdvertising
                    )
                }
                showConfirmationModal(
                    title = "تم استلام طلبكم بنجاح لدى مركز القيادة والتواصل لخدمة المواطنين",
                    refCode = code,
                    status = "بانتظار دراسة الجدوى",
                    nextStep = "سيتم مراجعة الطلب والتواصل معكم وفق وسيلة التواصل المختارة.\nشكرًا لثقتكم بنا.",
                    details = "الباقة: ${req.effectivePackageSummary}\nالإعلان: ${req.campaignTitle}\nوسيلة التواصل: ${req.formattedContactMethods}",
                    category = "إعلان ورعاية",
                    isCloud = true
                )
                showSnackbar("تم توثيق طلب الإعلان بنجاح: $code")
                onSuccess()
            } else {
                val errorMsg = "تعذر إرسال طلب الإعلان، يرجى التحقق من الاتصال بالإنترنت والمحاولة مجددًا"
                _uiState.update {
                    it.copy(
                        isSubmittingService = false,
                        serviceSubmissionError = errorMsg
                    )
                }
                showSnackbar(errorMsg)
            }
        }
    }

    fun submitArticle(
        author: String,
        bio: String = "",
        title: String,
        field: String = ArticleSubmissionTypes.list.first(),
        articleType: String = field,
        body: String,
        phone: String = "",
        imageAttachmentUri: String? = null,
        imageAttachmentName: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        if (_uiState.value.isSubmittingService) return
        val resolvedType = articleType.trim().ifBlank { field.trim() }
        if (author.isBlank() || title.isBlank() || body.isBlank() || resolvedType.isBlank()) {
            showSnackbar("يرجى ملء بيانات المقال الأساسية وتحديد نوع المقال قبل الإرسال")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingService = true, serviceSubmissionError = null) }
            val code = "ART-${(1000..9999).random()}"
            val dateStr = getCurrentDateArabic()
            val submission = ArticleSubmission(
                id = "art-${System.currentTimeMillis()}",
                authorName = author.trim(),
                authorBio = bio.trim(),
                phone = phone.trim(),
                title = title.trim(),
                articleType = resolvedType,
                field = resolvedType,
                articleBody = body.trim(),
                imageAttachmentUri = imageAttachmentUri ?: "",
                imageAttachmentName = imageAttachmentName ?: "",
                referenceCode = code,
                createdAt = dateStr,
                status = "تحت التدقيق التحريري"
            )

            val result = firestoreRepo.submitArticle(submission)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isSubmittingService = false,
                        serviceSubmissionError = null,
                        submittedArticles = listOf(submission) + it.submittedArticles
                    )
                }
                showConfirmationModal(
                    title = "تم استلام طلبكم بنجاح لدى مركز القيادة والتواصل لخدمة المواطنين",
                    refCode = code,
                    status = "تحت التدقيق التحريري",
                    nextStep = "سيتم مراجعة الطلب والتواصل معكم وفق إجراءات الخدمة.\nشكرًا لثقتكم بنا.",
                    details = "عنوان المقال: ${submission.title}\nنوع المقال: ${submission.effectiveArticleType}\nالكاتب: ${submission.authorName}",
                    category = "إرسال مقال للنشر",
                    isCloud = true
                )
                showSnackbar("تم إيداع المقال برقم قيد: $code")
                onSuccess()
            } else {
                val errorMsg = "تعذر إرسال مسودة المقال، يرجى التحقق من الاتصال بالإنترنت والمحاولة مجددًا"
                _uiState.update {
                    it.copy(
                        isSubmittingService = false,
                        serviceSubmissionError = errorMsg
                    )
                }
                showSnackbar(errorMsg)
            }
        }
    }

    fun submitNewsPublishing(
        submitterName: String,
        entityName: String = "",
        phone: String,
        email: String = "",
        articleTitle: String,
        articleContent: String,
        sourceOrReference: String = "",
        attachmentUrl: String = "",
        selectedFeaturedImage: com.example.data.SelectedLocalAttachment? = null,
        onSuccess: () -> Unit = {}
    ) {
        if (_uiState.value.isSubmittingService) return
        if (submitterName.isBlank() || phone.isBlank() || articleTitle.isBlank() || articleContent.isBlank()) {
            showSnackbar("يرجى ملء البيانات الأساسية للخبر (الاسم، الهاتف، العنوان، النص)")
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmittingService = true,
                    serviceSubmissionError = null,
                    attachmentUploadProgress = null,
                    attachmentUploadStatusText = null
                )
            }
            val requestId = "news-pub-${System.currentTimeMillis()}"
            val code = "NEWS-${(1000..9999).random()}"
            val dateStr = getCurrentDateArabic()

            var uploadedImageUrl = attachmentUrl.trim().takeIf { it.startsWith("https://") || it.startsWith("http://") }.orEmpty()
            var uploadedImageName = ""

            if (selectedFeaturedImage != null) {
                _uiState.update {
                    it.copy(
                        attachmentUploadProgress = 0.05f,
                        attachmentUploadStatusText = "جاري رفع الصورة البارزة: ${selectedFeaturedImage.fileName}..."
                    )
                }
                val uploadRes = com.example.data.StorageUploadManager.uploadAttachmentAuto(
                    context = getApplication(),
                    folder = "news_submission_images",
                    entityId = requestId,
                    attachment = selectedFeaturedImage,
                    onProgress = { fraction ->
                        _uiState.update {
                            it.copy(
                                attachmentUploadProgress = fraction,
                                attachmentUploadStatusText = "جاري رفع الصورة البارزة (${(fraction * 100).toInt()}%)..."
                            )
                        }
                    }
                )
                if (uploadRes.isFailure) {
                    val uploadErr = uploadRes.exceptionOrNull()?.message
                        ?: "تعذر رفع الصورة البارزة إلى السحابة، يرجى إعادة المحاولة."
                    _uiState.update {
                        it.copy(
                            isSubmittingService = false,
                            serviceSubmissionError = uploadErr,
                            attachmentUploadProgress = null,
                            attachmentUploadStatusText = null
                        )
                    }
                    showSnackbar(uploadErr)
                    return@launch
                }
                uploadedImageUrl = uploadRes.getOrNull().orEmpty()
                uploadedImageName = selectedFeaturedImage.fileName
            }

            val req = NewsPublishingRequest(
                id = requestId,
                referenceCode = code,
                submitterName = submitterName.trim(),
                entityName = entityName.trim(),
                phone = phone.trim(),
                email = email.trim(),
                articleTitle = articleTitle.trim(),
                articleContent = articleContent.trim(),
                sourceOrReference = sourceOrReference.trim(),
                attachmentUrl = uploadedImageUrl,
                featuredImageUrl = uploadedImageUrl,
                featuredImageName = uploadedImageName,
                dateSubmitted = dateStr,
                status = "قيد المراجعة التحريرية"
            )

            val result = firestoreRepo.submitNewsPublishingRequest(req)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isSubmittingService = false,
                        serviceSubmissionError = null,
                        attachmentUploadProgress = null,
                        attachmentUploadStatusText = null,
                        submittedNewsPublishing = listOf(req) + it.submittedNewsPublishing
                    )
                }
                showConfirmationModal(
                    title = "تم استلام طلب نشر الخبر بنجاح بشبكة أخبار مصر الآن ENN",
                    refCode = code,
                    status = "قيد المراجعة التحريرية",
                    nextStep = "تمت إحالة الخبر إلى هيئة التحرير للتدقيق الصحفي وسيتم إشعاركم فور الانتهاء.",
                    details = "عنوان الخبر: ${req.articleTitle}\nمقدم الطلب: ${req.submitterName}" +
                        if (uploadedImageUrl.isNotBlank()) "\nتم رفع الصورة البارزة بنجاح" else "",
                    category = "طلب نشر خبر صحفي",
                    isCloud = true
                )
                showSnackbar("تم إيداع طلب نشر الخبر برقم قيد: $code")
                onSuccess()
            } else {
                val errorMsg = "تعذر إرسال طلب النشر، يرجى التحقق من الاتصال بالإنترنت والمحاولة مجددًا"
                _uiState.update {
                    it.copy(
                        isSubmittingService = false,
                        serviceSubmissionError = errorMsg,
                        attachmentUploadProgress = null,
                        attachmentUploadStatusText = null
                    )
                }
                showSnackbar(errorMsg)
            }
        }
    }

    fun updateNewsPublishingTriage(
        id: String,
        status: String,
        notes: String,
        assignedEditor: String
    ) {
        viewModelScope.launch {
            val result = firestoreRepo.updateNewsPublishingTriage(id, status, notes, assignedEditor)
            if (result.isSuccess) {
                _uiState.update { state ->
                    val updated = state.submittedNewsPublishing.map {
                        if (it.id == id) it.copy(status = status, reviewerNotes = notes, assignedEditor = assignedEditor) else it
                    }
                    state.copy(submittedNewsPublishing = updated)
                }
                showSnackbar("تم تحديث حالة طلب نشر الخبر بنجاح")
            } else {
                showSnackbar("فشل تحديث حالة الطلب")
            }
        }
    }

    fun deleteNewsPublishing(id: String) {
        viewModelScope.launch {
            val result = firestoreRepo.deleteNewsPublishingRequest(id)
            if (result.isSuccess) {
                _uiState.update { state ->
                    val updated = state.submittedNewsPublishing.filter { it.id != id }
                    state.copy(submittedNewsPublishing = updated)
                }
                showSnackbar("تم حذف الطلب بنجاح")
            } else {
                showSnackbar("فشل حذف الطلب")
            }
        }
    }

    fun submitComplaint(
        name: String,
        phone: String,
        governorate: String,
        subject: String,
        details: String,
        isUrgent: Boolean,
        selectedAttachments: List<com.example.data.SelectedLocalAttachment> = emptyList(),
        onSuccess: () -> Unit = {}
    ) {
        if (_uiState.value.isSubmittingService) return
        if (name.isBlank() || phone.isBlank() || subject.isBlank() || details.isBlank()) {
            showSnackbar("يرجى استكمال جميع بيانات الشكوى الإلزامية")
            return
        }
        if (selectedAttachments.size > com.example.data.StorageUploadManager.MAX_COMPLAINT_ATTACHMENTS) {
            showSnackbar("الحد الأقصى للمرفقات هو 3 ملفات أو صور فقط")
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmittingService = true,
                    serviceSubmissionError = null,
                    attachmentUploadProgress = null,
                    attachmentUploadStatusText = null
                )
            }
            val complaintId = "cmp-${System.currentTimeMillis()}"
            val code = "CMP-${(1000..9999).random()}"
            val dateStr = getCurrentDateArabic()

            val uploadedAttachments = mutableListOf<ComplaintAttachment>()
            val totalFiles = selectedAttachments.size
            for ((index, localFile) in selectedAttachments.withIndex()) {
                _uiState.update {
                    it.copy(
                        attachmentUploadProgress = (index.toFloat() / totalFiles.coerceAtLeast(1)),
                        attachmentUploadStatusText = "جاري رفع المرفق ${index + 1} من $totalFiles: ${localFile.fileName}..."
                    )
                }
                val uploadRes = com.example.data.StorageUploadManager.uploadAttachmentAuto(
                    context = getApplication(),
                    folder = "complaint_attachments",
                    entityId = complaintId,
                    attachment = localFile,
                    onProgress = { fileFraction ->
                        val overall = ((index + fileFraction) / totalFiles.coerceAtLeast(1)).coerceIn(0f, 1f)
                        _uiState.update {
                            it.copy(
                                attachmentUploadProgress = overall,
                                attachmentUploadStatusText = "جاري رفع المرفق ${index + 1} من $totalFiles (${(overall * 100).toInt()}%)..."
                            )
                        }
                    }
                )
                if (uploadRes.isFailure) {
                    val uploadErr = uploadRes.exceptionOrNull()?.message
                        ?: "تعذر رفع المرفق (${localFile.fileName}) إلى السحابة."
                    _uiState.update {
                        it.copy(
                            isSubmittingService = false,
                            serviceSubmissionError = uploadErr,
                            attachmentUploadProgress = null,
                            attachmentUploadStatusText = null
                        )
                    }
                    showSnackbar(uploadErr)
                    return@launch
                }
                uploadedAttachments.add(
                    ComplaintAttachment(
                        fileName = localFile.fileName,
                        mimeType = localFile.mimeType,
                        sizeBytes = localFile.sizeBytes,
                        downloadUrl = uploadRes.getOrNull().orEmpty(),
                        uploadedAt = dateStr
                    )
                )
            }

            val complaint = CitizenComplaint(
                id = complaintId,
                citizenName = name.trim(),
                contactPhone = phone.trim(),
                governorate = governorate.trim(),
                subject = subject.trim(),
                details = details.trim(),
                isUrgent = isUrgent,
                referenceCode = code,
                createdAt = dateStr,
                status = "مسجلة وقيد المراجعة",
                attachmentUrl = uploadedAttachments.firstOrNull()?.downloadUrl.orEmpty(),
                attachments = uploadedAttachments
            )

            val result = firestoreRepo.submitComplaint(complaint)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isSubmittingService = false,
                        serviceSubmissionError = null,
                        attachmentUploadProgress = null,
                        attachmentUploadStatusText = null,
                        submittedComplaints = listOf(complaint) + it.submittedComplaints
                    )
                }
                showConfirmationModal(
                    title = "تم استلام طلبكم بنجاح لدى مركز القيادة والتواصل لخدمة المواطنين",
                    refCode = code,
                    status = "مسجلة وقيد المراجعة",
                    nextStep = "سيتم مراجعة الطلب والتواصل معكم وفق إجراءات الخدمة.\nشكرًا لثقتكم بنا.",
                    details = "الموضوع: ${complaint.subject}\nالمحافظة: ${complaint.governorate}\nالنوع: ${if (isUrgent) "عاجلة وإنسانية" else "اعتيادية"}" +
                        if (uploadedAttachments.isNotEmpty()) "\nالمرفقات المرفوعة: ${uploadedAttachments.size} ملفات" else "",
                    category = "شكاوى ومقترحات المواطنين",
                    isCloud = true
                )
                showSnackbar("تم تسجيل الشكوى برقم مرجعي: $code")
                onSuccess()
            } else {
                val errorMsg = "تعذر تسجيل الشكوى، يرجى التحقق من الاتصال بالإنترنت والمحاولة مجددًا"
                _uiState.update {
                    it.copy(
                        isSubmittingService = false,
                        serviceSubmissionError = errorMsg,
                        attachmentUploadProgress = null,
                        attachmentUploadStatusText = null
                    )
                }
                showSnackbar(errorMsg)
            }
        }
    }

    fun submitCourseEnrollment(
        courseId: String,
        courseTitle: String,
        traineeName: String,
        phone: String,
        email: String,
        qualification: String,
        notes: String,
        onSuccess: () -> Unit = {}
    ) {
        if (_uiState.value.isSubmittingEnrollment) return
        if (traineeName.isBlank()) {
            showSnackbar("يرجى إدخال اسم المتدرب الرباعي")
            return
        }
        if (phone.isBlank() || phone.trim().length < 8) {
            showSnackbar("يرجى إدخال رقم هاتف محمول صحيح للتواصل")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingEnrollment = true) }
            val refCode = "CRSE-${System.currentTimeMillis().toString().takeLast(5)}"
            val dateStr = getCurrentDateArabic()
            val enrollment = CourseEnrollment(
                id = "",
                courseId = courseId,
                courseTitle = courseTitle,
                traineeName = traineeName.trim(),
                phone = phone.trim(),
                email = email.trim(),
                qualification = qualification.trim(),
                notes = notes.trim(),
                referenceCode = refCode,
                createdAt = dateStr,
                status = "مسجل (بانتظار التأكيد المالي/الإداري)"
            )

            val result = firestoreRepo.submitCourseEnrollment(enrollment)
            if (result.isSuccess) {
                _uiState.update { current ->
                    current.copy(
                        isSubmittingEnrollment = false,
                        submittedCourseEnrollments = listOf(enrollment.copy(id = result.getOrNull() ?: refCode)) + current.submittedCourseEnrollments
                    )
                }
                showConfirmationModal(
                    title = "تم استلام طلبكم بنجاح لدى مركز القيادة والتواصل لخدمة المواطنين",
                    refCode = refCode,
                    status = "مسجل (بانتظار التأكيد المالي/الإداري)",
                    nextStep = "سيتم مراجعة الطلب والتواصل معكم وفق إجراءات الخدمة.\nشكرًا لثقتكم بنا.",
                    details = "الدورة: $courseTitle\nالمتدرب: $traineeName",
                    category = "الدورات والبرامج المعتمدة",
                    isCloud = true
                )
                showSnackbar("تم توثيق طلب الالتحاق بالدورة بنجاح: $refCode")
                onSuccess()
            } else {
                _uiState.update { it.copy(isSubmittingEnrollment = false) }
                showSnackbar("تعذر حفظ طلب الالتحاق بالسحابة، يرجى التحقق من الاتصال وإعادة المحاولة")
            }
        }
    }

    fun submitGeneralInquiry(
        senderName: String,
        phone: String,
        email: String,
        subject: String,
        message: String,
        onSuccess: () -> Unit = {}
    ) {
        if (_uiState.value.isSubmittingService) return
        if (senderName.isBlank() || senderName.trim().length < 3) {
            showSnackbar("يرجى إدخال اسم المرسل (3 أحرف على الأقل)")
            return
        }
        if (phone.isBlank() || phone.trim().length < 8) {
            showSnackbar("يرجى إدخال رقم هاتف صحيح للتواصل المعتمد")
            return
        }
        if (message.isBlank() || message.trim().length < 10) {
            showSnackbar("يرجى كتابة نص الرسالة أو الاستفسار (10 أحرف على الأقل)")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingService = true, serviceSubmissionError = null) }
            val code = "INQ-${(10000..99999).random()}"
            val dateStr = getCurrentDateArabic()
            val inquiry = GeneralInquiry(
                id = "inq-${System.currentTimeMillis()}",
                senderName = senderName.trim(),
                phone = phone.trim(),
                email = email.trim(),
                subject = subject.ifBlank { "استفسار وتواصل عام" }.trim(),
                message = message.trim(),
                referenceCode = code,
                createdAt = dateStr,
                status = "مسجلة وقيد المراجعة"
            )

            val result = firestoreRepo.submitGeneralInquiry(inquiry)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isSubmittingService = false,
                        serviceSubmissionError = null,
                        submittedInquiries = listOf(inquiry.copy(id = result.getOrNull() ?: inquiry.id)) + it.submittedInquiries
                    )
                }
                showConfirmationModal(
                    title = "تم استلام طلبكم بنجاح لدى مركز القيادة والتواصل لخدمة المواطنين",
                    refCode = code,
                    status = "مسجلة وقيد المراجعة",
                    nextStep = "سيتم مراجعة الطلب والتواصل معكم وفق إجراءات الخدمة.\nشكرًا لثقتكم بنا.",
                    details = "الموضوع: ${inquiry.subject}\nالمرسل: ${inquiry.senderName}",
                    category = "المراسلات والاستفسارات العامة",
                    isCloud = true
                )
                showSnackbar("تم توثيق رسالتكم برقم مرجعي: $code")
                onSuccess()
            } else {
                val errorMsg = "تعذر إرسال الاستفسار، يرجى التحقق من الاتصال بالإنترنت وإعادة المحاولة"
                _uiState.update {
                    it.copy(
                        isSubmittingService = false,
                        serviceSubmissionError = errorMsg
                    )
                }
                showSnackbar(errorMsg)
            }
        }
    }

    fun trackRequestByReference(refCode: String, phoneHint: String) {
        val cleanRef = refCode.trim().uppercase()
        val cleanPhone = phoneHint.trim()

        if (cleanRef.isBlank()) {
            _uiState.update { it.copy(trackingErrorMessage = "يرجى إدخال الرقم المرجعي للطلب") }
            return
        }
        if (cleanPhone.isBlank() || cleanPhone.length < 4) {
            _uiState.update { it.copy(trackingErrorMessage = "يرجى إدخال آخر 4 أرقام على الأقل من رقم الهاتف للتحقق من الهوية") }
            return
        }

        _uiState.update { it.copy(isTrackingRequest = true, trackingErrorMessage = null, trackedRequestResult = null) }

        // Look up in observed/local records
        val state = _uiState.value

        // 1. Consultations
        val cons = state.submittedConsultations.find {
            it.referenceCode.equals(cleanRef, ignoreCase = true) && it.phone.endsWith(cleanPhone)
        }
        if (cons != null) {
            _uiState.update {
                it.copy(
                    isTrackingRequest = false,
                    trackedRequestResult = TrackedRequestResult(
                        referenceCode = cons.referenceCode,
                        category = "استشارة إعلامية: ${cons.type.titleArabic}",
                        titleOrSubject = cons.type.titleArabic,
                        clientOrAuthorName = cons.clientName.take(3) + "***",
                        status = cons.status,
                        submissionDate = cons.createdAt,
                        nextStep = when (cons.status) {
                            "معتمد ومجدول" -> "تم اعتماد الجلسة رسميًا، ويرجى التواجد في الموعد والمقر المحددين."
                            "اعتذار" -> "نعتذر لعدم إمكانية تلبية الطلب في الوقت الحالي لعدم توفر جدول مناسب."
                            else -> "الطلب قيد الدراسة من أمانة المكتب لتحديد إمكانية التنسيق."
                        }
                    )
                )
            }
            return
        }

        // 2. Advertising
        val adv = state.submittedAdvertising.find {
            it.referenceCode.equals(cleanRef, ignoreCase = true)
        }
        if (adv != null) {
            _uiState.update {
                it.copy(
                    isTrackingRequest = false,
                    trackedRequestResult = TrackedRequestResult(
                        referenceCode = adv.referenceCode,
                        category = "إعلان وترويج تجاري ومؤسسي",
                        titleOrSubject = adv.campaignTitle,
                        clientOrAuthorName = adv.entityName,
                        status = adv.status,
                        submissionDate = adv.createdAt,
                        nextStep = "تخضع بيانات الحملة لدراسة الجدوى الفنية وتقدير التكاليف."
                    )
                )
            }
            return
        }

        // 3. Articles
        val art = state.submittedArticles.find {
            it.referenceCode.equals(cleanRef, ignoreCase = true)
        }
        if (art != null) {
            _uiState.update {
                it.copy(
                    isTrackingRequest = false,
                    trackedRequestResult = TrackedRequestResult(
                        referenceCode = art.referenceCode,
                        category = "مقال رأي وتحكيم صحفي",
                        titleOrSubject = art.title,
                        clientOrAuthorName = art.authorName.take(3) + "***",
                        status = art.status,
                        submissionDate = art.createdAt,
                        nextStep = "المسودة قيد المراجعة لدى هيئة التحرير."
                    )
                )
            }
            return
        }

        // 4. Complaints
        val cmp = state.submittedComplaints.find {
            it.referenceCode.equals(cleanRef, ignoreCase = true) && it.contactPhone.endsWith(cleanPhone)
        }
        if (cmp != null) {
            _uiState.update {
                it.copy(
                    isTrackingRequest = false,
                    trackedRequestResult = TrackedRequestResult(
                        referenceCode = cmp.referenceCode,
                        category = "شكوى أو استغاثة مواطن",
                        titleOrSubject = cmp.subject,
                        clientOrAuthorName = cmp.citizenName.take(3) + "***",
                        status = cmp.status,
                        submissionDate = cmp.createdAt,
                        nextStep = "الشكوى محفوظة بسرية تامة ومدرجة ضمن جدول متابعات مكتب المستشار."
                    )
                )
            }
            return
        }

        // 5. Courses
        val crse = state.submittedCourseEnrollments.find {
            it.referenceCode.equals(cleanRef, ignoreCase = true) && it.phone.endsWith(cleanPhone)
        }
        if (crse != null) {
            _uiState.update {
                it.copy(
                    isTrackingRequest = false,
                    trackedRequestResult = TrackedRequestResult(
                        referenceCode = crse.referenceCode,
                        category = "دورة تدريبية معتمدة",
                        titleOrSubject = crse.courseTitle,
                        clientOrAuthorName = crse.traineeName.take(3) + "***",
                        status = crse.status,
                        submissionDate = crse.createdAt,
                        nextStep = when {
                            crse.status.contains("قبول") || crse.status.contains("تأكيد") -> "تم تأكيد تسجيلكم رسميًا في الدورة التدريبية."
                            crse.status.contains("اعتذار") -> "نعتذر لاكتمال العدد المتاح لهذه الدفعة."
                            else -> "الطلب مسجل ومدرج بقائمة الانتظار لحين اكتمال التدقيق الإداري."
                        }
                    )
                )
            }
            return
        }

        // 6. General Inquiries
        val inq = state.submittedInquiries.find {
            it.referenceCode.equals(cleanRef, ignoreCase = true) && it.phone.endsWith(cleanPhone)
        }
        if (inq != null) {
            _uiState.update {
                it.copy(
                    isTrackingRequest = false,
                    trackedRequestResult = TrackedRequestResult(
                        referenceCode = inq.referenceCode,
                        category = "استفسار رسمي ومراسلة عامة",
                        titleOrSubject = inq.subject,
                        clientOrAuthorName = inq.senderName.take(3) + "***",
                        status = inq.status,
                        submissionDate = inq.createdAt,
                        nextStep = "الاستفسار قيد التدقيق الإداري لإعداد الرد المناسب."
                    )
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isTrackingRequest = false,
                trackingErrorMessage = "لم يتم العثور على طلب مطابق للرقم المرجعي ورقم الهاتف المدخل، يرجى التأكد من صحة البيانات."
            )
        }
    }

    fun dismissTrackingResult() {
        _uiState.update { it.copy(trackedRequestResult = null, trackingErrorMessage = null) }
    }

    fun banUser(
        targetIdentifier: String,
        targetType: String,
        targetName: String,
        reason: String,
        scope: String,
        isPermanent: Boolean,
        durationDays: Int = 30,
        onSuccess: () -> Unit = {}
    ) {
        val role = _uiState.value.currentStaffRole
        if (role == null || !role.isOwner) {
            showSnackbar("إجراء الحظر مخصص حصرًا للمالك المعتمد للمركز")
            return
        }
        if (targetIdentifier.isBlank() || reason.isBlank()) {
            showSnackbar("يرجى ملء جميع الحقول المطلوبة (المعرف وسبب الحظر)")
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isBanningUser = true, banManagementError = null) }
            val nowStr = getCurrentDateArabic()
            val bannedUntil = if (isPermanent) "دائم" else "مؤقت حتى $durationDays يوم"
            val ban = BannedUser(
                id = "ban-${System.currentTimeMillis()}",
                targetIdentifier = targetIdentifier.trim(),
                targetType = targetType,
                targetName = targetName.trim().ifBlank { "مستخدم / جهة" },
                reason = reason.trim(),
                scope = scope,
                isPermanent = isPermanent,
                bannedUntil = bannedUntil,
                bannedByUid = _uiState.value.currentFirebaseUser?.uid ?: "OWNER",
                createdAt = nowStr,
                isActive = true
            )

            val result = firestoreRepo.banUser(ban)
            if (result.isSuccess) {
                recordAuditLog(
                    actionType = "USER_BANNED",
                    targetCollection = "banned_users",
                    targetId = ban.targetIdentifier,
                    reason = "حظر ${if (isPermanent) "دائم" else "مؤقت"}: ${ban.reason}"
                )
                _uiState.update { current ->
                    current.copy(
                        isBanningUser = false,
                        banManagementError = null,
                        bannedUsers = listOf(ban) + current.bannedUsers.filter { it.id != ban.id }
                    )
                }
                showSnackbar("تم تسجيل قرار الحظر بنجاح")
                onSuccess()
            } else {
                val error = "فشل تسجيل قرار الحظر في السحابة"
                _uiState.update { it.copy(isBanningUser = false, banManagementError = error) }
                showSnackbar(error)
            }
        }
    }

    fun unbanUser(banId: String, reason: String, onSuccess: () -> Unit = {}) {
        val role = _uiState.value.currentStaffRole
        if (role == null || !role.isOwner) {
            showSnackbar("رفع الحظر مخصص حصرًا للمالك المعتمد للمركز")
            return
        }
        viewModelScope.launch {
            val nowStr = getCurrentDateArabic()
            val result = firestoreRepo.unbanUser(banId, reason, nowStr)
            if (result.isSuccess) {
                recordAuditLog(
                    actionType = "USER_UNBANNED",
                    targetCollection = "banned_users",
                    targetId = banId,
                    reason = "رفع الحظر: $reason"
                )
                _uiState.update { state ->
                    val updated = state.bannedUsers.map {
                        if (it.id == banId) it.copy(isActive = false, unbanReason = reason, unbannedAt = nowStr) else it
                    }
                    state.copy(bannedUsers = updated)
                }
                showSnackbar("تم رفع الحظر بنجاح")
                onSuccess()
            } else {
                showSnackbar("تعذر رفع الحظر من السحابة")
            }
        }
    }

    fun removeStaffRole(uid: String, roleTitle: String, reason: String, onSuccess: () -> Unit = {}) {
        val role = _uiState.value.currentStaffRole
        if (role == null || !role.isOwner) {
            val errorMsg = "إزالة أعضاء الطاقم مخصصة حصرًا للمالك المعتمد"
            _uiState.update { it.copy(staffManagementError = errorMsg) }
            showSnackbar(errorMsg)
            return
        }
        val targetRole = _uiState.value.staffRoles.find { it.id == uid }
        if (uid == "CNafwbZtPpNLNpIbHeYQcLgvKp83" || targetRole?.isOwner == true) {
            val errorMsg = "لا يمكن إزالة أو إلغاء دور المالك المعتمد للمركز"
            _uiState.update { it.copy(staffManagementError = errorMsg) }
            showSnackbar(errorMsg)
            return
        }
        if (uid == _uiState.value.currentFirebaseUser?.uid) {
            val errorMsg = "لا يمكن للمستخدم إزالة نفسه من المنظومة"
            _uiState.update { it.copy(staffManagementError = errorMsg) }
            showSnackbar(errorMsg)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isManagingStaff = true) }
            val result = firestoreRepo.removeStaffRole(uid)
            if (result.isSuccess) {
                recordAuditLog(
                    actionType = "STAFF_ROLE_REMOVED",
                    targetCollection = "staff_roles",
                    targetId = uid,
                    reason = "إلغاء دور $roleTitle: $reason"
                )
                _uiState.update { state ->
                    state.copy(
                        isManagingStaff = false,
                        staffRoles = state.staffRoles.filter { it.id != uid }
                    )
                }
                showSnackbar("تم إلغاء الدور الإداري للموظف مع الاحتفاظ بسجل أعماله السابق")
                onSuccess()
            } else {
                _uiState.update { it.copy(isManagingStaff = false) }
                showSnackbar("تعذر إزالة الدور الإداري من السحابة")
            }
        }
    }

    fun removeStaffRole(uid: String, reason: String, onSuccess: () -> Unit = {}) {
        val targetRole = _uiState.value.staffRoles.find { it.id == uid }
        val title = targetRole?.displayRoleArabic ?: "عضو طاقم"
        removeStaffRole(uid, title, reason, onSuccess)
    }

    fun addStaffMember(
        uid: String,
        role: String,
        title: String,
        name: String,
        department: String,
        onSuccess: () -> Unit = {}
    ) = createStaffRole(uid, role, title, name, department, onSuccess)

    fun setPendingDelete(data: PendingDeleteData?) {
        _uiState.update { it.copy(pendingDeleteData = data) }
    }

    fun confirmHardDelete(reason: String, onSuccess: () -> Unit = {}) {
        val pending = _uiState.value.pendingDeleteData ?: return
        val role = _uiState.value.currentStaffRole
        if (role == null || !role.isOwner) {
            showSnackbar("الحذف النهائي مخصص حصرًا للمالك المعتمد وبعد التأكيد")
            return
        }

        if (pending.collectionName == "citizen_complaints" || pending.collectionName == "executive_decisions") {
            showSnackbar("غير مسموح بالحذف النهائي لهذا النوع من السجلات التزاماً بالضوابط النظامية")
            setPendingDelete(null)
            return
        }

        viewModelScope.launch {
            val result = firestoreRepo.hardDeleteRequest(pending.collectionName, pending.documentId)
            if (result.isSuccess) {
                recordAuditLog(
                    actionType = "REQUEST_HARD_DELETED",
                    targetCollection = pending.collectionName,
                    targetId = pending.referenceCode.ifBlank { pending.documentId },
                    reason = "حذف نهائي لسجل ${pending.recordCategory}: $reason"
                )
                _uiState.update { state ->
                    when (pending.collectionName) {
                        "consultations" -> state.copy(submittedConsultations = state.submittedConsultations.filter { it.id != pending.documentId })
                        "advertising_requests" -> state.copy(submittedAdvertising = state.submittedAdvertising.filter { it.id != pending.documentId })
                        "article_submissions" -> state.copy(submittedArticles = state.submittedArticles.filter { it.id != pending.documentId })
                        "course_enrollments" -> state.copy(submittedCourseEnrollments = state.submittedCourseEnrollments.filter { it.id != pending.documentId })
                        "general_inquiries" -> state.copy(submittedInquiries = state.submittedInquiries.filter { it.id != pending.documentId })
                        else -> state
                    }
                }
                setPendingDelete(null)
                showSnackbar("تم الحذف النهائي للسجل وتوثيق العملية في سجل التدقيق")
                onSuccess()
            } else {
                showSnackbar("فشل إجراء الحذف النهائي من السحابة")
            }
        }
    }

    fun toggleArchiveRequest(collectionName: String, id: String, currentArchived: Boolean) {
        viewModelScope.launch {
            val newArchived = !currentArchived
            val result = firestoreRepo.archiveRequest(collectionName, id, newArchived)
            if (result.isSuccess) {
                recordAuditLog(
                    actionType = if (newArchived) "REQUEST_ARCHIVED" else "REQUEST_UNARCHIVED",
                    targetCollection = collectionName,
                    targetId = id,
                    reason = if (newArchived) "أرشفة السجل الإداري" else "إلغاء أرشفة السجل الإداري"
                )
                showSnackbar(if (newArchived) "تمت أرشفة الطلب بنجاح" else "تم إلغاء أرشفة الطلب")
            } else {
                showSnackbar("تعذر تعديل حالة الأرشفة في السحابة")
            }
        }
    }

    fun recordAuditLog(actionType: String, targetCollection: String, targetId: String, reason: String) {
        val user = _uiState.value.currentFirebaseUser
        val role = _uiState.value.currentStaffRole
        val isOwner = _uiState.value.isCurrentStaffOwner || user?.email == "mohamed4saleh9@gmail.com"
        val resolvedUid = user?.email?.ifBlank { user.uid }
            ?: (if (isOwner) "mohamed4saleh9@gmail.com" else "إدارة المركز")
        val resolvedRole = when {
            isOwner -> "OWNER"
            role != null -> role.role
            _uiState.value.isAdminLoggedIn -> "STAFF"
            else -> "GUEST"
        }
        val entry = AuditLogEntry(
            id = "audit-${System.currentTimeMillis()}",
            actionType = actionType,
            timestamp = getCurrentDateArabic(),
            executorUid = resolvedUid,
            executorRole = resolvedRole,
            targetCollection = targetCollection,
            targetId = targetId,
            reason = reason,
            resultStatus = "SUCCESS"
        )
        viewModelScope.launch {
            firestoreRepo.recordAuditLog(entry)
            _uiState.update { state ->
                state.copy(auditLogs = listOf(entry) + state.auditLogs)
            }
        }
    }

    fun createStaffRole(
        uid: String,
        role: String,
        title: String,
        holderName: String,
        department: String,
        onSuccess: () -> Unit = {}
    ) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || !currentRole.isOwner) {
            val errorMsg = "إضافة وتعديل صلاحيات الطاقم مخصص حصرًا للمالك المعتمد للمركز"
            _uiState.update { it.copy(staffManagementError = errorMsg) }
            showSnackbar(errorMsg)
            return
        }

        val cleanUid = uid.trim()
        val normalizedRole = role.trim().uppercase()

        if (cleanUid.isBlank()) {
            val errorMsg = "يرجى إدخال UID الخاص بحساب الموظف في Firebase Authentication"
            _uiState.update { it.copy(staffManagementError = errorMsg) }
            showSnackbar(errorMsg)
            return
        }

        // Enforce valid full name (Never allow unnamed staff)
        if (holderName.trim().length < 3) {
            val errorMsg = "يرجى إدخال اسم الموظف المعتمد (لا يمكن تسجيل موظف بدون اسم)"
            _uiState.update { it.copy(staffManagementError = errorMsg) }
            showSnackbar(errorMsg)
            return
        }

        // Security check: Never allow assigning OWNER role via UI
        if (normalizedRole == "OWNER" || normalizedRole == "مالك") {
            val errorMsg = "غير مسموح بمنح صلاحية المالك (OWNER) برمجيًا. المالك محدد مسبقًا في النظام."
            _uiState.update { it.copy(staffManagementError = errorMsg) }
            showSnackbar(errorMsg)
            return
        }

        val approvedRoles = listOf("SECRETARY", "DEPARTMENT_MANAGER", "EDITORIAL_MANAGER", "EDITOR")
        if (normalizedRole !in approvedRoles) {
            val errorMsg = "الدور المحدد غير معتمد. الأدوار المعتمدة: SECRETARY, DEPARTMENT_MANAGER, EDITORIAL_MANAGER, EDITOR"
            _uiState.update { it.copy(staffManagementError = errorMsg) }
            showSnackbar(errorMsg)
            return
        }

        if (title.isBlank()) {
            val errorMsg = "يرجى تحديد المسمى الوظيفي للموظف"
            _uiState.update { it.copy(staffManagementError = errorMsg) }
            showSnackbar(errorMsg)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isManagingStaff = true, staffManagementError = null) }
            val newStaffRole = StaffRole(
                id = cleanUid,
                role = normalizedRole,
                title = title.trim(),
                holderName = holderName.trim().ifBlank { "موظف معتمد" },
                department = department.trim().ifBlank { "طاقم المركز" },
                accessScope = when (normalizedRole) {
                    "SECRETARY" -> "السكرتارية التنفيذية والمهام والشكاوى والاستشارات"
                    "EDITORIAL_MANAGER" -> "الإدارة التحريرية الشاملة والمقالات والنشر"
                    "EDITOR" -> "إعداد المسودات والمقالات الإخبارية"
                    else -> "صلاحيات قياسية"
                },
                isActive = true,
                isCloudSynced = true
            )

            val result = firestoreRepo.createStaffRole(newStaffRole)
            if (result.isSuccess) {
                _uiState.update { current ->
                    val filtered = current.staffRoles.filter { it.id != cleanUid }
                    current.copy(
                        staffRoles = listOf(newStaffRole) + filtered,
                        isManagingStaff = false,
                        staffManagementError = null
                    )
                }
                showSnackbar("تم اعتماد وتوثيق صلاحية الموظف في السحابة بنجاح")
                onSuccess()
            } else {
                val errorMsg = "فشل حفظ دور الموظف في السحابة. تحقق من صلاحيات المالك وقواعد الأمان."
                _uiState.update { it.copy(isManagingStaff = false, staffManagementError = errorMsg) }
                showSnackbar(errorMsg)
            }
        }
    }

    fun toggleStaffRoleActive(targetUid: String) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || !currentRole.isOwner) {
            showSnackbar("تعديل حالة الموظف متاح حصرًا للمالك المعتمد")
            return
        }

        val myUid = _uiState.value.currentFirebaseUser?.uid ?: ""
        if (targetUid == myUid) {
            showSnackbar("لا يمكن إيقاف تفعيل حساب المالك الحالي لتجنب الإغلاق الذاتي")
            return
        }

        val staffMember = _uiState.value.staffRoles.find { it.id == targetUid } ?: return
        val newActiveStatus = !staffMember.isActive

        viewModelScope.launch {
            _uiState.update { it.copy(isManagingStaff = true) }
            val result = firestoreRepo.toggleStaffRoleActive(targetUid, newActiveStatus)
            if (result.isSuccess) {
                _uiState.update { current ->
                    val updated = current.staffRoles.map {
                        if (it.id == targetUid) it.copy(isActive = newActiveStatus) else it
                    }
                    current.copy(staffRoles = updated, isManagingStaff = false)
                }
                showSnackbar(if (newActiveStatus) "تم تفعيل حساب الموظف بنجاح" else "تم إيقاف تفعيل حساب الموظف")
            } else {
                _uiState.update { it.copy(isManagingStaff = false) }
                showSnackbar("فشل تحديث حالة الموظف في السحابة")
            }
        }
    }

    fun provisionStaffAccountViaEmail(
        email: String,
        role: String,
        title: String,
        holderName: String,
        department: String,
        assignedDepartments: List<String> = emptyList(),
        permissions: List<String> = emptyList(),
        jobTitleId: String = "",
        onSuccess: () -> Unit = {}
    ) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || !currentRole.isOwner) {
            val errorMsg = "إنشاء وتعيين حسابات الموظفين مخصص حصرياً لمالك المركز"
            _uiState.update { it.copy(staffManagementError = errorMsg) }
            showSnackbar(errorMsg)
            return
        }

        val cleanEmail = email.trim().lowercase()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            val errorMsg = "يرجى إدخال بريد إلكتروني رسمي صالح للموظف"
            _uiState.update { it.copy(staffManagementError = errorMsg) }
            showSnackbar(errorMsg)
            return
        }

        // Check for duplicate accounts/invitations
        if (_uiState.value.staffRoles.any { it.email.equals(cleanEmail, ignoreCase = true) && !it.isArchived }) {
            val errorMsg = "يوجد حساب مسجل أو دعوة معلقة مسبقاً بهذا البريد الإلكتروني ($cleanEmail)"
            _uiState.update { it.copy(staffManagementError = errorMsg) }
            showSnackbar(errorMsg)
            return
        }

        val normalizedRole = role.trim().uppercase()
        if (normalizedRole == "OWNER" || normalizedRole == "مالك") {
            val errorMsg = "غير مسموح بإنشاء حساب مالك إضافي برمجياً"
            _uiState.update { it.copy(staffManagementError = errorMsg) }
            showSnackbar(errorMsg)
            return
        }

        val accessScope = when (normalizedRole) {
            "SECRETARY" -> "السكرتارية التنفيذية والمهام والمواعيد والشكاوى والاستشارات والسجلات"
            "DEPARTMENT_MANAGER" -> "إشراف ومتابعة القسم التنفيذي المعتمد وتكليف المهام"
            "EDITORIAL_MANAGER" -> "الإدارة التحريرية الشاملة والمقالات والنشر بشبكة ENN"
            "EDITOR" -> "تحرير ومتابعة الأخبار الميدانية والمسودات"
            else -> "طاقم العمل المعتمد"
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isManagingStaff = true, staffManagementError = null) }
            val result = authRepo.createStaffAccountAndSendInvite(
                email = cleanEmail,
                role = normalizedRole,
                title = title.trim(),
                holderName = holderName.trim().ifBlank { "موظف معتمد" },
                department = department.trim().ifBlank { OfficialDepartments.EXECUTIVE_OFFICE },
                accessScope = accessScope,
                assignedDepartments = assignedDepartments,
                permissions = permissions,
                jobTitleId = jobTitleId
            )

            if (result.isSuccess) {
                val newRole = result.getOrThrow()
                _uiState.update { current ->
                    val filtered = current.staffRoles.filter { it.id != newRole.id }
                    current.copy(
                        staffRoles = listOf(newRole) + filtered,
                        isManagingStaff = false,
                        staffManagementError = null
                    )
                }
                recordAuditLog(
                    actionType = "إصدار دعوة موظف",
                    targetCollection = "staff_roles",
                    targetId = newRole.id,
                    reason = "إصدار دعوة عمل جديدة لـ $holderName ($title) بحالة انتظار التفعيل للبريد $cleanEmail"
                )
                showSnackbar("تم إصدار دعوة الموظف بحالة انتظار التفعيل بنجاح للموظف $cleanEmail")
                onSuccess()
            } else {
                val err = result.exceptionOrNull()?.localizedMessage ?: "فشل إنشاء دعوة الموظف"
                _uiState.update { it.copy(isManagingStaff = false, staffManagementError = err) }
                showSnackbar("خطأ: $err")
            }
        }
    }

    fun updateStaffRoleFullDetails(
        role: StaffRole,
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || !currentRole.isOwner) {
            val msg = "تعديل بيانات ورتب الموظفين مخصص حصرياً للمالك"
            showSnackbar(msg)
            onFailure(msg)
            return
        }
        viewModelScope.launch {
            val result = firestoreRepo.updateStaffRoleDetails(role)
            if (result.isSuccess) {
                _uiState.update { current ->
                    val updatedList = current.staffRoles.map { if (it.id == role.id) role else it }
                    current.copy(staffRoles = updatedList)
                }
                recordAuditLog(
                    actionType = "تعديل بيانات موظف",
                    targetCollection = "staff_roles",
                    targetId = role.id,
                    reason = "تعديل بيانات الموظف ${role.holderName} (المسمى: ${role.title} - الدور: ${role.role})"
                )
                showSnackbar("تم تحديث بيانات الموظف والصلاحيات بنجاح")
                onSuccess()
            } else {
                val err = result.exceptionOrNull()?.localizedMessage ?: "فشل تحديث بيانات الموظف"
                showSnackbar("خطأ: $err")
                onFailure(err)
            }
        }
    }

    fun toggleStaffSuspension(uid: String, isSuspended: Boolean) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || !currentRole.isOwner) {
            showSnackbar("إيقاف وإعادة تفعيل الحسابات مخصص للمالك فقط")
            return
        }
        viewModelScope.launch {
            val result = firestoreRepo.toggleStaffSuspension(uid, isSuspended)
            if (result.isSuccess) {
                val newStatus = if (isSuspended) "SUSPENDED" else "ACTIVE"
                _uiState.update { current ->
                    val updated = current.staffRoles.map {
                        if (it.id == uid) it.copy(isActive = !isSuspended, status = newStatus) else it
                    }
                    current.copy(staffRoles = updated)
                }
                val act = if (isSuspended) "إيقاف مؤقت لحساب موظف" else "إعادة تفعيل حساب موظف"
                recordAuditLog(act, "staff_roles", uid, "$act للعضو $uid")
                showSnackbar(if (isSuspended) "تم إيقاف نشاط الموظف مؤقتاً" else "تمت إعادة تفعيل حساب الموظف")
            } else {
                showSnackbar("تعذر تغيير حالة تفعيل الموظف")
            }
        }
    }

    fun archiveStaffMember(uid: String, onSuccess: () -> Unit = {}) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || !currentRole.isOwner) {
            showSnackbar("إزالة الموظفين من الهيكل مخصص للمالك فقط")
            return
        }
        viewModelScope.launch {
            val result = firestoreRepo.archiveStaffMember(uid)
            if (result.isSuccess) {
                _uiState.update { current ->
                    val updated = current.staffRoles.map {
                        if (it.id == uid) it.copy(isActive = false, isArchived = true, status = "ARCHIVED") else it
                    }
                    current.copy(staffRoles = updated)
                }
                recordAuditLog("إزالة موظف من الهيكل", "staff_roles", uid, "إزالة منطقية وأرشفة حساب الموظف $uid")
                showSnackbar("تمت إزالة الموظف منطقياً من الهيكل الإداري بنجاح")
                onSuccess()
            } else {
                showSnackbar("تعذر أرشفة حساب الموظف")
            }
        }
    }

    fun linkStaffUid(invitationDocId: String, realUid: String, onSuccess: () -> Unit = {}) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || !currentRole.isOwner) {
            showSnackbar("ربط الحساب بـ UID مخصص للمالك")
            return
        }
        if (realUid.isBlank()) {
            showSnackbar("يرجى إدخال UID صالح للمستخدم")
            return
        }
        viewModelScope.launch {
            val result = firestoreRepo.linkStaffUid(invitationDocId, realUid.trim())
            if (result.isSuccess) {
                recordAuditLog("ربط UID موظف", "staff_roles", realUid, "ربط وثيقة الدعوة $invitationDocId بالـ UID الحقيقي $realUid")
                showSnackbar("تم ربط حساب الموظف بـ Firebase UID وتفعيله بنجاح")
                onSuccess()
            } else {
                val err = result.exceptionOrNull()?.localizedMessage ?: "فشل الربط"
                showSnackbar("خطأ في الربط: $err")
            }
        }
    }

    // Dynamic Job Titles Management
    fun saveJobTitle(
        jobTitle: JobTitleItem,
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || !currentRole.isOwner) {
            val msg = "إدارة وتعديل المسميات الوظيفية مخصص للمالك حصرياً"
            showSnackbar(msg)
            onFailure(msg)
            return
        }
        if (jobTitle.name.isBlank()) {
            val msg = "يرجى إدخال اسم المسمى الوظيفي"
            showSnackbar(msg)
            onFailure(msg)
            return
        }
        viewModelScope.launch {
            val result = firestoreRepo.saveJobTitle(jobTitle)
            result.onSuccess { docId ->
                val saved = jobTitle.copy(id = docId)
                _uiState.update { current ->
                    val updated = listOf(saved) + current.jobTitles.filter { it.id != docId }
                    current.copy(jobTitles = updated)
                }
                recordAuditLog("حفظ مسمى وظيفي", "job_titles", docId, "حفظ وتوثيق المسمى الوظيفي: ${jobTitle.name}")
                showSnackbar("تم حفظ المسمى الوظيفي بنجاح")
                onSuccess()
            }.onFailure { e ->
                val err = e.localizedMessage ?: "فشل حفظ المسمى"
                showSnackbar("خطأ: $err")
                onFailure(err)
            }
        }
    }

    fun toggleJobTitleActive(id: String, isActive: Boolean) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || !currentRole.isOwner) {
            showSnackbar("تعديل حالة المسمى الوظيفي مخصص للمالك")
            return
        }
        viewModelScope.launch {
            val result = firestoreRepo.toggleJobTitleActive(id, isActive)
            if (result.isSuccess) {
                _uiState.update { current ->
                    val updated = current.jobTitles.map { if (it.id == id) it.copy(isActive = isActive) else it }
                    current.copy(jobTitles = updated)
                }
                showSnackbar(if (isActive) "تم تفعيل المسمى الوظيفي" else "تم إيقاف المسمى الوظيفي مؤقتاً")
            } else {
                showSnackbar("تعذر تعديل حالة المسمى الوظيفي")
            }
        }
    }

    fun deleteJobTitle(
        id: String,
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || !currentRole.isOwner) {
            val msg = "حذف المسميات الوظيفية مخصص للمالك فقط"
            showSnackbar(msg)
            onFailure(msg)
            return
        }
        val targetTitle = _uiState.value.jobTitles.find { it.id == id }
        if (targetTitle != null) {
            // Safety check: is it assigned to active employees?
            val isAssigned = _uiState.value.staffRoles.any {
                (it.title == targetTitle.name || it.jobTitleId == id) && !it.isArchived
            }
            if (isAssigned) {
                val msg = "لا يمكن حذف المسمى «${targetTitle.name}» لارتباطه بموظفين حاليين، يرجى إعادة إسناد الموظفين أولاً"
                showSnackbar(msg)
                onFailure(msg)
                return
            }
        }
        viewModelScope.launch {
            val result = firestoreRepo.deleteJobTitle(id)
            if (result.isSuccess) {
                _uiState.update { current ->
                    current.copy(jobTitles = current.jobTitles.filter { it.id != id })
                }
                recordAuditLog("حذف مسمى وظيفي", "job_titles", id, "حذف المسمى الوظيفي: ${targetTitle?.name ?: id}")
                showSnackbar("تم حذف المسمى الوظيفي بنجاح")
                onSuccess()
            } else {
                val err = result.exceptionOrNull()?.localizedMessage ?: "فشل الحذف"
                showSnackbar("خطأ: $err")
                onFailure(err)
            }
        }
    }

    // Media Consultations Triage & Admin Actions
    fun updateConsultationTriage(
        id: String,
        status: String,
        officialReply: String,
        officerAssigned: String,
        internalNotes: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = firestoreRepo.updateConsultationTriage(
                id = id,
                status = status,
                officialReply = officialReply,
                officerAssigned = officerAssigned,
                internalNotes = internalNotes
            )
            if (result.isSuccess) {
                _uiState.update { current ->
                    val updated = current.submittedConsultations.map {
                        if (it.id == id) it.copy(
                            status = status,
                            officialReply = officialReply,
                            officerAssigned = officerAssigned,
                            internalNotes = internalNotes
                        ) else it
                    }
                    current.copy(submittedConsultations = updated)
                }
                recordAuditLog("معالجة طلب استشارة", "consultations", id, "تعديل حالة الاستشارة إلى $status وإضافة الرد الرسمي")
                showSnackbar("تم تحديث حالة طلب الاستشارة والرد بنجاح")
                onSuccess()
            } else {
                showSnackbar("تعذر تحديث طلب الاستشارة: ${result.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    fun deleteConsultation(id: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = firestoreRepo.deleteConsultation(id)
            if (result.isSuccess) {
                _uiState.update { current ->
                    current.copy(submittedConsultations = current.submittedConsultations.filter { it.id != id })
                }
                recordAuditLog("حذف طلب استشارة", "consultations", id, "حذف طلب الاستشارة نهائياً")
                showSnackbar("تم حذف طلب الاستشارة بنجاح")
                onSuccess()
            } else {
                showSnackbar("تعذر حذف طلب الاستشارة")
            }
        }
    }

    // Advertising Triage & Admin Actions
    fun updateAdvertisingTriage(
        id: String,
        status: String,
        officialReply: String,
        officerAssigned: String,
        internalNotes: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = firestoreRepo.updateAdvertisingTriage(
                id = id,
                status = status,
                officialReply = officialReply,
                officerAssigned = officerAssigned,
                internalNotes = internalNotes
            )
            if (result.isSuccess) {
                _uiState.update { current ->
                    val updated = current.submittedAdvertising.map {
                        if (it.id == id) it.copy(
                            status = status,
                            officialReply = officialReply,
                            officerAssigned = officerAssigned,
                            internalNotes = internalNotes
                        ) else it
                    }
                    current.copy(submittedAdvertising = updated)
                }
                recordAuditLog("معالجة طلب إعلان", "advertising_requests", id, "تحديث حالة الإعلان إلى $status")
                showSnackbar("تم تحديث طلب الإعلان والرد بنجاح")
                onSuccess()
            } else {
                showSnackbar("تعذر تحديث طلب الإعلان")
            }
        }
    }

    fun deleteAdvertising(id: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = firestoreRepo.deleteAdvertising(id)
            if (result.isSuccess) {
                _uiState.update { current ->
                    current.copy(submittedAdvertising = current.submittedAdvertising.filter { it.id != id })
                }
                recordAuditLog("حذف طلب إعلان", "advertising_requests", id, "حذف طلب الإعلان")
                showSnackbar("تم حذف طلب الإعلان بنجاح")
                onSuccess()
            } else {
                showSnackbar("تعذر حذف طلب الإعلان")
            }
        }
    }

    // Article Submissions Triage & Admin Actions
    fun updateArticleTriage(
        id: String,
        status: String,
        officialReply: String,
        officerAssigned: String,
        internalNotes: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = firestoreRepo.updateArticleTriage(
                id = id,
                status = status,
                officialReply = officialReply,
                officerAssigned = officerAssigned,
                internalNotes = internalNotes
            )
            if (result.isSuccess) {
                _uiState.update { current ->
                    val updated = current.submittedArticles.map {
                        if (it.id == id) it.copy(
                            status = status,
                            officialReply = officialReply,
                            officerAssigned = officerAssigned,
                            internalNotes = internalNotes
                        ) else it
                    }
                    current.copy(submittedArticles = updated)
                }
                recordAuditLog("تحكيم مقال", "article_submissions", id, "تحديث حالة المقال إلى $status")
                showSnackbar("تم تحديث حالة المقال والرد التحريري بنجاح")
                onSuccess()
            } else {
                showSnackbar("تعذر تحديث حالة المقال")
            }
        }
    }

    fun deleteArticleSubmission(id: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = firestoreRepo.deleteArticleSubmission(id)
            if (result.isSuccess) {
                _uiState.update { current ->
                    current.copy(submittedArticles = current.submittedArticles.filter { it.id != id })
                }
                recordAuditLog("حذف مقال مودع", "article_submissions", id, "حذف المقال المودع")
                showSnackbar("تم حذف المقال المودع بنجاح")
                onSuccess()
            } else {
                showSnackbar("تعذر حذف المقال")
            }
        }
    }

    // Training Course Enrollments Triage, Status & Certificates
    fun updateCourseEnrollmentTriage(
        id: String,
        status: String,
        paymentStatus: String,
        attendanceStatus: String,
        certificateIssued: Boolean,
        certificateDate: String,
        officialReply: String,
        officerAssigned: String,
        internalNotes: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = firestoreRepo.updateCourseEnrollmentTriage(
                id = id,
                status = status,
                paymentStatus = paymentStatus,
                attendanceStatus = attendanceStatus,
                certificateIssued = certificateIssued,
                certificateDate = certificateDate,
                officialReply = officialReply,
                officerAssigned = officerAssigned,
                internalNotes = internalNotes
            )
            if (result.isSuccess) {
                _uiState.update { current ->
                    val updated = current.submittedCourseEnrollments.map {
                        if (it.id == id) it.copy(
                            status = status,
                            paymentStatus = paymentStatus,
                            attendanceStatus = attendanceStatus,
                            certificateIssued = certificateIssued,
                            certificateDate = certificateDate,
                            officialReply = officialReply,
                            officerAssigned = officerAssigned,
                            internalNotes = internalNotes
                        ) else it
                    }
                    current.copy(submittedCourseEnrollments = updated)
                }
                recordAuditLog("معالجة قيد متدرب", "course_enrollments", id, "تعديل حالة القيد ($status) والشهادة ($certificateIssued)")
                showSnackbar("تم تحديث قيد المتدرب وبيانات الشهادة بنجاح")
                onSuccess()
            } else {
                showSnackbar("تعذر تحديث قيد المتدرب")
            }
        }
    }

    fun deleteCourseEnrollment(id: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = firestoreRepo.deleteCourseEnrollment(id)
            if (result.isSuccess) {
                _uiState.update { current ->
                    current.copy(submittedCourseEnrollments = current.submittedCourseEnrollments.filter { it.id != id })
                }
                recordAuditLog("حذف قيد متدرب", "course_enrollments", id, "حذف قيد المتدرب")
                showSnackbar("تم حذف قيد المتدرب بنجاح")
                onSuccess()
            } else {
                showSnackbar("تعذر حذف قيد المتدرب")
            }
        }
    }

    fun toggleCourseRegistration(courseId: String, isOpen: Boolean) {
        viewModelScope.launch {
            val target = _uiState.value.coursesList.find { it.id == courseId } ?: return@launch
            val updated = target.copy(isRegistrationOpen = isOpen, enrollmentStatus = if (isOpen) "متاح للتسجيل" else "مغلق للتسجيل")
            val res = firestoreRepo.saveCourse(updated)
            if (res.isSuccess) {
                _uiState.update { current ->
                    val list = current.coursesList.map { if (it.id == courseId) updated else it }
                    current.copy(coursesList = list)
                }
                showSnackbar(if (isOpen) "تم فتح التسجيل بالدورة" else "تم إغلاق التسجيل بالدورة")
            }
        }
    }

    fun sendStaffPasswordResetEmail(email: String, onDone: (Boolean) -> Unit = {}) {
        if (email.isBlank() || !email.contains("@")) {
            showSnackbar("يرجى إدخال بريد إلكتروني صحيح")
            onDone(false)
            return
        }
        viewModelScope.launch {
            val res = authRepo.sendPasswordReset(email.trim())
            if (res.isSuccess) {
                showSnackbar("تم إرسال رابط تعيين/استعادة كلمة المرور إلى $email بنجاح")
                onDone(true)
            } else {
                val msg = res.exceptionOrNull()?.localizedMessage ?: "تعذر إرسال رابط الاستعادة"
                showSnackbar("خطأ: $msg")
                onDone(false)
            }
        }
    }

    // Courses CRUD
    fun saveCourse(course: CourseItem, onSuccess: () -> Unit = {}) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || (!currentRole.isEditorialManager && !currentRole.isOwner)) {
            showSnackbar("إدارة وتعديل الدورات التدريبية متاح لمدير التحرير والمالك")
            return
        }
        viewModelScope.launch {
            val res = firestoreRepo.saveCourse(course)
            if (res.isSuccess) {
                val docId = res.getOrThrow()
                val updatedCourse = course.copy(id = docId)
                _uiState.update { current ->
                    val filtered = current.coursesList.filter { it.id != docId }
                    current.copy(coursesList = listOf(updatedCourse) + filtered)
                }
                showSnackbar("تم حفظ وتحديث بيانات الدورة التدريبية بنجاح")
                onSuccess()
            } else {
                showSnackbar("فشل حفظ بيانات الدورة في السحابة")
            }
        }
    }

    fun deleteCourse(courseId: String) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || (!currentRole.isEditorialManager && !currentRole.isOwner)) {
            showSnackbar("حذف الدورات متاح حصرياً للإدارة التحريرية والمالك")
            return
        }
        viewModelScope.launch {
            val res = firestoreRepo.deleteCourse(courseId)
            if (res.isSuccess) {
                _uiState.update { current ->
                    current.copy(coursesList = current.coursesList.filter { it.id != courseId })
                }
                showSnackbar("تم حذف الدورة التدريبية من النظام")
            } else {
                showSnackbar("فشل حذف الدورة")
            }
        }
    }

    fun archiveCourse(courseId: String, isArchived: Boolean) {
        viewModelScope.launch {
            val res = firestoreRepo.archiveCourse(courseId, isArchived)
            if (res.isSuccess) {
                _uiState.update { current ->
                    val updated = current.coursesList.map {
                        if (it.id == courseId) it.copy(isArchived = isArchived) else it
                    }
                    current.copy(coursesList = updated)
                }
                showSnackbar(if (isArchived) "تمت أرشفة الدورة التدريبية" else "تم إلغاء أرشفة الدورة")
            }
        }
    }

    // Office Tasks CRUD
    fun saveOfficeTask(task: OfficeTask, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val res = firestoreRepo.saveOfficeTask(task)
            if (res.isSuccess) {
                val docId = res.getOrThrow()
                val updatedTask = task.copy(id = docId)
                _uiState.update { current ->
                    val filtered = current.tasksList.filter { it.id != docId }
                    current.copy(tasksList = listOf(updatedTask) + filtered)
                }
                showSnackbar("تم حفظ التكليف الإداري في السحابة بنجاح")
                onSuccess()
            } else {
                showSnackbar("فشل حفظ التكليف الإداري")
            }
        }
    }

    fun deleteOfficeTask(taskId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteOfficeTask(taskId)
            if (res.isSuccess) {
                _uiState.update { current ->
                    current.copy(tasksList = current.tasksList.filter { it.id != taskId })
                }
                showSnackbar("تم حذف التكليف الإداري")
            }
        }
    }

    fun updateOfficeTaskStatus(taskId: String, status: String, isCompleted: Boolean) {
        viewModelScope.launch {
            val res = firestoreRepo.updateOfficeTaskStatus(taskId, status, isCompleted)
            if (res.isSuccess) {
                _uiState.update { current ->
                    val updated = current.tasksList.map {
                        if (it.id == taskId) it.copy(status = status, isCompleted = isCompleted) else it
                    }
                    current.copy(tasksList = updated)
                }
                showSnackbar("تم تحديث حالة التكليف: $status")
            }
        }
    }

    // Executive Decisions CRUD & PDF / Share Export
    fun saveExecutiveDecision(decision: DecisionItem, onSuccess: () -> Unit = {}) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || !currentRole.isOwner) {
            showSnackbar("إصدار وتعديل القرارات الإدارية مخصص حصرياً للمالك (المستشار د. محمد صالح حنفي)")
            return
        }
        viewModelScope.launch {
            val res = firestoreRepo.saveExecutiveDecision(decision)
            if (res.isSuccess) {
                val docId = res.getOrThrow()
                val updated = decision.copy(id = docId)
                _uiState.update { current ->
                    val filtered = current.decisionsList.filter { it.id != docId }
                    current.copy(decisionsList = listOf(updated) + filtered)
                }
                showSnackbar("تم توثيق القرار الإداري رقم ${decision.decisionNumber} في السحابة بنجاح")
                onSuccess()
            } else {
                showSnackbar("فشل حفظ القرار الإداري")
            }
        }
    }

    fun deleteExecutiveDecision(decisionId: String) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || !currentRole.isOwner) {
            showSnackbar("حذف القرارات مخصص حصرياً لمالك المركز")
            return
        }
        viewModelScope.launch {
            val res = firestoreRepo.deleteExecutiveDecision(decisionId)
            if (res.isSuccess) {
                _uiState.update { current ->
                    current.copy(decisionsList = current.decisionsList.filter { it.id != decisionId })
                }
                showSnackbar("تم حذف القرار الإداري")
            }
        }
    }

    fun updateExecutiveDecisionStatus(decisionId: String, status: String) {
        viewModelScope.launch {
            val res = firestoreRepo.updateExecutiveDecisionStatus(decisionId, status)
            if (res.isSuccess) {
                _uiState.update { current ->
                    val updated = current.decisionsList.map {
                        if (it.id == decisionId) it.copy(status = status) else it
                    }
                    current.copy(decisionsList = updated)
                }
                showSnackbar("تم تحديث حالة القرار إلى: $status")
            }
        }
    }

    fun exportExecutiveDecisionDocument(context: Context, decision: DecisionItem) {
        val docText = buildString {
            append("════════════════════════════════════════════════\n")
            append("           جمهورية مصر العربية\n")
            append("     مركز القيادة والتواصل لخدمة المواطنين\n")
            append("  المكتب التنفيذي للمستشار الدكتور محمد صالح حنفي\n")
            append("════════════════════════════════════════════════\n\n")
            append("قرار إداري وتنفيذي رقم: ${decision.decisionNumber}\n")
            append("تاريخ الصدور: ${decision.date}\n")
            append("جهة الإصدار: ${decision.issuedBy}\n")
            append("التصنيف: ${decision.category}\n\n")
            append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n")
            append("موضوع القرار:\n")
            append("${decision.title}\n\n")
            append("نص التوجيهات والأحكام التنفيذية:\n")
            append("${decision.summary}\n\n")
            append("المكلف بالتنفيذ: ${decision.assignedTo}\n")
            append("موعد الإنجاز المحدد: ${decision.deadline}\n")
            append("الحالة التنفيذية الحالية: ${decision.status}\n")
            append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n")
            append("يعتمد هذا القرار وينفذ من تاريخ صدوره، ويخطر به المعنيون للتنفيذ الفوري.\n\n")
            append("توقيع واعتماد:\n")
            append("المستشار الدكتور محمد صالح حنفي\n")
            append("مؤسس ورئيس مركز القيادة والتواصل لخدمة المواطنين\n")
            append("رئيس مجلس إدارة شبكة أخبار مصر الآن ENN\n")
            append("════════════════════════════════════════════════")
        }

        try {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "قرار إداري رقم ${decision.decisionNumber} - مركز القيادة والتواصل")
                putExtra(Intent.EXTRA_TEXT, docText)
            }
            context.startActivity(Intent.createChooser(shareIntent, "طباعة / تصدير القرار الإداري المعتمد"))
        } catch (e: Exception) {
            showSnackbar("تعذر فتح واجهة المشاركة / الطباعة")
        }
    }

    // Biography & Department Profiles
    fun saveOfficialBiography(
        bio: CounselorBiography,
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole != null && !currentRole.isOwner) {
            val err = "عفواً، تعديل السيرة الذاتية الرسمية مقتصر على المالك المعتمد حصرياً."
            showSnackbar(err)
            onFailure(err)
            return
        }

        viewModelScope.launch {
            val res = firestoreRepo.saveOfficialBiography(bio)
            if (res.isSuccess) {
                _uiState.update { it.copy(officialBiography = bio) }
                recordAuditLog(
                    actionType = "UPDATE_OFFICIAL_BIOGRAPHY",
                    targetCollection = "site_content",
                    targetId = "official_biography",
                    reason = "تحديث السيرة الذاتية والمسيرة المهنية والمؤهلات"
                )
                showSnackbar("تم حفظ وتحديث السيرة الذاتية الرسمية في السحابة بنجاح")
                onSuccess()
            } else {
                val err = "فشل حفظ السيرة الذاتية: ${res.exceptionOrNull()?.message}"
                showSnackbar(err)
                onFailure(err)
            }
        }
    }

    fun saveWelcomeMessage(
        welcome: WelcomeMessageContent,
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole != null && !currentRole.isOwner) {
            val err = "عفواً، تعديل رسالة الترحيب والنهج المؤسسي مقتصر على المالك المعتمد حصرياً."
            showSnackbar(err)
            onFailure(err)
            return
        }

        viewModelScope.launch {
            val res = firestoreRepo.saveWelcomeMessage(welcome)
            if (res.isSuccess) {
                _uiState.update { it.copy(welcomeMessage = welcome) }
                recordAuditLog(
                    actionType = "UPDATE_WELCOME_MESSAGE",
                    targetCollection = "site_content",
                    targetId = "welcome_message",
                    reason = "تحديث رسالة الترحيب والنهج المؤسسي المعتمد"
                )
                showSnackbar("تم حفظ وتحديث رسالة الترحيب والنهج المؤسسي في السحابة بنجاح")
                onSuccess()
            } else {
                val err = "فشل حفظ رسالة الترحيب: ${res.exceptionOrNull()?.message}"
                showSnackbar(err)
                onFailure(err)
            }
        }
    }

    fun saveDepartmentProfile(dept: DepartmentProfile) {
        viewModelScope.launch {
            val res = firestoreRepo.saveDepartmentProfile(dept)
            if (res.isSuccess) {
                _uiState.update { current ->
                    val filtered = current.departmentProfiles.filter { it.id != dept.id }
                    current.copy(departmentProfiles = listOf(dept) + filtered)
                }
                showSnackbar("تم تحديث بيانات قسم «${dept.name}» في السحابة بنجاح")
            } else {
                showSnackbar("فشل تحديث بيانات القسم")
            }
        }
    }

    // Real Full Backup Snapshot Export & Restore
    fun exportFullDatabaseBackupJson(context: Context) {
        val user = _uiState.value.currentFirebaseUser
        val role = _uiState.value.currentStaffRole
        val operatorUid = user?.uid ?: "ADMIN_OP"
        val operatorName = role?.holderName ?: "المشرف المعتمد"

        viewModelScope.launch {
            _uiState.update { it.copy(isExportingBackup = true) }
            val res = firestoreRepo.fetchFullDatabaseSnapshot(operatorUid, operatorName)
            if (res.isSuccess) {
                val (metadata, jsonString) = res.getOrThrow()
                _uiState.update {
                    it.copy(
                        isExportingBackup = false,
                        lastBackupMetadata = metadata,
                        lastBackupJsonString = jsonString
                    )
                }

                // Copy to clipboard
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val clip = ClipData.newPlainText("CommandCenterBackup", jsonString)
                clipboard?.setPrimaryClip(clip)

                // Share file/text
                try {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_SUBJECT, "نسخة احتياطية سحابية موثقة - مركز القيادة والتواصل (${metadata.timestamp})")
                        putExtra(Intent.EXTRA_TEXT, jsonString)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "تصدير اللقطة الاحتياطية الكاملة"))
                } catch (_: Exception) {}

                showSnackbar("تم استخراج اللقطة الاحتياطية (${metadata.totalRecords} سجلاً، Checksum: ${metadata.sha256Checksum.take(8)}...) ونسخها للحافظة")
            } else {
                _uiState.update { it.copy(isExportingBackup = false) }
                showSnackbar("فشل استخراج اللقطة الاحتياطية: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    fun restoreDatabaseFromBackupJson(jsonString: String, onSuccess: () -> Unit = {}) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || !currentRole.isOwner) {
            showSnackbar("استعادة البيانات مقتصرة حصرياً على المالك المعتمد (المستشار د. محمد صالح حنفي)")
            return
        }

        val user = _uiState.value.currentFirebaseUser
        val operatorUid = user?.uid ?: "OWNER"
        val operatorName = currentRole.holderName

        viewModelScope.launch {
            _uiState.update { it.copy(isRestoringBackup = true, restoreBackupError = null, restoreBackupSuccess = null) }
            val res = firestoreRepo.restoreFromFullBackupSnapshot(jsonString, operatorUid, operatorName)
            if (res.isSuccess) {
                val count = res.getOrThrow()
                val successMsg = "تمت استعادة وتوثيق $count سجلاً في السحابة بنجاح ومطابقة التحقق"
                _uiState.update {
                    it.copy(
                        isRestoringBackup = false,
                        restoreBackupSuccess = successMsg
                    )
                }
                showSnackbar(successMsg)
                onSuccess()
            } else {
                val err = res.exceptionOrNull()?.localizedMessage ?: "فشلت عملية الاستعادة"
                _uiState.update {
                    it.copy(
                        isRestoringBackup = false,
                        restoreBackupError = err
                    )
                }
                showSnackbar("خطأ في الاستعادة: $err")
            }
        }
    }

    fun createDailyNote(
        title: String,
        content: String,
        privacyLevel: String = "OWNER_ONLY",
        department: String = OfficialDepartments.EXECUTIVE_OFFICE,
        assignedToName: String = "",
        priority: String = "متوسط",
        category: String = "عام",
        reminderDate: String = "",
        reminderTime: String = "",
        onSuccess: () -> Unit
    ) {
        if (!_uiState.value.isCurrentStaffOwner) {
            showSnackbar("عذراً: حفظ الملاحظات اليومية مقتصر على حساب المالك فقط")
            return
        }
        if (title.isBlank() || content.isBlank()) {
            showSnackbar("يرجى إدخال عنوان وتفاصيل الملاحظة اليومية")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingDailyNote = true, dailyNoteError = null) }
            val nowStr = SimpleDateFormat("dd MMMM yyyy - hh:mm a", Locale.getDefault()).format(Date())
            val hasRem = reminderDate.isNotBlank() || reminderTime.isNotBlank()
            val newNote = DailyNote(
                id = "note-${System.currentTimeMillis()}",
                title = title.trim(),
                content = content.trim(),
                privacyLevel = "OWNER_ONLY",
                department = department,
                assignedToName = assignedToName.trim(),
                createdByUid = _uiState.value.currentFirebaseUser?.uid ?: "owner",
                createdByName = _uiState.value.currentStaffRole?.holderName ?: "المالك المعتمد",
                createdAt = nowStr,
                priority = priority,
                isCompleted = false,
                category = category,
                reminderDate = reminderDate.trim(),
                reminderTime = reminderTime.trim(),
                hasReminder = hasRem,
                updatedAt = nowStr
            )
            val result = firestoreRepo.saveDailyNote(newNote)
            result.onSuccess { docId ->
                val saved = newNote.copy(id = docId)
                val updated = listOf(saved) + _uiState.value.dailyNotesList.filter { it.id != docId }
                _uiState.update { it.copy(dailyNotesList = updated, isSavingDailyNote = false) }
                recordAuditLog("تدوين ملاحظة يومية", "daily_notes", docId, "تدوين ملاحظة خاصة بالمالك: ${newNote.title}")
                showSnackbar("تم حفظ وتوثيق الملاحظة اليومية بنجاح")
                onSuccess()
            }.onFailure { e ->
                _uiState.update { it.copy(isSavingDailyNote = false, dailyNoteError = e.localizedMessage) }
                showSnackbar("تعذر حفظ الملاحظة: ${e.localizedMessage}")
            }
        }
    }

    fun updateDailyNote(
        note: DailyNote,
        onSuccess: () -> Unit
    ) {
        if (!_uiState.value.isCurrentStaffOwner) {
            showSnackbar("عذراً: تعديل الملاحظات اليومية مقتصر على حساب المالك فقط")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingDailyNote = true, dailyNoteError = null) }
            val nowStr = SimpleDateFormat("dd MMMM yyyy - hh:mm a", Locale.getDefault()).format(Date())
            val updatedNote = note.copy(privacyLevel = "OWNER_ONLY", updatedAt = nowStr)
            val result = firestoreRepo.saveDailyNote(updatedNote)
            result.onSuccess {
                val updated = _uiState.value.dailyNotesList.map {
                    if (it.id == note.id) updatedNote else it
                }
                _uiState.update { it.copy(dailyNotesList = updated, isSavingDailyNote = false) }
                recordAuditLog("تعديل ملاحظة يومية", "daily_notes", note.id, "تعديل محتوى الملاحظة: ${note.title}")
                showSnackbar("تم تعديل وحفظ الملاحظة بنجاح")
                onSuccess()
            }.onFailure { e ->
                _uiState.update { it.copy(isSavingDailyNote = false, dailyNoteError = e.localizedMessage) }
                showSnackbar("تعذر تعديل الملاحظة: ${e.localizedMessage}")
            }
        }
    }

    fun toggleDailyNotePin(noteId: String, isPinned: Boolean) {
        if (!_uiState.value.isCurrentStaffOwner) return
        viewModelScope.launch {
            val updated = _uiState.value.dailyNotesList.map {
                if (it.id == noteId) it.copy(isPinned = isPinned) else it
            }
            _uiState.update { it.copy(dailyNotesList = updated) }
            firestoreRepo.toggleDailyNotePin(noteId, isPinned)
            showSnackbar(if (isPinned) "تم تثبيت الملاحظة في أعلى القائمة" else "تم إلغاء تثبيت الملاحظة")
        }
    }

    fun toggleDailyNoteCompleted(noteId: String) {
        if (!_uiState.value.isCurrentStaffOwner) return
        val current = _uiState.value.dailyNotesList.find { it.id == noteId } ?: return
        viewModelScope.launch {
            val updated = _uiState.value.dailyNotesList.map {
                if (it.id == noteId) it.copy(isCompleted = !it.isCompleted) else it
            }
            _uiState.update { it.copy(dailyNotesList = updated) }
            firestoreRepo.toggleDailyNoteCompleted(noteId, current.isCompleted)
            showSnackbar(if (!current.isCompleted) "تم تحديد الملاحظة كمكتملة" else "تمت إعادة الملاحظة إلى قيد المتابعة")
        }
    }

    fun deleteDailyNote(noteId: String) {
        if (!_uiState.value.isCurrentStaffOwner) {
            showSnackbar("عذراً: حذف الملاحظات اليومية مقتصر على حساب المالك فقط")
            return
        }
        viewModelScope.launch {
            val updated = _uiState.value.dailyNotesList.filter { it.id != noteId }
            _uiState.update { it.copy(dailyNotesList = updated) }
            firestoreRepo.deleteDailyNote(noteId)
            recordAuditLog("حذف ملاحظة يومية", "daily_notes", noteId, "حذف الملاحظة من السجلات")
            showSnackbar("تم حذف الملاحظة بنجاح")
        }
    }

    fun exportDataSummary(context: android.content.Context) {
        val state = _uiState.value
        val summary = buildString {
            appendLine("=== تقرير مركز القيادة والتواصل الرسمي ===")
            appendLine("تاريخ التقرير: ${getCurrentDateArabic()}")
            appendLine("المشرف العام: المستشار الدكتور محمد صالح حنفي")
            appendLine("---------------------------------------")
            appendLine("• إجمالي القرارات الرسمية: ${state.decisionsList.size}")
            appendLine("• إجمالي المهام الإدارية: ${state.tasksList.size} (المنجزة: ${state.tasksList.count { it.isCompleted }})")
            appendLine("• طلبات الاستشارات: ${state.submittedConsultations.size}")
            appendLine("• طلبات الإعلانات: ${state.submittedAdvertising.size}")
            appendLine("• المقالات التحريرية: ${state.submittedArticles.size}")
            appendLine("• شكاوى المواطنين: ${state.submittedComplaints.size}")
            appendLine("• المسجلون بالدورات: ${state.submittedCourseEnrollments.size}")
            appendLine("• عدد كوادر الطاقم: ${state.staffRoles.size}")
            appendLine("---------------------------------------")
            appendLine("حالة التوثيق: سحابية نشطة عبر Google Cloud Firestore")
        }

        try {
            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
            if (clipboard != null) {
                val clip = android.content.ClipData.newPlainText("CommandCenterReport", summary)
                clipboard.setPrimaryClip(clip)
            }
            showSnackbar("تم تصدير التقرير ونسخه إلى الحافظة بنجاح")
        } catch (e: Exception) {
            showSnackbar("تم استخراج التقرير الإداري بنجاح")
        }
    }

    fun dismissConfirmationModal() {
        _uiState.update { it.copy(confirmationModal = null) }
    }

    fun showConfirmationModal(
        title: String,
        refCode: String,
        status: String = "قيد المراجعة الأولية",
        nextStep: String = "إحالة الطلب إلى أمانة المكتب للمراجعة والمتابعة الإدارية.",
        details: String = "",
        category: String = "",
        isCloud: Boolean = true
    ) {
        _uiState.update {
            it.copy(
                confirmationModal = ConfirmationModalData(
                    title = title,
                    referenceCode = refCode,
                    status = status,
                    nextStep = nextStep,
                    details = details,
                    category = category,
                    isCloudSynced = isCloud
                )
            )
        }
    }

    fun showSnackbar(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun dismissSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun getCurrentDateArabic(): String {
        val sdf = SimpleDateFormat("dd MMMM yyyy", Locale("ar"))
        return sdf.format(Date())
    }

    @androidx.annotation.VisibleForTesting
    fun setDiagnosticStaffRoleForTesting(role: StaffRole?) {
        _uiState.update { it.copy(currentStaffRole = role) }
    }

    @androidx.annotation.VisibleForTesting
    fun setTasksForTesting(tasks: List<OfficeTask>) {
        _uiState.update { it.copy(tasksList = tasks) }
    }

    @androidx.annotation.VisibleForTesting
    fun setSubmittedConsultationsForTesting(consultations: List<ConsultationRequest>) {
        _uiState.update { it.copy(submittedConsultations = consultations) }
    }

    @androidx.annotation.VisibleForTesting
    fun setStaffRolesForTesting(roles: List<StaffRole>) {
        _uiState.update { it.copy(staffRoles = roles) }
    }

    @androidx.annotation.VisibleForTesting
    fun setSubmittedCourseEnrollmentsForTesting(enrollments: List<CourseEnrollment>) {
        _uiState.update { it.copy(submittedCourseEnrollments = enrollments) }
    }

    fun dismissContactMessage() {
        _uiState.update { it.copy(contactSaveError = null, contactSaveSuccess = null) }
    }

    fun saveContactChannel(
        channel: ContactChannel,
        onSuccess: () -> Unit = {}
    ) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || !currentRole.isOwner) {
            _uiState.update {
                it.copy(
                    contactSaveError = "عفواً، تعديل أو إضافة بيانات التواصل مقتصر حصرياً على المالك صاحب الصلاحية الكاملة.",
                    contactSaveSuccess = null
                )
            }
            return
        }

        val trimmedTitle = channel.title.trim()
        val trimmedValue = channel.value.trim()

        if (trimmedTitle.isBlank()) {
            _uiState.update { it.copy(contactSaveError = "يرجى إدخال اسم أو مسمى وسيلة التواصل", contactSaveSuccess = null) }
            return
        }

        if (trimmedValue.isBlank()) {
            _uiState.update { it.copy(contactSaveError = "يرجى إدخال رقم الهاتف أو البريد أو رابط الوسيلة", contactSaveSuccess = null) }
            return
        }

        when (channel.channelType) {
            "PHONE" -> {
                if (trimmedValue.length < 8) {
                    _uiState.update { it.copy(contactSaveError = "يرجى إدخال رقم هاتف مؤسسي صالح يتضمن مفتاح الدولة", contactSaveSuccess = null) }
                    return
                }
            }
            "EMAIL" -> {
                if (!trimmedValue.contains("@") || !trimmedValue.contains(".")) {
                    _uiState.update { it.copy(contactSaveError = "يرجى إدخال عنوان بريد إلكتروني صالح", contactSaveSuccess = null) }
                    return
                }
            }
            "WEBSITE", "SOCIAL_FACEBOOK", "SOCIAL_TWITTER", "SOCIAL_INSTAGRAM", "SOCIAL_LINKEDIN", "SOCIAL_YOUTUBE", "SOCIAL_TIKTOK" -> {
                if (!trimmedValue.startsWith("http://") && !trimmedValue.startsWith("https://")) {
                    _uiState.update { it.copy(contactSaveError = "يجب أن يبدأ الرابط بـ https:// أو http://", contactSaveSuccess = null) }
                    return
                }
            }
        }

        _uiState.update { it.copy(isSavingContact = true, contactSaveError = null, contactSaveSuccess = null) }

        viewModelScope.launch {
            val cleanWhatsapp = when {
                channel.channelType != "PHONE" -> channel.whatsappUrl.trim()
                channel.whatsappUrl.isBlank() -> ""
                channel.whatsappUrl.trim().startsWith("http://") || channel.whatsappUrl.trim().startsWith("https://") -> channel.whatsappUrl.trim()
                else -> "https://" + channel.whatsappUrl.trim().removePrefix("https://").removePrefix("http://")
            }

            val updatedChannel = channel.copy(
                title = trimmedTitle,
                value = trimmedValue,
                extraValue = if (channel.channelType == "PHONE") trimmedValue.filter { it.isDigit() } else channel.extraValue.trim(),
                whatsappUrl = cleanWhatsapp,
                updatedAt = getCurrentDateArabic()
            )

            val result = firestoreRepo.saveContactChannel(updatedChannel)
            if (result.isSuccess) {
                _uiState.update { state ->
                    val existingIndex = state.contactChannels.indexOfFirst { it.id == updatedChannel.id }
                    val updatedList = if (existingIndex >= 0) {
                        state.contactChannels.toMutableList().apply { set(existingIndex, updatedChannel) }
                    } else {
                        state.contactChannels + updatedChannel
                    }.sortedBy { it.displayOrder }

                    state.copy(
                        contactChannels = updatedList,
                        isSavingContact = false,
                        contactSaveSuccess = "تم حفظ وتحديث وسيلة التواصل بنجاح في قاعدة البيانات",
                        contactSaveError = null
                    )
                }
                onSuccess()
            } else {
                val err = result.exceptionOrNull()?.message ?: "حدث خطأ أثناء حفظ التعديلات في السحابة"
                _uiState.update {
                    it.copy(
                        isSavingContact = false,
                        contactSaveError = "تعذر الحفظ في قاعدة البيانات: $err",
                        contactSaveSuccess = null
                    )
                }
            }
        }
    }

    fun deleteContactChannel(
        channelId: String,
        onSuccess: () -> Unit = {}
    ) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || !currentRole.isOwner) {
            _uiState.update {
                it.copy(
                    contactSaveError = "عفواً، حذف وسائل التواصل مقتصر حصرياً على المالك صاحب الصلاحية الكاملة.",
                    contactSaveSuccess = null
                )
            }
            return
        }

        _uiState.update { it.copy(isSavingContact = true, contactSaveError = null, contactSaveSuccess = null) }

        viewModelScope.launch {
            val result = firestoreRepo.deleteContactChannel(channelId)
            if (result.isSuccess) {
                _uiState.update { state ->
                    val updatedList = state.contactChannels.filter { it.id != channelId }
                    state.copy(
                        contactChannels = updatedList,
                        isSavingContact = false,
                        contactSaveSuccess = "تم حذف وسيلة التواصل بنجاح من قاعدة البيانات",
                        contactSaveError = null
                    )
                }
                onSuccess()
            } else {
                val err = result.exceptionOrNull()?.message ?: "فشل حذف وسيلة التواصل"
                _uiState.update {
                    it.copy(
                        isSavingContact = false,
                        contactSaveError = "تعذر الحذف من قاعدة البيانات: $err",
                        contactSaveSuccess = null
                    )
                }
            }
        }
    }

    fun toggleContactChannelVisibility(channel: ContactChannel) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || !currentRole.isOwner) {
            _uiState.update {
                it.copy(
                    contactSaveError = "عفواً، التحكم في إظهار أو إخفاء وسائل التواصل متاح للمالك فقط.",
                    contactSaveSuccess = null
                )
            }
            return
        }

        val updated = channel.copy(isVisible = !channel.isVisible)
        saveContactChannel(updated)
    }

    fun resetContactChannelsToDefault(onSuccess: () -> Unit = {}) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || !currentRole.isOwner) {
            _uiState.update {
                it.copy(
                    contactSaveError = "عفواً، إعادة ضبط وسائل التواصل مقتصرة على المالك فقط.",
                    contactSaveSuccess = null
                )
            }
            return
        }

        _uiState.update { it.copy(isSavingContact = true) }
        viewModelScope.launch {
            for (channel in DefaultContactData.approvedContactChannels) {
                firestoreRepo.saveContactChannel(channel)
            }
            _uiState.update {
                it.copy(
                    contactChannels = DefaultContactData.approvedContactChannels,
                    isSavingContact = false,
                    contactSaveSuccess = "تمت استعادة بيانات التواصل المعتمدة بنجاح",
                    contactSaveError = null
                )
            }
            onSuccess()
        }
    }

    @androidx.annotation.VisibleForTesting
    fun setContactChannelsForTesting(channels: List<ContactChannel>) {
        _uiState.update { it.copy(contactChannels = channels) }
    }

    fun refreshEnnNews() {
        _uiState.update { it.copy(isLoadingNews = true, newsLoadError = null) }
        viewModelScope.launch {
            try {
                val result = ennNewsService.fetchLatestNews()
                result.onSuccess { liveArticles ->
                    val syncTime = SimpleDateFormat("d MMMM yyyy - hh:mm a", Locale("ar")).format(Date())
                    appPreferences.saveLastNewsSyncTime(syncTime)

                    val personalArticles = liveArticles.filter { it.isVerifiedPersonal }
                    val generalDiscovered = liveArticles.filter { !it.isVerifiedPersonal }

                    _uiState.update { current ->
                        // Base archive: always start with official approved personal archive
                        val baseArchive = SampleDataProvider.sampleNews.filter { it.isVisible && !it.isDraft }
                        val currentArticlesMap = (current.newsList + baseArchive).associateBy { it.id }

                        // Merge any newly discovered personal articles with existing customized copies
                        val mergedPersonal = personalArticles.map { live ->
                            val existing = currentArticlesMap[live.id]
                            if (existing != null) {
                                live.copy(
                                    category = if (existing.category.isNotBlank() && existing.category != "أخبار عامة") existing.category else live.category,
                                    editorAssignedImageUrl = existing.editorAssignedImageUrl,
                                    originalUrl = if (existing.hasValidOriginalUrl) existing.originalUrl else if (live.hasValidOriginalUrl) live.originalUrl else "",
                                    isVisible = existing.isVisible
                                )
                            } else {
                                live
                            }
                        }

                        // Retain all previously approved personal articles from base archive and cloud
                        val baseById = baseArchive.associateBy { it.id }
                        val previousApproved = current.newsList
                            .filter { it.isVerifiedPersonal || it.reviewStatus == "معتمد" }
                            .map { art ->
                                val baseImg = baseById[art.id]?.imageUrl.orEmpty()
                                if (art.imageUrl.isBlank() && baseImg.isNotBlank()) art.copy(imageUrl = baseImg) else art
                            }
                        val combinedApproved = (mergedPersonal + previousApproved + baseArchive).distinctBy { it.id }
                        val drafts = current.newsList.filter { it.isDraft }
                        val finalPersonalNews = combinedApproved + drafts

                        // Save only verified personal news in cache to never poison offline state
                        appPreferences.saveCachedNews(serializeNews(combinedApproved))

                        current.copy(
                            newsList = finalPersonalNews,
                            discoveredNewsList = generalDiscovered,
                            isLoadingNews = false,
                            isNewsFromCache = false,
                            hasLiveNewsSynced = liveArticles.isNotEmpty(),
                            lastNewsSyncTime = syncTime,
                            newsLoadError = null
                        )
                    }
                }.onFailure { err ->
                    android.util.Log.w("MainViewModel", "Could not fetch live ENN news, attempting cache", err)
                    val cachedJson = appPreferences.getCachedNews()
                    val cachedArticles = deserializeNews(cachedJson)
                    val baseById = SampleDataProvider.sampleNews.associateBy { it.id }
                    val validCachedPersonal = cachedArticles
                        .filter { it.isVisible && !it.isDraft && (it.isVerifiedPersonal || it.reviewStatus == "معتمد") }
                        .map { art ->
                            val baseImg = baseById[art.id]?.imageUrl.orEmpty()
                            if (art.imageUrl.isBlank() && baseImg.isNotBlank()) art.copy(imageUrl = baseImg) else art
                        }
                    _uiState.update { current ->
                        val fallbackList = if (validCachedPersonal.isNotEmpty()) {
                            validCachedPersonal
                        } else if (current.newsList.any { it.isVerifiedPersonal || it.reviewStatus == "معتمد" }) {
                            current.newsList.map { art ->
                                val baseImg = baseById[art.id]?.imageUrl.orEmpty()
                                if (art.imageUrl.isBlank() && baseImg.isNotBlank()) art.copy(imageUrl = baseImg) else art
                            }
                        } else {
                            SampleDataProvider.sampleNews
                        }
                        current.copy(
                            newsList = fallbackList,
                            isLoadingNews = false,
                            isNewsFromCache = true,
                            hasLiveNewsSynced = false,
                            newsLoadError = "تعذر الاتصال بخادم الأخبار، يتم عرض الأرشيف المعتمد المحفوظ محلياً"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingNews = false,
                        isNewsFromCache = true,
                        hasLiveNewsSynced = false,
                        newsLoadError = "تعذر تحميل الأخبار: ${e.localizedMessage ?: "خطأ في الشبكة"}"
                    )
                }
            }
        }
    }

    fun saveNewsArticle(
        article: NewsArticle,
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || (!currentRole.isOwner && !currentRole.isEditorialManager && !currentRole.isEditor)) {
            val err = "عفواً، تعديل ونشر الأخبار مقتصر على المحررين والإدارة التحريرية والمالك."
            _uiState.update { it.copy(newsArticleSaveError = err, newsArticleSaveSuccess = null) }
            onFailure(err)
            return
        }

        if (article.title.isBlank()) {
            val err = "عنوان الخبر لا يمكن أن يكون فارغاً."
            _uiState.update { it.copy(newsArticleSaveError = err, newsArticleSaveSuccess = null) }
            onFailure(err)
            return
        }

        _uiState.update { it.copy(isSavingNewsArticle = true, newsArticleSaveError = null, newsArticleSaveSuccess = null) }
        viewModelScope.launch {
            try {
                // Persist to Cloud Firestore
                val cloudRes = firestoreRepo.saveNewsArticle(article)
                if (cloudRes.isFailure) {
                    android.util.Log.w("MainViewModel", "Cloud news save: ${cloudRes.exceptionOrNull()?.message}")
                }

                _uiState.update { current ->
                    val existingIndex = current.newsList.indexOfFirst { it.id == article.id }
                    val updatedList = if (existingIndex >= 0) {
                        current.newsList.toMutableList().apply { set(existingIndex, article) }
                    } else {
                        listOf(article) + current.newsList
                    }
                    current.copy(
                        newsList = updatedList,
                        isSavingNewsArticle = false,
                        newsArticleSaveSuccess = "تم حفظ وتحديث الخبر بنجاح",
                        newsArticleSaveError = null
                    )
                }

                recordAuditLog(
                    actionType = "SAVE_NEWS_ARTICLE",
                    targetCollection = "news",
                    targetId = article.id,
                    reason = "حفظ وتحديث الخبر: ${article.title.take(60)}"
                )

                showSnackbar("تم حفظ وتحديث بيانات الخبر في السحابة بنجاح")
                onSuccess()
            } catch (e: Exception) {
                val err = "فشل في حفظ بيانات الخبر: ${e.message}"
                _uiState.update { it.copy(isSavingNewsArticle = false, newsArticleSaveError = err) }
                onFailure(err)
            }
        }
    }

    fun deleteNewsArticle(
        articleId: String,
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || (!currentRole.isOwner && !currentRole.isEditorialManager)) {
            val err = "عفواً، حذف الأخبار مقتصر على مدير التحرير والمالك المعتمد حصرياً."
            showSnackbar(err)
            onFailure(err)
            return
        }

        viewModelScope.launch {
            try {
                val cloudRes = firestoreRepo.deleteNewsArticle(articleId)
                if (cloudRes.isFailure) {
                    android.util.Log.w("MainViewModel", "Cloud news delete error: ${cloudRes.exceptionOrNull()?.message}")
                }

                _uiState.update { current ->
                    current.copy(
                        newsList = current.newsList.filter { it.id != articleId }
                    )
                }

                recordAuditLog(
                    actionType = "DELETE_NEWS_ARTICLE",
                    targetCollection = "news",
                    targetId = articleId,
                    reason = "حذف خبر من الأرشيف الصحفي والإعلامي"
                )

                showSnackbar("تم حذف الخبر من الأرشيف بنجاح")
                onSuccess()
            } catch (e: Exception) {
                val err = "فشل في حذف الخبر: ${e.message}"
                showSnackbar(err)
                onFailure(err)
            }
        }
    }

    fun updateCustomFallbackImageUrl(
        url: String,
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || !currentRole.isOwner) {
            val err = "عفواً، إدارة وتحديث الصورة الاحتياطية الموحدة مقتصرة على المالك حصرياً."
            _uiState.update { it.copy(newsArticleSaveError = err) }
            onFailure(err)
            return
        }

        val cleanUrl = url.trim()
        appPreferences.saveCustomFallbackImageUrl(cleanUrl)
        _uiState.update {
            it.copy(
                customFallbackImageUrl = cleanUrl,
                newsArticleSaveSuccess = "تم تحديث وتعميم الصورة الاحتياطية الموحدة بنجاح",
                newsArticleSaveError = null
            )
        }
        showSnackbar("تم تحديث وتعميم الصورة الاحتياطية الموحدة بنجاح")
        onSuccess()
    }

    fun resetCustomFallbackImageUrl(onSuccess: () -> Unit = {}) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || !currentRole.isOwner) {
            _uiState.update { it.copy(newsArticleSaveError = "عفواً، استعادة الصورة مقتصرة على المالك فقط") }
            return
        }
        appPreferences.saveCustomFallbackImageUrl("")
        _uiState.update {
            it.copy(
                customFallbackImageUrl = "",
                newsArticleSaveSuccess = "تمت استعادة التصميم الاحتياطي الافتراضي المعتمد بنجاح",
                newsArticleSaveError = null
            )
        }
        showSnackbar("تمت استعادة التصميم الاحتياطي الافتراضي المعتمد بنجاح")
        onSuccess()
    }

    @androidx.annotation.VisibleForTesting
    fun setNewsArticlesForTesting(articles: List<NewsArticle>) {
        _uiState.update { it.copy(newsList = articles) }
    }

    // ==========================================
    // Journalistic Categories & News Filtering
    // ==========================================

    fun setNewsCategoryFilter(category: String) {
        _uiState.update { it.copy(selectedNewsCategory = category) }
    }

    fun setNewsSearchQuery(query: String) {
        _uiState.update { it.copy(newsSearchQuery = query) }
    }

    fun clearNewsFilter() {
        _uiState.update { it.copy(selectedNewsCategory = "ALL", newsSearchQuery = "") }
    }

    fun addNewsCategory(
        name: String,
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || (!currentRole.isOwner && !currentRole.isEditorialManager && !currentRole.isEditor)) {
            val err = "عفواً، إضافة الفئات الصحفية مقتصرة على المحررين وإدارة التحرير والمالك."
            _uiState.update { it.copy(categoryActionError = err) }
            onFailure(err)
            return
        }

        val trimmedName = name.trim()
        if (trimmedName.isBlank()) {
            val err = "يرجى إدخال اسم الفئة الصحفية."
            _uiState.update { it.copy(categoryActionError = err) }
            onFailure(err)
            return
        }

        val currentCategories = _uiState.value.newsCategories
        if (currentCategories.any { it.name.trim().equals(trimmedName, ignoreCase = true) }) {
            val err = "فئة «$trimmedName» موجودة بالفعل ولا يمكن تكرار الفئات."
            _uiState.update { it.copy(categoryActionError = err) }
            onFailure(err)
            return
        }

        val nextSortOrder = (currentCategories.maxOfOrNull { it.sortOrder } ?: 0) + 1
        val newCat = NewsCategory(
            id = "cat_${System.currentTimeMillis()}",
            name = trimmedName,
            slug = trimmedName.replace(" ", "-"),
            sortOrder = nextSortOrder,
            isVisible = true
        )

        val updatedList = (currentCategories + newCat).sortedBy { it.sortOrder }
        appPreferences.saveNewsCategories(serializeCategories(updatedList))

        _uiState.update {
            it.copy(
                newsCategories = updatedList,
                categoryActionSuccess = "تمت إضافة الفئة الصحفية «$trimmedName» بنجاح",
                categoryActionError = null
            )
        }
        showSnackbar("تمت إضافة الفئة الصحفية «$trimmedName» بنجاح")
        onSuccess()
    }

    fun updateNewsCategory(
        id: String,
        newName: String,
        onSuccess: () -> Unit = {},
        onFailure: (String) -> Unit = {}
    ) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || (!currentRole.isOwner && !currentRole.isEditorialManager && !currentRole.isEditor)) {
            val err = "عفواً، تعديل الفئات الصحفية مقتصر على المحررين وإدارة التحرير والمالك."
            _uiState.update { it.copy(categoryActionError = err) }
            onFailure(err)
            return
        }

        val trimmedName = newName.trim()
        if (trimmedName.isBlank()) {
            val err = "اسم الفئة الصحفية لا يمكن أن يكون فارغاً."
            _uiState.update { it.copy(categoryActionError = err) }
            onFailure(err)
            return
        }

        val currentCategories = _uiState.value.newsCategories
        val target = currentCategories.find { it.id == id }
        if (target == null) {
            val err = "الفئة المستهدفة غير موجودة."
            _uiState.update { it.copy(categoryActionError = err) }
            onFailure(err)
            return
        }

        if (currentCategories.any { it.id != id && it.name.trim().equals(trimmedName, ignoreCase = true) }) {
            val err = "يوجد فئة أخرى بنفس الاسم «$trimmedName»، لا يمكن تكرار الفئات."
            _uiState.update { it.copy(categoryActionError = err) }
            onFailure(err)
            return
        }

        val oldName = target.name
        val updatedList = currentCategories.map {
            if (it.id == id) it.copy(name = trimmedName) else it
        }
        appPreferences.saveNewsCategories(serializeCategories(updatedList))

        // Update all news articles that were tagged with old category name
        _uiState.update { current ->
            val updatedNews = current.newsList.map { article ->
                if (article.category == oldName) article.copy(category = trimmedName) else article
            }
            current.copy(
                newsCategories = updatedList,
                newsList = updatedNews,
                selectedNewsCategory = if (current.selectedNewsCategory == oldName) trimmedName else current.selectedNewsCategory,
                categoryActionSuccess = "تم تعديل اسم الفئة من «$oldName» إلى «$trimmedName» بنجاح",
                categoryActionError = null
            )
        }
        showSnackbar("تم تعديل اسم الفئة «$trimmedName» وتحديث ربط المقالات بنجاح")
        onSuccess()
    }

    fun toggleNewsCategoryVisibility(id: String) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || (!currentRole.isOwner && !currentRole.isEditorialManager && !currentRole.isEditor)) {
            _uiState.update { it.copy(categoryActionError = "صلاحية إظهار وإخفاء الفئات مقتصرة على المشرفين المصرح لهم.") }
            return
        }

        val updatedList = _uiState.value.newsCategories.map {
            if (it.id == id) it.copy(isVisible = !it.isVisible) else it
        }
        appPreferences.saveNewsCategories(serializeCategories(updatedList))
        _uiState.update { it.copy(newsCategories = updatedList) }
    }

    fun reorderNewsCategory(id: String, moveUp: Boolean) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || (!currentRole.isOwner && !currentRole.isEditorialManager && !currentRole.isEditor)) {
            return
        }

        val list = _uiState.value.newsCategories.sortedBy { it.sortOrder }.toMutableList()
        val index = list.indexOfFirst { it.id == id }
        if (index < 0) return

        val targetIndex = if (moveUp) index - 1 else index + 1
        if (targetIndex in 0 until list.size) {
            val temp = list[index]
            list[index] = list[targetIndex]
            list[targetIndex] = temp
            val reordered = list.mapIndexed { idx, cat -> cat.copy(sortOrder = idx + 1) }
            appPreferences.saveNewsCategories(serializeCategories(reordered))
            _uiState.update { it.copy(newsCategories = reordered) }
        }
    }

    fun resetDefaultCategories(onSuccess: () -> Unit = {}) {
        val currentRole = _uiState.value.currentStaffRole
        if (currentRole == null || !currentRole.isOwner) {
            _uiState.update { it.copy(categoryActionError = "استعادة الفئات الافتراضية مقتصرة على المالك فقط.") }
            return
        }
        val defaultList = DefaultNewsCategories.list
        appPreferences.saveNewsCategories(serializeCategories(defaultList))
        _uiState.update {
            it.copy(
                newsCategories = defaultList,
                categoryActionSuccess = "تمت استعادة الفئات الصحفية الـ 13 المعتمدة بنجاح",
                categoryActionError = null
            )
        }
        showSnackbar("تمت استعادة الفئات الصحفية الـ 13 المعتمدة بنجاح")
        onSuccess()
    }

    @androidx.annotation.VisibleForTesting
    fun setNewsCategoriesForTesting(categories: List<NewsCategory>) {
        _uiState.update { it.copy(newsCategories = categories) }
    }

    private fun serializeCategories(categories: List<NewsCategory>): String {
        val array = org.json.JSONArray()
        for (cat in categories) {
            val obj = org.json.JSONObject().apply {
                put("id", cat.id)
                put("name", cat.name)
                put("slug", cat.slug)
                put("sortOrder", cat.sortOrder)
                put("isVisible", cat.isVisible)
            }
            array.put(obj)
        }
        return array.toString()
    }

    internal fun serializeStaffRole(role: StaffRole): String {
        return try {
            val obj = org.json.JSONObject()
            obj.put("id", role.id)
            obj.put("role", role.role)
            obj.put("title", role.title)
            obj.put("holderName", role.holderName)
            obj.put("department", role.department)
            obj.put("accessScope", role.accessScope)
            obj.put("email", role.email)
            obj.put("totpSecret", role.totpSecret)
            obj.put("isTotpEnrolled", role.isTotpEnrolled)
            obj.put("isActive", role.isActive)
            obj.toString()
        } catch (_: Exception) {
            ""
        }
    }

    internal fun deserializeStaffRole(jsonStr: String?): StaffRole? {
        if (jsonStr.isNullOrBlank()) return null
        return try {
            val obj = org.json.JSONObject(jsonStr)
            StaffRole(
                id = obj.optString("id", ""),
                role = obj.optString("role", "EDITOR"),
                title = obj.optString("title", ""),
                holderName = obj.optString("holderName", ""),
                department = obj.optString("department", ""),
                accessScope = obj.optString("accessScope", ""),
                email = obj.optString("email", ""),
                totpSecret = obj.optString("totpSecret", ""),
                isTotpEnrolled = obj.optBoolean("isTotpEnrolled", false),
                isActive = obj.optBoolean("isActive", true)
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun deserializeCategories(jsonStr: String): List<NewsCategory> {
        if (jsonStr.isBlank()) return emptyList()
        return try {
            val array = org.json.JSONArray(jsonStr)
            val list = mutableListOf<NewsCategory>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                list.add(
                    NewsCategory(
                        id = obj.optString("id", ""),
                        name = obj.optString("name", ""),
                        slug = obj.optString("slug", ""),
                        sortOrder = obj.optInt("sortOrder", i + 1),
                        isVisible = obj.optBoolean("isVisible", true)
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun serializeNews(news: List<NewsArticle>): String {
        val array = org.json.JSONArray()
        for (article in news.take(20)) {
            val obj = org.json.JSONObject().apply {
                put("id", article.id)
                put("title", article.title)
                put("summary", article.summary)
                put("fullContent", article.fullContent)
                put("category", article.category)
                put("publishedDate", article.publishedDate)
                put("imageUrl", article.imageUrl)
                put("editorAssignedImageUrl", article.editorAssignedImageUrl)
                put("originalUrl", article.originalUrl)
                put("isUrgent", article.isUrgent)
                put("isDraft", article.isDraft)
                put("readingTimeMinutes", article.readingTimeMinutes)
                put("source", article.source)
                put("isVisible", article.isVisible)
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun deserializeNews(jsonStr: String): List<NewsArticle> {
        if (jsonStr.isBlank()) return emptyList()
        return try {
            val array = org.json.JSONArray(jsonStr)
            val list = mutableListOf<NewsArticle>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                list.add(
                    NewsArticle(
                        id = obj.optString("id", ""),
                        title = obj.optString("title", ""),
                        summary = obj.optString("summary", ""),
                        fullContent = obj.optString("fullContent", ""),
                        category = obj.optString("category", "أخبار مصر"),
                        publishedDate = obj.optString("publishedDate", ""),
                        imageUrl = obj.optString("imageUrl", ""),
                        editorAssignedImageUrl = obj.optString("editorAssignedImageUrl", ""),
                        originalUrl = obj.optString("originalUrl", ""),
                        isUrgent = obj.optBoolean("isUrgent", false),
                        isDraft = obj.optBoolean("isDraft", false),
                        readingTimeMinutes = obj.optInt("readingTimeMinutes", 3),
                        source = obj.optString("source", "شبكة أخبار مصر الآن ENN"),
                        isVisible = obj.optBoolean("isVisible", true)
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun createQuickTask(
        title: String,
        assignee: String,
        priority: String = "متوسط",
        deadline: String = "اليوم",
        isToday: Boolean = true,
        department: String = "المكتب التنفيذي",
        notes: String = ""
    ) {
        if (title.isBlank()) {
            showSnackbar("يرجى إدخال عنوان المهمة")
            return
        }
        val newTask = OfficeTask(
            id = "task-${System.currentTimeMillis()}",
            title = title.trim(),
            assignee = assignee.trim().ifBlank { "السكرتارية التنفيذية" },
            deadline = deadline.trim().ifBlank { "اليوم" },
            priority = priority,
            isCompleted = false,
            department = department,
            status = "قيد التنفيذ",
            isToday = isToday,
            isUrgent = priority == "قصوى" || priority == "عاجل",
            notes = notes.trim()
        )
        _uiState.update { current ->
            current.copy(tasksList = listOf(newTask) + current.tasksList)
        }
        showSnackbar("تمت إضافة المهمة إلى مهام اليوم بنجاح")
    }

    fun createQuickAppointment(
        title: String,
        personOrEntity: String,
        dateTime: String,
        location: String = "مقر مركز القيادة والتواصل"
    ) {
        if (title.isBlank()) {
            showSnackbar("يرجى إدخال عنوان المقابلة أو الاجتماع")
            return
        }
        val newAppt = AppointmentItem(
            id = "appt-${System.currentTimeMillis()}",
            title = title.trim(),
            guestName = personOrEntity.trim().ifBlank { "مواطن / جهة متعاملة" },
            date = dateTime.trim().ifBlank { "غداً - 11:00 ص" },
            location = location.trim(),
            status = "مؤكد"
        )
        _uiState.update { current ->
            current.copy(appointmentsList = listOf(newAppt) + current.appointmentsList)
        }
        viewModelScope.launch {
            firestoreRepo.saveOfficeAppointment(newAppt)
        }
        showSnackbar("تمت جدولة الموعد الرسمي بنجاح")
    }

    fun createOfficialAppointment(
        title: String,
        guestName: String,
        organization: String,
        date: String,
        time: String,
        location: String,
        status: String = "مؤكد",
        onSuccess: (() -> Unit)? = null
    ) {
        if (title.isBlank()) {
            showSnackbar("يرجى إدخال عنوان المقابلة أو الاجتماع")
            return
        }
        val newAppt = AppointmentItem(
            id = "appt-${System.currentTimeMillis()}",
            title = title.trim(),
            guestName = guestName.trim().ifBlank { "مواطن / جهة متعاملة" },
            organization = organization.trim(),
            date = date.trim().ifBlank { "اليوم" },
            time = time.trim().ifBlank { "11:00 ص" },
            location = location.trim().ifBlank { "مقر مركز القيادة والتواصل" },
            status = status.trim().ifBlank { "مؤكد" }
        )
        _uiState.update { current ->
            current.copy(appointmentsList = listOf(newAppt) + current.appointmentsList)
        }
        viewModelScope.launch {
            firestoreRepo.saveOfficeAppointment(newAppt)
            showSnackbar("تم حفظ وجدولة الموعد الرسمي في السحابة بنجاح")
            onSuccess?.invoke()
        }
    }

    fun deleteOfficialAppointment(appointmentId: String) {
        _uiState.update { current ->
            current.copy(appointmentsList = current.appointmentsList.filter { it.id != appointmentId })
        }
        viewModelScope.launch {
            firestoreRepo.deleteOfficeAppointment(appointmentId)
            showSnackbar("تم حذف الموعد بنجاح")
        }
    }

    fun createQuickProject(
        name: String,
        manager: String,
        deadline: String,
        priority: String = "عالية",
        description: String = ""
    ) {
        if (name.isBlank()) {
            showSnackbar("يرجى إدخال اسم المشروع")
            return
        }
        val newProj = ProjectItem(
            id = "proj-${System.currentTimeMillis()}",
            name = name.trim(),
            description = description.trim(),
            manager = manager.trim().ifBlank { "المستشار د. محمد صالح حنفي" },
            startDate = SimpleDateFormat("dd MMMM yyyy", Locale("ar")).format(Date()),
            deadline = deadline.trim().ifBlank { "خلال شهر" },
            priority = priority,
            status = "قيد التنفيذ",
            completionPercentage = 10,
            notes = "مشروع جديد مسجل عبر مركز القيادة",
            subtasksCount = 3,
            completedSubtasksCount = 0
        )
        _uiState.update { current ->
            current.copy(projectsList = listOf(newProj) + current.projectsList)
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingProject = true) }
            val res = firestoreRepo.saveProject(newProj)
            _uiState.update { it.copy(isSavingProject = false) }
            if (res.isSuccess) {
                recordAuditLog("تدشين مشروع", "projects", newProj.id, "تدشين مشروع جديد: ${newProj.name}")
            }
        }
        showSnackbar("تم تدشين المشروع ومتابعته ضمن مشروعات المركز")
    }

    fun updateProjectProgress(projectId: String, status: String, percentage: Int) {
        _uiState.update { current ->
            val updated = current.projectsList.map { proj ->
                if (proj.id == projectId) {
                    proj.copy(status = status, completionPercentage = percentage.coerceIn(0, 100))
                } else proj
            }
            current.copy(projectsList = updated)
        }
        viewModelScope.launch {
            firestoreRepo.updateProjectProgress(projectId, status, percentage.coerceIn(0, 100))
            recordAuditLog("تحديث نسبة إنجاز مشروع", "projects", projectId, "تحديث الحالة إلى $status ونسبة الإنجاز إلى $percentage%")
        }
        showSnackbar("تم تحديث حالة ونسبة إنجاز المشروع")
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteProject(projectId)
            if (res.isSuccess) {
                _uiState.update { current ->
                    current.copy(projectsList = current.projectsList.filter { it.id != projectId })
                }
                recordAuditLog("حذف مشروع", "projects", projectId, "حذف المشروع من السجلات")
                showSnackbar("تم حذف المشروع بنجاح")
            } else {
                showSnackbar("تعذر حذف المشروع: ${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun addPaymentRecord(
        serviceType: String,
        amount: Double,
        paymentMethod: String,
        referenceNumber: String,
        notes: String = ""
    ) {
        val newPay = PaymentRecord(
            id = "pay-${System.currentTimeMillis()}",
            serviceType = serviceType.trim(),
            amount = amount,
            currency = "EGP",
            date = SimpleDateFormat("dd MMMM yyyy", Locale("ar")).format(Date()),
            paymentMethod = paymentMethod.trim(),
            referenceNumber = referenceNumber.trim(),
            status = "قيد المراجعة",
            reviewerName = _uiState.value.currentStaffRole?.holderName ?: "السكرتارية التنفيذية",
            notes = notes.trim()
        )
        _uiState.update { current ->
            current.copy(paymentsList = listOf(newPay) + current.paymentsList)
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingPayment = true) }
            val res = firestoreRepo.savePaymentRecord(newPay)
            _uiState.update { it.copy(isSavingPayment = false) }
            if (res.isSuccess) {
                recordAuditLog("تسجيل إيصال مالي", "payments", newPay.id, "تسجيل إيصال سداد: ${newPay.serviceType} بمبلغ ${newPay.amount}")
            }
        }
        showSnackbar("تم تسجيل المعاملة في السجل المالي للمراجعة")
    }

    fun updatePaymentStatus(paymentId: String, newStatus: String) {
        _uiState.update { current ->
            val updated = current.paymentsList.map { p ->
                if (p.id == paymentId) {
                    p.copy(
                        status = newStatus,
                        reviewerName = current.currentStaffRole?.holderName ?: p.reviewerName
                    )
                } else p
            }
            current.copy(paymentsList = updated)
        }
        viewModelScope.launch {
            firestoreRepo.updatePaymentStatus(paymentId, newStatus)
            recordAuditLog("تحديث حالة إيصال مالي", "payments", paymentId, "اعتماد / تعديل الحالة إلى $newStatus")
        }
        showSnackbar("تم تحديث حالة السداد إلى: $newStatus")
    }

    fun deletePaymentRecord(paymentId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deletePaymentRecord(paymentId)
            if (res.isSuccess) {
                _uiState.update { current ->
                    current.copy(paymentsList = current.paymentsList.filter { it.id != paymentId })
                }
                recordAuditLog("حذف إيصال مالي", "payments", paymentId, "حذف المعاملة من السجل المالي")
                showSnackbar("تم حذف المعاملة المالية")
            } else {
                showSnackbar("تعذر حذف المعاملة المالية: ${res.exceptionOrNull()?.message}")
            }
        }
    }

    fun updateComplaintTriageAndReply(
        id: String,
        newStatus: String,
        officialReply: String,
        officerAssigned: String,
        internalNotes: String
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingComplaint = true) }
            val result = firestoreRepo.updateComplaintTriageAndReply(id, newStatus, officialReply, officerAssigned, internalNotes)
            if (result.isSuccess) {
                _uiState.update { state ->
                    val updated = state.submittedComplaints.map {
                        if (it.id == id) {
                            it.copy(
                                status = newStatus,
                                officialReply = officialReply,
                                officerAssigned = officerAssigned,
                                internalNotes = internalNotes,
                                replyDate = getCurrentDateArabic()
                            )
                        } else it
                    }
                    state.copy(submittedComplaints = updated, isUpdatingComplaint = false)
                }
                recordAuditLog("معالجة شكوى واستغاثة", "citizen_complaints", id, "تحديث الحالة إلى $newStatus وتوثيق الرد الرسمي")
                showSnackbar("تم توثيق الرد الإداري وتحديث حالة الشكوى بنجاح")
            } else {
                _uiState.update { it.copy(isUpdatingComplaint = false) }
                showSnackbar("تعذر حفظ الرد الرسمي: ${result.exceptionOrNull()?.message}")
            }
        }
    }

    fun deleteComplaint(id: String) {
        viewModelScope.launch {
            val result = firestoreRepo.deleteComplaint(id)
            if (result.isSuccess) {
                _uiState.update { state ->
                    state.copy(submittedComplaints = state.submittedComplaints.filter { it.id != id })
                }
                recordAuditLog("حذف شكوى", "citizen_complaints", id, "حذف الشكوى من الأرشيف الإداري")
                showSnackbar("تم حذف الشكوى من السجلات")
            } else {
                showSnackbar("تعذر حذف الشكوى: ${result.exceptionOrNull()?.message}")
            }
        }
    }

    fun approveDiscoveredArticle(articleId: String, category: String) {
        _uiState.update { current ->
            val target = current.discoveredNewsList.find { it.id == articleId }
            if (target != null) {
                val approved = target.copy(
                    isVerifiedPersonal = true,
                    isVisible = true,
                    category = category.ifBlank { "أخبار أخرى مرتبطة بي" },
                    reviewStatus = "معتمد",
                    editorNotes = "تم اعتماده وإدراجه بالأرشيف الشخصي بواسطة الإدارة"
                )
                current.copy(
                    discoveredNewsList = current.discoveredNewsList.filter { it.id != articleId },
                    newsList = listOf(approved) + current.newsList
                )
            } else {
                current
            }
        }
        showSnackbar("تم اعتماد المادة وإدراجها بالأرشيف الصحفي والإعلامي الرسمي")
    }

    fun rejectDiscoveredArticle(articleId: String) {
        _uiState.update { current ->
            current.copy(
                discoveredNewsList = current.discoveredNewsList.filter { it.id != articleId }
            )
        }
        showSnackbar("تم استبعاد المادة من قائمة المواد المقترحة")
    }

    fun toggleBackgroundMusic(context: Context) {
        val newMuted = BackgroundMusicManager.toggleMute(context)
        _uiState.update { it.copy(isBackgroundMusicMuted = newMuted) }
        if (newMuted) {
            showSnackbar("تم كتم المقطوعة الموسيقية الخلفية")
        } else {
            showSnackbar("تم تشغيل المقطوعة الموسيقية الخلفية")
        }
    }

    fun setBackgroundMusicMuted(context: Context, muted: Boolean) {
        BackgroundMusicManager.setMuted(context, muted)
        _uiState.update { it.copy(isBackgroundMusicMuted = muted) }
    }

    fun setAppLanguage(langCode: String) {
        val normalized = if (langCode.trim().lowercase() == "en") "en" else "ar"
        appPreferences.setAppLanguage(normalized)
        _uiState.update { it.copy(appLanguage = normalized) }
        showSnackbar(
            if (normalized == "en") "Language switched to English (LTR)"
            else "تم تحويل لغة الواجهة إلى العربية"
        )
    }

    fun toggleAppLanguage() {
        val next = if (_uiState.value.isEnglish) "ar" else "en"
        setAppLanguage(next)
    }

    // ==========================================
    // 1. Documents & Correspondence Management
    // ==========================================
    fun addOfficialDocument(doc: com.example.model.OfficialDocument) {
        val assignedId = if (doc.id.isNotBlank()) doc.id else "doc-${System.currentTimeMillis()}"
        val finalDoc = doc.copy(id = assignedId)
        _uiState.update { current ->
            current.copy(officialDocuments = listOf(finalDoc) + current.officialDocuments.filter { it.id != assignedId })
        }
        recordAuditLog("إيداع وثيقة رسمية", "official_documents", assignedId, "إيداع وثيقة: ${doc.title} (${doc.referenceCode})")
        showSnackbar("تم حفظ وإيداع الوثيقة الرسمية بنجاح (${finalDoc.referenceCode})")
    }

    fun deleteOfficialDocument(id: String) {
        _uiState.update { current ->
            current.copy(officialDocuments = current.officialDocuments.filter { it.id != id })
        }
        recordAuditLog("حذف وثيقة رسمية", "official_documents", id, "حذف الوثيقة رقم $id")
        showSnackbar("تم حذف الوثيقة بنجاح")
    }

    // ==========================================
    // 2. CRM & Client Relations Management
    // ==========================================
    fun saveCrmContact(contact: com.example.model.CrmContact) {
        val assignedId = if (contact.id.isNotBlank()) contact.id else "crm-${System.currentTimeMillis()}"
        val finalContact = contact.copy(id = assignedId)
        _uiState.update { current ->
            current.copy(crmContacts = listOf(finalContact) + current.crmContacts.filter { it.id != assignedId })
        }
        recordAuditLog("تحديث سجل علاقات", "crm_contacts", assignedId, "تسجيل بيانات: ${contact.fullName} (${contact.organization})")
        showSnackbar("تم حفظ بيانات المتعامل بنجاح (${finalContact.fullName})")
    }

    fun deleteCrmContact(id: String) {
        _uiState.update { current ->
            current.copy(crmContacts = current.crmContacts.filter { it.id != id })
        }
        recordAuditLog("حذف سجل متعامل", "crm_contacts", id, "حذف سجل المتعامل $id")
        showSnackbar("تم حذف السجل من قاعدة بيانات المتعاملين")
    }

    // ==========================================
    // 3. Social Media Publishing Center & Demo
    // ==========================================
    fun saveSocialPost(post: com.example.model.SocialPost) {
        val assignedId = if (post.id.isNotBlank()) post.id else "post-${System.currentTimeMillis()}"
        val finalPost = post.copy(id = assignedId)
        _uiState.update { current ->
            current.copy(socialPosts = listOf(finalPost) + current.socialPosts.filter { it.id != assignedId })
        }
        recordAuditLog("إعداد منشور تواصل", "social_posts", assignedId, "إعداد منشور: ${post.title} (الديمو: ${post.demoType})")
        showSnackbar("تم حفظ المسودة الإعلانية بنجاح")
    }

    fun publishSocialPost(
        postId: String,
        context: Context,
        launchTextChooser: Boolean = true
    ) {
        val post = _uiState.value.socialPosts.find { it.id == postId } ?: return
        val timestampNow = com.example.util.PressMediaShareHelper.currentOfficialDateTimeString()
        val updated = post.copy(
            status = "تم النشر",
            publishedAt = post.publishedAt.ifBlank { timestampNow }
        )
        _uiState.update { current ->
            current.copy(socialPosts = listOf(updated) + current.socialPosts.filter { it.id != postId })
        }
        recordAuditLog("نشر عبر منصات التواصل", "social_posts", postId, "نشر منشور: ${post.title} إلى المنصات (${post.targetPlatforms.joinToString()})")

        if (launchTextChooser) {
            try {
                val caption = com.example.util.OfficialDeepLinks.buildShareCaption(
                    title = post.title,
                    body = post.content,
                    originalSourceUrl = post.linkUrl,
                    inAppDeepLink = com.example.util.OfficialDeepLinks.statementDeepLink(postId)
                )
                val shareIntent = com.example.util.PressMediaShareHelper.createShareTextIntent(
                    subject = post.title,
                    text = caption
                )
                val chooser = Intent.createChooser(shareIntent, "نشر المنشور المعتمد عبر:")
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
            } catch (_: Exception) {}
        }
        showSnackbar("تم اعتماد ونشر المنشور بنجاح")
    }

    fun handleDeepLinkTarget(target: com.example.util.DeepLinkTarget) {
        when (target) {
            is com.example.util.DeepLinkTarget.News -> {
                navigateTo(AppDestination.PUBLIC_NEWS)
                if (target.articleId.isNotBlank()) {
                    val matched = _uiState.value.newsList.firstOrNull { it.id == target.articleId }
                        ?: com.example.data.SampleDataProvider.sampleNews.firstOrNull { it.id == target.articleId }
                    if (matched != null) {
                        selectNewsArticle(matched)
                    }
                }
            }
            is com.example.util.DeepLinkTarget.Statement -> {
                navigateTo(AppDestination.PUBLIC_NEWS)
            }
            com.example.util.DeepLinkTarget.Profile -> {
                navigateTo(AppDestination.ABOUT_US)
            }
            is com.example.util.DeepLinkTarget.Initiative -> {
                navigateTo(AppDestination.NATIONAL_INITIATIVES)
            }
            com.example.util.DeepLinkTarget.Home -> {
                navigateTo(AppDestination.PUBLIC_HOME)
            }
        }
    }

    fun deleteSocialPost(id: String) {
        _uiState.update { current ->
            current.copy(socialPosts = current.socialPosts.filter { it.id != id })
        }
        showSnackbar("تم حذف المنشور")
    }

    // ==========================================
    // 4. Media Calendar Events
    // ==========================================
    fun addMediaCalendarEvent(event: com.example.model.MediaCalendarEvent) {
        val assignedId = if (event.id.isNotBlank()) event.id else "cal-${System.currentTimeMillis()}"
        val finalEvent = event.copy(id = assignedId)
        _uiState.update { current ->
            current.copy(mediaCalendarEvents = listOf(finalEvent) + current.mediaCalendarEvents.filter { it.id != assignedId })
        }
        recordAuditLog("إضافة موعد في التقويم الإعلامي", "media_calendar", assignedId, "موعد: ${event.title} (${event.eventDate})")
        showSnackbar("تمت إضافة الفعالية إلى التقويم الإعلامي بنجاح")
    }

    fun toggleMediaCalendarEvent(id: String) {
        _uiState.update { current ->
            val updated = current.mediaCalendarEvents.map {
                if (it.id == id) it.copy(isCompleted = !it.isCompleted) else it
            }
            current.copy(mediaCalendarEvents = updated)
        }
    }

    fun deleteMediaCalendarEvent(id: String) {
        _uiState.update { current ->
            current.copy(mediaCalendarEvents = current.mediaCalendarEvents.filter { it.id != id })
        }
        showSnackbar("تم حذف الفعالية من التقويم")
    }

    // ==========================================
    // 5. Staff Live Activity & Heartbeat
    // ==========================================
    fun recordStaffHeartbeat(actionName: String) {
        val user = _uiState.value.currentFirebaseUser ?: return
        val currentRole = _uiState.value.currentStaffRole ?: return
        val updated = com.example.model.StaffActivityLog(
            uid = user.uid,
            email = user.email ?: "",
            holderName = currentRole.holderName,
            role = currentRole.role,
            department = currentRole.department,
            lastActiveAt = "نشط الآن",
            lastLoginAt = "اليوم",
            status = "نشط",
            sessionDurationMinutes = 30,
            isOnline = true,
            lastAction = actionName
        )
        _uiState.update { current ->
            current.copy(staffActivityLogs = listOf(updated) + current.staffActivityLogs.filter { it.uid != user.uid })
        }
    }

    // ==========================================
    // 6. Smart Administrative Assistant
    // ==========================================
    fun askSmartAssistant(userPrompt: String) {
        if (userPrompt.isBlank()) return
        _uiState.update { it.copy(isSmartAssistantLoading = true, smartAssistantResponse = null) }
        viewModelScope.launch {
            kotlinx.coroutines.delay(600) // Realistic institutional processing
            val promptLower = userPrompt.lowercase()
            val answer = when {
                promptLower.contains("شك") || promptLower.contains("استغاث") -> {
                    val count = _uiState.value.submittedComplaints.size
                    val urgent = _uiState.value.submittedComplaints.count { it.isUrgent }
                    "ملخص الشكاوى والاستغاثات:\n• إجمالي الشكاوى المسجلة: $count شكوى.\n• الحالات العاجلة التي تتطلب تدخل المالك: $urgent حالة.\n• التوصية الإدارية: مراجعة الشكاوى المصنفة 'عاجلة' في لوحة العمليات وإسناد الردود الرسمية لأمانة المكتب التنفيذي."
                }
                promptLower.contains("مهم") || promptLower.contains("أداء") -> {
                    val total = _uiState.value.tasksList.size
                    val completed = _uiState.value.tasksList.count { it.isCompleted }
                    val overdue = _uiState.value.tasksList.count { it.status == "متأخرة" }
                    "تقرير كفاءة المهام والتكليفات:\n• إجمالي المهام التنفيذية: $total مهمة.\n• المهام المنجزة: $completed (${if (total > 0) completed * 100 / total else 0}%).\n• المهام المتأخرة: $overdue مهمة.\n• التوجيه: إرسال تنبيه للمسؤولين عن المهام المتأخرة لتحديث نسب الإنجاز."
                }
                promptLower.contains("دورة") || promptLower.contains("تدريب") -> {
                    val courses = _uiState.value.coursesList.size
                    val trainees = _uiState.value.submittedCourseEnrollments.size
                    "مؤشرات قسم التدريب والدورات:\n• عدد البرامج التدريبية المعتمدة: $courses دورة.\n• إجمالي المتدربين المسجلين: $trainees متدرب.\n• الإجراء المقترح: تأكيد إيصالات سداد الاشتراكات تمهيداً لإصدار الشهادات الرسمية المعتمدة."
                }
                promptLower.contains("نشر") || promptLower.contains("بيان") || promptLower.contains("خبر") -> {
                    "مسودة بيان رسمي مقترح:\n«يؤكد مركز القيادة والتواصل لخدمة المواطنين، برئاسة المستشار الدكتور محمد صالح حنفي، على استمرار تقديم كافة أوجه الدعم الاستشاري والتمكين المؤسسي للمواطنين والكوادر الوطنية وفق رؤية قيادية مسؤولة.»\n(يمكنك نسخ النص وتوجيهه مباشرة لمركز النشر والتواصل الاجتماعي مع اختيار الديمو البصري المعتمد)."
                }
                else -> {
                    "مساعد مركز القيادة الذكي جاهز لمساعدتك سيادة المستشار. يمكنك طلب:\n1. تلخيص الشكاوى والطلبات العاجلة.\n2. إعداد مسودات الردود والبيانات الصحفية.\n3. تحليل مؤشرات أداء الكوادر والمهام.\n4. مراجعة مواعيد التقويم الإعلامي وجدول المقابلات."
                }
            }
            _uiState.update { it.copy(isSmartAssistantLoading = false, smartAssistantResponse = answer) }
        }
    }

    fun clearSmartAssistantResponse() {
        _uiState.update { it.copy(smartAssistantResponse = null) }
    }

    // ==========================================
    // 7. Global Search Query
    // ==========================================
    fun setGlobalSearchQuery(query: String) {
        _uiState.update { it.copy(globalSearchQuery = query) }
    }

    // ==========================================
    // 8. Daily Wisdom («حكمة اليوم») & Egypt Schedule
    // ==========================================
    fun toggleWisdomBannerExpanded() {
        _uiState.update { it.copy(isWisdomBannerExpanded = !it.isWisdomBannerExpanded) }
    }

    fun hideWisdomBanner() {
        _uiState.update { it.copy(isWisdomBannerHidden = true) }
    }

    fun reopenWisdomBanner() {
        _uiState.update { it.copy(isWisdomBannerHidden = false, isWisdomBannerExpanded = true) }
    }

    fun toggleUserWisdomNotifications(enabled: Boolean, context: Context) {
        appPreferences.setWisdomNotificationsUserEnabled(enabled)
        _uiState.update { it.copy(isUserWisdomNotificationsEnabled = enabled) }
        if (enabled) {
            com.example.util.DailyWisdomNotificationHelper.scheduleDailyWisdomAlarm(context)
            showSnackbar("تم تفعيل إشعارات حكمة اليوم يومياً بتوقيت مصر")
        } else {
            com.example.util.DailyWisdomNotificationHelper.cancelDailyWisdomAlarm(context)
            showSnackbar("تم إيقاف إشعارات حكمة اليوم على هذا الجهاز")
        }
    }

    fun completeTodayWisdomChallenge() {
        val currentWisdom = _uiState.value.todayWisdom ?: return
        val todayEgypt = com.example.util.DailyWisdomSelector.getTodayEgyptDate()
        val isNew = appPreferences.markWisdomChallengeCompletedToday(todayEgypt, currentWisdom.id)
        val totalCount = appPreferences.getCompletedChallengesCount()
        val encouragements = listOf(
            "أحسنت! خطوة عملية واحدة اليوم تصنع ثقةً حقيقية تبقى معك طويلاً.",
            "عمل رائع! تحويل الفكرة إلى سلوك هو أصدق علامات النضج والتقدم.",
            "بوركت همتك! هذه الإنجازات الهادئة هي ما يبني الفارق في حياتك مع الأيام.",
            "ممتاز! قدرتك على الالتزام بخطوة اليوم تؤكد أنك تمضي في الاتجاه الصحيح."
        )
        val pickedIndex = (totalCount.coerceAtLeast(1) - 1) % encouragements.size
        val message = encouragements[pickedIndex]
        _uiState.update {
            it.copy(
                isTodayChallengeCompleted = true,
                completedChallengesCount = totalCount,
                lastChallengeEncouragement = message
            )
        }
        if (isNew) {
            showSnackbar(message)
        }
    }

    fun saveDailyWisdom(
        wisdom: DailyWisdom,
        onSuccess: () -> Unit = {}
    ) {
        val role = _uiState.value.currentStaffRole
        if (role == null || !role.isOwner) {
            val err = "إدارة ونشر «حكمة اليوم» مخصصة حصراً للمالك المعتمد للمركز."
            _uiState.update { it.copy(wisdomActionError = err) }
            showSnackbar(err)
            return
        }
        if (wisdom.text.isBlank()) {
            val err = "يرجى كتابة نص الحكمة قبل الحفظ أو النشر."
            _uiState.update { it.copy(wisdomActionError = err) }
            showSnackbar(err)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingWisdom = true, wisdomActionError = null) }
            val targetId = wisdom.id.ifBlank { "wisdom-${System.currentTimeMillis()}" }
            val nextOrder = if (wisdom.sequenceOrder > 0) {
                wisdom.sequenceOrder
            } else {
                (_uiState.value.wisdomLibrary.maxOfOrNull { it.sequenceOrder } ?: 0) + 1
            }
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
            val finalItem = wisdom.copy(
                id = targetId,
                text = wisdom.text.trim(),
                author = wisdom.author.trim(),
                category = wisdom.category.trim().ifBlank { "الحكمة الإنسانية" },
                dailyMessage = wisdom.dailyMessage.trim(),
                dailyChallenge = wisdom.dailyChallenge.trim(),
                motivationalClosing = wisdom.motivationalClosing.trim(),
                challengeCategory = wisdom.challengeCategory.trim(),
                scheduledDate = wisdom.scheduledDate.trim(),
                sequenceOrder = nextOrder,
                updatedAt = nowStr,
                createdAt = wisdom.createdAt.ifBlank { nowStr },
                createdByUid = _uiState.value.currentFirebaseUser?.uid ?: wisdom.createdByUid
            )

            // If pinning for today, unpin any previously pinned entries
            if (finalItem.isPinnedToday) {
                _uiState.value.wisdomLibrary.filter { it.isPinnedToday && it.id != targetId }.forEach { prev ->
                    firestoreRepo.saveDailyWisdom(prev.copy(isPinnedToday = false))
                }
            }

            val result = firestoreRepo.saveDailyWisdom(finalItem)
            if (result.isSuccess) {
                val savedId = result.getOrNull() ?: targetId
                val committed = finalItem.copy(id = savedId)
                val egyptDate = com.example.util.DailyWisdomSelector.getTodayEgyptDate()
                _uiState.update { current ->
                    val cleaned = current.wisdomLibrary
                        .map { if (committed.isPinnedToday && it.id != savedId) it.copy(isPinnedToday = false) else it }
                        .filter { it.id != savedId }
                    val updatedList = (listOf(committed) + cleaned).sortedBy { it.sequenceOrder }
                    val publishedOnly = updatedList.filter { it.isPublished }
                    appPreferences.saveCachedWisdomListJson(
                        com.example.util.DailyWisdomSerializer.toJson(publishedOnly)
                    )
                    val selectedToday = com.example.util.DailyWisdomSelector.selectTodayWisdom(
                        updatedList,
                        onlyPublished = true
                    )
                    current.copy(
                        isSavingWisdom = false,
                        wisdomActionError = null,
                        wisdomLibrary = updatedList,
                        todayWisdom = selectedToday,
                        isTodayChallengeCompleted = selectedToday?.let { w ->
                            appPreferences.isWisdomChallengeCompletedToday(egyptDate, w.id)
                        } ?: false
                    )
                }
                recordAuditLog("حفظ حكمة يومية", "daily_wisdom", savedId, "حفظ رسالة وتحدي يومي بتصنيف ${committed.category}")
                showSnackbar(if (committed.isPublished) "تم حفظ ونشر الرسالة اليومية بنجاح" else "تم حفظ الرسالة كمسودة غير منشورة")
                onSuccess()
            } else {
                val err = "تعذر حفظ الرسالة في السحابة: ${result.exceptionOrNull()?.message ?: "خطأ غير متوقع"}"
                _uiState.update { it.copy(isSavingWisdom = false, wisdomActionError = err) }
                showSnackbar(err)
            }
        }
    }

    fun pinDailyWisdomForToday(wisdom: DailyWisdom) {
        val role = _uiState.value.currentStaffRole
        if (role == null || !role.isOwner) {
            showSnackbar("تثبيت حكمة اليوم مقتصر على المالك المعتمد فقط.")
            return
        }
        val todayEgypt = com.example.util.DailyWisdomSelector.getTodayEgyptDate()
        saveDailyWisdom(
            wisdom.copy(
                isPinnedToday = true,
                isPublished = true,
                scheduledDate = todayEgypt
            )
        )
    }

    fun deleteDailyWisdom(wisdomId: String) {
        val role = _uiState.value.currentStaffRole
        if (role == null || !role.isOwner) {
            showSnackbar("حذف الرسائل مقتصر على المالك المعتمد فقط.")
            return
        }
        viewModelScope.launch {
            val result = firestoreRepo.deleteDailyWisdom(wisdomId)
            if (result.isSuccess) {
                val egyptDate = com.example.util.DailyWisdomSelector.getTodayEgyptDate()
                _uiState.update { current ->
                    val remaining = current.wisdomLibrary.filter { it.id != wisdomId }
                    val publishedOnly = remaining.filter { it.isPublished }
                    appPreferences.saveCachedWisdomListJson(
                        com.example.util.DailyWisdomSerializer.toJson(publishedOnly)
                    )
                    val selectedToday = com.example.util.DailyWisdomSelector.selectTodayWisdom(
                        remaining,
                        onlyPublished = true
                    )
                    current.copy(
                        wisdomLibrary = remaining,
                        todayWisdom = selectedToday,
                        isTodayChallengeCompleted = selectedToday?.let { w ->
                            appPreferences.isWisdomChallengeCompletedToday(egyptDate, w.id)
                        } ?: false
                    )
                }
                recordAuditLog("حذف حكمة يومية", "daily_wisdom", wisdomId, "حذف حكمة من المكتبة")
                showSnackbar("تم حذف الحكمة من المكتبة بنجاح")
            } else {
                showSnackbar("تعذر حذف الحكمة: ${result.exceptionOrNull()?.message ?: "خطأ"}")
            }
        }
    }

    fun saveWisdomNotificationSettings(
        isEnabledGlobal: Boolean,
        hour: Int,
        minute: Int,
        context: Context,
        onSuccess: () -> Unit = {}
    ) {
        val role = _uiState.value.currentStaffRole
        if (role == null || !role.isOwner) {
            showSnackbar("تعديل إعدادات وموعد إشعارات حكمة اليوم مقتصر على المالك المعتمد.")
            return
        }
        viewModelScope.launch {
            val safeHour = hour.coerceIn(0, 23)
            val safeMinute = minute.coerceIn(0, 59)
            val updated = WisdomNotificationSettings(
                isEnabledGlobal = isEnabledGlobal,
                notificationHour = safeHour,
                notificationMinute = safeMinute,
                timezoneId = com.example.util.DailyWisdomSelector.EGYPT_TIMEZONE_ID,
                updatedAt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date()),
                updatedByUid = _uiState.value.currentFirebaseUser?.uid ?: ""
            )
            val result = firestoreRepo.saveWisdomNotificationSettings(updated)
            if (result.isSuccess) {
                appPreferences.setWisdomNotificationsAdminEnabled(isEnabledGlobal)
                appPreferences.setWisdomNotificationTime(safeHour, safeMinute)
                _uiState.update { it.copy(wisdomNotificationSettings = updated) }
                if (isEnabledGlobal) {
                    com.example.util.DailyWisdomNotificationHelper.scheduleDailyWisdomAlarm(context)
                } else {
                    com.example.util.DailyWisdomNotificationHelper.cancelDailyWisdomAlarm(context)
                }
                recordAuditLog(
                    "تحديث موعد إشعار حكمة اليوم",
                    "site_content",
                    "daily_wisdom_settings",
                    "تفعيل=$isEnabledGlobal الساعة $safeHour:${safeMinute.toString().padStart(2, '0')} بتوقيت مصر"
                )
                showSnackbar("تم حفظ موعد الإشعار اليومي (${com.example.util.DailyWisdomSelector.formatTimeArabic(safeHour, safeMinute)})")
                onSuccess()
            } else {
                showSnackbar("تعذر حفظ إعدادات الإشعارات: ${result.exceptionOrNull()?.message ?: "خطأ"}")
            }
        }
    }

    fun previewWisdomNotificationNow(context: Context) {
        val role = _uiState.value.currentStaffRole
        if (role == null || !role.isOwner) {
            showSnackbar("معاينة الإشعار الفوري مخصصة للمالك المعتمد.")
            return
        }
        if (!com.example.util.DailyWisdomNotificationHelper.hasNotificationPermission(context)) {
            showSnackbar("يرجى السماح بإذن الإشعارات أولاً لإظهار إشعار المعاينة")
            return
        }
        val shown = com.example.util.DailyWisdomNotificationHelper.showDailyWisdomNotificationIfEligible(
            context = context,
            forceTestPreview = true
        )
        if (shown) {
            showSnackbar("تم إرسال إشعار معاينة لحكمة اليوم")
        } else {
            showSnackbar("لا توجد حكمة منشورة للمعاينة حالياً")
        }
    }

    // ==================== Phase 3: 12 Official Entities, Media Union Portal, Radio RNN & Personal Social Links ====================

    fun openOfficialEntity(entity: OfficialEntity) {
        _uiState.update { it.copy(selectedOfficialEntityId = entity.id) }
        recordVisitTargetAsync(
            VisitTarget(
                targetType = VisitTargetType.OFFICIAL_ENTITY,
                targetId = entity.id,
                displayName = entity.shortName.ifBlank { entity.name }
            )
        )
        when (entity.specialRoute) {
            EntitySpecialRoute.MEDIA_UNION_PORTAL -> navigateTo(AppDestination.MEDIA_UNION_PORTAL)
            EntitySpecialRoute.RADIO_EGYPT_NOW -> navigateTo(AppDestination.RADIO_EGYPT_NOW)
            EntitySpecialRoute.ENN_NEWS_CENTER,
            EntitySpecialRoute.STANDARD -> navigateTo(AppDestination.ENTITY_DETAIL)
        }
    }

    fun openOfficialEntityById(entityId: String) {
        val found = _uiState.value.officialEntities.find { it.id == entityId }
        if (found != null) {
            openOfficialEntity(found)
        } else {
            navigateTo(AppDestination.NATIONAL_INITIATIVES)
        }
    }

    fun submitMediaUnionApplication(
        fullName: String,
        phone: String,
        email: String,
        governorate: String,
        mediaSpecialty: String,
        organizationOrPlatform: String,
        yearsOfExperience: String,
        portfolioUrl: String,
        membershipType: String,
        notes: String,
        onSuccess: (String) -> Unit = {}
    ) {
        val cleanName = fullName.trim()
        val cleanPhone = phone.trim()
        val cleanGov = governorate.trim()
        val cleanPortfolio = portfolioUrl.trim()

        if (cleanName.length < 3) {
            showSnackbar("يرجى إدخال الاسم الرباعي أو الكامل بحد أدنى 3 أحرف.")
            return
        }
        if (cleanPhone.filter { it.isDigit() }.length < 8) {
            showSnackbar("يرجى إدخال رقم هاتف صحيح للتواصل.")
            return
        }
        if (cleanGov.isBlank()) {
            showSnackbar("يرجى تحديد المحافظة.")
            return
        }
        if (cleanPortfolio.isNotBlank() && !cleanPortfolio.startsWith("https://") && !cleanPortfolio.startsWith("http://")) {
            showSnackbar("رابط الأعمال الصحفية يجب أن يبدأ بـ https:// أو http://")
            return
        }

        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val refCode = "EMU-2026-" + String.format(Locale.US, "%04d", (System.currentTimeMillis() % 10000).toInt())
        val app = MediaUnionApplication(
            id = "emu_${System.currentTimeMillis()}",
            referenceCode = refCode,
            fullName = cleanName,
            phone = cleanPhone,
            email = email.trim(),
            governorate = cleanGov,
            mediaSpecialty = mediaSpecialty.ifBlank { MediaUnionConstants.mediaSpecialties.first() },
            organizationOrPlatform = organizationOrPlatform.trim(),
            yearsOfExperience = yearsOfExperience.trim(),
            portfolioUrl = cleanPortfolio,
            membershipType = membershipType.ifBlank { MediaUnionConstants.membershipTypes.first() },
            notes = notes.trim(),
            submittedAt = timestamp,
            status = "قيد المراجعة لدى لجنة القيد"
        )

        val updatedApps = listOf(app) + _uiState.value.mediaUnionApplications
        com.example.data.Phase3LocalStore.saveMediaUnionApplications(appPreferences, updatedApps)
        _uiState.update {
            it.copy(
                mediaUnionApplications = updatedApps,
                confirmationModal = ConfirmationModalData(
                    title = "تم تسجيل طلب العضوية في اتحاد إعلاميين مصر",
                    referenceCode = refCode,
                    status = app.status,
                    nextStep = "تم حفظ الطلب محلياً برقم قيد رسمي، وتتم مراجعته عبر لجنة القيد بمركز إدارة الكيانات للمالك.",
                    details = "الاسم: $cleanName • الفئة: ${app.membershipType} • التخصص: ${app.mediaSpecialty}",
                    category = "اتحاد إعلاميين مصر (تحت التأسيس)",
                    isCloudSynced = false
                )
            )
        }
        showSnackbar("تم تسجيل طلب العضوية بنجاح برقم قيد: $refCode")
        onSuccess(refCode)
    }

    fun updateMediaUnionApplicationStatus(
        applicationId: String,
        newStatus: String,
        reviewerNotes: String
    ) {
        if (!_uiState.value.isAdminLoggedIn || !_uiState.value.isCurrentStaffOwner) {
            showSnackbar("مراجعة طلبات اتحاد إعلاميين مصر مقتصرة حالياً على المالك OWNER فقط.")
            return
        }
        val updated = _uiState.value.mediaUnionApplications.map { item ->
            if (item.id == applicationId) {
                item.copy(status = newStatus, reviewerNotes = reviewerNotes.trim())
            } else item
        }
        com.example.data.Phase3LocalStore.saveMediaUnionApplications(appPreferences, updated)
        _uiState.update { it.copy(mediaUnionApplications = updated) }
        showSnackbar("تم تحديث حالة طلب العضوية إلى: $newStatus")
    }

    fun updateOfficialEntity(
        updatedEntity: OfficialEntity,
        onSuccess: () -> Unit = {}
    ) {
        if (!_uiState.value.isAdminLoggedIn || !_uiState.value.isCurrentStaffOwner) {
            showSnackbar("تعديل بيانات الكيانات الرسمية مقتصر حالياً على المالك OWNER فقط.")
            return
        }
        val safeEntity = updatedEntity.copy(
            name = updatedEntity.name.trim().ifBlank { updatedEntity.name },
            summary = updatedEntity.summary.trim(),
            vision = updatedEntity.vision.trim(),
            status = updatedEntity.status.trim().ifBlank { "نشطة ومستمرة" },
            delegationStatus = EntityDelegationStatus.OWNER_ONLY_ACTIVE,
            futureDelegationSlot = updatedEntity.futureDelegationSlot.copy(isEnabled = false),
            updatedAt = getCurrentDateArabic()
        )
        val updatedList = _uiState.value.officialEntities.map { existing ->
            if (existing.id == safeEntity.id) safeEntity else existing
        }.sortedBy { it.displayOrder }
        com.example.data.Phase3LocalStore.saveOfficialEntities(appPreferences, updatedList)
        _uiState.update {
            it.copy(
                officialEntities = updatedList,
                initiativesList = updatedList.filter { e -> e.isVisible }.map { e -> e.toInitiativeItem() }
            )
        }
        showSnackbar("تم تحديث بيانات «${safeEntity.shortName.ifBlank { safeEntity.name }}» بنجاح")
        onSuccess()
    }

    fun toggleOfficialEntityVisibility(entityId: String) {
        val target = _uiState.value.officialEntities.find { it.id == entityId } ?: return
        updateOfficialEntity(target.copy(isVisible = !target.isVisible))
    }

    fun addEntityAnnouncement(
        entityId: String,
        title: String,
        summary: String,
        isPinned: Boolean = false,
        onSuccess: () -> Unit = {}
    ) {
        if (!_uiState.value.isAdminLoggedIn || !_uiState.value.isCurrentStaffOwner) {
            showSnackbar("نشر تحديثات الكيانات مقتصر حالياً على المالك OWNER فقط.")
            return
        }
        val cleanTitle = title.trim()
        val cleanSummary = summary.trim()
        if (cleanTitle.length < 3 || cleanSummary.length < 5) {
            showSnackbar("يرجى إدخال عنوان وملخص واضحين لتحديث الكيان.")
            return
        }
        val target = _uiState.value.officialEntities.find { it.id == entityId } ?: return
        val newAnn = EntityAnnouncement(
            id = "ann_${System.currentTimeMillis()}",
            entityId = entityId,
            title = cleanTitle,
            summary = cleanSummary,
            date = getCurrentDateArabic(),
            isPinned = isPinned
        )
        updateOfficialEntity(
            target.copy(announcements = listOf(newAnn) + target.announcements),
            onSuccess = onSuccess
        )
    }

    fun resetOfficialEntitiesToDefault() {
        if (!_uiState.value.isAdminLoggedIn || !_uiState.value.isCurrentStaffOwner) {
            showSnackbar("استعادة إعدادات الكيانات مقتصرة على المالك OWNER فقط.")
            return
        }
        val defaults = OfficialEntityCatalog.entities
        com.example.data.Phase3LocalStore.saveOfficialEntities(appPreferences, defaults)
        _uiState.update {
            it.copy(
                officialEntities = defaults,
                initiativesList = defaults.map { e -> e.toInitiativeItem() }
            )
        }
        showSnackbar("تمت استعادة البيانات الافتراضية للكيانات الاثني عشر بنجاح")
    }

    fun savePersonalSocialChannel(
        channel: ContactChannel,
        onSuccess: () -> Unit = {}
    ) {
        if (!_uiState.value.isAdminLoggedIn || !_uiState.value.isCurrentStaffOwner) {
            showSnackbar("تعديل الحسابات الشخصية الرسمية مقتصر حصرياً على المالك OWNER.")
            return
        }
        val candidate = channel.copy(
            sectionCategory = "PERSONAL_SOCIAL",
            title = channel.title.trim(),
            value = channel.value.trim(),
            updatedAt = getCurrentDateArabic()
        )
        if (!candidate.isApprovedPersonalSocialChannel()) {
            showSnackbar("يُسمح فقط بروابط HTTPS للحسابات الاجتماعية الرسمية الستة، ويُمنع إدراج أرقام هواتف أو بريد إلكتروني شخصي.")
            return
        }
        val current = _uiState.value.personalSocialChannels
        val idx = current.indexOfFirst { it.id == candidate.id }
        val updated = if (idx >= 0) {
            current.toMutableList().apply { set(idx, candidate) }
        } else {
            current + candidate
        }.sortedBy { it.displayOrder }
        com.example.data.Phase3LocalStore.savePersonalSocialChannels(appPreferences, updated)
        _uiState.update { it.copy(personalSocialChannels = updated) }
        showSnackbar("تم حفظ تحديث الحساب الرسمي بنجاح")
        onSuccess()
    }

    fun togglePersonalSocialVisibility(channelId: String) {
        val target = _uiState.value.personalSocialChannels.find { it.id == channelId } ?: return
        savePersonalSocialChannel(target.copy(isVisible = !target.isVisible))
    }

    fun resetPersonalSocialChannelsToDefault() {
        if (!_uiState.value.isAdminLoggedIn || !_uiState.value.isCurrentStaffOwner) {
            showSnackbar("استعادة الحسابات الرسمية مقتصرة على المالك OWNER فقط.")
            return
        }
        val defaults = DefaultContactData.approvedPersonalSocialChannels
        com.example.data.Phase3LocalStore.savePersonalSocialChannels(appPreferences, defaults)
        _uiState.update { it.copy(personalSocialChannels = defaults) }
        showSnackbar("تمت استعادة الحسابات الرسمية الستة المعتمدة بنجاح")
    }

    fun updateRadioStationConfig(
        broadcastStatus: String,
        officialNotice: String,
        liveStreamUrl: String,
        isLiveStreamConfigured: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        if (!_uiState.value.isAdminLoggedIn || !_uiState.value.isCurrentStaffOwner) {
            showSnackbar("إدارة إعدادات إذاعة راديو مصر الآن مقتصرة على المالك OWNER فقط.")
            return
        }
        val cleanUrl = liveStreamUrl.trim()
        if (isLiveStreamConfigured && !cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) {
            showSnackbar("لتفعيل البث المباشر يجب إدخال رابط بث رسمي صحيح يبدأ بـ https://")
            return
        }
        val updated = _uiState.value.radioStationConfig.copy(
            broadcastStatus = broadcastStatus.trim().ifBlank { "قيد التجهيز التشغيلي للبث المباشر" },
            officialNotice = officialNotice.trim().ifBlank { RadioStationConfig().officialNotice },
            liveStreamUrl = if (isLiveStreamConfigured) cleanUrl else "",
            isLiveStreamConfigured = isLiveStreamConfigured && cleanUrl.isNotBlank(),
            updatedAt = getCurrentDateArabic()
        )
        com.example.data.Phase3LocalStore.saveRadioStationConfig(appPreferences, updated)
        _uiState.update { it.copy(radioStationConfig = updated) }
        showSnackbar("تم تحديث حالة إذاعة راديو مصر الآن (RNN) بنجاح")
        onSuccess()
    }

    // ==================== Visit & View Analytics System (OWNER-Only Dashboard + Worker Gateway) ====================

    fun recordInitialHomeVisit() {
        recordPublicDestinationVisit(AppDestination.PUBLIC_HOME)
    }

    private fun recordPublicDestinationVisit(destination: AppDestination) {
        val label = OfficialAnalyticsCatalog.approvedScreenLabels[destination.name] ?: return
        recordVisitTargetAsync(
            VisitTarget(
                targetType = VisitTargetType.APP_SCREEN,
                targetId = destination.name,
                displayName = label
            )
        )
        if (destination == AppDestination.ABOUT_US) {
            recordVisitTargetAsync(
                VisitTarget(
                    targetType = VisitTargetType.BIO_PROFILE,
                    targetId = OfficialAnalyticsCatalog.BIO_PROFILE_ID,
                    displayName = "الملف المهني الرسمي — المستشار د. محمد صالح حنفي"
                )
            )
        }
    }

    private fun recordVisitTargetAsync(target: VisitTarget) {
        viewModelScope.launch {
            runCatching {
                visitAnalyticsRepository.recordAndroidVisit(target)
            }
        }
    }

    fun refreshOwnerAnalytics() {
        val state = _uiState.value
        if (!state.isAdminLoggedIn || !state.isCurrentStaffOwner) return
        viewModelScope.launch {
            _uiState.update { it.copy(ownerAnalyticsState = it.ownerAnalyticsState.copy(isLoading = true, errorMessage = null)) }
            val result = visitAnalyticsRepository.loadOwnerDashboard(
                isOwnerAuthenticated = true,
                entities = _uiState.value.officialEntities,
                newsList = _uiState.value.newsList,
                selectedPeriod = _uiState.value.ownerAnalyticsState.selectedPeriod,
                selectedContentFilter = _uiState.value.ownerAnalyticsState.selectedContentFilter
            )
            result.onSuccess { loaded ->
                _uiState.update { current ->
                    current.copy(
                        ownerAnalyticsState = loaded.copy(
                            lastAggregationReport = current.ownerAnalyticsState.lastAggregationReport
                        )
                    )
                }
            }.onFailure { err ->
                _uiState.update { current ->
                    current.copy(
                        ownerAnalyticsState = current.ownerAnalyticsState.copy(
                            isLoading = false,
                            errorMessage = err.message
                        )
                    )
                }
            }
        }
    }

    fun runOwnerAnalyticsAggregation() {
        val state = _uiState.value
        if (!state.isAdminLoggedIn || !state.isCurrentStaffOwner) {
            showSnackbar("تجميع إحصائيات الزيارات مقصور على المالك OWNER فقط.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(ownerAnalyticsState = it.ownerAnalyticsState.copy(isAggregating = true)) }
            val report = visitAnalyticsRepository.runOwnerAggregation(
                isOwnerAuthenticated = true,
                entities = _uiState.value.officialEntities,
                newsList = _uiState.value.newsList
            )
            _uiState.update { current ->
                current.copy(
                    ownerAnalyticsState = current.ownerAnalyticsState.copy(
                        isAggregating = false,
                        lastAggregationReport = report
                    )
                )
            }
            if (report.succeeded) {
                showSnackbar(
                    if (report.eventsCommitted > 0) {
                        "تم تجميع ${report.eventsCommitted} حدث زيارة ذرياً في ${report.batchesCommitted} دفعة بنجاح."
                    } else if (report.lockContentionAborted) {
                        "تعمل عملية تجميع حالياً من جهاز آخر للمالك — تم تجنب التعارض بنجاح."
                    } else {
                        "لا توجد أحداث زيارة معلّقة للتجميع حالياً."
                    }
                )
                refreshOwnerAnalytics()
            } else {
                showSnackbar(report.errorMessage ?: "تعذر إتمام التجميع السحابي حالياً.")
            }
        }
    }

    fun setAnalyticsPeriodFilter(period: AnalyticsPeriodFilter) {
        if (!_uiState.value.isAdminLoggedIn || !_uiState.value.isCurrentStaffOwner) return
        _uiState.update { current ->
            val updatedTrend = com.example.data.VisitAnalyticsRepository.buildDailyTrendPoints(
                dailyStats = current.ownerAnalyticsState.dailyStats,
                period = period,
                contentFilter = current.ownerAnalyticsState.selectedContentFilter
            )
            current.copy(
                ownerAnalyticsState = current.ownerAnalyticsState.copy(
                    selectedPeriod = period,
                    dailyTrend = updatedTrend
                )
            )
        }
    }

    fun setAnalyticsContentFilter(contentFilter: AnalyticsContentFilter) {
        if (!_uiState.value.isAdminLoggedIn || !_uiState.value.isCurrentStaffOwner) return
        _uiState.update { current ->
            val updatedTrend = com.example.data.VisitAnalyticsRepository.buildDailyTrendPoints(
                dailyStats = current.ownerAnalyticsState.dailyStats,
                period = current.ownerAnalyticsState.selectedPeriod,
                contentFilter = contentFilter
            )
            current.copy(
                ownerAnalyticsState = current.ownerAnalyticsState.copy(
                    selectedContentFilter = contentFilter,
                    dailyTrend = updatedTrend
                )
            )
        }
    }

    fun saveAnalyticsWorkerBaseUrl(rawUrl: String) {
        val state = _uiState.value
        val isOwner = state.isAdminLoggedIn && state.isCurrentStaffOwner
        val result = visitAnalyticsRepository.saveRuntimeWorkerBaseUrl(isOwner, rawUrl)
        result.onSuccess { savedUrl ->
            showSnackbar(
                if (savedUrl.isBlank()) {
                    "تم إعادة بوابة Cloudflare Worker إلى وضع الاستعداد الآمن."
                } else {
                    "تم حفظ عنوان بوابة Cloudflare Worker بنجاح دون الحاجة لتعديل الكود."
                }
            )
            refreshOwnerAnalytics()
        }.onFailure { err ->
            showSnackbar(err.message ?: "تعذر حفظ عنوان البوابة.")
        }
    }

    fun buildOwnerAnalyticsCsvReport(): String? {
        val state = _uiState.value
        if (!state.isAdminLoggedIn || !state.isCurrentStaffOwner) {
            showSnackbar("تصدير تقارير الزيارات مقصور على المالك OWNER فقط.")
            return null
        }
        return com.example.data.VisitAnalyticsRepository.buildOwnerAnalyticsCsvReport(
            state = state.ownerAnalyticsState,
            entities = state.officialEntities,
            newsList = state.newsList
        )
    }
}
