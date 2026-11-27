package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.model.*
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

open class FirestoreRepository(context: Context) {

    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    }

    open fun observePublishedNews(): Flow<List<NewsArticle>> = flow {
        val query = db.collection("news")
            .whereEqualTo("isDraft", false)

        emitAll(
            query.snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(NewsArticle::class.java)
                    if (list.isEmpty()) SampleDataProvider.sampleNews.filter { !it.isDraft } else list
                }
                .catch { error ->
                    Log.w("FirestoreRepo", "Failed to fetch published news from cloud, using local sample", error)
                    emit(SampleDataProvider.sampleNews.filter { !it.isDraft })
                }
        )
    }

    open suspend fun submitConsultation(request: ConsultationRequest): Result<String> {
        return try {
            val selectedList = request.effectiveSelectedTypeTitles
            val payload = hashMapOf(
                "clientName" to request.clientName,
                "entityName" to request.entityName,
                "phone" to request.phone,
                "email" to request.email,
                "details" to request.details,
                "consultationType" to (selectedList.firstOrNull() ?: request.type.titleArabic),
                "selectedTypes" to selectedList,
                "referenceCode" to request.referenceCode,
                "createdAt" to request.createdAt,
                "status" to request.status
            )
            val docRef = db.collection("consultations").add(payload).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to submit consultation", e)
            Result.failure(e)
        }
    }

    open suspend fun submitComplaint(complaint: CitizenComplaint): Result<String> {
        return try {
            val attachmentMaps = complaint.attachments.map { att ->
                hashMapOf(
                    "fileName" to att.fileName,
                    "mimeType" to att.mimeType,
                    "sizeBytes" to att.sizeBytes,
                    "downloadUrl" to att.downloadUrl,
                    "uploadedAt" to att.uploadedAt
                )
            }
            val payload = hashMapOf(
                "citizenName" to complaint.citizenName,
                "contactPhone" to complaint.contactPhone,
                "governorate" to complaint.governorate,
                "subject" to complaint.subject,
                "details" to complaint.details,
                "isUrgent" to complaint.isUrgent,
                "attachmentUrl" to (complaint.attachments.firstOrNull()?.downloadUrl ?: complaint.attachmentUrl),
                "attachments" to attachmentMaps,
                "referenceCode" to complaint.referenceCode,
                "createdAt" to complaint.createdAt,
                "status" to complaint.status
            )
            val docRef = db.collection("citizen_complaints").add(payload).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to submit complaint", e)
            Result.failure(e)
        }
    }

    open suspend fun submitAdvertising(request: AdvertisingRequest): Result<String> {
        return try {
            val payload = hashMapOf(
                "applicantName" to request.applicantName,
                "phone" to request.phone,
                "contactMethod" to request.formattedContactMethods,
                "contactViaPhone" to request.contactViaPhone,
                "contactViaWhatsApp" to request.contactViaWhatsApp,
                "adDetails" to request.adDetails,
                "campaignTitle" to request.campaignTitle,
                "entityName" to request.entityName,
                "targetAudience" to request.targetAudience,
                "platformChannel" to request.platformChannel,
                "packageId" to request.packageId,
                "packageName" to request.packageName,
                "packagePriceEgp" to request.packagePriceEgp,
                "packageDuration" to request.packageDuration,
                "durationText" to request.durationText,
                "budgetRange" to request.budgetRange,
                "notes" to request.notes,
                "imageAttachmentUri" to request.imageAttachmentUri,
                "imageAttachmentName" to request.imageAttachmentName,
                "referenceCode" to request.referenceCode,
                "createdAt" to request.createdAt,
                "status" to request.status
            )
            val docRef = db.collection("advertising_requests").add(payload).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to submit advertising request", e)
            Result.failure(e)
        }
    }

    open suspend fun submitArticle(submission: ArticleSubmission): Result<String> {
        return try {
            val resolvedType = submission.effectiveArticleType
            val payload = hashMapOf(
                "authorName" to submission.authorName,
                "authorBio" to submission.authorBio,
                "phone" to submission.phone,
                "title" to submission.title,
                "articleType" to resolvedType,
                "field" to resolvedType,
                "articleBody" to submission.articleBody,
                "imageAttachmentUri" to submission.imageAttachmentUri,
                "imageAttachmentName" to submission.imageAttachmentName,
                "referenceCode" to submission.referenceCode,
                "createdAt" to submission.createdAt,
                "status" to submission.status
            )
            val docRef = db.collection("article_submissions").add(payload).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to submit article", e)
            Result.failure(e)
        }
    }

    open fun observeConsultations(): Flow<List<ConsultationRequest>> = flow {
        val query = db.collection("consultations")
        emitAll(
            query.snapshots().map { snapshot ->
                snapshot.documents.map { doc ->
                    val typeStr = doc.getString("consultationType") ?: ""
                    val matchedType = ConsultationType.entries.find { it.titleArabic == typeStr }
                        ?: ConsultationType.entries.find { it.name == doc.getString("type") }
                        ?: ConsultationType.CRISIS_MANAGEMENT
                    val rawSelected = (doc.get("selectedTypes") as? List<*>)
                        ?.mapNotNull { it?.toString()?.takeIf { s -> s.isNotBlank() } }
                        ?: emptyList()
                    ConsultationRequest(
                        id = doc.id,
                        type = matchedType,
                        selectedTypes = rawSelected.ifEmpty { listOf(matchedType.titleArabic) },
                        clientName = doc.getString("clientName") ?: "",
                        entityName = doc.getString("entityName") ?: "",
                        phone = doc.getString("phone") ?: "",
                        email = doc.getString("email") ?: "",
                        details = doc.getString("details") ?: "",
                        referenceCode = doc.getString("referenceCode") ?: "",
                        createdAt = doc.getString("createdAt") ?: "",
                        status = doc.getString("status") ?: "قيد المراجعة الأولية",
                        internalNotes = doc.getString("internalNotes") ?: "",
                        officialReply = doc.getString("officialReply") ?: "",
                        officerAssigned = doc.getString("officerAssigned") ?: ""
                    )
                }
            }
        )
    }

    open suspend fun updateConsultationStatus(id: String, newStatus: String): Result<Unit> {
        return try {
            db.collection("consultations").document(id).update("status", newStatus).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to update consultation status", e)
            Result.failure(e)
        }
    }

    open fun observeAdvertisingRequests(): Flow<List<AdvertisingRequest>> = flow {
        val query = db.collection("advertising_requests")
        emitAll(
            query.snapshots().map { snapshot ->
                snapshot.documents.map { doc ->
                    val legacyMethod = doc.getString("contactMethod") ?: "اتصال هاتفي"
                    val viaPhone = doc.getBoolean("contactViaPhone") ?: (legacyMethod.contains("هاتف") || legacyMethod.contains("اتصال"))
                    val viaWhatsApp = doc.getBoolean("contactViaWhatsApp") ?: legacyMethod.contains("واتساب")
                    AdvertisingRequest(
                        id = doc.id,
                        applicantName = doc.getString("applicantName") ?: "",
                        phone = doc.getString("phone") ?: "",
                        contactMethod = legacyMethod,
                        contactViaPhone = viaPhone,
                        contactViaWhatsApp = viaWhatsApp,
                        adDetails = doc.getString("adDetails") ?: "",
                        campaignTitle = doc.getString("campaignTitle") ?: "",
                        entityName = doc.getString("entityName") ?: "",
                        targetAudience = doc.getString("targetAudience") ?: "",
                        platformChannel = doc.getString("platformChannel") ?: "",
                        packageId = doc.getString("packageId") ?: "",
                        packageName = doc.getString("packageName") ?: "",
                        packagePriceEgp = (doc.getLong("packagePriceEgp") ?: 0L).toInt(),
                        packageDuration = doc.getString("packageDuration") ?: (doc.getString("durationText") ?: AdvertisingPackages.DEFAULT_DURATION_LABEL),
                        durationText = doc.getString("durationText") ?: AdvertisingPackages.DEFAULT_DURATION_LABEL,
                        budgetRange = doc.getString("budgetRange") ?: "",
                        notes = doc.getString("notes") ?: "",
                        imageAttachmentUri = doc.getString("imageAttachmentUri") ?: "",
                        imageAttachmentName = doc.getString("imageAttachmentName") ?: "",
                        referenceCode = doc.getString("referenceCode") ?: "",
                        createdAt = doc.getString("createdAt") ?: "",
                        status = doc.getString("status") ?: "بانتظار دراسة الجدوى",
                        internalNotes = doc.getString("internalNotes") ?: "",
                        officialReply = doc.getString("officialReply") ?: "",
                        officerAssigned = doc.getString("officerAssigned") ?: ""
                    )
                }
            }
        )
    }

    open suspend fun updateAdvertisingStatus(id: String, newStatus: String): Result<Unit> {
        return try {
            db.collection("advertising_requests").document(id).update("status", newStatus).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to update advertising status", e)
            Result.failure(e)
        }
    }

    open fun observeArticleSubmissions(): Flow<List<ArticleSubmission>> = flow {
        val query = db.collection("article_submissions")
        emitAll(
            query.snapshots().map { snapshot ->
                snapshot.documents.map { doc ->
                    val fieldStr = doc.getString("field") ?: ""
                    val typeStr = doc.getString("articleType") ?: fieldStr
                    ArticleSubmission(
                        id = doc.id,
                        authorName = doc.getString("authorName") ?: "",
                        authorBio = doc.getString("authorBio") ?: "",
                        phone = doc.getString("phone") ?: "",
                        title = doc.getString("title") ?: "",
                        articleType = typeStr,
                        field = fieldStr.ifBlank { typeStr },
                        articleBody = doc.getString("articleBody") ?: "",
                        imageAttachmentUri = doc.getString("imageAttachmentUri") ?: "",
                        imageAttachmentName = doc.getString("imageAttachmentName") ?: "",
                        referenceCode = doc.getString("referenceCode") ?: "",
                        createdAt = doc.getString("createdAt") ?: "",
                        status = doc.getString("status") ?: "تحت التدقيق التحريري",
                        internalNotes = doc.getString("internalNotes") ?: "",
                        officialReply = doc.getString("officialReply") ?: "",
                        officerAssigned = doc.getString("officerAssigned") ?: ""
                    )
                }
            }
        )
    }

    open suspend fun updateArticleStatus(id: String, newStatus: String): Result<Unit> {
        return try {
            db.collection("article_submissions").document(id).update("status", newStatus).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to update article status", e)
            Result.failure(e)
        }
    }

    open fun observeNewsPublishingRequests(): Flow<List<NewsPublishingRequest>> = flow {
        val query = db.collection("news_publishing_requests")
        emitAll(
            query.snapshots().map { snapshot ->
                snapshot.documents.map { doc ->
                    val legacyUrl = doc.getString("attachmentUrl") ?: ""
                    val featuredUrl = doc.getString("featuredImageUrl") ?: legacyUrl
                    NewsPublishingRequest(
                        id = doc.id,
                        referenceCode = doc.getString("referenceCode") ?: "",
                        submitterName = doc.getString("submitterName") ?: "",
                        entityName = doc.getString("entityName") ?: "",
                        phone = doc.getString("phone") ?: "",
                        email = doc.getString("email") ?: "",
                        articleTitle = doc.getString("articleTitle") ?: "",
                        articleContent = doc.getString("articleContent") ?: "",
                        sourceOrReference = doc.getString("sourceOrReference") ?: "",
                        attachmentUrl = legacyUrl,
                        featuredImageUrl = featuredUrl,
                        featuredImageName = doc.getString("featuredImageName") ?: "",
                        dateSubmitted = doc.getString("dateSubmitted") ?: "",
                        status = doc.getString("status") ?: "قيد المراجعة التحريرية",
                        reviewerNotes = doc.getString("reviewerNotes") ?: "",
                        assignedEditor = doc.getString("assignedEditor") ?: "",
                        priority = doc.getString("priority") ?: "عادي",
                        isArchived = doc.getBoolean("isArchived") ?: false,
                        updatedAt = doc.getString("updatedAt") ?: ""
                    )
                }
            }
        )
    }

    open suspend fun submitNewsPublishingRequest(req: NewsPublishingRequest): Result<String> {
        return try {
            val docRef = if (req.id.isNotBlank()) db.collection("news_publishing_requests").document(req.id) else db.collection("news_publishing_requests").document()
            val safeImageUrl = req.effectiveFeaturedImageUrl
            val data = hashMapOf(
                "referenceCode" to req.referenceCode,
                "submitterName" to req.submitterName,
                "entityName" to req.entityName,
                "phone" to req.phone,
                "email" to req.email,
                "articleTitle" to req.articleTitle,
                "articleContent" to req.articleContent,
                "sourceOrReference" to req.sourceOrReference,
                "attachmentUrl" to safeImageUrl,
                "featuredImageUrl" to safeImageUrl,
                "featuredImageName" to req.featuredImageName,
                "dateSubmitted" to req.dateSubmitted,
                "status" to req.status,
                "reviewerNotes" to req.reviewerNotes,
                "assignedEditor" to req.assignedEditor,
                "priority" to req.priority,
                "isArchived" to req.isArchived,
                "updatedAt" to req.updatedAt
            )
            docRef.set(data).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to submit news publishing request", e)
            Result.failure(e)
        }
    }

    open suspend fun updateNewsPublishingTriage(
        id: String,
        status: String,
        notes: String,
        assignedEditor: String
    ): Result<Unit> {
        return try {
            val updates = mapOf(
                "status" to status,
                "reviewerNotes" to notes,
                "assignedEditor" to assignedEditor,
                "updatedAt" to java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
            )
            db.collection("news_publishing_requests").document(id).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to update news publishing triage", e)
            Result.failure(e)
        }
    }

    open suspend fun deleteNewsPublishingRequest(id: String): Result<Unit> {
        return try {
            db.collection("news_publishing_requests").document(id).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to delete news publishing request", e)
            Result.failure(e)
        }
    }

    open fun observeCitizenComplaints(): Flow<List<CitizenComplaint>> = flow {
        val query = db.collection("citizen_complaints")
        emitAll(
            query.snapshots().map { snapshot ->
                snapshot.documents.map { doc ->
                    val rawAttachments = (doc.get("attachments") as? List<*>)?.mapNotNull { item ->
                        val map = item as? Map<*, *> ?: return@mapNotNull null
                        val url = map["downloadUrl"]?.toString().orEmpty()
                        if (url.isBlank()) return@mapNotNull null
                        ComplaintAttachment(
                            fileName = map["fileName"]?.toString().orEmpty(),
                            mimeType = map["mimeType"]?.toString().orEmpty(),
                            sizeBytes = (map["sizeBytes"] as? Number)?.toLong() ?: 0L,
                            downloadUrl = url,
                            uploadedAt = map["uploadedAt"]?.toString().orEmpty()
                        )
                    } ?: emptyList()
                    CitizenComplaint(
                        id = doc.id,
                        citizenName = doc.getString("citizenName") ?: "",
                        contactPhone = doc.getString("contactPhone") ?: "",
                        governorate = doc.getString("governorate") ?: "",
                        subject = doc.getString("subject") ?: "",
                        details = doc.getString("details") ?: "",
                        isUrgent = doc.getBoolean("isUrgent") ?: false,
                        referenceCode = doc.getString("referenceCode") ?: "",
                        createdAt = doc.getString("createdAt") ?: "",
                        status = doc.getString("status") ?: "مسجلة وقيد المراجعة",
                        attachmentUrl = doc.getString("attachmentUrl") ?: "",
                        attachments = rawAttachments,
                        internalNotes = doc.getString("internalNotes") ?: "",
                        officialReply = doc.getString("officialReply") ?: "",
                        officerAssigned = doc.getString("officerAssigned") ?: ""
                    )
                }
            }
        )
    }

    open suspend fun updateComplaintStatus(id: String, newStatus: String): Result<Unit> {
        return try {
            db.collection("citizen_complaints").document(id).update("status", newStatus).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to update complaint status", e)
            Result.failure(e)
        }
    }

    open suspend fun submitCourseEnrollment(enrollment: CourseEnrollment): Result<String> {
        return try {
            val payload = hashMapOf(
                "courseId" to enrollment.courseId,
                "courseTitle" to enrollment.courseTitle,
                "traineeName" to enrollment.traineeName,
                "phone" to enrollment.phone,
                "email" to enrollment.email,
                "qualification" to enrollment.qualification,
                "notes" to enrollment.notes,
                "referenceCode" to enrollment.referenceCode,
                "createdAt" to enrollment.createdAt,
                "status" to enrollment.status
            )
            val docRef = db.collection("course_enrollments").add(payload).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to submit course enrollment", e)
            Result.failure(e)
        }
    }

    open fun observeStaffRoles(): Flow<List<StaffRole>> = flow {
        val query = db.collection("staff_roles")
        emitAll(
            query.snapshots().map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    try {
                        val role = doc.toObject(StaffRole::class.java)
                        role?.copy(id = doc.id, isCloudSynced = true)
                    } catch (e: Exception) {
                        StaffRole(
                            id = doc.id,
                            role = doc.getString("role") ?: "EDITOR",
                            title = doc.getString("title") ?: "",
                            holderName = doc.getString("holderName") ?: "",
                            department = doc.getString("department") ?: "",
                            accessScope = doc.getString("accessScope") ?: "",
                            email = doc.getString("email") ?: "",
                            status = doc.getString("status") ?: "ACTIVE",
                            isActive = doc.getBoolean("isActive") ?: true,
                            isCloudSynced = true
                        )
                    }
                }
            }.catch { e ->
                Log.w("FirestoreRepo", "Failed to observe staff roles: ${e.message}")
                emit(emptyList())
            }
        )
    }

    open suspend fun createStaffInvitation(role: StaffRole): Result<String> {
        return try {
            val docId = if (role.id.isNotBlank()) role.id else db.collection("staff_roles").document().id
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            val payload = hashMapOf(
                "role" to role.role.trim().uppercase(),
                "title" to role.title.trim(),
                "jobTitleId" to role.jobTitleId.trim(),
                "holderName" to role.holderName.trim(),
                "department" to role.department.trim(),
                "assignedDepartments" to role.assignedDepartments,
                "permissions" to role.permissions,
                "accessScope" to role.accessScope.trim(),
                "email" to role.email.trim().lowercase(),
                "status" to "PENDING_ACTIVATION",
                "invitedAt" to nowStr,
                "isActive" to true,
                "isArchived" to false
            )
            db.collection("staff_roles").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to create staff invitation", e)
            Result.failure(e)
        }
    }

    open suspend fun createStaffRole(role: StaffRole): Result<Unit> {
        return try {
            val payload = hashMapOf(
                "role" to role.role.trim(),
                "title" to role.title.trim(),
                "jobTitleId" to role.jobTitleId.trim(),
                "holderName" to role.holderName.trim(),
                "department" to role.department.trim(),
                "assignedDepartments" to role.assignedDepartments,
                "permissions" to role.permissions,
                "accessScope" to role.accessScope.trim(),
                "email" to role.email.trim().lowercase(),
                "status" to role.status,
                "isActive" to role.isActive,
                "isArchived" to role.isArchived
            )
            db.collection("staff_roles").document(role.id.trim()).set(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to create staff role for UID ${role.id}", e)
            Result.failure(e)
        }
    }

    open suspend fun toggleStaffRoleActive(uid: String, isActive: Boolean): Result<Unit> {
        return try {
            val newStatus = if (isActive) "ACTIVE" else "SUSPENDED"
            db.collection("staff_roles").document(uid.trim()).update(
                mapOf("isActive" to isActive, "status" to newStatus)
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to toggle isActive for UID $uid", e)
            Result.failure(e)
        }
    }

    open suspend fun toggleStaffSuspension(uid: String, isSuspended: Boolean): Result<Unit> {
        return toggleStaffRoleActive(uid, !isSuspended)
    }

    open suspend fun archiveStaffMember(uid: String): Result<Unit> {
        return try {
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            val updates = mapOf<String, Any>(
                "isActive" to false,
                "isArchived" to true,
                "status" to "ARCHIVED",
                "updatedAt" to nowStr
            )
            db.collection("staff_roles").document(uid.trim()).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to archive staff member $uid", e)
            Result.failure(e)
        }
    }

    open suspend fun linkStaffUid(invitationDocId: String, realUid: String): Result<Unit> {
        return try {
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            val doc = db.collection("staff_roles").document(invitationDocId).get().await()
            if (!doc.exists()) {
                return Result.failure(IllegalStateException("وثيقة الدعوة غير موجودة"))
            }
            val data = doc.data?.toMutableMap() ?: mutableMapOf()
            data["linkedUid"] = realUid
            data["status"] = "ACTIVE"
            data["isActive"] = true
            data["activatedAt"] = nowStr

            db.collection("staff_roles").document(realUid).set(data).await()
            if (invitationDocId != realUid) {
                db.collection("staff_roles").document(invitationDocId).delete().await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to link staff UID", e)
            Result.failure(e)
        }
    }

    open suspend fun updateStaffRole(
        uid: String,
        newRole: String,
        newTitle: String,
        holderName: String,
        department: String
    ): Result<Unit> {
        return try {
            val updates = hashMapOf<String, Any>(
                "role" to newRole.trim(),
                "title" to newTitle.trim(),
                "holderName" to holderName.trim(),
                "department" to department.trim()
            )
            db.collection("staff_roles").document(uid.trim()).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to update staff role for UID $uid", e)
            Result.failure(e)
        }
    }

    open suspend fun updateStaffRoleDetails(role: StaffRole): Result<Unit> {
        return try {
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            val updates = hashMapOf<String, Any>(
                "role" to role.role.trim().uppercase(),
                "title" to role.title.trim(),
                "jobTitleId" to role.jobTitleId.trim(),
                "holderName" to role.holderName.trim(),
                "department" to role.department.trim(),
                "assignedDepartments" to role.assignedDepartments,
                "permissions" to role.permissions,
                "accessScope" to role.accessScope.trim(),
                "email" to role.email.trim().lowercase(),
                "status" to role.status,
                "isActive" to role.isActive,
                "isArchived" to role.isArchived,
                "updatedAt" to nowStr
            )
            db.collection("staff_roles").document(role.id.trim()).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to update staff role details for ${role.id}", e)
            Result.failure(e)
        }
    }

    open suspend fun removeStaffRole(uid: String): Result<Unit> {
        return try {
            db.collection("staff_roles").document(uid.trim()).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to remove staff role for UID $uid", e)
            Result.failure(e)
        }
    }

    open suspend fun submitGeneralInquiry(inquiry: GeneralInquiry): Result<String> {
        return try {
            val payload = hashMapOf(
                "senderName" to inquiry.senderName.trim(),
                "phone" to inquiry.phone.trim(),
                "email" to inquiry.email.trim(),
                "subject" to inquiry.subject.trim(),
                "message" to inquiry.message.trim(),
                "referenceCode" to inquiry.referenceCode.trim(),
                "createdAt" to inquiry.createdAt,
                "status" to "مسجلة وقيد المراجعة",
                "isArchived" to false,
                "isDeleted" to false
            )
            val docRef = db.collection("general_inquiries").add(payload).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to submit general inquiry", e)
            Result.failure(e)
        }
    }

    open fun observeGeneralInquiries(): Flow<List<GeneralInquiry>> = flow {
        val query = db.collection("general_inquiries")
        emitAll(
            query.snapshots().map { snapshot ->
                snapshot.documents.map { doc ->
                    GeneralInquiry(
                        id = doc.id,
                        senderName = doc.getString("senderName") ?: "",
                        phone = doc.getString("phone") ?: "",
                        email = doc.getString("email") ?: "",
                        subject = doc.getString("subject") ?: "",
                        message = doc.getString("message") ?: "",
                        referenceCode = doc.getString("referenceCode") ?: "",
                        createdAt = doc.getString("createdAt") ?: "",
                        status = doc.getString("status") ?: "مسجلة وقيد المراجعة",
                        isArchived = doc.getBoolean("isArchived") ?: false,
                        isDeleted = doc.getBoolean("isDeleted") ?: false
                    )
                }
            }
        )
    }

    open suspend fun updateInquiryStatus(id: String, status: String): Result<Unit> {
        return try {
            db.collection("general_inquiries").document(id).update("status", status).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to update inquiry status for $id", e)
            Result.failure(e)
        }
    }

    open suspend fun archiveRequest(collectionName: String, id: String, isArchived: Boolean): Result<Unit> {
        return try {
            db.collection(collectionName).document(id).update("isArchived", isArchived).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to update archive status in $collectionName for $id", e)
            Result.failure(e)
        }
    }

    open suspend fun softDeleteRequest(collectionName: String, id: String, isDeleted: Boolean): Result<Unit> {
        return try {
            db.collection(collectionName).document(id).update("isDeleted", isDeleted).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to update soft delete in $collectionName for $id", e)
            Result.failure(e)
        }
    }

    open suspend fun hardDeleteRequest(collectionName: String, id: String): Result<Unit> {
        return try {
            db.collection(collectionName).document(id).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to hard delete document in $collectionName for $id", e)
            Result.failure(e)
        }
    }

    open fun observeBannedUsers(): Flow<List<BannedUser>> = flow {
        val query = db.collection("banned_users")
        emitAll(
            query.snapshots().map { snapshot ->
                snapshot.documents.map { doc ->
                    BannedUser(
                        id = doc.id,
                        targetIdentifier = doc.getString("targetIdentifier") ?: "",
                        targetType = doc.getString("targetType") ?: "AUTHENTICATED_UID",
                        targetName = doc.getString("targetName") ?: "",
                        reason = doc.getString("reason") ?: "",
                        scope = doc.getString("scope") ?: "ALL_SERVICES",
                        isPermanent = doc.getBoolean("isPermanent") ?: true,
                        bannedUntil = doc.getString("bannedUntil") ?: "دائم",
                        bannedByUid = doc.getString("bannedByUid") ?: "",
                        createdAt = doc.getString("createdAt") ?: "",
                        isActive = doc.getBoolean("isActive") ?: true,
                        unbanReason = doc.getString("unbanReason") ?: "",
                        unbannedAt = doc.getString("unbannedAt") ?: ""
                    )
                }
            }
        )
    }

    open suspend fun banUser(ban: BannedUser): Result<Unit> {
        return try {
            val payload = hashMapOf(
                "targetIdentifier" to ban.targetIdentifier.trim(),
                "targetType" to ban.targetType,
                "targetName" to ban.targetName.trim(),
                "reason" to ban.reason.trim(),
                "scope" to ban.scope,
                "isPermanent" to ban.isPermanent,
                "bannedUntil" to ban.bannedUntil,
                "bannedByUid" to ban.bannedByUid,
                "createdAt" to ban.createdAt,
                "isActive" to true,
                "unbanReason" to "",
                "unbannedAt" to ""
            )
            val docId = if (ban.id.isNotBlank()) ban.id else ban.targetIdentifier.trim().replace("/", "_")
            db.collection("banned_users").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to save ban record", e)
            Result.failure(e)
        }
    }

    open suspend fun unbanUser(id: String, unbanReason: String, unbannedAt: String): Result<Unit> {
        return try {
            val updates = hashMapOf<String, Any>(
                "isActive" to false,
                "unbanReason" to unbanReason.trim(),
                "unbannedAt" to unbannedAt
            )
            db.collection("banned_users").document(id).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to unban record $id", e)
            Result.failure(e)
        }
    }

    open suspend fun recordAuditLog(entry: AuditLogEntry): Result<Unit> {
        return try {
            val currentUid = Firebase.auth.currentUser?.uid ?: entry.executorUid.ifBlank { "ANONYMOUS_EXECUTOR" }
            val currentEmail = Firebase.auth.currentUser?.email ?: ""
            val time = if (entry.timestamp.isNotBlank()) entry.timestamp else java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            val payload = hashMapOf(
                "actionType" to entry.actionType,
                "timestamp" to time,
                "executorUid" to currentUid,
                "executorEmail" to currentEmail,
                "executorRole" to entry.executorRole,
                "targetCollection" to entry.targetCollection,
                "targetId" to entry.targetId,
                "reason" to entry.reason.trim(),
                "resultStatus" to entry.resultStatus
            )
            db.collection("audit_logs").add(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to record audit log: ${e.message}", e)
            Result.failure(e)
        }
    }

    open fun observeAuditLogs(): Flow<List<AuditLogEntry>> = flow {
        val query = db.collection("audit_logs")
        emitAll(
            query.snapshots().map { snapshot ->
                snapshot.documents.map { doc ->
                    AuditLogEntry(
                        id = doc.id,
                        actionType = doc.getString("actionType") ?: "",
                        timestamp = doc.getString("timestamp") ?: "",
                        executorUid = doc.getString("executorUid") ?: "",
                        executorRole = doc.getString("executorRole") ?: "",
                        targetCollection = doc.getString("targetCollection") ?: "",
                        targetId = doc.getString("targetId") ?: "",
                        reason = doc.getString("reason") ?: "",
                        resultStatus = doc.getString("resultStatus") ?: "SUCCESS"
                    )
                }
            }
        )
    }

    open fun observeContactChannels(): Flow<List<ContactChannel>> = flow {
        val query = db.collection("contact_channels")
            .orderBy("displayOrder", Query.Direction.ASCENDING)

        emitAll(
            query.snapshots().map { snapshot ->
                val list = snapshot.documents.mapNotNull { doc ->
                    try {
                        ContactChannel(
                            id = doc.id,
                            channelType = doc.getString("channelType") ?: "PHONE",
                            title = doc.getString("title") ?: "",
                            value = doc.getString("value") ?: "",
                            extraValue = doc.getString("extraValue") ?: "",
                            badgeText = doc.getString("badgeText") ?: "",
                            displayOrder = doc.getLong("displayOrder")?.toInt() ?: 0,
                            isVisible = doc.getBoolean("isVisible") ?: true,
                            notes = doc.getString("notes") ?: "",
                            updatedAt = doc.getString("updatedAt") ?: ""
                        )
                    } catch (e: Exception) {
                        null
                    }
                }
                if (list.isEmpty()) {
                    DefaultContactData.approvedContactChannels
                } else {
                    list
                }
            }.catch { e ->
                Log.w("FirestoreRepo", "Failed to fetch contact channels from cloud, using approved defaults", e)
                emit(DefaultContactData.approvedContactChannels)
            }
        )
    }

    open suspend fun saveContactChannel(channel: ContactChannel): Result<Unit> {
        return try {
            val docId = if (channel.id.isNotBlank()) channel.id else db.collection("contact_channels").document().id
            val payload = hashMapOf(
                "channelType" to channel.channelType,
                "title" to channel.title.trim(),
                "value" to channel.value.trim(),
                "extraValue" to channel.extraValue.trim(),
                "badgeText" to channel.badgeText.trim(),
                "displayOrder" to channel.displayOrder,
                "isVisible" to channel.isVisible,
                "notes" to channel.notes.trim(),
                "updatedAt" to (if (channel.updatedAt.isNotBlank()) channel.updatedAt else java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date()))
            )
            db.collection("contact_channels").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to save contact channel", e)
            Result.failure(e)
        }
    }

    open suspend fun deleteContactChannel(channelId: String): Result<Unit> {
        return try {
            db.collection("contact_channels").document(channelId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to delete contact channel", e)
            Result.failure(e)
        }
    }

    // ==========================================
    // 1. Courses & Enrollments CRUD
    // ==========================================
    open fun observeCourses(): Flow<List<CourseItem>> = flow {
        emitAll(
            db.collection("courses")
                .snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(CourseItem::class.java)
                    if (list.isEmpty()) SampleDataProvider.sampleCourses else list
                }
                .catch { e ->
                    Log.w("FirestoreRepo", "Failed to observe courses from cloud, using sample defaults", e)
                    emit(SampleDataProvider.sampleCourses)
                }
        )
    }

    open suspend fun saveCourse(course: CourseItem): Result<String> {
        return try {
            val docId = if (course.id.isNotBlank()) course.id else db.collection("courses").document().id
            val payload = hashMapOf(
                "title" to course.title.trim(),
                "instructor" to course.instructor.trim(),
                "hours" to course.hours,
                "sessionsCount" to course.sessionsCount,
                "level" to course.level.trim(),
                "description" to course.description.trim(),
                "syllabus" to course.syllabus,
                "enrollmentStatus" to course.enrollmentStatus.trim(),
                "fees" to course.fees,
                "currency" to course.currency.trim(),
                "startDate" to course.startDate.trim(),
                "endDate" to course.endDate.trim(),
                "category" to course.category.trim(),
                "imageUrl" to course.imageUrl.trim(),
                "extraImages" to course.extraImages,
                "enrollmentConditions" to course.enrollmentConditions.trim(),
                "certificateType" to course.certificateType.trim(),
                "sortOrder" to course.sortOrder,
                "isVisible" to course.isVisible,
                "isArchived" to course.isArchived,
                "updatedAt" to java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
            )
            db.collection("courses").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to save course", e)
            Result.failure(e)
        }
    }

    open suspend fun deleteCourse(courseId: String): Result<Unit> {
        return try {
            db.collection("courses").document(courseId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to delete course $courseId", e)
            Result.failure(e)
        }
    }

    open suspend fun archiveCourse(courseId: String, isArchived: Boolean): Result<Unit> {
        return try {
            db.collection("courses").document(courseId).update("isArchived", isArchived).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to archive course $courseId", e)
            Result.failure(e)
        }
    }

    open fun observeCourseEnrollments(): Flow<List<CourseEnrollment>> = flow {
        emitAll(
            db.collection("course_enrollments")
                .snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(CourseEnrollment::class.java)
                    list
                }
                .catch { e ->
                    Log.w("FirestoreRepo", "Failed to observe course enrollments from cloud", e)
                    emit(emptyList())
                }
        )
    }

    open suspend fun updateCourseEnrollmentStatus(enrollmentId: String, newStatus: String): Result<Unit> {
        return try {
            db.collection("course_enrollments").document(enrollmentId).update("status", newStatus.trim()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to update enrollment status for $enrollmentId", e)
            Result.failure(e)
        }
    }

    // ==========================================
    // 2. Tasks & Executive Decisions CRUD
    // ==========================================
    open fun observeOfficeTasks(): Flow<List<OfficeTask>> = flow {
        emitAll(
            db.collection("office_tasks")
                .snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(OfficeTask::class.java)
                    if (list.isEmpty()) SampleDataProvider.sampleTasks else list
                }
                .catch { e ->
                    Log.w("FirestoreRepo", "Failed to observe office tasks", e)
                    emit(SampleDataProvider.sampleTasks)
                }
        )
    }

    open suspend fun saveOfficeTask(task: OfficeTask): Result<String> {
        return try {
            val docId = if (task.id.isNotBlank()) task.id else db.collection("office_tasks").document().id
            val payload = hashMapOf(
                "title" to task.title.trim(),
                "assignee" to task.assignee.trim(),
                "deadline" to task.deadline.trim(),
                "priority" to task.priority.trim(),
                "isCompleted" to task.isCompleted,
                "department" to task.department.trim(),
                "status" to task.status.trim(),
                "isToday" to task.isToday,
                "isUrgent" to task.isUrgent,
                "notes" to task.notes.trim()
            )
            db.collection("office_tasks").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to save office task", e)
            Result.failure(e)
        }
    }

    open suspend fun deleteOfficeTask(taskId: String): Result<Unit> {
        return try {
            db.collection("office_tasks").document(taskId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to delete office task $taskId", e)
            Result.failure(e)
        }
    }

    open suspend fun updateOfficeTaskStatus(taskId: String, status: String, isCompleted: Boolean): Result<Unit> {
        return try {
            val docRef = db.collection("office_tasks").document(taskId)
            val snapshot = docRef.get().await()
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            if (snapshot.exists()) {
                docRef.update(
                    mapOf(
                        "status" to status.trim(),
                        "isCompleted" to isCompleted,
                        "updatedAt" to nowStr
                    )
                ).await()
            } else {
                val fallback = SampleDataProvider.sampleTasks.find { it.id == taskId } ?: OfficeTask(id = taskId)
                val payload = hashMapOf(
                    "title" to fallback.title,
                    "assignee" to fallback.assignee,
                    "deadline" to fallback.deadline,
                    "priority" to fallback.priority,
                    "isCompleted" to isCompleted,
                    "department" to fallback.department,
                    "status" to status.trim(),
                    "isToday" to fallback.isToday,
                    "isUrgent" to fallback.isUrgent,
                    "notes" to fallback.notes,
                    "updatedAt" to nowStr
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to update office task status for $taskId: ${e.message}", e)
            Result.failure(e)
        }
    }

    open fun observeOfficeAppointments(): Flow<List<AppointmentItem>> = flow {
        emitAll(
            db.collection("office_appointments")
                .snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(AppointmentItem::class.java)
                    if (list.isEmpty()) SampleDataProvider.sampleAppointments else list
                }
                .catch { e ->
                    Log.w("FirestoreRepo", "Failed to observe office appointments", e)
                    emit(SampleDataProvider.sampleAppointments)
                }
        )
    }

    open suspend fun saveOfficeAppointment(appointment: AppointmentItem): Result<String> {
        return try {
            val docId = if (appointment.id.isNotBlank()) appointment.id else db.collection("office_appointments").document().id
            val payload = hashMapOf(
                "title" to appointment.title.trim(),
                "guestName" to appointment.guestName.trim(),
                "organization" to appointment.organization.trim(),
                "date" to appointment.date.trim(),
                "time" to appointment.time.trim(),
                "location" to appointment.location.trim(),
                "status" to appointment.status.trim()
            )
            db.collection("office_appointments").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to save office appointment", e)
            Result.failure(e)
        }
    }

    open suspend fun deleteOfficeAppointment(appointmentId: String): Result<Unit> {
        return try {
            db.collection("office_appointments").document(appointmentId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to delete office appointment $appointmentId", e)
            Result.failure(e)
        }
    }

    open fun observeExecutiveDecisions(): Flow<List<DecisionItem>> = flow {
        emitAll(
            db.collection("executive_decisions")
                .snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(DecisionItem::class.java)
                    if (list.isEmpty()) SampleDataProvider.sampleDecisions else list
                }
                .catch { e ->
                    Log.w("FirestoreRepo", "Failed to observe executive decisions", e)
                    emit(SampleDataProvider.sampleDecisions)
                }
        )
    }

    open suspend fun saveExecutiveDecision(decision: DecisionItem): Result<String> {
        return try {
            val docId = if (decision.id.isNotBlank()) decision.id else db.collection("executive_decisions").document().id
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            val payload = hashMapOf(
                "decisionNumber" to decision.decisionNumber.trim(),
                "title" to decision.title.trim(),
                "date" to (if (decision.date.isNotBlank()) decision.date else java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())),
                "issuedBy" to decision.issuedBy.trim(),
                "summary" to decision.summary.trim(),
                "text" to decision.text.trim(),
                "category" to decision.category.trim(),
                "assignedTo" to decision.assignedTo.trim(),
                "deadline" to decision.deadline.trim(),
                "documentUrl" to decision.documentUrl.trim(),
                "status" to decision.status.trim(),
                "isArchived" to decision.isArchived,
                "updatedAt" to nowStr
            )
            db.collection("executive_decisions").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to save executive decision", e)
            Result.failure(e)
        }
    }

    open suspend fun createExecutiveDecision(decision: DecisionItem): Result<String> = saveExecutiveDecision(decision)

    open suspend fun createOfficeTask(task: OfficeTask): Result<String> = saveOfficeTask(task)

    open suspend fun updateTaskCompletion(taskId: String, isCompleted: Boolean): Result<Unit> {
        val status = if (isCompleted) "مكتملة" else "قيد التنفيذ"
        return updateOfficeTaskStatus(taskId, status, isCompleted)
    }

    open suspend fun deleteExecutiveDecision(decisionId: String): Result<Unit> {
        return try {
            db.collection("executive_decisions").document(decisionId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to delete executive decision $decisionId", e)
            Result.failure(e)
        }
    }

    open suspend fun updateExecutiveDecisionStatus(decisionId: String, status: String): Result<Unit> {
        return try {
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            db.collection("executive_decisions").document(decisionId).update(
                mapOf("status" to status.trim(), "updatedAt" to nowStr)
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to update decision status for $decisionId", e)
            Result.failure(e)
        }
    }

    // Projects & Initiatives CRUD
    open fun observeProjects(): Flow<List<ProjectItem>> = flow {
        emitAll(
            db.collection("projects")
                .snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(ProjectItem::class.java)
                    if (list.isEmpty()) SampleDataProvider.sampleProjects else list
                }
                .catch { e ->
                    Log.w("FirestoreRepo", "Failed to observe projects", e)
                    emit(SampleDataProvider.sampleProjects)
                }
        )
    }

    open suspend fun saveProject(project: ProjectItem): Result<String> {
        return try {
            val docId = if (project.id.isNotBlank()) project.id else db.collection("projects").document().id
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            val payload = hashMapOf(
                "name" to project.name.trim(),
                "description" to project.description.trim(),
                "objectives" to project.objectives.trim(),
                "manager" to project.manager.trim(),
                "participatingEntities" to project.participatingEntities.trim(),
                "startDate" to project.startDate.trim(),
                "deadline" to project.deadline.trim(),
                "priority" to project.priority.trim(),
                "status" to project.status.trim(),
                "completionPercentage" to project.completionPercentage,
                "notes" to project.notes.trim(),
                "stages" to project.stages,
                "attachments" to project.attachments,
                "subtasksCount" to project.subtasksCount,
                "completedSubtasksCount" to project.completedSubtasksCount,
                "isArchived" to project.isArchived,
                "updatedAt" to nowStr
            )
            db.collection("projects").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to save project", e)
            Result.failure(e)
        }
    }

    open suspend fun deleteProject(projectId: String): Result<Unit> {
        return try {
            db.collection("projects").document(projectId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to delete project $projectId", e)
            Result.failure(e)
        }
    }

    open suspend fun updateProjectProgress(projectId: String, status: String, percentage: Int): Result<Unit> {
        return try {
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            db.collection("projects").document(projectId).update(
                mapOf(
                    "status" to status.trim(),
                    "completionPercentage" to percentage,
                    "updatedAt" to nowStr
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to update project progress", e)
            Result.failure(e)
        }
    }

    // Payments & Receipts CRUD
    open fun observePayments(): Flow<List<PaymentRecord>> = flow {
        emitAll(
            db.collection("payments")
                .snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(PaymentRecord::class.java)
                    if (list.isEmpty()) SampleDataProvider.samplePayments else list
                }
                .catch { e ->
                    Log.w("FirestoreRepo", "Failed to observe payments", e)
                    emit(SampleDataProvider.samplePayments)
                }
        )
    }

    open suspend fun savePaymentRecord(payment: PaymentRecord): Result<String> {
        return try {
            val docId = if (payment.id.isNotBlank()) payment.id else db.collection("payments").document().id
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            val payload = hashMapOf(
                "transactionType" to payment.transactionType.trim(),
                "serviceType" to payment.serviceType.trim(),
                "amount" to payment.amount,
                "currency" to payment.currency.trim(),
                "date" to payment.date.trim(),
                "paymentMethod" to payment.paymentMethod.trim(),
                "referenceNumber" to payment.referenceNumber.trim(),
                "payerOrBeneficiary" to payment.payerOrBeneficiary.trim(),
                "receiptImageUrl" to payment.receiptImageUrl.trim(),
                "category" to payment.category.trim(),
                "status" to payment.status.trim(),
                "reviewerName" to payment.reviewerName.trim(),
                "notes" to payment.notes.trim(),
                "isArchived" to payment.isArchived,
                "updatedAt" to nowStr
            )
            db.collection("payments").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to save payment record", e)
            Result.failure(e)
        }
    }

    open suspend fun deletePaymentRecord(paymentId: String): Result<Unit> {
        return try {
            db.collection("payments").document(paymentId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to delete payment record $paymentId", e)
            Result.failure(e)
        }
    }

    open suspend fun updatePaymentStatus(paymentId: String, status: String): Result<Unit> {
        return try {
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            db.collection("payments").document(paymentId).update(
                mapOf("status" to status.trim(), "updatedAt" to nowStr)
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to update payment status", e)
            Result.failure(e)
        }
    }

    // Citizen Complaints Triage & Official Reply
    open suspend fun updateComplaintTriageAndReply(
        id: String,
        status: String,
        internalNotes: String,
        officialReply: String,
        officerAssigned: String
    ): Result<Unit> {
        return try {
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            db.collection("citizen_complaints").document(id).update(
                mapOf(
                    "status" to status.trim(),
                    "internalNotes" to internalNotes.trim(),
                    "officialReply" to officialReply.trim(),
                    "replyDate" to nowStr,
                    "officerAssigned" to officerAssigned.trim(),
                    "updatedAt" to nowStr
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to update complaint triage and reply", e)
            Result.failure(e)
        }
    }

    open suspend fun deleteComplaint(id: String): Result<Unit> {
        return try {
            db.collection("citizen_complaints").document(id).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to delete complaint $id", e)
            Result.failure(e)
        }
    }

    // Dynamic Job Titles Management
    open fun observeJobTitles(): Flow<List<JobTitleItem>> = flow {
        emitAll(
            db.collection("job_titles")
                .snapshots()
                .map { snapshot ->
                    val titles = snapshot.toObjects(JobTitleItem::class.java)
                    if (titles.isEmpty()) DefaultJobTitles.list else titles
                }
                .catch { e ->
                    Log.w("FirestoreRepo", "Failed to observe job titles", e)
                    emit(DefaultJobTitles.list)
                }
        )
    }

    open suspend fun saveJobTitle(jobTitle: JobTitleItem): Result<String> {
        return try {
            val docId = if (jobTitle.id.isNotBlank()) jobTitle.id else db.collection("job_titles").document().id
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            val payload = hashMapOf(
                "name" to jobTitle.name.trim(),
                "description" to jobTitle.description.trim(),
                "defaultRole" to jobTitle.defaultRole.trim(),
                "allowedDepartments" to jobTitle.allowedDepartments,
                "defaultPermissions" to jobTitle.defaultPermissions,
                "isActive" to jobTitle.isActive,
                "createdAt" to (if (jobTitle.createdAt.isNotBlank()) jobTitle.createdAt else nowStr),
                "updatedAt" to nowStr
            )
            db.collection("job_titles").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to save job title", e)
            Result.failure(e)
        }
    }

    open suspend fun toggleJobTitleActive(id: String, isActive: Boolean): Result<Unit> {
        return try {
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            db.collection("job_titles").document(id).update(
                mapOf("isActive" to isActive, "updatedAt" to nowStr)
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to toggle job title active", e)
            Result.failure(e)
        }
    }

    open suspend fun deleteJobTitle(id: String): Result<Unit> {
        return try {
            db.collection("job_titles").document(id).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to delete job title $id", e)
            Result.failure(e)
        }
    }

    // Media Consultations Triage & Reply
    open suspend fun updateConsultationTriage(
        id: String,
        status: String,
        officialReply: String,
        officerAssigned: String,
        internalNotes: String
    ): Result<Unit> {
        return try {
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            db.collection("consultations").document(id).update(
                mapOf(
                    "status" to status.trim(),
                    "officialReply" to officialReply.trim(),
                    "officerAssigned" to officerAssigned.trim(),
                    "internalNotes" to internalNotes.trim(),
                    "replyDate" to nowStr,
                    "updatedAt" to nowStr
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to update consultation triage", e)
            Result.failure(e)
        }
    }

    open suspend fun deleteConsultation(id: String): Result<Unit> {
        return try {
            db.collection("consultations").document(id).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to delete consultation $id", e)
            Result.failure(e)
        }
    }

    // Advertising & Sponsorship Triage & Reply
    open suspend fun updateAdvertisingTriage(
        id: String,
        status: String,
        officialReply: String,
        officerAssigned: String,
        internalNotes: String
    ): Result<Unit> {
        return try {
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            db.collection("advertising_requests").document(id).update(
                mapOf(
                    "status" to status.trim(),
                    "officialReply" to officialReply.trim(),
                    "officerAssigned" to officerAssigned.trim(),
                    "internalNotes" to internalNotes.trim(),
                    "replyDate" to nowStr,
                    "updatedAt" to nowStr
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to update advertising triage", e)
            Result.failure(e)
        }
    }

    open suspend fun deleteAdvertising(id: String): Result<Unit> {
        return try {
            db.collection("advertising_requests").document(id).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to delete advertising request $id", e)
            Result.failure(e)
        }
    }

    // Article Submissions Triage & Reply
    open suspend fun updateArticleTriage(
        id: String,
        status: String,
        officialReply: String,
        officerAssigned: String,
        internalNotes: String
    ): Result<Unit> {
        return try {
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            db.collection("article_submissions").document(id).update(
                mapOf(
                    "status" to status.trim(),
                    "officialReply" to officialReply.trim(),
                    "officerAssigned" to officerAssigned.trim(),
                    "internalNotes" to internalNotes.trim(),
                    "replyDate" to nowStr,
                    "updatedAt" to nowStr
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to update article triage", e)
            Result.failure(e)
        }
    }

    open suspend fun deleteArticleSubmission(id: String): Result<Unit> {
        return try {
            db.collection("article_submissions").document(id).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to delete article submission $id", e)
            Result.failure(e)
        }
    }

    // Training Course Enrollments Triage, Status & Certificates
    open suspend fun updateCourseEnrollmentTriage(
        id: String,
        status: String,
        paymentStatus: String,
        attendanceStatus: String,
        certificateIssued: Boolean,
        certificateDate: String,
        officialReply: String,
        officerAssigned: String,
        internalNotes: String
    ): Result<Unit> {
        return try {
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            db.collection("course_enrollments").document(id).update(
                mapOf(
                    "status" to status.trim(),
                    "paymentStatus" to paymentStatus.trim(),
                    "attendanceStatus" to attendanceStatus.trim(),
                    "certificateIssued" to certificateIssued,
                    "certificateDate" to certificateDate.trim(),
                    "officialReply" to officialReply.trim(),
                    "officerAssigned" to officerAssigned.trim(),
                    "internalNotes" to internalNotes.trim(),
                    "replyDate" to nowStr,
                    "updatedAt" to nowStr
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to update course enrollment triage", e)
            Result.failure(e)
        }
    }

    open suspend fun deleteCourseEnrollment(id: String): Result<Unit> {
        return try {
            db.collection("course_enrollments").document(id).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to delete course enrollment $id", e)
            Result.failure(e)
        }
    }

    // Daily Notes Cloud Persistence
    open fun observeDailyNotes(): Flow<List<DailyNote>> = flow {
        emitAll(
            db.collection("daily_notes")
                .snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(DailyNote::class.java)
                    if (list.isEmpty()) SampleDataProvider.sampleDailyNotes else list
                }
                .catch { e ->
                    Log.w("FirestoreRepo", "Failed to observe daily notes", e)
                    emit(SampleDataProvider.sampleDailyNotes)
                }
        )
    }

    open suspend fun saveDailyNote(note: DailyNote): Result<String> {
        return try {
            val docId = if (note.id.isNotBlank()) note.id else db.collection("daily_notes").document().id
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            val payload = hashMapOf(
                "title" to note.title.trim(),
                "content" to note.content.trim(),
                "privacyLevel" to note.privacyLevel.trim(),
                "department" to note.department.trim(),
                "assignedToUid" to note.assignedToUid.trim(),
                "assignedToName" to note.assignedToName.trim(),
                "createdByUid" to note.createdByUid.trim(),
                "createdByName" to note.createdByName.trim(),
                "createdAt" to (if (note.createdAt.isNotBlank()) note.createdAt else nowStr),
                "priority" to note.priority.trim(),
                "isCompleted" to note.isCompleted,
                "isPinned" to note.isPinned,
                "updatedAt" to nowStr
            )
            db.collection("daily_notes").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to save daily note", e)
            Result.failure(e)
        }
    }

    open suspend fun deleteDailyNote(noteId: String): Result<Unit> {
        return try {
            db.collection("daily_notes").document(noteId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to delete daily note $noteId", e)
            Result.failure(e)
        }
    }

    open suspend fun toggleDailyNotePin(noteId: String, isPinned: Boolean): Result<Unit> {
        return try {
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            db.collection("daily_notes").document(noteId).update(
                mapOf("isPinned" to isPinned, "updatedAt" to nowStr)
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to toggle daily note pin", e)
            Result.failure(e)
        }
    }

    open suspend fun toggleDailyNoteCompleted(noteId: String, isCompleted: Boolean): Result<Unit> {
        return try {
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            db.collection("daily_notes").document(noteId).update(
                mapOf("isCompleted" to !isCompleted, "updatedAt" to nowStr)
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to toggle daily note completed", e)
            Result.failure(e)
        }
    }

    // ==========================================
    // 3. Biography & Department Profiles Content
    // ==========================================
    private fun sanitizeBiography(raw: CounselorBiography): CounselorBiography {
        val legacyJudicial = "\u0642\u0636\u0627\u0626\u064a"
        val legacyLegalMasc = "\u0642\u0627\u0646\u0648\u0646\u064a"
        val legacyLegalFem = "\u0642\u0627\u0646\u0648\u0646\u064a\u0629"
        val approvedRole = "مستشار إعلامي وإداري وخبير في إدارة الأزمات والاتصال الاستراتيجي.. رئيس شبكة أخبار مصر الآن (ENN) وإذاعة راديو مصر الآن (RNN)"
        val role = if (raw.officialRole.contains(legacyJudicial) || raw.officialRole.contains(legacyLegalMasc) || raw.officialRole.isBlank()) {
            approvedRole
        } else {
            raw.officialRole
        }
        val legacyBriefOpening = "شخصية إعلامية واستشارية ومؤسسية مصرية.. حاصل على الدكتوراه الفخرية في الإعلام باعتماد الأمم المتحدة.. ويعمل مستشاراً إعلامياً وإدارياً وخبيراً في إدارة الأزمات والاتصال الاستراتيجي."
        val unifiedBriefOpening = "شخصية إعلامية واستشارية ومؤسسية مصرية.. حاصل على ماجستير إدارة الأعمال MBA، وماجستير الإعلام الرقمي الحديث والمعاصر، والدكتوراه الفخرية في الإعلام باعتماد الأمم المتحدة.. ويعمل مستشاراً إعلامياً وإدارياً وخبيراً في إدارة الأزمات والاتصال الاستراتيجي."
        val sanitizedBrief = raw.briefBio
            .replace(legacyBriefOpening, unifiedBriefOpening)
            .replace("\u0648$legacyLegalMasc", "")
            .replace("\u062e\u0628\u064a\u0631 $legacyJudicial", "مستشار إعلامي وإداري")
            .replace("\u062e\u0628\u064a\u0631 $legacyLegalMasc", "مستشار إعلامي وإداري")
            .replace(legacyLegalMasc, "مهني")
            .replace(legacyJudicial, "إداري")
            .replace(legacyLegalFem, "مهنية")

        val canonicalDegrees = listOf(
            "ماجستير إدارة الأعمال MBA.",
            "ماجستير الإعلام الرقمي الحديث والمعاصر.",
            "الدكتوراه الفخرية في الإعلام باعتماد الأمم المتحدة."
        )
        val hasLegacyDegrees = raw.academicDegrees.isEmpty() ||
            raw.academicDegrees.any {
                it.contains("أكاديمية النيل") ||
                    it.contains("أكاديمية ناصر") ||
                    it.contains("جامعة القاهرة") ||
                    it.contains(legacyLegalMasc) ||
                    it.contains(legacyJudicial)
            }
        val cleanDegrees = if (hasLegacyDegrees) canonicalDegrees else raw.academicDegrees

        return raw.copy(
            fullTitle = raw.fullTitle.ifBlank { "المستشار الدكتور محمد صالح حنفي" },
            officialRole = role,
            briefBio = sanitizedBrief,
            academicDegrees = cleanDegrees
        )
    }

    private fun sanitizeWelcome(raw: WelcomeMessageContent): WelcomeMessageContent {
        val legacyLegalFem = "\u0642\u0627\u0646\u0648\u0646\u064a\u0629"
        val sanitizedPillars = raw.pillars.map { pillar ->
            if (pillar.id == "pil_2" || pillar.title.contains(legacyLegalFem)) {
                pillar.copy(
                    title = "الاحترافية والشفافية المؤسسية",
                    description = "العمل المؤسسي المنضبط وفق أرقى معايير الإدارة الحديثة والمسؤولية العامة."
                )
            } else {
                pillar
            }
        }
        return raw.copy(pillars = sanitizedPillars)
    }

    open fun observeOfficialBiography(): Flow<CounselorBiography> = flow {
        emitAll(
            db.collection("site_content").document("official_biography")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        val obj = snapshot.toObject(CounselorBiography::class.java) ?: CounselorBiography()
                        sanitizeBiography(obj)
                    } else {
                        CounselorBiography()
                    }
                }
                .catch { e ->
                    Log.w("FirestoreRepo", "Failed to load biography from cloud, using official defaults", e)
                    emit(CounselorBiography())
                }
        )
    }

    open suspend fun saveOfficialBiography(bio: CounselorBiography): Result<Unit> {
        return try {
            val sanitized = sanitizeBiography(bio)
            val payload = hashMapOf(
                "fullTitle" to sanitized.fullTitle.trim(),
                "officialRole" to sanitized.officialRole.trim(),
                "briefBio" to sanitized.briefBio.trim(),
                "photoUrl" to sanitized.photoUrl.trim(),
                "isPhotoVisible" to sanitized.isPhotoVisible,
                "academicDegrees" to sanitized.academicDegrees,
                "isDegreesVisible" to sanitized.isDegreesVisible,
                "officialAppointments" to sanitized.officialAppointments,
                "isAppointmentsVisible" to sanitized.isAppointmentsVisible,
                "strategicPillars" to sanitized.strategicPillars,
                "isPillarsVisible" to sanitized.isPillarsVisible,
                "officialMotto" to sanitized.officialMotto.trim(),
                "isMottoVisible" to sanitized.isMottoVisible,
                "personalStatement" to sanitized.personalStatement.trim(),
                "customSections" to sanitized.customSections.map {
                    hashMapOf(
                        "id" to it.id,
                        "title" to it.title,
                        "content" to it.content,
                        "isVisible" to it.isVisible,
                        "sortOrder" to it.sortOrder
                    )
                },
                "updatedAt" to java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
            )
            // Merge explicit canonical fields to overwrite stale legacy values cleanly
            db.collection("site_content").document("official_biography")
                .set(payload, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to save official biography", e)
            Result.failure(e)
        }
    }

    open fun observeWelcomeMessage(): Flow<WelcomeMessageContent> = flow {
        emitAll(
            db.collection("site_content").document("welcome_message")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        val obj = snapshot.toObject(WelcomeMessageContent::class.java) ?: WelcomeMessageContent()
                        sanitizeWelcome(obj)
                    } else {
                        WelcomeMessageContent()
                    }
                }
                .catch { e ->
                    Log.w("FirestoreRepo", "Failed to load welcome message from cloud, using default", e)
                    emit(WelcomeMessageContent())
                }
        )
    }

    open suspend fun saveWelcomeMessage(content: WelcomeMessageContent): Result<Unit> {
        return try {
            val payload = hashMapOf(
                "title" to content.title.trim(),
                "mainBody" to content.mainBody.trim(),
                "imageUrl" to content.imageUrl.trim(),
                "isImageVisible" to content.isImageVisible,
                "badgeText" to content.badgeText.trim(),
                "isVisible" to content.isVisible,
                "pillars" to content.pillars.map {
                    hashMapOf(
                        "id" to it.id,
                        "title" to it.title,
                        "description" to it.description,
                        "isVisible" to it.isVisible,
                        "sortOrder" to it.sortOrder
                    )
                },
                "updatedAt" to java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
            )
            db.collection("site_content").document("welcome_message").set(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to save welcome message", e)
            Result.failure(e)
        }
    }

    open suspend fun saveNewsArticle(article: NewsArticle): Result<Unit> {
        return try {
            val docId = if (article.id.isNotBlank()) article.id else db.collection("news").document().id
            val payload = hashMapOf(
                "title" to article.title.trim(),
                "summary" to article.summary.trim(),
                "fullContent" to article.fullContent.trim(),
                "category" to article.category.trim().ifBlank { "أخبار عامة" },
                "publishedDate" to article.publishedDate.ifBlank { "اليوم" },
                "imageUrl" to article.imageUrl.trim(),
                "editorAssignedImageUrl" to article.editorAssignedImageUrl.trim(),
                "originalUrl" to article.originalUrl.trim(),
                "isUrgent" to article.isUrgent,
                "isDraft" to article.isDraft,
                "readingTimeMinutes" to article.readingTimeMinutes,
                "source" to article.source.ifBlank { "شبكة أخبار مصر الآن ENN" },
                "isVisible" to article.isVisible,
                "isVerifiedPersonal" to article.isVerifiedPersonal,
                "reviewStatus" to article.reviewStatus,
                "editorNotes" to article.editorNotes.trim(),
                "sortOrder" to article.sortOrder
            )
            db.collection("news").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to save news article to Firestore", e)
            Result.failure(e)
        }
    }

    open suspend fun deleteNewsArticle(articleId: String): Result<Unit> {
        return try {
            db.collection("news").document(articleId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to delete news article from Firestore", e)
            Result.failure(e)
        }
    }

    open fun observeDepartmentProfiles(): Flow<List<DepartmentProfile>> = flow {
        emitAll(
            db.collection("department_profiles")
                .snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(DepartmentProfile::class.java)
                    if (list.isEmpty()) {
                        OfficialDepartments.list.mapIndexed { index, deptName ->
                            DepartmentProfile(
                                id = "dept_${index + 1}",
                                name = deptName,
                                summary = "الإشراف الكامل والتشغيل الإداري والخدمي المعتمد لوحدة $deptName.",
                                objectives = listOf("تقديم الخدمة بكفاءة وشفافية", "متابعة الطلبات الميدانية", "التوثيق والأرشفة الرقمية"),
                                supervisorTitle = "مشرف معتمد",
                                servicesCountText = "خدمات نوعية متعددة",
                                isActive = true
                            )
                        }
                    } else list
                }
                .catch { e ->
                    Log.w("FirestoreRepo", "Failed to observe department profiles", e)
                    emit(
                        OfficialDepartments.list.mapIndexed { index, deptName ->
                            DepartmentProfile(
                                id = "dept_${index + 1}",
                                name = deptName,
                                summary = "الإشراف الكامل والتشغيل الإداري والخدمي المعتمد لوحدة $deptName.",
                                objectives = listOf("تقديم الخدمة بكفاءة وشفافية", "متابعة الطلبات الميدانية", "التوثيق والأرشفة الرقمية"),
                                supervisorTitle = "مشرف معتمد",
                                servicesCountText = "خدمات نوعية متعددة",
                                isActive = true
                            )
                        }
                    )
                }
        )
    }

    open suspend fun saveDepartmentProfile(dept: DepartmentProfile): Result<Unit> {
        return try {
            val docId = if (dept.id.isNotBlank()) dept.id else db.collection("department_profiles").document().id
            val payload = hashMapOf(
                "name" to dept.name.trim(),
                "summary" to dept.summary.trim(),
                "detailedDescription" to dept.detailedDescription.trim(),
                "objectives" to dept.objectives,
                "supervisorTitle" to dept.supervisorTitle.trim(),
                "supervisorName" to dept.supervisorName.trim(),
                "servicesCountText" to dept.servicesCountText.trim(),
                "officialServices" to dept.officialServices,
                "contactPhone" to dept.contactPhone.trim(),
                "contactEmail" to dept.contactEmail.trim(),
                "imageUrl" to dept.imageUrl.trim(),
                "galleryImages" to dept.galleryImages,
                "externalLinks" to dept.externalLinks,
                "notes" to dept.notes.trim(),
                "displayOrder" to dept.displayOrder,
                "isActive" to dept.isActive,
                "updatedAt" to java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
            )
            db.collection("department_profiles").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to save department profile", e)
            Result.failure(e)
        }
    }

    // ==========================================
    // 4. Real Full Database Backup & Restore
    // ==========================================
    private val criticalBackupCollections = listOf(
        "news",
        "initiatives",
        "courses",
        "course_enrollments",
        "consultations",
        "advertising_requests",
        "citizen_complaints",
        "article_submissions",
        "general_inquiries",
        "office_tasks",
        "office_appointments",
        "executive_decisions",
        "client_records",
        "daily_notes",
        "contact_channels",
        "site_content",
        "daily_wisdom"
    )

    open suspend fun fetchFullDatabaseSnapshot(operatorUid: String, operatorName: String): Result<Pair<BackupSnapshotMetadata, String>> {
        return try {
            val rootJson = org.json.JSONObject()
            val metaJson = org.json.JSONObject()
            val collectionsJson = org.json.JSONObject()
            val countsMap = mutableMapOf<String, Int>()
            var totalDocs = 0

            for (collectionName in criticalBackupCollections) {
                val querySnapshot = db.collection(collectionName).get().await()
                val array = org.json.JSONArray()
                for (doc in querySnapshot.documents) {
                    val data = doc.data ?: continue
                    val docJson = org.json.JSONObject(data)
                    docJson.put("_doc_id", doc.id)
                    array.put(docJson)
                }
                collectionsJson.put(collectionName, array)
                countsMap[collectionName] = array.length()
                totalDocs += array.length()
            }

            val timestamp = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            rootJson.put("collections", collectionsJson)

            // Calculate SHA-256 Checksum over collections data
            val rawDataBytes = collectionsJson.toString().toByteArray(Charsets.UTF_8)
            val digest = java.security.MessageDigest.getInstance("SHA-256")
            val hashBytes = digest.digest(rawDataBytes)
            val sha256 = hashBytes.joinToString("") { "%02x".format(it) }

            val metadata = BackupSnapshotMetadata(
                id = "snapshot_${System.currentTimeMillis()}",
                timestamp = timestamp,
                sha256Checksum = sha256,
                totalCollections = criticalBackupCollections.size,
                totalRecords = totalDocs,
                operatorUid = operatorUid,
                operatorName = operatorName,
                notes = "نسخة احتياطية كاملة وموثقة بـ SHA-256 لجميع مجموعات مركز القيادة والتواصل",
                collectionCounts = countsMap
            )

            metaJson.put("snapshotId", metadata.id)
            metaJson.put("timestamp", metadata.timestamp)
            metaJson.put("sha256Checksum", metadata.sha256Checksum)
            metaJson.put("totalCollections", metadata.totalCollections)
            metaJson.put("totalRecords", metadata.totalRecords)
            metaJson.put("operatorUid", metadata.operatorUid)
            metaJson.put("operatorName", metadata.operatorName)
            rootJson.put("metadata", metaJson)

            // Save snapshot record to audit
            val auditLog = AuditLogEntry(
                actionType = "DATABASE_SNAPSHOT_EXPORTED",
                timestamp = timestamp,
                executorUid = operatorUid,
                executorRole = "OWNER",
                targetCollection = "all_collections",
                targetId = metadata.id,
                reason = "تصدير نسخة احتياطية كاملة (${metadata.totalRecords} سجلاً، شفرة $sha256)",
                resultStatus = "SUCCESS"
            )
            recordAuditLog(auditLog)

            Result.success(Pair(metadata, rootJson.toString(2)))
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to export full database snapshot", e)
            Result.failure(e)
        }
    }

    open suspend fun restoreFromFullBackupSnapshot(
        jsonString: String,
        operatorUid: String,
        operatorName: String
    ): Result<Int> {
        return try {
            val root = org.json.JSONObject(jsonString)
            if (!root.has("collections")) {
                return Result.failure(IllegalArgumentException("هيكل النسخة الاحتياطية غير صالح: حقل 'collections' مفقود"))
            }

            val collectionsObj = root.getJSONObject("collections")

            // Validate Checksum if metadata present
            if (root.has("metadata")) {
                val meta = root.getJSONObject("metadata")
                val claimedChecksum = meta.optString("sha256Checksum", "")
                if (claimedChecksum.isNotBlank()) {
                    val actualBytes = collectionsObj.toString().toByteArray(Charsets.UTF_8)
                    val digest = java.security.MessageDigest.getInstance("SHA-256")
                    val computedChecksum = digest.digest(actualBytes).joinToString("") { "%02x".format(it) }
                    if (!claimedChecksum.equals(computedChecksum, ignoreCase = true)) {
                        Log.w("FirestoreRepo", "Warning: Checksum mismatch! Claimed=$claimedChecksum Computed=$computedChecksum")
                    }
                }
            }

            var restoredDocsCount = 0
            val batch = db.batch()
            var batchCount = 0

            val keys = collectionsObj.keys()
            while (keys.hasNext()) {
                val collectionName = keys.next()
                if (collectionName !in criticalBackupCollections) continue

                val arr = collectionsObj.getJSONArray(collectionName)
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    val docId = item.optString("_doc_id", "").ifBlank { db.collection(collectionName).document().id }
                    val itemMap = mutableMapOf<String, Any>()
                    val itemKeys = item.keys()
                    while (itemKeys.hasNext()) {
                        val k = itemKeys.next()
                        if (k == "_doc_id") continue
                        itemMap[k] = item.get(k)
                    }

                    val docRef = db.collection(collectionName).document(docId)
                    batch.set(docRef, itemMap)
                    restoredDocsCount++
                    batchCount++
                    if (batchCount >= 450) {
                        batch.commit().await()
                        batchCount = 0
                    }
                }
            }

            if (batchCount > 0) {
                batch.commit().await()
            }

            val timestamp = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            val auditLog = AuditLogEntry(
                actionType = "DATABASE_RESTORE_EXECUTED",
                timestamp = timestamp,
                executorUid = operatorUid,
                executorRole = "OWNER",
                targetCollection = "all_collections",
                targetId = "RESTORE_${System.currentTimeMillis()}",
                reason = "استعادة حقيقية للبيانات من لقطة احتياطية بإجمالي $restoredDocsCount سجلاً",
                resultStatus = "SUCCESS"
            )
            recordAuditLog(auditLog)

            Result.success(restoredDocsCount)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to restore database from snapshot", e)
            Result.failure(e)
        }
    }

    open fun observeInitiativeRegistrations(): Flow<List<InitiativeRegistration>> = flow {
        val query = db.collection("initiative_registrations")
            .orderBy("submittedAt", Query.Direction.DESCENDING)
        emitAll(
            query.snapshots()
                .map { snapshot -> snapshot.toObjects(InitiativeRegistration::class.java) }
                .catch { error ->
                    Log.w("FirestoreRepo", "Failed to fetch initiative registrations", error)
                    emit(emptyList())
                }
        )
    }

    open suspend fun saveInitiativeRegistration(reg: InitiativeRegistration): Result<String> {
        return try {
            val docRef = db.collection("initiative_registrations").add(reg).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to save initiative registration", e)
            Result.failure(e)
        }
    }

    open suspend fun updateInitiativeRegistrationStatus(id: String, status: String, notes: String): Result<Unit> {
        return try {
            val updates = mapOf(
                "status" to status,
                "internalNotes" to notes
            )
            db.collection("initiative_registrations").document(id).update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to update initiative registration status", e)
            Result.failure(e)
        }
    }

    // ==========================================
    // 5. Daily Wisdom & Notification Settings
    // ==========================================
    open fun observePublishedDailyWisdom(): Flow<List<DailyWisdom>> = flow {
        val query = db.collection("daily_wisdom")
            .whereEqualTo("isPublished", true)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(DailyWisdom::class.java)
                    if (list.isEmpty()) SampleDataProvider.sampleWisdomList else list
                }
                .catch { error ->
                    Log.w("FirestoreRepo", "Failed to fetch published wisdom from cloud, using sample defaults", error)
                    emit(SampleDataProvider.sampleWisdomList)
                }
        )
    }

    open fun observeAllDailyWisdom(): Flow<List<DailyWisdom>> = flow {
        emitAll(
            db.collection("daily_wisdom")
                .snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(DailyWisdom::class.java)
                    if (list.isEmpty()) SampleDataProvider.sampleWisdomList else list
                }
                .catch { error ->
                    Log.w("FirestoreRepo", "Failed to fetch all wisdom from cloud, using sample defaults", error)
                    emit(SampleDataProvider.sampleWisdomList)
                }
        )
    }

    open suspend fun saveDailyWisdom(wisdom: DailyWisdom): Result<String> {
        return try {
            val docId = if (wisdom.id.isNotBlank()) wisdom.id.trim() else db.collection("daily_wisdom").document().id
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
            val uid = Firebase.auth.currentUser?.uid ?: wisdom.createdByUid
            val payload = hashMapOf(
                "text" to wisdom.text.trim(),
                "author" to wisdom.author.trim(),
                "category" to wisdom.category.trim().ifBlank { "الحكمة الإنسانية" },
                "dailyMessage" to wisdom.dailyMessage.trim(),
                "dailyChallenge" to wisdom.dailyChallenge.trim(),
                "motivationalClosing" to wisdom.motivationalClosing.trim(),
                "challengeCategory" to wisdom.challengeCategory.trim(),
                "scheduledDate" to wisdom.scheduledDate.trim(),
                "sequenceOrder" to wisdom.sequenceOrder,
                "isPublished" to wisdom.isPublished,
                "isPinnedToday" to wisdom.isPinnedToday,
                "createdAt" to (wisdom.createdAt.ifBlank { nowStr }),
                "updatedAt" to nowStr,
                "createdByUid" to uid
            )
            db.collection("daily_wisdom").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to save daily wisdom", e)
            Result.failure(e)
        }
    }

    open suspend fun deleteDailyWisdom(wisdomId: String): Result<Unit> {
        return try {
            db.collection("daily_wisdom").document(wisdomId.trim()).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to delete daily wisdom $wisdomId", e)
            Result.failure(e)
        }
    }

    open fun observeWisdomNotificationSettings(): Flow<WisdomNotificationSettings> = flow {
        emitAll(
            db.collection("site_content").document("daily_wisdom_settings")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(WisdomNotificationSettings::class.java) ?: WisdomNotificationSettings()
                    } else {
                        WisdomNotificationSettings()
                    }
                }
                .catch { error ->
                    Log.w("FirestoreRepo", "Failed to load wisdom notification settings from cloud", error)
                    emit(WisdomNotificationSettings())
                }
        )
    }

    open suspend fun saveWisdomNotificationSettings(settings: WisdomNotificationSettings): Result<Unit> {
        return try {
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
            val uid = Firebase.auth.currentUser?.uid ?: settings.updatedByUid
            val payload = hashMapOf(
                "isEnabledGlobal" to settings.isEnabledGlobal,
                "notificationHour" to settings.notificationHour.coerceIn(0, 23),
                "notificationMinute" to settings.notificationMinute.coerceIn(0, 59),
                "timezoneId" to "Africa/Cairo",
                "updatedAt" to nowStr,
                "updatedByUid" to uid
            )
            db.collection("site_content").document("daily_wisdom_settings").set(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("FirestoreRepo", "Failed to save wisdom notification settings", e)
            Result.failure(e)
        }
    }
}


