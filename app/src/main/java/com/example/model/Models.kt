package com.example.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class NewsArticle(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val summary: String = "",
    val fullContent: String = "",
    val category: String = "أخبار عامة",
    val publishedDate: String = "",
    val imageUrl: String = "",                  // Original featured image from ENN / source
    val editorAssignedImageUrl: String = "",    // Custom image URL set by editor in Admin panel
    val originalUrl: String = "",              // Direct link to the exact article on egyptnownews.com
    val isUrgent: Boolean = false,
    val isDraft: Boolean = false,
    val readingTimeMinutes: Int = 3,
    val source: String = "شبكة أخبار مصر الآن ENN",
    val author: String = "المستشار د. محمد صالح حنفي",
    val keywords: String = "",
    val publicationStatus: String = "منشور",    // مسودة, قيد المراجعة, معتمد للنشر, منشور, مؤرشف, مخفي
    val isVisible: Boolean = true,
    val isVerifiedPersonal: Boolean = true,
    val reviewStatus: String = "معتمد", // "مكتشف بانتظار المراجعة", "معتمد", "مرفوض"
    val editorNotes: String = "",
    val sortOrder: Int = 0
) {
    /**
     * Resolves the effective featured image URL following the approved hierarchy:
     * 1. Image uploaded/assigned by the editor in Admin Panel.
     * 2. Original image published with the article.
     * If blank, triggers fallback to the unified ENN fallback banner.
     */
    val effectiveImageUrl: String
        get() = when {
            editorAssignedImageUrl.isNotBlank() -> editorAssignedImageUrl.trim()
            imageUrl.isNotBlank() -> imageUrl.trim()
            else -> ""
        }

    /**
     * True if the article has non-empty full content beyond just a 1-line summary.
     */
    val hasFullContent: Boolean
        get() = fullContent.isNotBlank() && fullContent.trim() != summary.trim()

    /**
     * Validates whether a direct original link to the specific article exists and is well-formed.
     * Excludes bare root homepage URLs (e.g. https://egyptnownews.com/) to prevent silent redirection to homepage.
     */
    val hasValidOriginalUrl: Boolean
        get() {
            if (originalUrl.isBlank()) return false
            val clean = originalUrl.trim()
            if (!clean.startsWith("http://") && !clean.startsWith("https://")) return false
            val noSlash = clean.removeSuffix("/")
            val isRootOnly = noSlash.equals("https://egyptnownews.com", ignoreCase = true) ||
                    noSlash.equals("http://egyptnownews.com", ignoreCase = true) ||
                    noSlash.equals("https://www.egyptnownews.com", ignoreCase = true) ||
                    noSlash.equals("http://www.egyptnownews.com", ignoreCase = true) ||
                    noSlash.equals("https://elmostashar-mohamedsaleh.com", ignoreCase = true) ||
                    noSlash.equals("http://elmostashar-mohamedsaleh.com", ignoreCase = true)
            if (isRootOnly) return false
            // Exclude dummy placeholders like ?p=101 or ?p=xxx which redirect to home
            if (clean.matches(".+[?&]p=\\d{1,4}$".toRegex())) return false
            return true
        }
}

@IgnoreExtraProperties
data class NewsCategory(
    @DocumentId val id: String = "",
    val name: String = "",
    val slug: String = "",
    val sortOrder: Int = 0,
    val isVisible: Boolean = true
)

object DefaultNewsCategories {
    val list: List<NewsCategory> = listOf(
        NewsCategory(id = "cat_biography", name = "السيرة والمسيرة المهنية", slug = "biography", sortOrder = 1),
        NewsCategory(id = "cat_media_news", name = "الأخبار الإعلامية", slug = "media-news", sortOrder = 2),
        NewsCategory(id = "cat_initiatives", name = "المبادرات والحملات", slug = "initiatives", sortOrder = 3),
        NewsCategory(id = "cat_statements", name = "التصريحات والمواقف", slug = "statements", sortOrder = 4),
        NewsCategory(id = "cat_articles_opinion", name = "المقالات والآراء", slug = "articles-opinion", sortOrder = 5),
        NewsCategory(id = "cat_interviews", name = "اللقاءات والمقابلات", slug = "interviews", sortOrder = 6),
        NewsCategory(id = "cat_events", name = "الفعاليات والمشاركات", slug = "events", sortOrder = 7),
        NewsCategory(id = "cat_other_news", name = "أخبار أخرى مرتبطة بي", slug = "other-news", sortOrder = 8)
    )
}

enum class ConsultationType(val titleArabic: String) {
    CRISIS_MANAGEMENT("إدارة الأزمات والسمعة المؤسسية"),
    MEDIA_APPEARANCE("استشارات الظهور التلفزيوني والإعلامي"),
    COMMUNICATION_STRATEGY("بناء الإستراتيجيات الإعلامية والاتصالية"),
    PUBLIC_RELATIONS("العلاقات العامة والتأثير المجتمعي")
}

@IgnoreExtraProperties
data class ConsultationRequest(
    @DocumentId val id: String = "",
    val type: ConsultationType = ConsultationType.CRISIS_MANAGEMENT,
    val selectedTypes: List<String> = emptyList(),
    val clientName: String = "",
    val entityName: String = "",
    val phone: String = "",
    val email: String = "",
    val details: String = "",
    val referenceCode: String = "",
    val createdAt: String = "",
    val status: String = "قيد المراجعة الأولية",
    val internalNotes: String = "",
    val officialReply: String = "",
    val replyDate: String = "",
    val officerAssigned: String = "",
    val isArchived: Boolean = false,
    val updatedAt: String = ""
) {
    val effectiveSelectedTypeTitles: List<String>
        get() = selectedTypes.filter { it.isNotBlank() }.ifEmpty { listOf(type.titleArabic) }

    val formattedSelectedTypes: String
        get() = effectiveSelectedTypeTitles.joinToString(" • ")
}

data class AdvertisingPackage(
    val id: String,
    val nameArabic: String,
    val priceEgp: Int,
    val formattedPrice: String,
    val durationLabel: String = "لمدة عام",
    val tierLabel: String,
    val approvedPerksNote: String = "مساحة مخصصة لإدراج المزايا المعتمدة فور اعتمادها رسمياً"
)

object AdvertisingPackages {
    const val DEFAULT_DURATION_LABEL = "لمدة عام"

    val list: List<AdvertisingPackage> = listOf(
        AdvertisingPackage(
            id = "pkg_bronze",
            nameArabic = "الباقة البرونزية",
            priceEgp = 5000,
            formattedPrice = "5,000 جنيه مصري",
            durationLabel = DEFAULT_DURATION_LABEL,
            tierLabel = "برونزية"
        ),
        AdvertisingPackage(
            id = "pkg_platinum",
            nameArabic = "الباقة البلاتينية",
            priceEgp = 10000,
            formattedPrice = "10,000 جنيه مصري",
            durationLabel = DEFAULT_DURATION_LABEL,
            tierLabel = "بلاتينية"
        ),
        AdvertisingPackage(
            id = "pkg_silver",
            nameArabic = "الباقة الفضية",
            priceEgp = 30000,
            formattedPrice = "30,000 جنيه مصري",
            durationLabel = DEFAULT_DURATION_LABEL,
            tierLabel = "فضية"
        ),
        AdvertisingPackage(
            id = "pkg_gold",
            nameArabic = "الباقة الذهبية",
            priceEgp = 50000,
            formattedPrice = "50,000 جنيه مصري",
            durationLabel = DEFAULT_DURATION_LABEL,
            tierLabel = "ذهبية"
        )
    )

