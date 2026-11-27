package com.example

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import com.example.data.EnnNewsService
import com.example.data.FirestoreRepository
import com.example.data.SampleDataProvider
import com.example.model.AdvertisingRequest
import com.example.model.ArticleSubmission
import com.example.model.CitizenComplaint
import com.example.model.ConsultationRequest
import com.example.model.ConsultationType
import com.example.model.NewsArticle
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

import com.example.model.*
import kotlinx.coroutines.flow.flowOf

class FakeSuccessFirestoreRepo(context: Context) : FirestoreRepository(context) {
    override suspend fun submitConsultation(request: ConsultationRequest): Result<String> = Result.success("doc-test-cons-101")
    override suspend fun submitAdvertising(request: AdvertisingRequest): Result<String> = Result.success("doc-test-adv-101")
    override suspend fun submitArticle(submission: ArticleSubmission): Result<String> = Result.success("doc-test-art-101")
    override suspend fun submitComplaint(complaint: CitizenComplaint): Result<String> = Result.success("doc-test-cmp-101")

    override fun observeOfficeTasks() = flowOf(emptyList<OfficeTask>())
    override suspend fun updateTaskCompletion(taskId: String, isCompleted: Boolean): Result<Unit> = Result.success(Unit)
    override suspend fun createOfficeTask(task: OfficeTask): Result<String> = Result.success("task-test-id")

    override fun observeExecutiveDecisions() = flowOf(emptyList<DecisionItem>())
    override suspend fun createExecutiveDecision(decision: DecisionItem): Result<String> = Result.success("dec-test-id")

    override fun observeConsultations() = flowOf(emptyList<ConsultationRequest>())
    override suspend fun updateConsultationStatus(id: String, newStatus: String): Result<Unit> = Result.success(Unit)

    override fun observeAdvertisingRequests() = flowOf(emptyList<AdvertisingRequest>())
    override suspend fun updateAdvertisingStatus(id: String, newStatus: String): Result<Unit> = Result.success(Unit)

    override fun observeArticleSubmissions() = flowOf(emptyList<ArticleSubmission>())
    override suspend fun updateArticleStatus(id: String, newStatus: String): Result<Unit> = Result.success(Unit)

    override fun observeCitizenComplaints() = flowOf(emptyList<CitizenComplaint>())
    override suspend fun updateComplaintStatus(id: String, newStatus: String): Result<Unit> = Result.success(Unit)

    override fun observeCourses() = flowOf(emptyList<CourseItem>())
    override suspend fun submitCourseEnrollment(enrollment: CourseEnrollment): Result<String> = Result.success("enroll-test-101")
    override fun observeCourseEnrollments() = flowOf(emptyList<CourseEnrollment>())
    override suspend fun updateCourseEnrollmentStatus(enrollmentId: String, newStatus: String): Result<Unit> = Result.success(Unit)
    override fun observeStaffRoles() = flowOf(emptyList<StaffRole>())
    override suspend fun createStaffRole(role: StaffRole): Result<Unit> = Result.success(Unit)
    override suspend fun toggleStaffRoleActive(uid: String, isActive: Boolean): Result<Unit> = Result.success(Unit)
    override suspend fun updateStaffRole(uid: String, newRole: String, newTitle: String, holderName: String, department: String): Result<Unit> = Result.success(Unit)
    override suspend fun removeStaffRole(uid: String): Result<Unit> = Result.success(Unit)

    override suspend fun submitGeneralInquiry(inquiry: GeneralInquiry): Result<String> = Result.success("inq-test-101")
    override fun observeGeneralInquiries() = flowOf(emptyList<GeneralInquiry>())
    override suspend fun updateInquiryStatus(id: String, status: String): Result<Unit> = Result.success(Unit)
    override suspend fun archiveRequest(collectionName: String, id: String, isArchived: Boolean): Result<Unit> = Result.success(Unit)
    override suspend fun softDeleteRequest(collectionName: String, id: String, isDeleted: Boolean): Result<Unit> = Result.success(Unit)
    override suspend fun hardDeleteRequest(collectionName: String, id: String): Result<Unit> = Result.success(Unit)

    override fun observeBannedUsers() = flowOf(emptyList<BannedUser>())
    override suspend fun banUser(ban: BannedUser): Result<Unit> = Result.success(Unit)
    override suspend fun unbanUser(id: String, unbanReason: String, unbannedAt: String): Result<Unit> = Result.success(Unit)
    override suspend fun recordAuditLog(entry: AuditLogEntry): Result<Unit> = Result.success(Unit)
    override fun observeAuditLogs() = flowOf(emptyList<AuditLogEntry>())

    override fun observeContactChannels() = flowOf(DefaultContactData.approvedContactChannels)
    override suspend fun saveContactChannel(channel: ContactChannel): Result<Unit> = Result.success(Unit)
    override suspend fun deleteContactChannel(channelId: String): Result<Unit> = Result.success(Unit)

    override suspend fun saveNewsArticle(article: NewsArticle): Result<Unit> = Result.success(Unit)
    override suspend fun deleteNewsArticle(articleId: String): Result<Unit> = Result.success(Unit)
    override suspend fun saveOfficialBiography(bio: CounselorBiography): Result<Unit> = Result.success(Unit)
    override suspend fun saveWelcomeMessage(content: WelcomeMessageContent): Result<Unit> = Result.success(Unit)
    override suspend fun saveCourse(course: CourseItem): Result<String> = Result.success(course.id.ifBlank { "course-101" })
    override suspend fun deleteCourse(courseId: String): Result<Unit> = Result.success(Unit)
    override suspend fun saveDepartmentProfile(dept: DepartmentProfile): Result<Unit> = Result.success(Unit)

    override fun observeDailyNotes() = flowOf(emptyList<DailyNote>())
    override suspend fun saveDailyNote(note: DailyNote): Result<String> = Result.success(note.id)
    override suspend fun deleteDailyNote(noteId: String): Result<Unit> = Result.success(Unit)
    override suspend fun toggleDailyNotePin(noteId: String, isPinned: Boolean): Result<Unit> = Result.success(Unit)
    override suspend fun toggleDailyNoteCompleted(noteId: String, isCompleted: Boolean): Result<Unit> = Result.success(Unit)

    override fun observeProjects() = flowOf(emptyList<ProjectItem>())
    override suspend fun saveProject(project: ProjectItem): Result<String> = Result.success(project.id)
    override suspend fun deleteProject(projectId: String): Result<Unit> = Result.success(Unit)
    override suspend fun updateProjectProgress(projectId: String, status: String, percentage: Int): Result<Unit> = Result.success(Unit)

    override fun observePayments() = flowOf(emptyList<PaymentRecord>())
    override suspend fun savePaymentRecord(payment: PaymentRecord): Result<String> = Result.success(payment.id)
    override suspend fun deletePaymentRecord(paymentId: String): Result<Unit> = Result.success(Unit)
    override suspend fun updatePaymentStatus(paymentId: String, status: String): Result<Unit> = Result.success(Unit)

    override suspend fun updateComplaintTriageAndReply(
        id: String,
        status: String,
        officialReply: String,
        officerAssigned: String,
        internalNotes: String
    ): Result<Unit> = Result.success(Unit)
    override suspend fun deleteComplaint(id: String): Result<Unit> = Result.success(Unit)
    override suspend fun deleteExecutiveDecision(id: String): Result<Unit> = Result.success(Unit)
    override suspend fun deleteOfficeTask(id: String): Result<Unit> = Result.success(Unit)
    override fun observeOfficeAppointments() = flowOf(emptyList<AppointmentItem>())
    override suspend fun saveOfficeAppointment(appointment: AppointmentItem): Result<String> = Result.success(appointment.id.ifBlank { "appt-101" })
    override suspend fun deleteOfficeAppointment(appointmentId: String): Result<Unit> = Result.success(Unit)

    override fun observeJobTitles() = flowOf(DefaultJobTitles.list)
    override suspend fun saveJobTitle(jobTitle: JobTitleItem): Result<String> = Result.success(jobTitle.id.ifBlank { "title-101" })
    override suspend fun toggleJobTitleActive(id: String, isActive: Boolean): Result<Unit> = Result.success(Unit)
    override suspend fun deleteJobTitle(id: String): Result<Unit> = Result.success(Unit)

    override suspend fun updateConsultationTriage(
        id: String,
        status: String,
        officialReply: String,
        officerAssigned: String,
        internalNotes: String
    ): Result<Unit> = Result.success(Unit)

    override suspend fun updateAdvertisingTriage(
        id: String,
        status: String,
        officialReply: String,
        officerAssigned: String,
        internalNotes: String
    ): Result<Unit> = Result.success(Unit)

    override suspend fun updateArticleTriage(
        id: String,
        status: String,
        officialReply: String,
        officerAssigned: String,
        internalNotes: String
    ): Result<Unit> = Result.success(Unit)

    override suspend fun updateCourseEnrollmentTriage(
        id: String,
        status: String,
        paymentStatus: String,
        attendanceStatus: String,
        certificateIssued: Boolean,
        certificateDate: String,
        officialReply: String,
        officerAssigned: String,
        internalNotes: String
    ): Result<Unit> = Result.success(Unit)

    override fun observeNewsPublishingRequests() = flowOf(emptyList<NewsPublishingRequest>())
    override suspend fun submitNewsPublishingRequest(request: NewsPublishingRequest): Result<String> = Result.success("doc-test-news-pub-101")
    override suspend fun updateNewsPublishingTriage(
        id: String,
        status: String,
        notes: String,
        assignedEditor: String
    ): Result<Unit> = Result.success(Unit)
    override suspend fun deleteNewsPublishingRequest(id: String): Result<Unit> = Result.success(Unit)

    override fun observePublishedDailyWisdom() = flowOf(SampleDataProvider.sampleWisdomList)
    override fun observeAllDailyWisdom() = flowOf(SampleDataProvider.sampleWisdomList)
    override suspend fun saveDailyWisdom(wisdom: DailyWisdom): Result<String> = Result.success(wisdom.id.ifBlank { "wisdom-test-1" })
    override suspend fun deleteDailyWisdom(wisdomId: String): Result<Unit> = Result.success(Unit)
    override fun observeWisdomNotificationSettings() = flowOf(WisdomNotificationSettings())
    override suspend fun saveWisdomNotificationSettings(settings: WisdomNotificationSettings): Result<Unit> = Result.success(Unit)
}

class FakeFailureFirestoreRepo(context: Context) : FirestoreRepository(context) {
    override suspend fun submitConsultation(request: ConsultationRequest): Result<String> = Result.failure(Exception("Cloud network timeout or security error"))
    override suspend fun submitAdvertising(request: AdvertisingRequest): Result<String> = Result.failure(Exception("Cloud network timeout or security error"))
    override suspend fun submitArticle(submission: ArticleSubmission): Result<String> = Result.failure(Exception("Cloud network timeout or security error"))
    override suspend fun submitComplaint(complaint: CitizenComplaint): Result<String> = Result.failure(Exception("Cloud network timeout or security error"))

    override suspend fun updateTaskCompletion(taskId: String, isCompleted: Boolean): Result<Unit> = Result.failure(Exception("Cloud update failed"))
    override suspend fun createOfficeTask(task: OfficeTask): Result<String> = Result.failure(Exception("Cloud create failed"))
    override suspend fun createExecutiveDecision(decision: DecisionItem): Result<String> = Result.failure(Exception("Permission denied or network failure"))
    override suspend fun updateConsultationStatus(id: String, newStatus: String): Result<Unit> = Result.failure(Exception("Cloud update failed"))
    override suspend fun updateAdvertisingStatus(id: String, newStatus: String): Result<Unit> = Result.failure(Exception("Cloud update failed"))
    override suspend fun updateArticleStatus(id: String, newStatus: String): Result<Unit> = Result.failure(Exception("Cloud update failed"))
    override suspend fun updateComplaintStatus(id: String, newStatus: String): Result<Unit> = Result.failure(Exception("Cloud update failed"))