    fun findById(id: String): AdvertisingPackage? = list.firstOrNull { it.id == id }
}

@IgnoreExtraProperties
data class AdvertisingRequest(
    @DocumentId val id: String = "",
    val applicantName: String = "",
    val phone: String = "",
    val contactMethod: String = "اتصال هاتفي",
    val contactViaPhone: Boolean = true,
    val contactViaWhatsApp: Boolean = false,
    val adDetails: String = "",
    val campaignTitle: String = "",
    val entityName: String = "",
    val targetAudience: String = "",
    val platformChannel: String = "",
    val packageId: String = "",
    val packageName: String = "",
    val packagePriceEgp: Int = 0,
    val packageDuration: String = AdvertisingPackages.DEFAULT_DURATION_LABEL,
    val durationText: String = AdvertisingPackages.DEFAULT_DURATION_LABEL,
    val budgetRange: String = "",
    val notes: String = "",
    val imageAttachmentUri: String = "",
    val imageAttachmentName: String = "",
    val referenceCode: String = "",
    val createdAt: String = "",
    val status: String = "بانتظار دراسة الجدوى",
    val internalNotes: String = "",
    val officialReply: String = "",
    val replyDate: String = "",
    val officerAssigned: String = "",
    val isArchived: Boolean = false,
    val updatedAt: String = ""
) {
    val formattedContactMethods: String
        get() {
            val methods = mutableListOf<String>()
            if (contactViaPhone) methods.add("اتصال هاتفي")
            if (contactViaWhatsApp) methods.add("واتساب")
            return if (methods.isNotEmpty()) methods.joinToString(" + ") else contactMethod.ifBlank { "اتصال هاتفي" }
        }

    val effectivePackageSummary: String
        get() = if (packageName.isNotBlank() && packagePriceEgp > 0) {
            "$packageName — ${String.format("%,d", packagePriceEgp)} جنيه (${packageDuration.ifBlank { durationText }})"
        } else {
            listOf(budgetRange, durationText).filter { it.isNotBlank() }.joinToString(" • ")
        }
}

object ArticleSubmissionTypes {
    val list: List<String> = listOf(
        "مقال رأي",
        "مقال سياسي",
        "مقال اجتماعي",
        "مقال بحثي",
        "مقال طبي",
        "مقال تعليمي"
    )
}

@IgnoreExtraProperties
data class ArticleSubmission(
    @DocumentId val id: String = "",
    val authorName: String = "",
    val authorBio: String = "",
    val phone: String = "",
    val title: String = "",
    val articleType: String = "",
    val field: String = "",
    val articleBody: String = "",
    val imageAttachmentUri: String = "",
    val imageAttachmentName: String = "",
    val referenceCode: String = "",
    val createdAt: String = "",
    val status: String = "تحت التدقيق التحريري",
    val internalNotes: String = "",
    val officialReply: String = "",
    val replyDate: String = "",
    val officerAssigned: String = "",
    val isArchived: Boolean = false,
    val updatedAt: String = ""
) {
    val effectiveArticleType: String
        get() = articleType.ifBlank { this.field }
}

@IgnoreExtraProperties
data class NewsPublishingRequest(
    @DocumentId val id: String = "",
    val referenceCode: String = "",
    val submitterName: String = "",
    val entityName: String = "",
    val phone: String = "",
    val email: String = "",
    val articleTitle: String = "",
    val articleContent: String = "",
    val sourceOrReference: String = "",
    val attachmentUrl: String = "",
    val featuredImageUrl: String = "",
    val featuredImageName: String = "",
    val dateSubmitted: String = "",
    val status: String = "قيد المراجعة التحريرية", // قيد المراجعة التحريرية, معتمد للنشر, مرفوض, منشور
    val reviewerNotes: String = "",
    val assignedEditor: String = "",
    val priority: String = "عادي",
    val isArchived: Boolean = false,
    val updatedAt: String = ""
) {
    val effectiveFeaturedImageUrl: String
        get() = featuredImageUrl.trim().ifBlank { attachmentUrl.trim() }
            .takeIf { it.startsWith("https://") || it.startsWith("http://") }
            .orEmpty()
}

@IgnoreExtraProperties
data class CourseItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val instructor: String = "المستشار د. محمد صالح حنفي",
    val hours: Int = 0,
    val sessionsCount: Int = 0,
    val level: String = "متقدم",
    val description: String = "",
    val syllabus: List<String> = emptyList(),
    val enrollmentStatus: String = "متاح للتسجيل", // "متاح للتسجيل", "اكتمل العدد", "مؤجل", "مؤرشف", "مخفي"
    val fees: Double = 0.0,
    val currency: String = "EGP",
    val startDate: String = "",
    val endDate: String = "",
    val category: String = "تدريب إداري وإعلامي",
    val imageUrl: String = "",
    val extraImages: List<String> = emptyList(),
    val enrollmentConditions: String = "",
    val certificateType: String = "شهادة معتمدة من مركز القيادة والتواصل",
    val sortOrder: Int = 0,
    val isVisible: Boolean = true,
    val isArchived: Boolean = false,
    val isRegistrationOpen: Boolean = true,
    val updatedAt: String = ""
)

@IgnoreExtraProperties
data class CourseEnrollment(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val traineeName: String = "",
    val phone: String = "",
    val email: String = "",
    val qualification: String = "",
    val notes: String = "",
    val referenceCode: String = "",
    val createdAt: String = "",
    val status: String = "مسجل (بانتظار التأكيد المالي/الإداري)",
    val paymentStatus: String = "معلق", // معلق, مسدد بالكامل, إعفاء رسمي
    val attendanceStatus: String = "مسجل", // مسجل, منتظم, غياب, أكمل المتطلبات
    val certificateIssued: Boolean = false,
    val certificateDate: String = "",
    val certificateCode: String = "",
    val internalNotes: String = "",
    val officialReply: String = "",
    val replyDate: String = "",
    val officerAssigned: String = "",
    val isArchived: Boolean = false,
    val updatedAt: String = ""
)

@IgnoreExtraProperties
data class ComplaintAttachment(
    val fileName: String = "",
    val mimeType: String = "",
    val sizeBytes: Long = 0L,
    val downloadUrl: String = "",
    val uploadedAt: String = ""
) {
    val isImage: Boolean
        get() = mimeType.startsWith("image/", ignoreCase = true)
}

@IgnoreExtraProperties
data class CitizenComplaint(
    @DocumentId val id: String = "",
    val citizenName: String = "",
    val contactPhone: String = "",
    val governorate: String = "",
    val subject: String = "",
    val details: String = "",
    val isUrgent: Boolean = false,
    val referenceCode: String = "",
    val createdAt: String = "",
    val status: String = "مسجلة محلياً (قيد التحقق)",
    val internalNotes: String = "",
    val officialReply: String = "",
    val replyDate: String = "",
    val officerAssigned: String = "",
    val attachmentUrl: String = "",
    val attachments: List<ComplaintAttachment> = emptyList(),
    val isArchived: Boolean = false,
    val updatedAt: String = ""
) {
    val effectiveAttachments: List<ComplaintAttachment>
        get() = attachments.filter { it.downloadUrl.isNotBlank() }.ifEmpty {
            if (attachmentUrl.startsWith("https://") || attachmentUrl.startsWith("http://")) {
                listOf(ComplaintAttachment(fileName = "مرفق الشكوى", downloadUrl = attachmentUrl))
            } else {
                emptyList()
            }
        }
}

@IgnoreExtraProperties
data class OfficeTask(
    @DocumentId val id: String = "",
    val title: String = "",
    val assignee: String = "",
    val deadline: String = "",
    val priority: String = "متوسط", // قصوى, عاجل, متوسط, عادي
    val isCompleted: Boolean = false,
    val department: String = "",
    val status: String = "قيد التنفيذ", // جديدة, قيد التنفيذ, متوقفة, مكتملة, متأخرة
    val isToday: Boolean = false,
    val isUrgent: Boolean = false,
    val notes: String = "",
    val updatedAt: String = ""
)

@IgnoreExtraProperties
data class AppointmentItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val guestName: String = "",
    val organization: String = "",
    val date: String = "",
    val time: String = "",
    val location: String = "",
    val status: String = "مؤكد"
)

@IgnoreExtraProperties
data class DecisionItem(
    @DocumentId val id: String = "",
    val decisionNumber: String = "",
    val title: String = "",
    val date: String = "",
    val issuedBy: String = "المستشار د. محمد صالح حنفي",
    val summary: String = "",
    val text: String = "",
    val category: String = "",
    val assignedTo: String = "",
    val deadline: String = "",
    val documentUrl: String = "",
    val status: String = "معلق", // معلق, قيد التنفيذ, منجز, مؤرشف
    val isArchived: Boolean = false,
    val updatedAt: String = ""
)

@IgnoreExtraProperties
data class ProjectItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val objectives: String = "",
    val manager: String = "",
    val participatingEntities: String = "",
    val startDate: String = "",
    val deadline: String = "",
    val priority: String = "عالية", // قصوى, عالية, متوسطة
    val status: String = "قيد التنفيذ", // جديدة, قيد التنفيذ, متوقفة, مكتملة, متأخرة
    val completionPercentage: Int = 0,
    val notes: String = "",
    val stages: List<String> = emptyList(),
    val attachments: List<String> = emptyList(),
    val subtasksCount: Int = 0,
    val completedSubtasksCount: Int = 0,
    val isArchived: Boolean = false,
    val updatedAt: String = ""
)

@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val transactionType: String = "إيراد", // إيراد, مصروف, مستحقات معلقة
    val serviceType: String = "", // استشارة, إعلان, دورة تدريبية, أخرى
    val amount: Double = 0.0,
    val currency: String = "EGP",
    val date: String = "",
    val paymentMethod: String = "إنستاباي (InstaPay)", // إنستاباي, محفظة إلكترونية, تحويل بنكي, نقدي
    val referenceNumber: String = "",
    val payerOrBeneficiary: String = "",
    val receiptImageUrl: String = "",
    val category: String = "عام",
    val status: String = "قيد المراجعة", // قيد المراجعة, معتمد, مرفوض
    val reviewerName: String = "",
    val notes: String = "",
    val isArchived: Boolean = false,
    val updatedAt: String = ""
)

@IgnoreExtraProperties
data class InitiativeItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val objectives: String = "",
    val status: String = "نشطة ومستمرة",
    val beneficiariesCount: String = "",
    val imageUrl: String = ""
)

@IgnoreExtraProperties
data class InitiativeRegistration(
    @DocumentId val id: String = "",
    val referenceCode: String = "",
    val initiativeId: String = "",
    val initiativeName: String = "",
    val applicantName: String = "",
    val phone: String = "",
    val nationalIdOrCity: String = "",
    val contributionType: String = "مشاركة تطوعية",
    val notes: String = "",
    val submittedAt: String = "",
    val status: String = "قيد المراجعة",
    val internalNotes: String = ""
)

@IgnoreExtraProperties
data class ClientRecord(
    @DocumentId val id: String = "",
    val clientName: String = "",
    val serviceType: String = "",
    val quotationRef: String = "",
    val quotationAmount: String = "",
    val approvalStatus: String = "قيد الدراسة",
    val paymentRef: String = "",
    val paymentStatus: String = "معلق",
    val deliveryStatus: String = "جاري العمل"
)

@IgnoreExtraProperties
data class InternalMessage(
    @DocumentId val id: String = "",
    val senderName: String = "",
    val senderRole: String = "",
    val subject: String = "",
    val snippet: String = "",
    val timestamp: String = "",
    val isUnread: Boolean = false
)

@IgnoreExtraProperties
object OfficialDepartments {
    const val EXECUTIVE_OFFICE = "المكتب التنفيذي والسكرتارية"
    const val MEDIA_CONSULTING = "الاستشارات الإعلامية"
    const val ADVERTISING_SPONSORSHIP = "الإعلانات والرعايات"
    const val TRAINING_COURSES = "التدريب والدورات"
    const val CITIZEN_COMPLAINTS = "شكاوى واستغاثات المواطنين"
    const val NEWS_PUBLISHING = "طلب نشر أخبار على شبكة أخبار مصر الآن ENN"

    // Backward-compatibility aliases for legacy matching
    const val LEGACY_CITIZEN_COMPLAINTS = "شكاوى ومظالم المواطنين"
    const val LEGACY_NEWS_PUBLISHING = "النشر الإخباري بشبكة أخبار مصر الآن ENN"

    val list = listOf(
        EXECUTIVE_OFFICE,
        MEDIA_CONSULTING,
        ADVERTISING_SPONSORSHIP,
        TRAINING_COURSES,
        CITIZEN_COMPLAINTS,
        NEWS_PUBLISHING
    )

    fun matches(deptName: String?, targetDept: String): Boolean {
        if (deptName.isNullOrBlank()) return false
        val d = deptName.trim()
        val t = targetDept.trim()
        if (d.equals(t, ignoreCase = true)) return true
        if (t == CITIZEN_COMPLAINTS && (d == LEGACY_CITIZEN_COMPLAINTS || d.contains("شكاوى") || d.contains("استغاثات"))) return true
        if (t == NEWS_PUBLISHING && (d == LEGACY_NEWS_PUBLISHING || d.contains("نشر") || d.contains("ENN"))) return true
        return false
    }
}

object OfficialRoles {
    const val OWNER = "OWNER"
    const val SECRETARY = "SECRETARY"
    const val DEPARTMENT_MANAGER = "DEPARTMENT_MANAGER"
    const val EDITORIAL_MANAGER = "EDITORIAL_MANAGER"
    const val EDITOR = "EDITOR"

    val list = listOf(
        OWNER to "المالك المعتمد (تحكم شامل)",
        SECRETARY to "سكرتير تنفيذي (إدارة المكتب والمهام)",
        DEPARTMENT_MANAGER to "مدير قسم (إشراف ومتابعة القسم)",
        EDITORIAL_MANAGER to "مدير التحرير (إدارة ونشر الأخبار)",
        EDITOR to "محرر وموظف معتمد (تنفيذ المهام الميدانية)"
    )
}

@IgnoreExtraProperties
data class DailyNote(
    @DocumentId val id: String = "",
    val title: String = "",
    val content: String = "",
    val privacyLevel: String = "OWNER_ONLY", // "OWNER_ONLY", "DEPARTMENT", "EMPLOYEE"
    val department: String = OfficialDepartments.EXECUTIVE_OFFICE,
    val assignedToUid: String = "",
    val assignedToName: String = "",
    val createdByUid: String = "",
    val createdByName: String = "",
    val createdAt: String = "",
    val priority: String = "متوسط", // "عاجل", "متوسط", "عادي"
    val isCompleted: Boolean = false,
    val isPinned: Boolean = false,
    val updatedAt: String = "",
    val category: String = "عام",
    val reminderDate: String = "",
    val reminderTime: String = "",
    val hasReminder: Boolean = false
) {
    val privacyLevelArabic: String
        get() = when (privacyLevel) {
            "OWNER_ONLY" -> "خاص بالمالك فقط (سري للغاية)"
            "DEPARTMENT" -> "مشترك للقسم ($department)"
            "EMPLOYEE" -> "محدد للموظف ($assignedToName)"
            else -> "خاص بالمالك فقط"
        }
}