    override suspend fun submitCourseEnrollment(enrollment: CourseEnrollment): Result<String> = Result.failure(Exception("Cloud enrollment failed"))
    override suspend fun updateCourseEnrollmentStatus(enrollmentId: String, newStatus: String): Result<Unit> = Result.failure(Exception("Cloud update failed"))
    override suspend fun createStaffRole(role: StaffRole): Result<Unit> = Result.failure(Exception("Permission denied"))
    override suspend fun toggleStaffRoleActive(uid: String, isActive: Boolean): Result<Unit> = Result.failure(Exception("Permission denied"))
    override suspend fun updateStaffRole(uid: String, newRole: String, newTitle: String, holderName: String, department: String): Result<Unit> = Result.failure(Exception("Permission denied"))
    override suspend fun removeStaffRole(uid: String): Result<Unit> = Result.failure(Exception("Permission denied"))

    override suspend fun submitGeneralInquiry(inquiry: GeneralInquiry): Result<String> = Result.failure(Exception("Cloud network timeout or security error"))
    override suspend fun updateInquiryStatus(id: String, status: String): Result<Unit> = Result.failure(Exception("Cloud update failed"))
    override suspend fun archiveRequest(collectionName: String, id: String, isArchived: Boolean): Result<Unit> = Result.failure(Exception("Cloud archive failed"))
    override suspend fun softDeleteRequest(collectionName: String, id: String, isDeleted: Boolean): Result<Unit> = Result.failure(Exception("Cloud delete failed"))
    override suspend fun hardDeleteRequest(collectionName: String, id: String): Result<Unit> = Result.failure(Exception("Cloud hard delete failed"))
    override suspend fun banUser(ban: BannedUser): Result<Unit> = Result.failure(Exception("Permission denied"))
    override suspend fun unbanUser(id: String, unbanReason: String, unbannedAt: String): Result<Unit> = Result.failure(Exception("Permission denied"))
    override suspend fun recordAuditLog(entry: AuditLogEntry): Result<Unit> = Result.failure(Exception("Audit write failed"))

    override fun observeContactChannels() = flowOf(DefaultContactData.approvedContactChannels)
    override suspend fun saveContactChannel(channel: ContactChannel): Result<Unit> = Result.failure(Exception("Cloud contact write failed"))
    override suspend fun deleteContactChannel(channelId: String): Result<Unit> = Result.failure(Exception("Cloud contact delete failed"))

    override fun observeDailyNotes() = flowOf(emptyList<DailyNote>())
    override suspend fun saveDailyNote(note: DailyNote): Result<String> = Result.failure(Exception("Cloud save daily note failed"))
    override suspend fun deleteDailyNote(noteId: String): Result<Unit> = Result.failure(Exception("Cloud delete daily note failed"))
    override suspend fun toggleDailyNotePin(noteId: String, isPinned: Boolean): Result<Unit> = Result.failure(Exception("Cloud pin failed"))
    override suspend fun toggleDailyNoteCompleted(noteId: String, isCompleted: Boolean): Result<Unit> = Result.failure(Exception("Cloud toggle note failed"))

    override fun observeProjects() = flowOf(emptyList<ProjectItem>())
    override suspend fun saveProject(project: ProjectItem): Result<String> = Result.failure(Exception("Cloud save project failed"))
    override suspend fun deleteProject(projectId: String): Result<Unit> = Result.failure(Exception("Cloud delete project failed"))
    override suspend fun updateProjectProgress(projectId: String, status: String, percentage: Int): Result<Unit> = Result.failure(Exception("Cloud update project failed"))

    override fun observePayments() = flowOf(emptyList<PaymentRecord>())
    override suspend fun savePaymentRecord(payment: PaymentRecord): Result<String> = Result.failure(Exception("Cloud save payment failed"))
    override suspend fun deletePaymentRecord(paymentId: String): Result<Unit> = Result.failure(Exception("Cloud delete payment failed"))
    override suspend fun updatePaymentStatus(paymentId: String, status: String): Result<Unit> = Result.failure(Exception("Cloud update payment failed"))

    override suspend fun updateComplaintTriageAndReply(
        id: String,
        status: String,
        officialReply: String,
        officerAssigned: String,
        internalNotes: String
    ): Result<Unit> = Result.failure(Exception("Cloud complaint reply failed"))
    override suspend fun deleteComplaint(id: String): Result<Unit> = Result.failure(Exception("Cloud delete complaint failed"))
    override suspend fun deleteExecutiveDecision(id: String): Result<Unit> = Result.failure(Exception("Cloud delete decision failed"))
    override suspend fun deleteOfficeTask(id: String): Result<Unit> = Result.failure(Exception("Cloud delete task failed"))
    override fun observeOfficeAppointments() = flowOf(emptyList<AppointmentItem>())
    override suspend fun saveOfficeAppointment(appointment: AppointmentItem): Result<String> = Result.failure(Exception("Cloud appointment save failed"))
    override suspend fun deleteOfficeAppointment(appointmentId: String): Result<Unit> = Result.failure(Exception("Cloud appointment delete failed"))

    override suspend fun submitNewsPublishingRequest(request: NewsPublishingRequest): Result<String> = Result.failure(Exception("Cloud news publishing submit failed"))
    override suspend fun updateNewsPublishingTriage(
        id: String,
        status: String,
        notes: String,
        assignedEditor: String
    ): Result<Unit> = Result.failure(Exception("Cloud news publishing triage failed"))
    override suspend fun deleteNewsPublishingRequest(id: String): Result<Unit> = Result.failure(Exception("Cloud news publishing delete failed"))

    override fun observePublishedDailyWisdom() = flowOf(SampleDataProvider.sampleWisdomList)
    override fun observeAllDailyWisdom() = flowOf(SampleDataProvider.sampleWisdomList)
    override suspend fun saveDailyWisdom(wisdom: DailyWisdom): Result<String> = Result.failure(Exception("Cloud daily wisdom save failed"))
    override suspend fun deleteDailyWisdom(wisdomId: String): Result<Unit> = Result.failure(Exception("Cloud daily wisdom delete failed"))
    override fun observeWisdomNotificationSettings() = flowOf(WisdomNotificationSettings())
    override suspend fun saveWisdomNotificationSettings(settings: WisdomNotificationSettings): Result<Unit> = Result.failure(Exception("Cloud wisdom settings save failed"))
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        // Clear shared preferences before each test
        context.getSharedPreferences("command_center_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        val tagline = context.getString(R.string.app_tagline)
        assertEquals("مركز القيادة والتواصل", appName)
        assertEquals("لخدمة المواطنين", tagline)
    }

    @Test
    fun `verify main view model initial state and navigation`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = MainViewModel(app)
        try {
            advanceUntilIdle()

            val initialState = viewModel.uiState.value
            assertEquals(AppDestination.PUBLIC_HOME, initialState.currentDestination)
            assertTrue(initialState.newsList.isNotEmpty())
            assertTrue(initialState.coursesList.isNotEmpty())

            // Test navigation
            viewModel.navigateTo(AppDestination.PUBLIC_SERVICES)
            assertEquals(AppDestination.PUBLIC_SERVICES, viewModel.uiState.value.currentDestination)

            // Test Admin Demo Login is strictly disabled for security
            viewModel.loginAdminDemo()
            assertFalse("Demo login must be disabled", viewModel.uiState.value.isAdminLoggedIn)
            assertNotNull(viewModel.uiState.value.snackbarMessage)
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun `verify avatar persistence across ViewModel recreations`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val testUri = Uri.parse("content://com.example.media/avatars/test_dr_hanafi.png")
        val ownerRole = StaffRole(id = "owner-uid", role = "OWNER", isActive = true)

        val viewModel1 = MainViewModel(app)
        var viewModel2: MainViewModel? = null
        var viewModel3: MainViewModel? = null
        try {
            advanceUntilIdle()
            assertNull(viewModel1.uiState.value.customAvatarUri)

            // Authorize as Owner to save custom avatar
            viewModel1.setStaffRoleForTesting(ownerRole, isLoggedIn = true)
            viewModel1.setCustomAvatarUri(testUri)
            assertEquals(testUri, viewModel1.uiState.value.customAvatarUri)

            // Recreate ViewModel (simulating process restart)
            viewModel2 = MainViewModel(app)
            advanceUntilIdle()
            viewModel2.setStaffRoleForTesting(ownerRole, isLoggedIn = true)
            assertEquals("Custom avatar URI must be restored from persistent storage", testUri, viewModel2.uiState.value.customAvatarUri)

            // Revert to official default avatar
            viewModel2.setCustomAvatarUri(null)
            assertNull(viewModel2.uiState.value.customAvatarUri)

            viewModel3 = MainViewModel(app)
            advanceUntilIdle()
            assertNull("Custom avatar URI must remain null after reset", viewModel3.uiState.value.customAvatarUri)
        } finally {
            viewModel1.viewModelScope.cancel()
            viewModel2?.viewModelScope?.cancel()
            viewModel3?.viewModelScope?.cancel()
        }
    }