@IgnoreExtraProperties
data class JobTitleItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val defaultRole: String = "EDITOR", // OWNER, SECRETARY, DEPARTMENT_MANAGER, EDITORIAL_MANAGER, EDITOR
    val allowedDepartments: List<String> = emptyList(),
    val defaultPermissions: List<String> = emptyList(),
    val isActive: Boolean = true,
    val createdAt: String = "",
    val updatedAt: String = ""
)

object DefaultJobTitles {
    val list = listOf(
        JobTitleItem(
            id = "title_owner",
            name = "المستشار العام ورئيس المركز",
            description = "القيادة العليا وإصدار القرارات والاعتماد الشامل",
            defaultRole = "OWNER",
            allowedDepartments = OfficialDepartments.list,
            defaultPermissions = listOf("ALL", "OWNER_ONLY", "MANAGE_STAFF", "MANAGE_TITLES", "MANAGE_DECISIONS"),
            isActive = true
        ),
        JobTitleItem(
            id = "title_secretary_general",
            name = "سكرتير عام المكتب التنفيذي",
            description = "إدارة ديوان المركز وتنسيق المهام والمواعيد والشكاوى",
            defaultRole = "SECRETARY",
            allowedDepartments = listOf(OfficialDepartments.EXECUTIVE_OFFICE, OfficialDepartments.CITIZEN_COMPLAINTS),
            defaultPermissions = listOf("MANAGE_TASKS", "MANAGE_APPOINTMENTS", "MANAGE_COMPLAINTS", "MANAGE_CONSULTATIONS"),
            isActive = true
        ),
        JobTitleItem(
            id = "title_office_manager",
            name = "مدير مكتب القيادة والتواصل",
            description = "متابعة تدفق المعاملات اليومية والمراسلات الرسمية",
            defaultRole = "SECRETARY",
            allowedDepartments = listOf(OfficialDepartments.EXECUTIVE_OFFICE),
            defaultPermissions = listOf("MANAGE_TASKS", "MANAGE_APPOINTMENTS", "MANAGE_INQUIRIES"),
            isActive = true
        ),
        JobTitleItem(
            id = "title_admin_advisor",
            name = "مستشار إداري ومسؤول شكاوى",
            description = "فحص استغاثات المواطنين ودراسة الحالات الإنسانية والإدارية",
            defaultRole = "DEPARTMENT_MANAGER",
            allowedDepartments = listOf(OfficialDepartments.CITIZEN_COMPLAINTS),
            defaultPermissions = listOf("MANAGE_COMPLAINTS"),
            isActive = true
        ),
        JobTitleItem(
            id = "title_editorial_director",
            name = "مدير التحرير والنشر الإخباري",
            description = "إدارة التغطيات الصحفية وتدقيق المقالات والنشر عبر شبكة ENN",
            defaultRole = "EDITORIAL_MANAGER",
            allowedDepartments = listOf(OfficialDepartments.NEWS_PUBLISHING),
            defaultPermissions = listOf("MANAGE_NEWS", "MANAGE_ARTICLES"),
            isActive = true
        ),
        JobTitleItem(
            id = "title_media_editor",
            name = "محرر صحفي ومسؤول محتوى",
            description = "صياغة الأخبار والبيانات الصحفية وإعداد المسودات",
            defaultRole = "EDITOR",
            allowedDepartments = listOf(OfficialDepartments.NEWS_PUBLISHING),
            defaultPermissions = listOf("DRAFT_NEWS"),
            isActive = true
        ),
        JobTitleItem(
            id = "title_training_coordinator",
            name = "منسق التدريب والدورات",
            description = "إدارة البرامج التدريبية وحجوزات المشتركين وتأكيد الحضور",
            defaultRole = "DEPARTMENT_MANAGER",
            allowedDepartments = listOf(OfficialDepartments.TRAINING_COURSES),
            defaultPermissions = listOf("MANAGE_COURSES", "MANAGE_ENROLLMENTS"),
            isActive = true
        ),
        JobTitleItem(
            id = "title_consulting_manager",
            name = "مسؤول الاستشارات والإعلانات",
            description = "استقبال طلبات الاستشارات الإعلامية وعروض الرعاية والترويج",
            defaultRole = "DEPARTMENT_MANAGER",
            allowedDepartments = listOf(OfficialDepartments.MEDIA_CONSULTING, OfficialDepartments.ADVERTISING_SPONSORSHIP),
            defaultPermissions = listOf("MANAGE_CONSULTATIONS", "MANAGE_ADVERTISING"),
            isActive = true
        )
    )
}

@IgnoreExtraProperties
data class StaffRole(
    @DocumentId val id: String = "",
    val role: String = "EDITOR", // OWNER, SECRETARY, DEPARTMENT_MANAGER, EDITORIAL_MANAGER, EDITOR, WRITER, CONTRIBUTOR, مالك
    val title: String = "",
    val jobTitleId: String = "",
    val holderName: String = "",
    val department: String = "",
    val assignedDepartments: List<String> = emptyList(),
    val permissions: List<String> = emptyList(),
    val accessScope: String = "",
    val email: String = "",
    val totpSecret: String = "",
    val isTotpEnrolled: Boolean = false,
    val isActive: Boolean = true,
    val isCloudSynced: Boolean = false,
    val status: String = "ACTIVE", // "ACTIVE", "PENDING_ACTIVATION", "SUSPENDED", "ARCHIVED"
    val invitedAt: String = "",
    val activatedAt: String = "",
    val linkedUid: String = "",
    val isArchived: Boolean = false
) {
    val displayName: String
        get() = holderName.ifBlank { title.ifBlank { email } }

    /**
     * Checks if the role represents an active Owner.
     * Strictly accepts both "OWNER" (case-insensitive) and the Arabic value "مالك",
     * after trimming whitespace, and strictly requires isActive == true.
     */
    val isOwner: Boolean
        get() {
            if (!isActive) return false
            val normalized = role.trim()
            return normalized.equals("OWNER", ignoreCase = true) || normalized == "مالك"
        }

    val isSecretary: Boolean
        get() {
            if (!isActive) return false
            val normalized = role.trim()
            return isOwner || normalized.equals("SECRETARY", ignoreCase = true) || normalized == "سكرتير" || normalized.contains("سكرتار")
        }

    val isDepartmentManager: Boolean
        get() {
            if (!isActive) return false
            val normalized = role.trim()
            return isOwner || isSecretary || normalized.equals("DEPARTMENT_MANAGER", ignoreCase = true) || normalized == "مدير قسم"
        }

    val isEditorialManager: Boolean
        get() {
            if (!isActive) return false
            val normalized = role.trim()
            return isOwner || normalized.equals("EDITORIAL_MANAGER", ignoreCase = true) || normalized == "مدير التحرير"
        }

    val isEditor: Boolean
        get() {
            if (!isActive) return false
            val normalized = role.trim()
            return isEditorialManager || normalized.equals("EDITOR", ignoreCase = true) || normalized == "محرر"
        }

    val isWriter: Boolean
        get() {
            if (!isActive) return false
            val normalized = role.trim()
            return isEditor || normalized.equals("WRITER", ignoreCase = true) || normalized == "كاتب"
        }

    val isContributor: Boolean
        get() {
            if (!isActive) return false
            val normalized = role.trim()
            return isWriter || normalized.equals("CONTRIBUTOR", ignoreCase = true) || normalized == "مشارك"
        }

    val displayRoleArabic: String
        get() {
            val normalized = role.trim()
            return when {
                isOwner -> "المالك المعتمد (OWNER / مالك)"
                normalized.equals("SECRETARY", ignoreCase = true) || normalized == "سكرتير" -> "سكرتير تنفيذي"
                normalized.equals("DEPARTMENT_MANAGER", ignoreCase = true) || normalized == "مدير قسم" -> "مدير قسم معتمد"
                normalized.equals("EDITORIAL_MANAGER", ignoreCase = true) || normalized == "مدير التحرير" -> "مدير التحرير"
                normalized.equals("EDITOR", ignoreCase = true) || normalized == "محرر" -> "محرر معتمد"
                normalized.equals("WRITER", ignoreCase = true) || normalized == "كاتب" -> "كاتب ومؤلف"
                normalized.equals("CONTRIBUTOR", ignoreCase = true) || normalized == "مشارك" -> "مشارك تنفيذي"
                else -> role
            }
        }

    val isPendingActivation: Boolean
        get() = status == "PENDING_ACTIVATION"

    val isSuspended: Boolean
        get() = status == "SUSPENDED" || !isActive

    val allAssignedDepartments: List<String>
        get() = (listOf(department) + assignedDepartments).filter { it.isNotBlank() }.distinct()

    fun canAccessDepartment(dept: String): Boolean {
        if (!isActive) return false
        if (isOwner || isSecretary) return true
        return allAssignedDepartments.any { OfficialDepartments.matches(it, dept) }
    }

    fun hasPermission(permissionKey: String): Boolean {
        if (!isActive) return false
        if (isOwner) return true
        if (isSecretary && permissionKey != "OWNER_ONLY") return true
        return permissions.contains(permissionKey)
    }
}