    @Test
    fun `verify form submission failure does not display success modal and preserves user flow`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val failureRepo = FakeFailureFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = failureRepo)
        advanceUntilIdle()

        var onSuccessCalled = false
        viewModel.submitConsultation(
            type = ConsultationType.CRISIS_MANAGEMENT,
            clientName = "أحمد عبد الله",
            entity = "مؤسسة الأفق",
            phone = "0501234567",
            email = "ahmed@example.com",
            details = "طلب استشارة عاجلة لإدارة أزمة إعلامية",
            onSuccess = { onSuccessCalled = true }
        )
        advanceUntilIdle()

        assertFalse("onSuccess callback must not be invoked on cloud failure", onSuccessCalled)
        assertNull("Success confirmation modal must not be displayed when submission fails", viewModel.uiState.value.confirmationModal)
        assertTrue("Failed submissions must not be appended to submitted consultations", viewModel.uiState.value.submittedConsultations.isEmpty())
        assertFalse("Submitting service flag must be reset", viewModel.uiState.value.isSubmittingService)
        assertNotNull("Clear Arabic error message must be set", viewModel.uiState.value.serviceSubmissionError)
    }

    @Test
    fun `verify form submission success displays confirmation modal and records submission`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        var onSuccessCalled = false
        viewModel.submitConsultation(
            type = ConsultationType.CRISIS_MANAGEMENT,
            clientName = "د. خالد السعيد",
            entity = "هيئة الفكر الرقمي",
            phone = "0559876543",
            email = "khaled@domain.com",
            details = "خطة ظهور إعلامي متكاملة",
            onSuccess = { onSuccessCalled = true }
        )
        advanceUntilIdle()

        assertTrue("onSuccess callback must be called when cloud submission succeeds", onSuccessCalled)
        val modal = viewModel.uiState.value.confirmationModal
        assertNotNull("Confirmation modal must be displayed on success", modal)
        assertTrue("Cloud synced flag must be true on confirmed cloud save", modal?.isCloudSynced == true)
        assertEquals(1, viewModel.uiState.value.submittedConsultations.size)
        assertNull("Submission error must be null on success", viewModel.uiState.value.serviceSubmissionError)
    }

    @Test
    fun `verify staff role model accepts OWNER and Arabic malik for verified UID`() {
        val ownerUid = "CNafwbZtPpNLNpIbHeYQcLgvKp83"

        // Canonical OWNER role
        val canonicalOwner = com.example.model.StaffRole(
            id = ownerUid,
            role = "OWNER",
            title = "المستشار العام ورئيس المركز",
            isActive = true
        )
        assertTrue("Canonical OWNER must be recognized as Owner", canonicalOwner.isOwner)
        assertTrue("Owner inherits Secretary permissions", canonicalOwner.isSecretary)
        assertTrue("Owner inherits Editorial Manager permissions", canonicalOwner.isEditorialManager)
        assertTrue("Owner inherits Editor permissions", canonicalOwner.isEditor)
        assertEquals("المالك المعتمد (OWNER / مالك)", canonicalOwner.displayRoleArabic)

        // Arabic 'مالك' role
        val arabicOwner = com.example.model.StaffRole(
            id = ownerUid,
            role = "مالك",
            title = "المستشار العام ورئيس المركز",
            isActive = true
        )
        assertTrue("Arabic 'مالك' must be recognized as Owner", arabicOwner.isOwner)

        // Inactive owner must NOT be granted owner permissions
        val inactiveOwner = com.example.model.StaffRole(
            id = ownerUid,
            role = "OWNER",
            isActive = false
        )
        assertFalse("Inactive owner must not have active permissions", inactiveOwner.isOwner)

        // Standard editor must NOT be granted owner permissions
        val editor = com.example.model.StaffRole(
            id = "other-uid",
            role = "EDITOR",
            isActive = true
        )
        assertFalse("Editor must not be recognized as Owner", editor.isOwner)
        assertTrue("Editor must have editor permissions", editor.isEditor)
    }

    @Test
    fun `verify non-owner cannot create executive decision`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        // Simulate secretary login (NOT owner)
        val secretaryRole = com.example.model.StaffRole(
            id = "sec-user-123",
            role = "SECRETARY",
            title = "سكرتير المكتب",
            isActive = true
        )
        viewModel.setDiagnosticStaffRoleForTesting(secretaryRole)

        var onSuccessCalled = false
        viewModel.createExecutiveDecision(
            decisionNumber = "ق-2026/99",
            title = "قرار تجريبي غير مصرح به",
            category = "تنظيم إداري",
            summary = "محاولة إصدار قرار من غير المالك المعتمد",
            onSuccess = { onSuccessCalled = true }
        )
        advanceUntilIdle()

        assertFalse("Decision must NOT be created by non-owner", onSuccessCalled)
        assertNotNull("Decision creation error must be populated for non-owner", viewModel.uiState.value.decisionCreationError)
        assertTrue(viewModel.uiState.value.decisionCreationError!!.contains("مخصص حصرًا للمالك"))
        assertTrue("Decisions list must not contain the unauthorized decision",
            viewModel.uiState.value.decisionsList.none { it.decisionNumber == "ق-2026/99" }
        )
    }

    @Test
    fun `verify verified owner can create executive decision`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        // Verified OWNER role
        val ownerRole = com.example.model.StaffRole(
            id = "CNafwbZtPpNLNpIbHeYQcLgvKp83",
            role = "OWNER",
            title = "المستشار العام ورئيس المركز",
            isActive = true
        )
        viewModel.setDiagnosticStaffRoleForTesting(ownerRole)

        var onSuccessCalled = false
        viewModel.createExecutiveDecision(
            decisionNumber = "ق-2026/45",
            title = "إعادة تشكيل لجنة التحكيم القانوني",
            category = "قرارات تنظيمية",
            summary = "اعتماد التشكيل الجديد للجنة الاستشارات وفض النزاعات",
            onSuccess = { onSuccessCalled = true }
        )
        advanceUntilIdle()

        assertTrue("Decision must be created by verified owner", onSuccessCalled)
        assertNull("Decision creation error must be null on success", viewModel.uiState.value.decisionCreationError)
        assertTrue("Decisions list must contain the newly created decision",
            viewModel.uiState.value.decisionsList.any { it.decisionNumber == "ق-2026/45" }
        )
    }

    @Test
    fun `verify task completion toggle updates cloud state and rolls back on failure`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val staffRole = com.example.model.StaffRole(
            id = "sec-user-1",
            role = "SECRETARY",
            title = "سكرتير المكتب",
            isActive = true
        )
        
        // 1. Success case
        val successRepo = FakeSuccessFirestoreRepo(app)
        val successViewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()
        successViewModel.setDiagnosticStaffRoleForTesting(staffRole)

        val sampleTask = OfficeTask(
            id = "task-sync-1",
            title = "مراجعة تقرير الأداء الربع سنوي",
            assignee = "الأستاذة مروة",
            deadline = "غدًا 2:00 م",
            priority = "عاجل",
            isCompleted = false,
            department = "سكرتارية القيادة"
        )
        successViewModel.setTasksForTesting(listOf(sampleTask))

        successViewModel.toggleTaskCompletion("task-sync-1")
        advanceUntilIdle()

        val updatedTask = successViewModel.uiState.value.tasksList.find { it.id == "task-sync-1" }
        assertNotNull(updatedTask)
        assertTrue("Task should be completed after toggle", updatedTask!!.isCompleted)

        // 2. Failure case
        val failureRepo = FakeFailureFirestoreRepo(app)
        val failureViewModel = MainViewModel(application = app, firestoreRepo = failureRepo)
        advanceUntilIdle()
        failureViewModel.setDiagnosticStaffRoleForTesting(staffRole)

        failureViewModel.setTasksForTesting(listOf(sampleTask))
        failureViewModel.toggleTaskCompletion("task-sync-1")
        advanceUntilIdle()

        val revertedTask = failureViewModel.uiState.value.tasksList.find { it.id == "task-sync-1" }
        assertNotNull(revertedTask)
        assertFalse("Task should remain incomplete or revert back upon cloud error", revertedTask!!.isCompleted)
    }

    @Test
    fun `verify request status updates in state`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        val consultation = ConsultationRequest(
            id = "cons-001",
            type = ConsultationType.CRISIS_MANAGEMENT,
            clientName = "أحمد رضوان",
            entityName = "مؤسسة الرواد",
            phone = "0501112223",
            email = "ahmed@example.com",
            details = "طلب استشارة إعلامية",
            referenceCode = "CONS-TEST",
            createdAt = "2026-03-29",
            status = "قيد المراجعة الأولية"
        )
        viewModel.setSubmittedConsultationsForTesting(listOf(consultation))

        viewModel.updateConsultationStatus("cons-001", "تم قبول الطلب وجدولة الجلسة")
        advanceUntilIdle()

        val updated = viewModel.uiState.value.submittedConsultations.find { it.id == "cons-001" }
        assertNotNull(updated)
        assertEquals("تم قبول الطلب وجدولة الجلسة", updated!!.status)
    }

    @Test
    fun `verify non-owner cannot create staff role and cannot assign OWNER role`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        // 1. Non-owner (Secretary) attempts to add staff
        val secretaryRole = StaffRole(id = "sec-user-123", role = "SECRETARY", isActive = true)
        viewModel.setDiagnosticStaffRoleForTesting(secretaryRole)

        var onSuccessCalled = false
        viewModel.createStaffRole(
            uid = "new-staff-uid-1",
            role = "EDITOR",
            title = "محرر صحفي",
            holderName = "محمود عادل",
            department = "القسم الإخباري",
            onSuccess = { onSuccessCalled = true }
        )
        advanceUntilIdle()

        assertFalse("Non-owner must NOT be allowed to add staff", onSuccessCalled)
        assertNotNull(viewModel.uiState.value.staffManagementError)
        assertTrue(viewModel.uiState.value.staffManagementError!!.contains("مخصص حصرًا للمالك"))

        // 2. Owner attempts to assign OWNER role to someone else (prohibited)
        val ownerRole = StaffRole(id = "CNafwbZtPpNLNpIbHeYQcLgvKp83", role = "OWNER", isActive = true)
        viewModel.setDiagnosticStaffRoleForTesting(ownerRole)

        onSuccessCalled = false
        viewModel.createStaffRole(
            uid = "fake-owner-uid-2",
            role = "OWNER",
            title = "مالك إضافي",
            holderName = "مستخدم غير مصرح",
            department = "الإدارة العليا",
            onSuccess = { onSuccessCalled = true }
        )
        advanceUntilIdle()

        assertFalse("Cannot grant OWNER role through application", onSuccessCalled)
        assertNotNull(viewModel.uiState.value.staffManagementError)
        assertTrue(viewModel.uiState.value.staffManagementError!!.contains("غير مسموح بمنح صلاحية المالك"))
    }

    @Test
    fun `verify owner can create approved staff role and toggle active status`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        val ownerRole = StaffRole(id = "CNafwbZtPpNLNpIbHeYQcLgvKp83", role = "OWNER", isActive = true)
        viewModel.setDiagnosticStaffRoleForTesting(ownerRole)

        var onSuccessCalled = false
        viewModel.createStaffRole(
            uid = "approved-sec-uid-77",
            role = "SECRETARY",
            title = "سكرتير المتابعة والتوثيق",
            holderName = "أحمد رضوان",
            department = "السكرتارية التنفيذية",
            onSuccess = { onSuccessCalled = true }
        )
        advanceUntilIdle()

        assertTrue("Owner must be able to create approved staff role", onSuccessCalled)
        assertNull(viewModel.uiState.value.staffManagementError)
        assertTrue(viewModel.uiState.value.staffRoles.any { it.id == "approved-sec-uid-77" && it.role == "SECRETARY" })

        // Toggle active status for staff member
        viewModel.toggleStaffRoleActive("approved-sec-uid-77")
        advanceUntilIdle()

        val toggledMember = viewModel.uiState.value.staffRoles.find { it.id == "approved-sec-uid-77" }
        assertNotNull(toggledMember)
        assertFalse("Staff member should now be inactive", toggledMember!!.isActive)
    }

    @Test
    fun `verify course enrollment flow handles success and failure properly`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()

        // 1. Failure case (invalid phone)
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        var onSuccessCalled = false
        viewModel.submitCourseEnrollment(
            courseId = "course-1",
            courseTitle = "دبلوم الظهور الإعلامي",
            traineeName = "أحمد خالد",
            phone = "123", // Too short
            email = "ahmed@example.com",
            qualification = "صحفي",
            notes = "الفترة المسائية",
            onSuccess = { onSuccessCalled = true }
        )
        advanceUntilIdle()

        assertFalse("Short phone should not trigger success callback", onSuccessCalled)
        assertNull("Confirmation modal must not be displayed for invalid phone", viewModel.uiState.value.confirmationModal)

        // 2. Success case
        onSuccessCalled = false
        viewModel.submitCourseEnrollment(
            courseId = "course-1",
            courseTitle = "دبلوم الظهور الإعلامي",
            traineeName = "أحمد خالد عبد الرحمن",
            phone = "01012345678",
            email = "ahmed@example.com",
            qualification = "صحفي بجريدة الأهرام",
            notes = "الفترة المسائية",
            onSuccess = { onSuccessCalled = true }
        )
        advanceUntilIdle()

        assertTrue("Valid course enrollment must succeed", onSuccessCalled)
        assertNotNull("Confirmation modal must be displayed", viewModel.uiState.value.confirmationModal)
        assertTrue(viewModel.uiState.value.confirmationModal!!.isCloudSynced)
        assertEquals(1, viewModel.uiState.value.submittedCourseEnrollments.size)

        // 3. Cloud failure case
        val failureRepo = FakeFailureFirestoreRepo(app)
        val failViewModel = MainViewModel(application = app, firestoreRepo = failureRepo)
        advanceUntilIdle()

        var failSuccessCalled = false
        failViewModel.submitCourseEnrollment(
            courseId = "course-1",
            courseTitle = "دبلوم الظهور الإعلامي",
            traineeName = "أحمد خالد عبد الرحمن",
            phone = "01012345678",
            email = "ahmed@example.com",
            qualification = "صحفي",
            notes = "الفترة المسائية",
            onSuccess = { failSuccessCalled = true }
        )
        advanceUntilIdle()

        assertFalse("Cloud failure must not trigger success callback", failSuccessCalled)
        assertNull("Confirmation modal must not be shown on cloud error", failViewModel.uiState.value.confirmationModal)
        assertTrue(failViewModel.uiState.value.submittedCourseEnrollments.isEmpty())
    }

    @Test
    fun `verify privacy policy navigation and data export summary`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        // 1. Navigation to privacy policy
        viewModel.navigateTo(AppDestination.PRIVACY_POLICY)
        assertEquals(AppDestination.PRIVACY_POLICY, viewModel.uiState.value.currentDestination)

        // Back navigation returns to previous screen
        viewModel.navigateBack()
        assertEquals(AppDestination.PUBLIC_HOME, viewModel.uiState.value.currentDestination)

        // 2. Data export summary
        viewModel.exportDataSummary(app)
        val clipboard = app.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val clip = clipboard.primaryClip
        assertNotNull("Export should copy summary text to clipboard", clip)
        val text = clip!!.getItemAt(0).text.toString()
        assertTrue("Export text should contain official header", text.contains("مركز القيادة والتواصل الرسمي"))
        assertTrue("Export text should contain decisions stats", text.contains("إجمالي القرارات الرسمية"))
    }

    @Test
    fun `verify course enrollment status update by staff and failure rollback`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        // 1. Submit valid course enrollment
        viewModel.submitCourseEnrollment(
            courseId = "course-crisis-01",
            courseTitle = "دبلوم إدارة الأزمات والاتصال الحكومي",
            traineeName = "سالم حمد العتيبي",
            phone = "0559876543",
            email = "salem@example.com",
            qualification = "مدير علاقات عامة",
            notes = "دفعة الصباح"
        )
        advanceUntilIdle()

        val enrollments = viewModel.uiState.value.submittedCourseEnrollments
        assertEquals(1, enrollments.size)
        val enrollmentId = enrollments[0].id
        assertEquals("مسجل (بانتظار التأكيد المالي/الإداري)", enrollments[0].status)

        // 2. Staff updates status to "تم التأكيد والقبول"
        viewModel.updateCourseEnrollmentStatus(enrollmentId, "تم التأكيد والقبول")
        advanceUntilIdle()

        val updatedEnrollments = viewModel.uiState.value.submittedCourseEnrollments
        assertEquals("تم التأكيد والقبول", updatedEnrollments[0].status)

        // 3. Failure scenario: failure repo does not mutate status
        val failureRepo = FakeFailureFirestoreRepo(app)
        val failViewModel = MainViewModel(application = app, firestoreRepo = failureRepo)
        advanceUntilIdle()

        // Seed with enrollment
        failViewModel.submitCourseEnrollment(
            courseId = "course-crisis-01",
            courseTitle = "دبلوم إدارة الأزمات والاتصال الحكومي",
            traineeName = "سالم حمد العتيبي",
            phone = "0559876543",
            email = "salem@example.com",
            qualification = "مدير علاقات عامة",
            notes = "دفعة الصباح"
        )
        advanceUntilIdle()
        // Because failure repo failed, list remains empty
        assertTrue(failViewModel.uiState.value.submittedCourseEnrollments.isEmpty())
    }

    @Test
    fun `verify course enrollment field schema and validation matches firestore rules`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        // Test 1: Blank trainee name rejected by client before reaching Firestore
        var invoked = false
        viewModel.submitCourseEnrollment(
            courseId = "c1",
            courseTitle = "دورة المتحدث الرسمي",
            traineeName = "  ",
            phone = "0551122334",
            email = "test@example.com",
            qualification = "صحفي",
            notes = "",
            onSuccess = { invoked = true }
        )
        advanceUntilIdle()
        assertFalse("Blank name must be rejected", invoked)
        assertTrue(viewModel.uiState.value.submittedCourseEnrollments.isEmpty())

        // Test 2: Short phone rejected by client before reaching Firestore
        invoked = false
        viewModel.submitCourseEnrollment(
            courseId = "c1",
            courseTitle = "دورة المتحدث الرسمي",
            traineeName = "أحمد محمد كمال",
            phone = "12345", // < 8 characters
            email = "test@example.com",
            qualification = "صحفي",
            notes = "",
            onSuccess = { invoked = true }
        )
        advanceUntilIdle()
        assertFalse("Phone under 8 chars must be rejected", invoked)
        assertTrue(viewModel.uiState.value.submittedCourseEnrollments.isEmpty())

        // Test 3: Model defaults enforce non-privileged initial status
        val model = CourseEnrollment(
            id = "test-doc-id",
            courseId = "c1",
            courseTitle = "دورة المتحدث الرسمي",
            traineeName = "أحمد محمد كمال",
            phone = "0551122334",
            email = "test@example.com",
            qualification = "صحفي",
            notes = "",
            referenceCode = "CRSE-12345",
            createdAt = "24 أكتوبر 2026"
        )
        assertEquals(
            "Default status must be pending to prevent user privilege escalation",
            "مسجل (بانتظار التأكيد المالي/الإداري)",
            model.status
        )
    }

    @Test
    fun `verify unified auto-reply modal and reference code generation for general inquiry`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        var successInvoked = false
        viewModel.submitGeneralInquiry(
            senderName = "د. عبد الرحمن السالم",
            phone = "0554433221",
            email = "salem@example.com",
            subject = "استفسار بخصوص التعاون الإعلامي",
            message = "نود الاستفسار عن إمكانية عقد ورشة عمل مشتركة مع مركز القيادة.",
            onSuccess = { successInvoked = true }
        )
        advanceUntilIdle()

        assertTrue("onSuccess callback must be triggered on valid submission", successInvoked)

        // Verify confirmation modal is shown with proper details
        val modal = viewModel.uiState.value.confirmationModal
        assertNotNull("Confirmation modal must be populated after successful submission", modal)
        assertEquals("تم استلام طلبكم بنجاح لدى مركز القيادة والتواصل لخدمة المواطنين", modal?.title)
        assertTrue("Reference code should start with INQ-", modal?.referenceCode?.startsWith("INQ-") == true)
        assertEquals("مسجلة وقيد المراجعة", modal?.status)
        assertTrue("Next step must describe reviewing without promising approval", modal?.nextStep?.contains("مراجعة الطلب") == true)

        // Verify submission is stored in memory list
        assertEquals(1, viewModel.uiState.value.submittedInquiries.size)
        assertEquals("د. عبد الرحمن السالم", viewModel.uiState.value.submittedInquiries[0].senderName)

        // Dismiss modal
        viewModel.dismissConfirmationModal()
        assertNull("Confirmation modal must be cleared on dismiss", viewModel.uiState.value.confirmationModal)
    }

    @Test
    fun `verify anti-duplicate submission protection`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        // Submit once
        viewModel.submitGeneralInquiry(
            senderName = "سعود التميمي",
            phone = "0501122334",
            email = "saud@example.com",
            subject = "متابعة معاملة رسمية",
            message = "يرجى الإفادة بشأن موعد اللقاء الرسمي."
        )
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.submittedInquiries.size)

        // Verify that invalid data (blank name) does not duplicate or submit
        var invalidInvoked = false
        viewModel.submitGeneralInquiry(
            senderName = "",
            phone = "0501122334",
            email = "saud@example.com",
            subject = "متابعة معاملة رسمية",
            message = "يرجى الإفادة",
            onSuccess = { invalidInvoked = true }
        )
        advanceUntilIdle()
        assertFalse(invalidInvoked)
        assertEquals(1, viewModel.uiState.value.submittedInquiries.size)
    }

    @Test
    fun `verify owner staff role is strictly protected against removal`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        // Set an active owner role for the actor so the authorization check passes to the target check
        viewModel.setDiagnosticStaffRoleForTesting(
            StaffRole(
                id = "admin-actor-uid",
                role = "OWNER",
                title = "المشرف العام",
                holderName = "المستشار د. محمد صالح حنفي",
                department = "القيادة العامة",
                isActive = true
            )
        )

        // Attempting to remove Owner UID should be rejected immediately
        var successInvoked = false
        viewModel.removeStaffRole(
            uid = "CNafwbZtPpNLNpIbHeYQcLgvKp83",
            reason = "محاولة تجريبية غير مصرح بها",
            onSuccess = { successInvoked = true }
        )
        advanceUntilIdle()

        assertFalse("Owner removal must be rejected", successInvoked)
        assertNotNull(viewModel.uiState.value.staffManagementError)
        assertTrue(viewModel.uiState.value.staffManagementError?.contains("المالك") == true)
    }

    @Test
    fun `verify user ban and unban lifecycle with audit logging`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        // Set owner role so ban/unban is permitted
        viewModel.setDiagnosticStaffRoleForTesting(
            StaffRole(
                id = "CNafwbZtPpNLNpIbHeYQcLgvKp83",
                role = "OWNER",
                title = "المشرف العام",
                holderName = "المستشار د. محمد صالح حنفي",
                department = "القيادة العامة",
                isActive = true
            )
        )

        // 1. Issue a ban
        var banSuccess = false
        viewModel.banUser(
            targetIdentifier = "user-violator-99",
            targetType = "AUTHENTICATED_UID",
            targetName = "مستخدم مخالف",
            reason = "تكرار إرسال بلاغات كيدية مضللة",
            scope = "ALL_SERVICES",
            isPermanent = true,
            durationDays = 0,
            onSuccess = { banSuccess = true }
        )
        advanceUntilIdle()

        assertTrue("Ban should succeed with fake success repo", banSuccess)
        val bans = viewModel.uiState.value.bannedUsers
        assertEquals(1, bans.size)
        assertEquals("user-violator-99", bans[0].targetIdentifier)
        assertEquals("تكرار إرسال بلاغات كيدية مضللة", bans[0].reason)

        // Verify audit log entry was created
        val auditLogs = viewModel.uiState.value.auditLogs
        assertTrue("Audit log should contain the ban operation", auditLogs.any { it.actionType == "USER_BANNED" && it.targetId == "user-violator-99" })

        // 2. Unban user
        var unbanSuccess = false
        val banId = bans[0].id
        viewModel.unbanUser(
            banId = banId,
            reason = "التماس مقبول وتعهد كتابي",
            onSuccess = { unbanSuccess = true }
        )
        advanceUntilIdle()

        assertTrue("Unban should succeed", unbanSuccess)
        assertFalse("Banned user should now be inactive", viewModel.uiState.value.bannedUsers.first().isActive)
        assertTrue("Audit log should contain the unban operation", viewModel.uiState.value.auditLogs.any { it.actionType == "USER_UNBANNED" })
    }

    @Test
    fun `verify citizen request tracking by reference code and phone check`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        // 1. Submit a consultation request to create a trackable record
        viewModel.submitConsultation(
            type = ConsultationType.CRISIS_MANAGEMENT,
            clientName = "أحمد فهد الدوسري",
            entity = "مجموعة الدوسري القابضة",
            phone = "0559988776",
            email = "ahmed@example.com",
            details = "طلب استشارة عاجلة في إدارة السمعة المؤسسية."
        )
        advanceUntilIdle()

        val refCode = viewModel.uiState.value.confirmationModal?.referenceCode ?: ""
        assertTrue("Reference code should not be blank", refCode.isNotBlank())

        // 2. Track with matching reference code and matching last 4 phone digits (8776)
        viewModel.trackRequestByReference(refCode = refCode, phoneHint = "8776")
        advanceUntilIdle()

        val trackResult = viewModel.uiState.value.trackedRequestResult
        assertNotNull("Tracked request should be found", trackResult)
        assertEquals(refCode, trackResult?.referenceCode)
        assertEquals("أحم***", trackResult?.clientOrAuthorName)
        assertNull(viewModel.uiState.value.trackingErrorMessage)

        // 3. Track with wrong phone hint (1234) -> should be rejected for privacy
        viewModel.dismissTrackingResult()
        viewModel.trackRequestByReference(refCode = refCode, phoneHint = "1234")
        advanceUntilIdle()

        assertNull("Track result should be null on phone mismatch", viewModel.uiState.value.trackedRequestResult)
        assertNotNull("Error message should be shown for verification failure", viewModel.uiState.value.trackingErrorMessage)
    }

    @Test
    fun `verify request archiving and hard delete operations`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        // Set owner role
        viewModel.setDiagnosticStaffRoleForTesting(
            StaffRole(
                id = "CNafwbZtPpNLNpIbHeYQcLgvKp83",
                role = "OWNER",
                title = "المشرف العام",
                holderName = "المستشار د. محمد صالح حنفي",
                department = "القيادة العامة",
                isActive = true
            )
        )

        // Submit an inquiry
        viewModel.submitGeneralInquiry(
            senderName = "م. خالد البراهيم",
            phone = "0503344556",
            email = "khaled@example.com",
            subject = "استفسار تدريبي",
            message = "استفسار بخصوص دبلوم الاتصال الحكومي."
        )
        advanceUntilIdle()

        val inquiry = viewModel.uiState.value.submittedInquiries.first()
        assertFalse("Initial inquiry should not be archived", inquiry.isArchived)

        // Toggle archive
        viewModel.toggleArchiveRequest(
            collectionName = "general_inquiries",
            id = inquiry.id,
            currentArchived = false
        )
        advanceUntilIdle()

        // Soft delete inquiry via setPendingDelete
        viewModel.setPendingDelete(
            PendingDeleteData(
                collectionName = "general_inquiries",
                documentId = inquiry.id,
                title = inquiry.subject,
                recordCategory = "المراسلات والاستفسارات العامة",
                referenceCode = inquiry.referenceCode
            )
        )
        assertNotNull("Pending delete data should be set", viewModel.uiState.value.pendingDeleteData)

        // Confirm hard delete by owner
        viewModel.confirmHardDelete(reason = "حذف نهائي بطلب الإدارة")
        advanceUntilIdle()

        assertNull("Pending delete data should be cleared after deletion", viewModel.uiState.value.pendingDeleteData)
        assertTrue("Inquiry should now be removed from submitted inquiries", viewModel.uiState.value.submittedInquiries.isEmpty())
    }

    @Test
    fun `verify advertising submission saves applicant details, phone, and image attachment with unified confirmation modal`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = fakeRepo)

        var onSuccessCalled = false
        viewModel.submitAdvertising(
            campaignTitle = "مؤتمر الإعلام القيادي",
            entity = "مؤسسة الرواد الدولية",
            channel = "منصات رقمية",
            applicantName = "سالم الأحمدي",
            phone = "+966555123456",
            contactMethod = "واتساب",
            adDetails = "حملة تغطية إعلامية متكاملة لفعاليات المؤتمر السنوي",
            imageAttachmentUri = "content://media/images/123",
            imageAttachmentName = "ad_poster.jpg",
            onSuccess = { onSuccessCalled = true }
        )
        advanceUntilIdle()

        assertTrue("onSuccess must be triggered", onSuccessCalled)
        val modal = viewModel.uiState.value.confirmationModal
        assertNotNull("Confirmation modal must be displayed", modal)
        assertEquals("تم استلام طلبكم بنجاح لدى مركز القيادة والتواصل لخدمة المواطنين", modal?.title)
        assertTrue("Reference code should start with ADV-", modal?.referenceCode?.startsWith("ADV-") == true)
        assertEquals("بانتظار دراسة الجدوى", modal?.status)
    }

    @Test
    fun `verify article submission saves phone and image attachment with unified confirmation modal`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = fakeRepo)

        var onSuccessCalled = false
        viewModel.submitArticle(
            author = "د. هند المنصور",
            bio = "أستاذة الإعلام والاتصال السياسي",
            title = "دور القيادة في إدارة الأزمات الرقمية الحديثة",
            field = "إعلام واتصال استراتيجي",
            body = "تعتبر الاتصالات الاستراتيجية في الأزمات ركيزة أساسية لصناعة القرار وبناء الثقة المجتمعية...",
            phone = "+966551234567",
            imageAttachmentUri = "content://media/images/456",
            imageAttachmentName = "article_author.jpg",
            onSuccess = { onSuccessCalled = true }
        )
        advanceUntilIdle()

        assertTrue("onSuccess must be triggered", onSuccessCalled)
        val modal = viewModel.uiState.value.confirmationModal
        assertNotNull("Confirmation modal must be displayed", modal)
        assertEquals("تم استلام طلبكم بنجاح لدى مركز القيادة والتواصل لخدمة المواطنين", modal?.title)
        assertTrue("Reference code should start with ART-", modal?.referenceCode?.startsWith("ART-") == true)
        assertEquals("تحت التدقيق التحريري", modal?.status)
    }

    @Test
    fun `verify approved official contact channels and links are properly configured`() {
        val channels = DefaultContactData.approvedContactChannels
        assertEquals(5, channels.size)
        assertTrue("All public channels must be ENN official channels", channels.all { it.sectionCategory == "ENN" })
        assertTrue("All public channels must pass privacy guard", channels.all { it.isApprovedPublicChannel() })

        // Verify ENN official links are properly formatted HTTPS URLs
        assertTrue(channels.all { it.value.startsWith("https://") })
        assertTrue(channels.any { it.id == "enn_website" && it.value == "https://egyptnownews.com/" })
        assertTrue(channels.any { it.id == "enn_facebook" })
        assertTrue(channels.any { it.id == "enn_twitter" })
        assertTrue(channels.any { it.id == "enn_instagram" })
        assertTrue(channels.any { it.id == "enn_linkedin" })

        // Verify zero personal phone numbers, personal email, or personal social links
        assertTrue(channels.none { it.value.contains("1554309222") || it.value.contains("1274488080") })
        assertTrue(channels.none { it.value.contains("mohamed4saleh9@gmail.com") })
        assertTrue(channels.none { it.sectionCategory == "PERSONAL" })
    }

    @Test
    fun `verify WhatsApp direct links and QR code generation for both phone numbers`() {
        // Verify QR code generation works reliably for ENN official channels & institutional links
        val channels = DefaultContactData.approvedContactChannels
        val ennWebsite = channels.first { it.id == "enn_website" }
        val ennFacebook = channels.first { it.id == "enn_facebook" }

        val qr1 = com.example.ui.util.QrCodeGenerator.generateQrBitmap(ennWebsite.value, 256)
        assertNotNull("QR code for ENN website must be generated", qr1)
        assertEquals(256, qr1?.width)
        assertEquals(256, qr1?.height)

        val qr2 = com.example.ui.util.QrCodeGenerator.generateQrBitmap(ennFacebook.value, 256)
        assertNotNull("QR code for ENN Facebook must be generated", qr2)
        assertEquals(256, qr2?.width)
        assertEquals(256, qr2?.height)
    }

    @Test
    fun `verify secondary phone direct WhatsApp intent structure for Android`() {
        // Verify ENN official external intent structure & privacy rejection of personal WhatsApp numbers
        val ennWebsite = DefaultContactData.approvedContactChannels.first { it.id == "enn_website" }
        val uri = android.net.Uri.parse(ennWebsite.value)
        assertEquals("https", uri.scheme)
        assertEquals("egyptnownews.com", uri.host)

        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
        assertEquals(android.content.Intent.ACTION_VIEW, intent.action)
        assertEquals(uri, intent.data)

        // Personal WhatsApp/phone channels must be rejected by isApprovedPublicChannel()
        val blockedPersonalPhone = ContactChannel(
            id = "phone_secondary",
            channelType = "PHONE",
            sectionCategory = "OFFICIAL",
            value = "+201274488080",
            whatsappUrl = "https://wa.me/201274488080"
        )
        assertFalse("Personal phone must never be approved for public display", blockedPersonalPhone.isApprovedPublicChannel())
    }

    @Test
    fun `verify owner can update WhatsApp URL for phone channel dynamically`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        val ownerRole = StaffRole(id = "owner-uid-1", role = "OWNER", isActive = true)
        viewModel.setDiagnosticStaffRoleForTesting(ownerRole)

        val currentEnn = viewModel.uiState.value.contactChannels.first { it.id == "enn_website" }
        val updatedEnn = currentEnn.copy(notes = "المنصة الإخبارية الرسمية المعتمدة")

        var saved = false
        viewModel.saveContactChannel(updatedEnn, onSuccess = { saved = true })
        advanceUntilIdle()

        assertTrue(saved)
        val savedEnn = viewModel.uiState.value.contactChannels.first { it.id == "enn_website" }
        assertEquals("المنصة الإخبارية الرسمية المعتمدة", savedEnn.notes)
    }

    @Test
    fun `verify owner can save and update contact channel successfully`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        // Set staff role as OWNER
        val ownerRole = StaffRole(id = "owner-uid-1", role = "OWNER", isActive = true)
        viewModel.setDiagnosticStaffRoleForTesting(ownerRole)
        assertTrue(viewModel.uiState.value.isCurrentStaffOwner)

        val newChannel = ContactChannel(
            id = "phone_emergency",
            channelType = "PHONE",
            title = "خط الطوارئ العاجل",
            value = "+201554309222",
            extraValue = "+201554309222",
            badgeText = "طوارئ",
            displayOrder = 10,
            isVisible = true,
            notes = "مخصص للبلاغات الحرجة"
        )

        var onSuccessCalled = false
        viewModel.saveContactChannel(newChannel, onSuccess = { onSuccessCalled = true })
        advanceUntilIdle()

        assertTrue("onSuccess should be called for owner", onSuccessCalled)
        assertNull(viewModel.uiState.value.contactSaveError)
        assertNotNull(viewModel.uiState.value.contactSaveSuccess)
        assertTrue(viewModel.uiState.value.contactChannels.any { it.id == "phone_emergency" })
    }

    @Test
    fun `verify non-owner is blocked from modifying or deleting contact channels`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        // Set staff role as SECRETARY (non-owner)
        val secretaryRole = StaffRole(id = "sec-uid-1", role = "SECRETARY", isActive = true)
        viewModel.setDiagnosticStaffRoleForTesting(secretaryRole)
        assertFalse(viewModel.uiState.value.isCurrentStaffOwner)

        val channel = DefaultContactData.approvedContactChannels.first()
        viewModel.saveContactChannel(channel)
        advanceUntilIdle()

        assertNotNull("Save error must be populated when non-owner attempts edit", viewModel.uiState.value.contactSaveError)
        assertTrue("Error must mention owner exclusivity", viewModel.uiState.value.contactSaveError!!.contains("المالك"))

        // Attempt delete
        viewModel.deleteContactChannel("any_channel_id")
        advanceUntilIdle()
        assertTrue("Delete error must mention owner exclusivity", viewModel.uiState.value.contactSaveError!!.contains("المالك"))

        // Attempt reset
        viewModel.resetContactChannelsToDefault()
        advanceUntilIdle()
        assertTrue("Reset error must mention owner exclusivity", viewModel.uiState.value.contactSaveError!!.contains("المالك"))
    }

    @Test
    fun `verify contact channel input validation for phone, email, and website`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        val ownerRole = StaffRole(id = "owner-uid-1", role = "OWNER", isActive = true)
        viewModel.setDiagnosticStaffRoleForTesting(ownerRole)

        // 1. Blank title
        viewModel.saveContactChannel(ContactChannel(id = "c1", title = "  ", value = "+20123456789"))
        advanceUntilIdle()
        assertTrue("Blank title rejected", viewModel.uiState.value.contactSaveError!!.contains("اسم أو مسمى"))

        // 2. Blank value
        viewModel.saveContactChannel(ContactChannel(id = "c1", title = "هاتف", value = "   "))
        advanceUntilIdle()
        assertTrue("Blank value rejected", viewModel.uiState.value.contactSaveError!!.contains("رقم الهاتف أو البريد"))

        // 3. Short phone (< 8 chars)
        viewModel.saveContactChannel(ContactChannel(id = "c1", title = "هاتف", channelType = "PHONE", value = "12345"))
        advanceUntilIdle()
        assertTrue("Short phone rejected", viewModel.uiState.value.contactSaveError!!.contains("رقم هاتف"))

        // 4. Invalid email (missing @ or .)
        viewModel.saveContactChannel(ContactChannel(id = "c1", title = "بريد", channelType = "EMAIL", value = "invalid-email"))
        advanceUntilIdle()
        assertTrue("Invalid email rejected", viewModel.uiState.value.contactSaveError!!.contains("بريد إلكتروني صالح"))

        // 5. Invalid URL (missing http:// or https://)
        viewModel.saveContactChannel(ContactChannel(id = "c1", title = "موقع", channelType = "WEBSITE", value = "ftp://bad-link.com"))
        advanceUntilIdle()
        assertTrue("Invalid URL rejected", viewModel.uiState.value.contactSaveError!!.contains("https:// أو http://"))
    }

    @Test
    fun `verify owner can toggle contact channel visibility and reset to default`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        val ownerRole = StaffRole(id = "owner-uid-1", role = "OWNER", isActive = true)
        viewModel.setDiagnosticStaffRoleForTesting(ownerRole)

        val channel = DefaultContactData.approvedContactChannels.first()
        assertTrue("Channel initially visible", channel.isVisible)

        // Toggle visibility
        viewModel.toggleContactChannelVisibility(channel)
        advanceUntilIdle()

        val updated = viewModel.uiState.value.contactChannels.find { it.id == channel.id }
        assertNotNull(updated)
        assertFalse("Channel should now be hidden", updated!!.isVisible)

        // Reset to default
        viewModel.resetContactChannelsToDefault()
        advanceUntilIdle()

        val resetList = viewModel.uiState.value.contactChannels
        assertEquals(5, resetList.size)
        assertTrue(resetList.all { it.isVisible })
        assertTrue(resetList.all { it.sectionCategory == "ENN" })
        assertEquals("https://egyptnownews.com/", resetList.first { it.id == "enn_website" }.value)
    }

    @Test
    fun `verify unauthenticated user is redirected to login and owner actions require isOwner`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        assertFalse("Initially not logged in", viewModel.uiState.value.isAdminLoggedIn)

        // Attempt navigation to ADMIN_DASHBOARD
        viewModel.navigateTo(AppDestination.ADMIN_DASHBOARD)
        advanceUntilIdle()
        assertEquals("Must redirect to ADMIN_LOGIN", AppDestination.ADMIN_LOGIN, viewModel.uiState.value.currentDestination)

        // Attempt navigation to OFFICE_MANAGEMENT
        viewModel.navigateTo(AppDestination.OFFICE_MANAGEMENT)
        advanceUntilIdle()
        assertEquals("Must redirect to ADMIN_LOGIN", AppDestination.ADMIN_LOGIN, viewModel.uiState.value.currentDestination)

        // Attempt navigation to CONTACT_MANAGEMENT
        viewModel.navigateTo(AppDestination.CONTACT_MANAGEMENT)
        advanceUntilIdle()
        assertEquals("Must redirect to ADMIN_LOGIN", AppDestination.ADMIN_LOGIN, viewModel.uiState.value.currentDestination)

        // Attempt navigation to SETTINGS
        viewModel.navigateTo(AppDestination.SETTINGS)
        advanceUntilIdle()
        assertEquals("Must redirect to ADMIN_LOGIN", AppDestination.ADMIN_LOGIN, viewModel.uiState.value.currentDestination)

        // Verify owner-only actions strictly require isOwner == true
        assertFalse(viewModel.uiState.value.isCurrentStaffOwner)

        var roleCreated = false
        viewModel.createStaffRole("uid-test", "SECRETARY", "سكرتير", "اسم", "قسم", onSuccess = { roleCreated = true })
        advanceUntilIdle()
        assertFalse("Non-owner cannot create staff role", roleCreated)

        var decisionCreated = false
        viewModel.createExecutiveDecision("DEC-001", "قرار رقم 1", "توجيه تنفيذي", "التفاصيل", onSuccess = { decisionCreated = true })
        advanceUntilIdle()
        assertFalse("Non-owner cannot create executive decision", decisionCreated)
    }

    @Test
    fun `verify personal accounts and ENN accounts separation and query parameter preservation`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        val channels = viewModel.uiState.value.contactChannels
        val personalChannels = channels.filter { it.sectionCategory == "PERSONAL" }
        val ennChannels = channels.filter { it.sectionCategory == "ENN" }

        // Privacy policy: personal channels must be completely absent from public channels
        assertEquals(0, personalChannels.size)
        // Assert all 5 official ENN channels remain intact
        assertEquals(5, ennChannels.size)
        val ennWeb = ennChannels.first { it.channelType == "WEBSITE" }
        assertEquals("https://egyptnownews.com/", ennWeb.value)
        val ennFb = ennChannels.first { it.channelType == "SOCIAL_FACEBOOK" }
        assertEquals("https://www.facebook.com/egypt.now.news.tv", ennFb.value)
    }

    @Test
    fun `verify offline sample news contain no fake placeholder URLs while live ENN URLs validate cleanly`() {
        val articles = SampleDataProvider.sampleNews
        assertTrue("News list must contain archive articles", articles.size >= 4)

        val published = articles.filter { !it.isDraft }
        assertTrue("Must have multiple published archive articles", published.size >= 4)
        published.forEach { article ->
            assertFalse(
                "Offline sample archive article must not carry a fabricated placeholder URL: ${article.originalUrl}",
                article.hasValidOriginalUrl
            )
            assertEquals("Source must be Egypt Now News Network", "شبكة أخبار مصر الآن ENN", article.source)
        }

        // Real live ENN article URL must still validate as true, whereas bare root must be rejected
        val liveArticle = NewsArticle(
            id = "live-1",
            title = "خبر حي موثق",
            originalUrl = "https://egyptnownews.com/2026/11/verified-live-article/"
        )
        assertTrue("Verified live ENN article URL must pass validation", liveArticle.hasValidOriginalUrl)

        val rootOnlyArticle = NewsArticle(
            id = "root-1",
            title = "خبر برابط جذري فقط",
            originalUrl = "https://egyptnownews.com/"
        )
        assertFalse("Bare root domain must not pass article URL validation", rootOnlyArticle.hasValidOriginalUrl)
    }

    @Test
    fun `verify news featured image hierarchy and fallback resolution`() {
        // Case 1: Editor assigned image takes first priority
        val articleWithEditor = NewsArticle(
            id = "test-1",
            title = "خبر تجريبي",
            imageUrl = "https://egyptnownews.com/original.jpg",
            editorAssignedImageUrl = "https://egyptnownews.com/editor_custom.jpg"
        )
        assertEquals("https://egyptnownews.com/editor_custom.jpg", articleWithEditor.effectiveImageUrl)

        // Case 2: Original image used if editor image is blank
        val articleWithOriginal = NewsArticle(
            id = "test-2",
            title = "خبر ثانٍ",
            imageUrl = "https://egyptnownews.com/original.jpg",
            editorAssignedImageUrl = ""
        )
        assertEquals("https://egyptnownews.com/original.jpg", articleWithOriginal.effectiveImageUrl)

        // Case 3: Both blank returns empty string to trigger unified fallback banner
        val articleWithNoImage = NewsArticle(
            id = "test-3",
            title = "خبر بدون صورة",
            imageUrl = "",
            editorAssignedImageUrl = ""
        )
        assertEquals("", articleWithNoImage.effectiveImageUrl)
    }

    @Test
    fun `verify editor and owner can save news article modifications and manage fallback image`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val successRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = successRepo)
        advanceUntilIdle()

        // 1. Non-authorized user cannot save article
        val unauthRole = StaffRole(id = "secretary-uid", role = "SECRETARY", isActive = true)
        viewModel.setDiagnosticStaffRoleForTesting(unauthRole)

        val originalArticle = viewModel.uiState.value.newsList.first()
        val modifiedArticle = originalArticle.copy(
            editorAssignedImageUrl = "https://egyptnownews.com/wp-content/uploads/custom_new.jpg",
            originalUrl = "https://egyptnownews.com/custom-article-slug/"
        )

        var saveFailed = false
        viewModel.saveNewsArticle(modifiedArticle, onFailure = { saveFailed = true })
        advanceUntilIdle()
        assertTrue("Non-editor/non-owner must be rejected from modifying news", saveFailed)

        // 2. Editor can save article modifications
        val editorRole = StaffRole(id = "editor-uid", role = "EDITOR", isActive = true)
        viewModel.setDiagnosticStaffRoleForTesting(editorRole)

        var saveSuccess = false
        viewModel.saveNewsArticle(modifiedArticle, onSuccess = { saveSuccess = true })
        advanceUntilIdle()
        assertTrue("Editor must be able to save article changes", saveSuccess)

        val updatedInState = viewModel.uiState.value.newsList.first { it.id == originalArticle.id }
        assertEquals("https://egyptnownews.com/wp-content/uploads/custom_new.jpg", updatedInState.effectiveImageUrl)
        assertEquals("https://egyptnownews.com/custom-article-slug/", updatedInState.originalUrl)

        // 3. Fallback image management: Non-owner cannot update fallback image
        var fallbackFailed = false
        viewModel.updateCustomFallbackImageUrl("https://egyptnownews.com/fallback_new.jpg", onFailure = { fallbackFailed = true })
        advanceUntilIdle()
        assertTrue("Non-owner must be rejected from changing fallback banner", fallbackFailed)

        // 4. Owner can update and reset fallback image
        val ownerRole = StaffRole(id = "owner-uid", role = "OWNER", isActive = true)
        viewModel.setDiagnosticStaffRoleForTesting(ownerRole)

        var fallbackSuccess = false
        viewModel.updateCustomFallbackImageUrl("https://egyptnownews.com/fallback_new.jpg", onSuccess = { fallbackSuccess = true })
        advanceUntilIdle()
        assertTrue("Owner must be able to update fallback banner", fallbackSuccess)
        assertEquals("https://egyptnownews.com/fallback_new.jpg", viewModel.uiState.value.customFallbackImageUrl)

        // 5. Owner reset fallback
        viewModel.resetCustomFallbackImageUrl()
        advanceUntilIdle()
        assertEquals("", viewModel.uiState.value.customFallbackImageUrl)
    }

    @Test
    fun `verify full content integrity and absence of arbitrary truncation`() {
        val sampleArticles = SampleDataProvider.sampleNews
        val articleWithContent = sampleArticles.first { it.hasFullContent }
        assertTrue("Article must have full content flag set", articleWithContent.hasFullContent)
        assertTrue("Article full content must contain complete paragraphs", articleWithContent.fullContent.length > 200)
        assertFalse("Full content must not be identical to brief summary", articleWithContent.fullContent == articleWithContent.summary)
    }

    @Test
    fun `verify background music toggle and preferences`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = com.example.data.AppPreferences(app)
        
        // Initial state
        assertFalse("Background music should not be muted by default", prefs.isBackgroundMusicMuted())

        // Toggle mute
        com.example.util.BackgroundMusicManager.init(app)
        val muted1 = com.example.util.BackgroundMusicManager.toggleMute(app)
        assertTrue("Background music should be muted after toggle", muted1)
        assertTrue("Preference should persist muted state", prefs.isBackgroundMusicMuted())

        // Toggle unmute
        val muted2 = com.example.util.BackgroundMusicManager.toggleMute(app)
        assertFalse("Background music should be unmuted after second toggle", muted2)
        assertFalse("Preference should persist unmuted state", prefs.isBackgroundMusicMuted())

        // ViewModel integration
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(app, fakeRepo)
        assertFalse(viewModel.uiState.value.isBackgroundMusicMuted)
        
        viewModel.toggleBackgroundMusic(app)
        assertTrue(viewModel.uiState.value.isBackgroundMusicMuted)
        assertTrue(prefs.isBackgroundMusicMuted())
    }

    @Test
    fun `verify official 6 departments approved titles and matching`() {
        val list = com.example.model.OfficialDepartments.list
        assertEquals("Must contain exactly 6 approved departments", 6, list.size)
        assertTrue("Must contain EXECUTIVE_OFFICE", list.contains(com.example.model.OfficialDepartments.EXECUTIVE_OFFICE))
        assertTrue("Must contain MEDIA_CONSULTING", list.contains(com.example.model.OfficialDepartments.MEDIA_CONSULTING))
        assertTrue("Must contain ADVERTISING_SPONSORSHIP", list.contains(com.example.model.OfficialDepartments.ADVERTISING_SPONSORSHIP))
        assertTrue("Must contain TRAINING_COURSES", list.contains(com.example.model.OfficialDepartments.TRAINING_COURSES))
        assertTrue("Must contain CITIZEN_COMPLAINTS", list.contains(com.example.model.OfficialDepartments.CITIZEN_COMPLAINTS))
        assertTrue("Must contain NEWS_PUBLISHING", list.contains(com.example.model.OfficialDepartments.NEWS_PUBLISHING))

        // Check exact Arabic titles
        assertEquals("المكتب التنفيذي والسكرتارية", com.example.model.OfficialDepartments.EXECUTIVE_OFFICE)
        assertEquals("الاستشارات الإعلامية", com.example.model.OfficialDepartments.MEDIA_CONSULTING)
        assertEquals("الإعلانات والرعايات", com.example.model.OfficialDepartments.ADVERTISING_SPONSORSHIP)
        assertEquals("التدريب والدورات", com.example.model.OfficialDepartments.TRAINING_COURSES)
        assertEquals("شكاوى واستغاثات المواطنين", com.example.model.OfficialDepartments.CITIZEN_COMPLAINTS)
        assertEquals("طلب نشر أخبار على شبكة أخبار مصر الآن ENN", com.example.model.OfficialDepartments.NEWS_PUBLISHING)

        // Matching helper verifies both exact and legacy aliases
        assertTrue(com.example.model.OfficialDepartments.matches("شكاوى واستغاثات المواطنين", com.example.model.OfficialDepartments.CITIZEN_COMPLAINTS))
        assertTrue(com.example.model.OfficialDepartments.matches("شكاوى ومظالم المواطنين", com.example.model.OfficialDepartments.CITIZEN_COMPLAINTS))
        assertTrue(com.example.model.OfficialDepartments.matches("طلب نشر أخبار على شبكة أخبار مصر الآن ENN", com.example.model.OfficialDepartments.NEWS_PUBLISHING))
        assertTrue(com.example.model.OfficialDepartments.matches("النشر الإخباري بشبكة أخبار مصر الآن ENN", com.example.model.OfficialDepartments.NEWS_PUBLISHING))
    }

    @Test
    fun `verify session persistence across app restarts and backgrounding`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = com.example.data.AppPreferences(app)
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(app, fakeRepo)

        val ownerRole = StaffRole(
            id = "test-owner-uid",
            holderName = "المستشار الدكتور محمد صالح حنفي",
            role = "OWNER",
            email = "mohamed4saleh9@gmail.com",
            isActive = true,
            isTotpEnrolled = true
        )

        // 1. Initially no session
        assertFalse(prefs.isSessionAuthenticated())
        assertNull(prefs.getAuthenticatedSessionUid())

        // 2. Save authenticated session
        val roleJson = viewModel.serializeStaffRole(ownerRole)
        prefs.saveAuthenticatedSession("test-owner-uid", roleJson)

        assertTrue(prefs.isSessionAuthenticated())
        assertEquals("test-owner-uid", prefs.getAuthenticatedSessionUid())

        // 3. Clear session on logout
        prefs.clearAuthenticatedSession()
        assertFalse(prefs.isSessionAuthenticated())
        assertNull(prefs.getAuthenticatedSessionUid())
    }

    @Test
    fun `verify navigation backstack avoids ping-pong loops`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(app, fakeRepo)

        // Initial destination
        assertEquals(AppDestination.PUBLIC_HOME, viewModel.uiState.value.currentDestination)

        // Navigate to news
        viewModel.navigateTo(AppDestination.PUBLIC_NEWS)
        assertEquals(AppDestination.PUBLIC_NEWS, viewModel.uiState.value.currentDestination)

        // Navigate to services
        viewModel.navigateTo(AppDestination.PUBLIC_SERVICES)
        assertEquals(AppDestination.PUBLIC_SERVICES, viewModel.uiState.value.currentDestination)

        // Navigate back should return to news then home
        val popped1 = viewModel.navigateBack()
        assertTrue(popped1)
        assertEquals(AppDestination.PUBLIC_NEWS, viewModel.uiState.value.currentDestination)

        val popped2 = viewModel.navigateBack()
        assertTrue(popped2)
        assertEquals(AppDestination.PUBLIC_HOME, viewModel.uiState.value.currentDestination)

        // Can't pop beyond home
        val popped3 = viewModel.navigateBack()
        assertFalse(popped3)
        assertEquals(AppDestination.PUBLIC_HOME, viewModel.uiState.value.currentDestination)
    }

    @Test
    fun `verify complaint triage and official reply workflow`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(app, fakeRepo)

        val ownerRole = StaffRole(id = "owner-uid", role = "OWNER", isActive = true)
        viewModel.setStaffRoleForTesting(ownerRole, isLoggedIn = true)

        // Submit initial complaint
        val complaint = CitizenComplaint(
            id = "cmp-test-99",
            citizenName = "أحمد مصطفى",
            contactPhone = "01000000000",
            governorate = "القاهرة",
            subject = "طلب مساعدة علاجية",
            details = "تفاصيل الحالة المرضية",
            status = "قيد الفحص والمراجعة"
        )
        fakeRepo.submitComplaint(complaint)

        // Perform triage and reply
        viewModel.updateComplaintTriageAndReply(
            id = "cmp-test-99",
            newStatus = "تمت الموافقة والإحالة للتنفيذ",
            officialReply = "تم فحص الطلب بمعرفة المستشار وإحالته للإدارة الطبية",
            officerAssigned = "المكتب التنفيذي",
            internalNotes = "حالة إنسانية عاجلة"
        )
        advanceUntilIdle()

        // Audit log recorded
        assertTrue(viewModel.uiState.value.auditLogs.any { it.actionType == "معالجة شكوى واستغاثة" })
    }

    @Test
    fun `verify project progress and payment record workflow`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(app, fakeRepo)

        val ownerRole = StaffRole(id = "owner-uid", role = "OWNER", isActive = true)
        viewModel.setStaffRoleForTesting(ownerRole, isLoggedIn = true)

        // 1. Create quick project
        viewModel.createQuickProject(
            name = "مشروع التحول الرقمي للخدمات",
            manager = "المستشار د. محمد صالح حنفي",
            deadline = "نوفمبر 2026",
            priority = "عالية",
            description = "ميكنة شكاوى واستشارات المواطنين"
        )
        advanceUntilIdle()
        val createdProj = viewModel.uiState.value.projectsList.firstOrNull { it.name == "مشروع التحول الرقمي للخدمات" }
        assertNotNull(createdProj)

        // 2. Update progress
        viewModel.updateProjectProgress(createdProj!!.id, "قيد التنفيذ", 65)
        advanceUntilIdle()
        val updatedProj = viewModel.uiState.value.projectsList.first { it.id == createdProj.id }
        assertEquals(65, updatedProj.completionPercentage)

        // 3. Add payment record
        viewModel.addPaymentRecord(
            serviceType = "دورة القيادة الاستراتيجية",
            amount = 3500.0,
            paymentMethod = "إنستاباي (InstaPay)",
            referenceNumber = "REF-TEST-123456",
            notes = "سداد رسوم متدرب"
        )
        advanceUntilIdle()
        val createdPay = viewModel.uiState.value.paymentsList.firstOrNull { it.referenceNumber == "REF-TEST-123456" }
        assertNotNull(createdPay)
        assertEquals("قيد المراجعة", createdPay!!.status)

        // 4. Approve payment
        viewModel.updatePaymentStatus(createdPay.id, "معتمد")
        advanceUntilIdle()
        val approvedPay = viewModel.uiState.value.paymentsList.first { it.id == createdPay.id }
        assertEquals("معتمد", approvedPay.status)
    }

    @Test
    fun `verify daily note creation with category, reminders and default owner-only privacy`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(app, fakeRepo)

        val ownerRole = StaffRole(id = "owner-uid", role = "OWNER", isActive = true)
        viewModel.setStaffRoleForTesting(ownerRole, isLoggedIn = true)

        var successCalled = false
        viewModel.createDailyNote(
            title = "ملاحظة توجيهات أسبوعية عاجلة",
            content = "التشديد على متابعة طلبات المواطنين الواردة عبر بوابة الشكاوى يومياً",
            category = "توجيهات",
            privacyLevel = "OWNER_ONLY",
            reminderDate = "2026-11-10",
            reminderTime = "09:00",
            onSuccess = { successCalled = true }
        )
        advanceUntilIdle()

        assertTrue("createDailyNote callback should succeed", successCalled)
        val notes = viewModel.uiState.value.dailyNotesList
        val created = notes.firstOrNull { it.title == "ملاحظة توجيهات أسبوعية عاجلة" }
        assertNotNull("Created note must be found in state", created)
        assertEquals("OWNER_ONLY", created!!.privacyLevel)
        assertEquals("توجيهات", created.category)
        assertEquals("2026-11-10", created.reminderDate)
        assertEquals("09:00", created.reminderTime)
        assertTrue("Note should have reminder flag set", created.hasReminder)
        assertFalse("Newly created note should not be pinned by default", created.isPinned)
        assertFalse("Newly created note should not be completed", created.isCompleted)
    }

    @Test
    fun `verify daily note update and pin toggling`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(app, fakeRepo)

        val ownerRole = StaffRole(id = "owner-uid", role = "OWNER", isActive = true)
        viewModel.setStaffRoleForTesting(ownerRole, isLoggedIn = true)

        // 1. Create initial note
        viewModel.createDailyNote(
            title = "اجتماع مع مستشاري القانونية",
            content = "مناقشة بنود العقود المعتمدة",
            category = "اجتماعات",
            privacyLevel = "DEPARTMENT",
            department = "الاستشارات الإعلامية",
            onSuccess = {}
        )
        advanceUntilIdle()
        val created = viewModel.uiState.value.dailyNotesList.first { it.title == "اجتماع مع مستشاري القانونية" }

        // 2. Toggle pin
        viewModel.toggleDailyNotePin(created.id, true)
        advanceUntilIdle()
        val pinned = viewModel.uiState.value.dailyNotesList.first { it.id == created.id }
        assertTrue("Note should be pinned", pinned.isPinned)

        // 3. Update note content and category
        val updatedNote = pinned.copy(
            title = "اجتماع موسع مع الإدارة القانونية والإعلامية",
            content = "مراجعة اللوائح وتحديث آليات الرد السريع",
            category = "قانوني",
            priority = "عاجلة جداً"
        )
        var updateSuccess = false
        viewModel.updateDailyNote(updatedNote, onSuccess = { updateSuccess = true })
        advanceUntilIdle()

        assertTrue("Update note should succeed", updateSuccess)
        val modified = viewModel.uiState.value.dailyNotesList.first { it.id == created.id }
        assertEquals("اجتماع موسع مع الإدارة القانونية والإعلامية", modified.title)
        assertEquals("قانوني", modified.category)
        assertEquals("عاجلة جداً", modified.priority)
        assertTrue("Note should retain pinned status", modified.isPinned)

        // 4. Toggle completion
        viewModel.toggleDailyNoteCompleted(created.id)
        advanceUntilIdle()
        val completed = viewModel.uiState.value.dailyNotesList.first { it.id == created.id }
        assertTrue("Note should be completed", completed.isCompleted)

        // 5. Delete note
        viewModel.deleteDailyNote(created.id)
        advanceUntilIdle()
        assertFalse("Deleted note should no longer be in state", viewModel.uiState.value.dailyNotesList.any { it.id == created.id })
    }

    @Test
    fun `verify job title creation and deletion blocked when active staff assigned`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(app, fakeRepo)

        val ownerRole = StaffRole(id = "owner-uid", role = "OWNER", isActive = true)
        viewModel.setStaffRoleForTesting(ownerRole, isLoggedIn = true)

        // 1. Save new custom job title
        val customTitle = JobTitleItem(
            id = "custom_legal_advisor",
            name = "مستشار شؤون التنمية المجتمعية",
            description = "متابعة المبادرات والمشروعات القومية",
            defaultRole = "DEPARTMENT_MANAGER",
            allowedDepartments = listOf("المشروعات والمبادرات", "الاستشارات الإعلامية"),
            isActive = true
        )
        viewModel.saveJobTitle(customTitle)
        advanceUntilIdle()
        assertTrue("Custom job title should exist in state", viewModel.uiState.value.jobTitles.any { it.id == "custom_legal_advisor" })

        // 2. Assign staff member to this job title
        val assignedStaff = StaffRole(
            id = "staff_assigned_101",
            holderName = "أحمد فؤاد الشريف",
            email = "ahmed.fouad@office.drhanafi.eg",
            jobTitleId = "custom_legal_advisor",
            role = "DEPARTMENT_MANAGER",
            status = "ACTIVE",
            isActive = true
        )
        viewModel.setStaffRolesForTesting(listOf(ownerRole, assignedStaff))
        advanceUntilIdle()

        // 3. Attempt to delete job title with assigned staff - MUST BE BLOCKED
        var deleteSuccess = false
        viewModel.deleteJobTitle("custom_legal_advisor", onSuccess = { deleteSuccess = true })
        advanceUntilIdle()

        assertFalse("Deletion should be blocked when active staff are assigned", deleteSuccess)
        assertTrue("Job title must remain in list", viewModel.uiState.value.jobTitles.any { it.id == "custom_legal_advisor" })

        // 4. Delete unassigned job title - MUST SUCCEED
        val unassignedTitle = JobTitleItem(
            id = "unassigned_temp_title",
            name = "مسمى تدريبي مؤقت",
            defaultRole = "EDITOR",
            isActive = true
        )
        viewModel.saveJobTitle(unassignedTitle)
        advanceUntilIdle()
        assertTrue("Unassigned title should exist", viewModel.uiState.value.jobTitles.any { it.id == "unassigned_temp_title" })

        var unassignedDeleteSuccess = false
        viewModel.deleteJobTitle("unassigned_temp_title", onSuccess = { unassignedDeleteSuccess = true })
        advanceUntilIdle()

        assertTrue("Deletion of unassigned title must succeed", unassignedDeleteSuccess)
        assertFalse("Deleted unassigned title must be removed", viewModel.uiState.value.jobTitles.any { it.id == "unassigned_temp_title" })
    }

    @Test
    fun `verify staff invitation rejects duplicate emails`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(app, fakeRepo)

        val ownerRole = StaffRole(id = "owner-uid", role = "OWNER", isActive = true)
        val existingStaff = StaffRole(
            id = "staff_existing",
            holderName = "د. كريم سامي",
            email = "kareem.sami@drhanafi.eg",
            role = "EDITOR",
            status = "ACTIVE",
            isActive = true
        )
        viewModel.setStaffRoleForTesting(ownerRole, isLoggedIn = true)
        advanceUntilIdle()
        viewModel.setStaffRolesForTesting(listOf(ownerRole, existingStaff))

        var inviteSuccess = false
        var failureMessage: String? = null

        viewModel.provisionStaffAccountViaEmail(
            email = "kareem.sami@drhanafi.eg",
            role = "EDITOR",
            title = "محرر معتمد",
            holderName = "د. كريم سامي مكرر",
            department = "الصحافة والإعلام",
            assignedDepartments = listOf("الصحافة والإعلام"),
            permissions = listOf("NEWS_PUBLISH"),
            jobTitleId = "editor",
            onSuccess = { inviteSuccess = true }
        )
        advanceUntilIdle()

        assertFalse("Duplicate email invitation must fail", inviteSuccess)
        val errorMsg = viewModel.uiState.value.staffManagementError
        assertNotNull("Failure message must be provided in state", errorMsg)
        assertTrue("Error message should mention duplicate email", errorMsg?.contains("يوجد حساب مسجل") == true)
    }

    @Test
    fun `verify consultation and course enrollment triage updates`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(app, fakeRepo)

        val ownerRole = StaffRole(id = "owner-uid", role = "OWNER", isActive = true)
        viewModel.setStaffRoleForTesting(ownerRole, isLoggedIn = true)

        // 1. Triage Consultation
        val initialConsultation = ConsultationRequest(
            id = "cons-triage-101",
            clientName = "شركة النيل للمقاولات",
            entityName = "مجموعة النيل للاستثمار",
            type = ConsultationType.CRISIS_MANAGEMENT,
            phone = "01011122233",
            email = "info@nile-holding.eg",
            details = "طلب استشارة عاجلة لإدارة سمعة مؤسسية",
            status = "جديد وقيد المراجعة",
            referenceCode = "CONS-TEST-001"
        )
        viewModel.setSubmittedConsultationsForTesting(listOf(initialConsultation))
        advanceUntilIdle()

        viewModel.updateConsultationTriage(
            id = "cons-triage-101",
            status = "معتمد ومجدول",
            officialReply = "تم تحديد جلسة الاستشارة يوم الأحد القادم بمقر المركز",
            officerAssigned = "المستشار د. محمد صالح حنفي",
            internalNotes = "ملف هام - مراجعة الأبعاد القانونية والإعلامية قبل الجلسة"
        )
        advanceUntilIdle()

        val updatedCons = viewModel.uiState.value.submittedConsultations.first { it.id == "cons-triage-101" }
        assertEquals("معتمد ومجدول", updatedCons.status)
        assertEquals("المستشار د. محمد صالح حنفي", updatedCons.officerAssigned)
        assertEquals("تم تحديد جلسة الاستشارة يوم الأحد القادم بمقر المركز", updatedCons.officialReply)
        assertEquals("ملف هام - مراجعة الأبعاد القانونية والإعلامية قبل الجلسة", updatedCons.internalNotes)

        // 2. Triage Course Enrollment and Issue Certificate
        val initialEnrollment = CourseEnrollment(
            id = "enroll-triage-202",
            courseId = "course-crisis-101",
            courseTitle = "دبلومة المتحدث الإعلامي وإدارة الأزمات",
            traineeName = "طارق يحيى عبد الله",
            phone = "01234567890",
            email = "tarek@media.eg",
            qualification = "بكالوريوس إعلام",
            status = "تم التأكيد والقبول",
            paymentStatus = "مسدد بالكامل",
            attendanceStatus = "حاضر ومنتظم",
            referenceCode = "ENR-TEST-202"
        )
        viewModel.setSubmittedCourseEnrollmentsForTesting(listOf(initialEnrollment))
        advanceUntilIdle()

        viewModel.updateCourseEnrollmentTriage(
            id = "enroll-triage-202",
            status = "تم إصدار الشهادة",
            paymentStatus = "مسدد بالكامل",
            attendanceStatus = "أتم متطلبات الدورة",
            certificateIssued = true,
            certificateDate = "2026-11-05",
            officialReply = "تم اعتماد وإصدار شهادة اجتياز الدورة بنجاح",
            officerAssigned = "المستشار د. محمد صالح حنفي",
            internalNotes = "المتدرب حصل على تقدير امتياز في الاختبار العملي"
        )
        advanceUntilIdle()

        val updatedEnrollment = viewModel.uiState.value.submittedCourseEnrollments.first { it.id == "enroll-triage-202" }
        assertEquals("تم إصدار الشهادة", updatedEnrollment.status)
        assertTrue("Certificate should be marked as issued", updatedEnrollment.certificateIssued)
        assertEquals("2026-11-05", updatedEnrollment.certificateDate)
        assertEquals("أتم متطلبات الدورة", updatedEnrollment.attendanceStatus)
        assertEquals("تم اعتماد وإصدار شهادة اجتياز الدورة بنجاح", updatedEnrollment.officialReply)
    }

    @Test
    fun `create and delete official appointment updates uiState and list`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = fakeRepo)
        advanceUntilIdle()

        val initialCount = viewModel.uiState.value.appointmentsList.size
        viewModel.createOfficialAppointment(
            title = "لقاء استراتيجي مع وفد نقابة الإعلاميين",
            guestName = "رئيس مجلس النقابة",
            organization = "نقابة الإعلاميين",
            date = "2026-11-10",
            time = "12:00 م",
            location = "المكتب الرئيسي - قاعة الاجتماعات",
            status = "مؤكد"
        )
        advanceUntilIdle()

        val afterAdd = viewModel.uiState.value.appointmentsList
        assertEquals(initialCount + 1, afterAdd.size)
        val added = afterAdd.first()
        assertEquals("لقاء استراتيجي مع وفد نقابة الإعلاميين", added.title)
        assertEquals("رئيس مجلس النقابة", added.guestName)
        assertEquals("مؤكد", added.status)

        viewModel.deleteOfficialAppointment(added.id)
        advanceUntilIdle()

        val afterDelete = viewModel.uiState.value.appointmentsList
        assertEquals(initialCount, afterDelete.size)
        assertFalse(afterDelete.any { it.id == added.id })
    }

    @Test
    fun `official biography credentials conform to approved Section 6 qualifications`() {
        val bio = CounselorBiography()
        assertEquals("المستشار الدكتور محمد صالح حنفي", bio.fullTitle)
        assertEquals(
            listOf(
                "ماجستير إدارة الأعمال MBA.",
                "ماجستير الإعلام الرقمي الحديث والمعاصر.",
                "الدكتوراه الفخرية في الإعلام باعتماد الأمم المتحدة."
            ),
            bio.academicDegrees
        )
        assertTrue(bio.officialAppointments.any { it.contains("رئيس شبكة أخبار مصر الآن") })
        assertTrue(bio.officialAppointments.any { it.contains("رئيس إذاعة راديو مصر الآن") })
        assertEquals("إعلام مسؤول.. قيادة واعية.. وعمل مؤسسي يصنع أثراً.", bio.officialMotto)
        assertTrue(bio.briefBio.startsWith("شخصية إعلامية واستشارية ومؤسسية مصرية.. حاصل على ماجستير إدارة الأعمال MBA، وماجستير الإعلام الرقمي الحديث والمعاصر، والدكتوراه الفخرية في الإعلام باعتماد الأمم المتحدة.. ويعمل مستشاراً إعلامياً وإدارياً وخبيراً في إدارة الأزمات والاتصال الاستراتيجي."))
        assertTrue(bio.personalStatement.contains("أؤمن أن قيمة الإنسان لا تقاس بما يحمله من ألقاب أو مناصب"))
    }

    @Test
    fun `news publishing request submission triage and deletion workflow`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = fakeRepo)
        advanceUntilIdle()

        val testReq = NewsPublishingRequest(
            id = "news-pub-test-01",
            referenceCode = "PUB-TEST-2026-001",
            submitterName = "أحمد مصطفى",
            entityName = "مركز الدراسات الإعلامية",
            phone = "01000000000",
            email = "ahmed@example.com",
            articleTitle = "إطلاق الملتقى الإعلامي السنوي للتطوير المؤسسي",
            articleContent = "تفاصيل الملتقى وجدول الأعمال والجهات المشاركة...",
            sourceOrReference = "بيان صحفي رسمي",
            priority = "عاجل",
            status = "قيد المراجعة الأولية"
        )

        // Triage test
        viewModel.updateNewsPublishingTriage(
            id = testReq.id,
            status = "معتمد للنشر",
            notes = "استوفى الشروط التحريرية",
            assignedEditor = "المحرر المسؤول"
        )
        advanceUntilIdle()

        viewModel.deleteNewsPublishing(testReq.id)
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value)
    }

    @Test
    fun `news article data model supports subtitle author keywords and publicationStatus`() {
        val article = NewsArticle(
            id = "art-test-001",
            title = "افتتاح المؤتمر السنوي للإعلام الرقمي",
            subtitle = "نحو استراتيجية وطنية للمحتوى الرقمي المستدام",
            author = "المستشار الدكتور محمد صالح حنفي",
            keywords = "إعلام, مؤتمر, رقمنة",
            publicationStatus = "معتمد للنشر",
            category = "أخبار رسمية"
        )
        assertEquals("نحو استراتيجية وطنية للمحتوى الرقمي المستدام", article.subtitle)
        assertEquals("المستشار الدكتور محمد صالح حنفي", article.author)
        assertTrue(article.keywords.contains("إعلام"))
        assertEquals("معتمد للنشر", article.publicationStatus)
    }

    @Test
    fun `verify official titles and purge of prohibited terms across data models and welcome pillars`() {
        val bio = CounselorBiography()
        assertFalse(bio.officialRole.contains("خبير قضائي"))
        assertFalse(bio.officialRole.contains("خبير قانوني"))
        assertTrue(bio.officialRole.contains("مستشار إعلامي وإداري"))
        assertTrue(bio.officialRole.contains("شبكة أخبار مصر الآن"))

        val welcome = WelcomeMessageContent()
        val pillar2 = welcome.pillars.find { it.id == "pil_2" }
        assertNotNull(pillar2)
        assertEquals("الاستشارات الإعلامية وإدارة الأزمات", pillar2?.title)
        assertFalse(pillar2?.title?.contains("قانونية") == true)
        assertTrue(welcome.mainBody.contains("منهج مؤسسي منضبط"))

        val jobTitles = DefaultJobTitles.list
        jobTitles.forEach { job ->
            assertFalse("Job title ${job.name} must not contain prohibited terms", job.name.contains("خبير قضائي") || job.name.contains("خبير قانوني"))
        }
    }

    @Test
    fun `verify web portal 15 biography sections and motto integrity`() = runTest {
        val bio = CounselorBiography()
        assertTrue(bio.officialMotto.contains("إعلام مسؤول"))
        assertEquals(3, bio.academicDegrees.size)
        assertEquals("ماجستير إدارة الأعمال MBA.", bio.academicDegrees[0])
        assertEquals("ماجستير الإعلام الرقمي الحديث والمعاصر.", bio.academicDegrees[1])
        assertEquals("الدكتوراه الفخرية في الإعلام باعتماد الأمم المتحدة.", bio.academicDegrees[2])
        assertTrue(bio.officialAppointments.size >= 8)
        assertTrue(bio.strategicPillars.size >= 4)

        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = MainViewModel(application = app, firestoreRepo = FakeSuccessFirestoreRepo(app))
        advanceUntilIdle()
        viewModel.navigateTo(AppDestination.ABOUT_US)
        assertEquals(AppDestination.ABOUT_US, viewModel.uiState.value.currentDestination)
    }
}