@IgnoreExtraProperties
data class GeneralInquiry(
    @DocumentId val id: String = "",
    val senderName: String = "",
    val phone: String = "",
    val email: String = "",
    val category: String = "استفسار عام",
    val subject: String = "",
    val message: String = "",
    val referenceCode: String = "",
    val createdAt: String = "",
    val status: String = "مسجلة وقيد المراجعة",
    val isArchived: Boolean = false,
    val isDeleted: Boolean = false
)

@IgnoreExtraProperties
data class BannedUser(
    @DocumentId val id: String = "",
    val targetIdentifier: String = "",
    val targetType: String = "AUTHENTICATED_UID", // "AUTHENTICATED_UID" or "PUBLIC_IDENTIFIER"
    val targetName: String = "",
    val reason: String = "",
    val scope: String = "ALL_SERVICES", // "ALL_SERVICES", "CONSULTATIONS", "COMPLAINTS"
    val isPermanent: Boolean = true,
    val bannedUntil: String = "دائم",
    val bannedByUid: String = "",
    val createdAt: String = "",
    val isActive: Boolean = true,
    val unbanReason: String = "",
    val unbannedAt: String = ""
)

@IgnoreExtraProperties
data class AuditLogEntry(
    @DocumentId val id: String = "",
    val actionType: String = "",
    val timestamp: String = "",
    val executorUid: String = "",
    val executorRole: String = "",
    val targetCollection: String = "",
    val targetId: String = "",
    val reason: String = "",
    val resultStatus: String = "SUCCESS"
)

data class TrackedRequestResult(
    val referenceCode: String,
    val category: String,
    val titleOrSubject: String,
    val clientOrAuthorName: String,
    val status: String,
    val submissionDate: String,
    val nextStep: String,
    val isFound: Boolean = true
)

@IgnoreExtraProperties
data class ContactChannel(
    @DocumentId val id: String = "",
    val channelType: String = "PHONE", // "PHONE", "EMAIL", "WEBSITE", "SOCIAL_FACEBOOK", "SOCIAL_TWITTER", "SOCIAL_INSTAGRAM", "SOCIAL_LINKEDIN", "SOCIAL_YOUTUBE", "SOCIAL_TIKTOK", "OTHER"
    val sectionCategory: String = "OFFICIAL", // "OFFICIAL", "PERSONAL", "ENN"
    val title: String = "",
    val value: String = "",
    val extraValue: String = "",
    val badgeText: String = "",
    val displayOrder: Int = 0,
    val isVisible: Boolean = true,
    val notes: String = "",
    val updatedAt: String = "",
    val whatsappUrl: String = "" // Approved WhatsApp messaging link (e.g. wa.me/message/... or wa.me/qr/...)
) {
    val isValid: Boolean
        get() = when (channelType) {
            "PHONE" -> value.isNotBlank() && value.length >= 8
            "EMAIL" -> value.contains("@") && value.contains(".")
            "WEBSITE", "SOCIAL_FACEBOOK", "SOCIAL_TWITTER", "SOCIAL_INSTAGRAM", "SOCIAL_LINKEDIN", "SOCIAL_YOUTUBE", "SOCIAL_TIKTOK" ->
                value.startsWith("http://") || value.startsWith("https://")
            else -> value.isNotBlank()
        }

    val resolvedWhatsAppUrl: String
        get() {
            if (whatsappUrl.isNotBlank()) return whatsappUrl
            val clean = if (extraValue.isNotBlank()) extraValue else value.filter { it.isDigit() }
            return if (clean.isNotBlank()) "https://wa.me/$clean" else ""
        }

    val typeDisplayNameArabic: String
        get() = when (channelType) {
            "PHONE" -> "رقم هاتف / واتساب"
            "EMAIL" -> "بريد إلكتروني"
            "WEBSITE" -> "موقع إلكتروني"
            "SOCIAL_FACEBOOK" -> "فيسبوك (Facebook)"
            "SOCIAL_TWITTER" -> "منصة إكس (X)"
            "SOCIAL_INSTAGRAM" -> "إنستغرام (Instagram)"
            "SOCIAL_LINKEDIN" -> "لينكد إن (LinkedIn)"
            "SOCIAL_YOUTUBE" -> "يوتيوب (YouTube)"
            "SOCIAL_TIKTOK" -> "تيك توك (TikTok)"
            else -> "وسيلة أخرى"
        }

    val sectionCategoryArabic: String
        get() = when (sectionCategory) {
            "ENN" -> "صفحات ومواقع شبكة أخبار مصر الآن ENN"
            "PERSONAL_SOCIAL" -> "الحسابات الرسمية الشخصية للمستشار د. محمد صالح حنفي"
            else -> "القنوات المؤسسية الرسمية المعتمدة"
        }

    /**
     * Strict public privacy guard for institutional ENN network channels.
     * Blocks all personal phone numbers, personal email addresses, and legacy personal records.
     */
    fun isApprovedPublicChannel(): Boolean {
        val cat = sectionCategory.trim().uppercase()
        val type = channelType.trim().uppercase()
        val combined = "$id $value $extraValue $whatsappUrl $title".lowercase()
        val containsBlockedPersonalInfo =
            combined.contains("1554309222") ||
            combined.contains("1274488080") ||
            combined.contains("mohamed4saleh9@gmail.com") ||
            combined.contains("elmostachar-mohamedsaleh") ||
            combined.contains("elmostashar-mohamedsaleh") ||
            combined.contains("dr.mohamed.saleh") ||
            combined.contains("saleh_hanafy") ||
            combined.contains("mohammed.saleh.hanafy") ||
            cat == "PERSONAL" ||
            cat == "PERSONAL_SOCIAL" ||
            type == "PHONE" ||
            type == "EMAIL"
        return !containsBlockedPersonalInfo && cat == "ENN"
    }

    /**
     * Strict guard for the 6 owner-approved personal official social media accounts.
     * Strictly permits HTTPS social profile links only and blocks ALL phone numbers, WhatsApp, and email addresses.
     */
    fun isApprovedPersonalSocialChannel(): Boolean {
        val cat = sectionCategory.trim().uppercase()
        val type = channelType.trim().uppercase()
        val combined = "$id $value $extraValue $whatsappUrl $title".lowercase()
        val allowedSocialTypes = setOf(
            "SOCIAL_FACEBOOK",
            "SOCIAL_TIKTOK",
            "SOCIAL_YOUTUBE",
            "SOCIAL_INSTAGRAM",
            "SOCIAL_LINKEDIN",
            "SOCIAL_TWITTER"
        )
        val containsBlockedPrivateContact =
            type == "PHONE" ||
            type == "EMAIL" ||
            combined.contains("1554309222") ||
            combined.contains("1274488080") ||
            combined.contains("mohamed4saleh9@gmail.com") ||
            combined.contains("mailto:") ||
            combined.contains("tel:") ||
            combined.contains("wa.me/")
        return cat == "PERSONAL_SOCIAL" &&
            type in allowedSocialTypes &&
            value.trim().startsWith("https://") &&
            !containsBlockedPrivateContact
    }
}

object DefaultContactData {
    // Strictly official institutional ENN media network channels only (all personal numbers/emails removed)
    val approvedContactChannels = listOf(
        ContactChannel(
            id = "enn_website",
            channelType = "WEBSITE",
            sectionCategory = "ENN",
            title = "الموقع الرسمي لشبكة أخبار مصر الآن (ENN)",
            value = "https://egyptnownews.com/",
            extraValue = "",
            badgeText = "المنصة الإخبارية",
            displayOrder = 1,
            isVisible = true,
            notes = "الموقع الإخباري المعتمد"
        ),
        ContactChannel(
            id = "enn_facebook",
            channelType = "SOCIAL_FACEBOOK",
            sectionCategory = "ENN",
            title = "صفحة شبكة أخبار مصر الآن (Facebook)",
            value = "https://www.facebook.com/egypt.now.news.tv",
            extraValue = "",
            badgeText = "Facebook",
            displayOrder = 2,
            isVisible = true,
            notes = "الصفحة الإخبارية الرسمية للشبكة"
        ),
        ContactChannel(
            id = "enn_twitter",
            channelType = "SOCIAL_TWITTER",
            sectionCategory = "ENN",
            title = "حساب شبكة أخبار مصر الآن على منصة إكس (X)",
            value = "https://x.com/egyptnownewscom",
            extraValue = "",
            badgeText = "X",
            displayOrder = 3,
            isVisible = true,
            notes = "التغطيات الإخبارية العاجلة"
        ),
        ContactChannel(
            id = "enn_instagram",
            channelType = "SOCIAL_INSTAGRAM",
            sectionCategory = "ENN",
            title = "حساب شبكة أخبار مصر الآن على إنستغرام (Instagram)",
            value = "https://www.instagram.com/egyptnownews/",
            extraValue = "",
            badgeText = "Instagram",
            displayOrder = 4,
            isVisible = true,
            notes = "التقارير والتغطيات المصورة"
        ),
        ContactChannel(
            id = "enn_linkedin",
            channelType = "SOCIAL_LINKEDIN",
            sectionCategory = "ENN",
            title = "صفحة شبكة أخبار مصر الآن على لينكد إن (LinkedIn)",
            value = "https://www.linkedin.com/in/ACoAABszJRIBWKXnP8NKmzgbM4AqqBRxJCqOzRc/",
            extraValue = "",
            badgeText = "LinkedIn",
            displayOrder = 5,
            isVisible = true,
            notes = "الملف المؤسسي لشبكة أخبار مصر الآن"
        )
    )

    // The 6 approved personal official social media accounts of Counselor Dr. Mohamed Saleh Hanafy
    // Separated cleanly from ENN & entity pages; zero personal phone numbers or personal email exposed
    val approvedPersonalSocialChannels = listOf(
        ContactChannel(
            id = "personal_facebook",
            channelType = "SOCIAL_FACEBOOK",
            sectionCategory = "PERSONAL_SOCIAL",
            title = "الصفحة الرسمية على فيسبوك (Facebook)",
            value = "https://www.facebook.com/share/18yFSjGvjK/",
            badgeText = "فيسبوك",
            displayOrder = 1,
            isVisible = true,
            notes = "الحساب الرسمي المعتمد للمستشار د. محمد صالح حنفي"
        ),
        ContactChannel(
            id = "personal_tiktok",
            channelType = "SOCIAL_TIKTOK",
            sectionCategory = "PERSONAL_SOCIAL",
            title = "الحساب الرسمي على تيك توك (TikTok)",
            value = "https://www.tiktok.com/@dr.mohamed.saleh.eg?_r=1&_t=ZS-9BgSX5eeAjQ",
            badgeText = "تيك توك",
            displayOrder = 2,
            isVisible = true,
            notes = "المقاطع التوعوية والرسائل المرئية الرسمية"
        ),
        ContactChannel(
            id = "personal_youtube",
            channelType = "SOCIAL_YOUTUBE",
            sectionCategory = "PERSONAL_SOCIAL",
            title = "القناة الرسمية على يوتيوب (YouTube)",
            value = "https://youtube.com/@mohammed.saleh.hanafy?si=bRTQdTU8LxyBu3e8",
            badgeText = "يوتيوب",
            displayOrder = 3,
            isVisible = true,
            notes = "اللقاءات التلفزيونية والندوات والتسجيلات الرسمية"
        ),
        ContactChannel(
            id = "personal_instagram",
            channelType = "SOCIAL_INSTAGRAM",
            sectionCategory = "PERSONAL_SOCIAL",
            title = "الحساب الرسمي على إنستغرام (Instagram)",
            value = "https://www.instagram.com/dr.mohamed.saleh.eg?jplx=MWx4anEzYjFsMTFseQ==",
            badgeText = "إنستغرام",
            displayOrder = 4,
            isVisible = true,
            notes = "الصور والفعاليات والتغطيات الرسمية"
        ),
        ContactChannel(
            id = "personal_linkedin",
            channelType = "SOCIAL_LINKEDIN",
            sectionCategory = "PERSONAL_SOCIAL",
            title = "الملف المهني الرسمي على لينكد إن (LinkedIn)",
            value = "https://www.linkedin.com/in/المستشار-الدكتور-محمد-صالح-حنفى-6ab473446?utm_source=share_via&utm_content=profile&utm_medium=member_android",
            badgeText = "لينكد إن",
            displayOrder = 5,
            isVisible = true,
            notes = "المسيرة القيادية والاستشارية والخبرات المؤسسية"
        ),
        ContactChannel(
            id = "personal_x",
            channelType = "SOCIAL_TWITTER",
            sectionCategory = "PERSONAL_SOCIAL",
            title = "الحساب الرسمي على منصة إكس (X)",
            value = "https://x.com/saleh_hanafy777",
            badgeText = "منصة X",
            displayOrder = 6,
            isVisible = true,
            notes = "التصريحات والمواقف والبيانات العاجلة"
        )
    )
}

@IgnoreExtraProperties
data class BiographySubSection(
    val id: String = "",
    val title: String = "",
    val content: String = "",
    val isVisible: Boolean = true,
    val sortOrder: Int = 0
)

@IgnoreExtraProperties
data class CounselorBiography(
    @DocumentId val id: String = "official_biography",
    val fullTitle: String = "المستشار الدكتور محمد صالح حنفي",
    val officialRole: String = "مستشار إعلامي وإداري وخبير في إدارة الأزمات والاتصال الاستراتيجي.. رئيس شبكة أخبار مصر الآن (ENN) وإذاعة راديو مصر الآن (RNN)",
    val briefBio: String = "شخصية إعلامية واستشارية ومؤسسية مصرية.. حاصل على ماجستير إدارة الأعمال MBA، وماجستير الإعلام الرقمي الحديث والمعاصر، والدكتوراه الفخرية في الإعلام باعتماد الأمم المتحدة.. ويعمل مستشاراً إعلامياً وإدارياً وخبيراً في إدارة الأزمات والاتصال الاستراتيجي.\n\nيمتلك خبرات متنوعة في الإعلام وإدارة المؤسسات والتخطيط الاستراتيجي والاتصال المؤسسي.. وأسهم في تأسيس وإدارة عدد من الكيانات والمشروعات الإعلامية والمجتمعية.\n\nيرأس شبكة أخبار مصر الآن (ENN) وإذاعة راديو مصر الآن (RNN).. ويعمل على تطوير مشروعات إعلامية ومؤسسية تستهدف دعم الوعي المجتمعي وتمكين الشباب وتعزيز المشاركة الإيجابية وخدمة المواطنين.\n\nكما يمتد نشاطه إلى إعداد وتأهيل وتدريب الكوادر الصحفية والإعلامية.. من خلال البرامج والدورات المتخصصة التي تستهدف بناء المهارات المهنية وربط المعرفة النظرية بالتطبيق العملي.",
    val photoUrl: String = "",
    val isPhotoVisible: Boolean = true,
    val academicDegrees: List<String> = listOf(
        "ماجستير إدارة الأعمال MBA.",
        "ماجستير الإعلام الرقمي الحديث والمعاصر.",
        "الدكتوراه الفخرية في الإعلام باعتماد الأمم المتحدة."
    ),
    val isDegreesVisible: Boolean = true,
    val officialAppointments: List<String> = listOf(
        "رئيس شبكة أخبار مصر الآن (ENN).",
        "رئيس إذاعة راديو مصر الآن (RNN).",
        "مستشار شؤون الإعلام الأسبق لحملة دعم الرئيس عبد الفتاح السيسي خلال الانتخابات الرئاسية عام 2018.",
        "مستشار إعلامي وإداري لعدد من المؤسسات والقنوات الفضائية والصحف والمواقع الإخبارية.",
        "أستاذ ومحاضر مادة الإعلام بالجامعات المصرية.",
        "رئيس حزب القيادات المصرية تحت التأسيس.",
        "رئيس ائتلاف قادة المستقبل 2030 – قائمة مستقبل مصر.",
        "رئيس الحملة الوطنية لمكافحة الفساد الإداري والمالي بمصر.",
        "صاحب فكرة تأسيس الاتحاد المصري الدولي لمكافحة التطرف والإرهاب عام 2017.. وتولى تأسيسه ورئاسته سابقاً.",
        "منسق عام لجنة الإعلام بالنقابة العامة للعاملين بقطاعات الثقافة على مستوى الجمهورية.. سابقاً."
    ),
    val isAppointmentsVisible: Boolean = true,
    val strategicPillars: List<String> = listOf(
        "التخطيط الإعلامي والاتصال الاستراتيجي",
        "إدارة الأزمات وبناء الصورة الذهنية",
        "تأسيس وتطوير المنصات الإعلامية",
        "الإعلام الرقمي والتسويق الحديث"
    ),
    val isPillarsVisible: Boolean = true,
    val officialMotto: String = "إعلام مسؤول.. قيادة واعية.. وعمل مؤسسي يصنع أثراً.",
    val isMottoVisible: Boolean = true,
    val personalStatement: String = "أؤمن أن قيمة الإنسان لا تقاس بما يحمله من ألقاب أو مناصب.. وإنما بما يتركه من أثر طيب في حياة الآخرين.\n\nومن هذا المنطلق.. أرى أن الإعلام مسؤولية قبل أن يكون مهنة.. وأن القيادة تكليف قبل أن تكون مكانة.. وأن خدمة الناس ليست شعاراً يرفع عند الحاجة.. بل التزام يتجدد بالعمل والمواقف.\n\nلقد اخترت أن يكون العمل الإعلامي والمجتمعي مساحة للمشاركة والبناء.. وأن تتحول الأفكار إلى مشروعات قابلة للتنفيذ.. وأن يجد المواطن من يستمع إليه ويتعامل مع احتياجاته باحترام ومسؤولية.\n\nوأؤمن بأن بناء المؤسسات لا يتحقق بالأفراد وحدهم.. وإنما بالرؤية الواضحة والعمل الجماعي والثقة المتبادلة والإصرار على التطوير.\n\nغايتنا أن يكون لكل جهد معنى.. ولكل مبادرة أثر.. ولكل إنسان فرصة حقيقية ليكون جزءاً من التغيير الإيجابي.",
    val customSections: List<BiographySubSection> = emptyList(),
    val updatedAt: String = ""
)

@IgnoreExtraProperties
data class InstitutionalPillar(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val isVisible: Boolean = true,
    val sortOrder: Int = 0
)

@IgnoreExtraProperties
data class WelcomeMessageContent(
    @DocumentId val id: String = "welcome_message",
    val title: String = "الرؤية المهنية والرسالة المؤسسية",
    val mainBody: String = "ترتكز المنصة الرسمية للمستشار الدكتور محمد صالح حنفي على منهج مؤسسي منضبط يجمع بين الاستشارة الإعلامية والاستراتيجية، وخدمة المواطنين عبر قنوات موثّقة وقابلة للمتابعة، ورعاية المبادرات المجتمعية ذات الأثر الملموس، وتطوير الأداء الاتصالي والإعلامي بمهنية وشفافية.",
    val imageUrl: String = "",
    val isImageVisible: Boolean = true,
    val badgeText: String = "المنهج الأكاديمي والمؤسسي المعتمد",
    val isVisible: Boolean = true,
    val pillars: List<InstitutionalPillar> = listOf(
        InstitutionalPillar("pil_1", "خدمة المواطن والتواصل المؤسسي المنظّم", "استقبال الشكاوى والمقترحات عبر آليات رسمية مرقّمة تضمن وضوح المسار والمتابعة المسؤولة.", true, 1),
        InstitutionalPillar("pil_2", "الاستشارات الإعلامية وإدارة الأزمات", "تقديم رؤى تحليلية واستشارات عملية مدروسة تدعم استقرار المؤسسات وجودة حضورها الإعلامي.", true, 2),
        InstitutionalPillar("pil_3", "المبادرات المجتمعية وبناء القدرات", "إطلاق وتنسيق مبادرات مجتمعية وتدريبية واقعية تسهم في رفع الوعي وتنمية الكفاءات المهنية.", true, 3)
    ),
    val updatedAt: String = ""
)

@IgnoreExtraProperties
data class DepartmentProfile(
    @DocumentId val id: String = "",
    val name: String = "",
    val headerTitle: String = "",
    val summary: String = "",
    val detailedDescription: String = "",
    val objectives: List<String> = emptyList(),
    val supervisorTitle: String = "",
    val supervisorName: String = "",
    val servicesCountText: String = "",
    val officialServices: List<String> = emptyList(),
    val contactPhone: String = "",
    val contactEmail: String = "",
    val imageUrl: String = "",
    val galleryImages: List<String> = emptyList(),
    val externalLinks: List<String> = emptyList(),
    val notes: String = "",
    val displayOrder: Int = 0,
    val isActive: Boolean = true,
    val updatedAt: String = ""
)

@IgnoreExtraProperties
data class BackupSnapshotMetadata(
    @DocumentId val id: String = "",
    val timestamp: String = "",
    val sha256Checksum: String = "",
    val totalCollections: Int = 0,
    val totalRecords: Int = 0,
    val operatorUid: String = "",
    val operatorName: String = "",
    val notes: String = "",
    val collectionCounts: Map<String, Int> = emptyMap()
)

@IgnoreExtraProperties
data class OfficialDocument(
    @DocumentId val id: String = "",
    val title: String = "",
    val referenceCode: String = "",
    val category: String = "خطاب رسمي", // خطاب رسمي، قرار إداري، محضر اجتماع، عقد رسمي، تقرير فني، مذكرة داخلية
    val department: String = "المكتب التنفيذي",
    val privacyScope: String = "ALL", // ALL, OWNER_ONLY, EXECUTIVE_OFFICE, DEPARTMENT
    val fileUrl: String = "",
    val fileType: String = "PDF",
    val dateIssued: String = "",
    val uploaderName: String = "",
    val uploaderUid: String = "",
    val notes: String = "",
    val isArchived: Boolean = false
)

@IgnoreExtraProperties
data class CrmContact(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val organization: String = "",
    val jobTitle: String = "",
    val phone: String = "",
    val email: String = "",
    val category: String = "مواطن متعامل", // صحفي / إعلامي، جهة رسمية، مؤسسة راعية، متدرب، مواطن متعامل، خبير استشاري
    val department: String = "المكتب التنفيذي",
    val notes: String = "",
    val tags: List<String> = emptyList(),
    val lastContactDate: String = "",
    val totalInteractions: Int = 1,
    val isVip: Boolean = false
)

@IgnoreExtraProperties
data class SocialPost(
    @DocumentId val id: String = "",
    val title: String = "",
    val content: String = "",
    val targetPlatforms: List<String> = listOf("Facebook"), // Facebook, Instagram, YouTube, Telegram, WhatsApp, LinkedIn
    val demoType: String = "STATIC_SIGNATURE", // NONE, STATIC_SIGNATURE, FULL_PROMOTIONAL_BANNER
    val imageUrl: String = "",
    val linkUrl: String = "",
    val status: String = "مسودة", // مسودة، معتمد للنشر، مجدول، تم النشر، ملغي
    val scheduledAt: String = "",
    val publishedAt: String = "",
    val authorName: String = "",
    val permalinks: Map<String, String> = emptyMap(),
    val notes: String = ""
)

@IgnoreExtraProperties
data class MediaCalendarEvent(
    @DocumentId val id: String = "",
    val title: String = "",
    val eventType: String = "بيان صحفي", // بيان صحفي، لقاء متلفز، حملة مجتمعية، موعد دورة تدريبية، منشور رسمي
    val eventDate: String = "",
    val eventTime: String = "",
    val officerInCharge: String = "",
    val platformOrVenue: String = "المكتب الإعلامي",
    val notes: String = "",
    val isCompleted: Boolean = false,
    val priority: String = "متوسطة" // قصوى، عاجلة، متوسطة، عادية
)

@IgnoreExtraProperties
data class StaffActivityLog(
    @DocumentId val uid: String = "",
    val email: String = "",
    val holderName: String = "",
    val role: String = "GUEST",
    val department: String = "المكتب التنفيذي",
    val lastActiveAt: String = "",
    val lastLoginAt: String = "",
    val status: String = "نشط", // نشط، نشط مؤخراً، غير نشط، مجمد
    val sessionDurationMinutes: Int = 0,
    val isOnline: Boolean = false,
    val lastAction: String = ""
)

object WisdomCategories {
    val list = listOf(
        "التنمية البشرية",
        "الثقة بالنفس",
        "النجاح والإنجاز",
        "الاتزان النفسي والسلوكي",
        "العلاقات الإنسانية",
        "القيادة وتحمل المسؤولية",
        "الامتنان",
        "الصبر والمثابرة",
        "إدارة الوقت",
        "مواجهة الإحباط",
        "تطوير الذات",
        "العمل والإنتاجية"
    )
}

object WisdomChallengeTypes {
    val list = listOf(
        "التنمية البشرية",
        "الثقة بالنفس",
        "النجاح والإنجاز",
        "الاتزان النفسي والسلوكي",
        "العلاقات الإنسانية",
        "القيادة وتحمل المسؤولية",
        "الامتنان",
        "الصبر والمثابرة",
        "إدارة الوقت",
        "مواجهة الإحباط",
        "تطوير الذات",
        "العمل والإنتاجية"
    )
}

@IgnoreExtraProperties
data class DailyWisdom(
    @DocumentId val id: String = "",
    val text: String = "",                  // 1. الحكمة
    val author: String = "",                // المصدر (اختياري)
    val category: String = "الحكمة الإنسانية",
    val dailyMessage: String = "",          // 2. رسالتك اليوم
    val dailyChallenge: String = "",        // 3. تحدي اليوم العملي
    val motivationalClosing: String = "",   // 4. الخاتمة التحفيزية
    val challengeCategory: String = "",     // محور التحدي العملي
    val scheduledDate: String = "",         // yyyy-MM-dd (optional explicit Cairo date)
    val sequenceOrder: Int = 0,
    val isPublished: Boolean = true,
    val isPinnedToday: Boolean = false,
    val createdAt: String = "",
    val updatedAt: String = "",
    val createdByUid: String = ""
) {
    val effectiveDailyMessage: String
        get() = dailyMessage.trim().ifBlank {
            "توقف لحظة اليوم لتتأمل هذا المعنى في تفاصيل يومك؛ فالتغيير الحقيقي يبدأ عندما تمنح نفسك مساحة للوعي والصدق مع ذاتك وسط ضجيج المسؤوليات."
        }

    val effectiveDailyChallenge: String
        get() = dailyChallenge.trim().ifBlank {
            "اختر خطوة واحدة بسيطة تؤجلها منذ أيام، وخصص لها 15 دقيقة متواصلة اليوم دون تشتيت."
        }

    val effectiveMotivationalClosing: String
        get() = motivationalClosing.trim().ifBlank {
            "ابدأ بالخطوة المتاحة الآن، فالاتساق الهادئ يصنع ما تعجز عنه الوعود المؤجلة."
        }

    val effectiveChallengeCategory: String
        get() = challengeCategory.trim().ifBlank {
            when (category) {
                "التفاؤل" -> "الامتنان والتفكير الإيجابي"
                "النجاح" -> "النجاح وتحقيق الأهداف"
                "القيادة" -> "الانضباط وإدارة الوقت"
                "الأخلاق" -> "الوعي النفسي والاتزان"
                "التعامل مع الآخرين" -> "تحسين العلاقات والتواصل"
                "التطوير الذاتي" -> "التعلم واكتساب المهارات"
                else -> "الثقة بالنفس"
            }
        }
}

@IgnoreExtraProperties
data class WisdomNotificationSettings(
    @DocumentId val id: String = "daily_wisdom_settings",
    val isEnabledGlobal: Boolean = true,
    val notificationHour: Int = 9,
    val notificationMinute: Int = 0,
    val timezoneId: String = "Africa/Cairo",
    val updatedAt: String = "",
    val updatedByUid: String = ""
)

