package com.example.model

import androidx.annotation.DrawableRes
import com.example.R

/**
 * تصنيف الكيانات الرسمية الاثني عشر في منظومة المستشار الدكتور محمد صالح حنفي.
 */
enum class EntityCategory(val labelArabic: String) {
    MEDIA_NETWORK("إعلامي وصحفي"),
    SYNDICATE_UNION("نقابي ومهني"),
    POLITICAL_COALITION("سياسي ووطني"),
    NATIONAL_CAMPAIGN("حملة وطنية"),
    COMMUNITY_INITIATIVE("مبادرة مجتمعية")
}

/**
 * المسار التفاعلي المخصص لكل كيان عند فتحه من الدليل الرسمي.
 */
enum class EntitySpecialRoute {
    STANDARD,
    MEDIA_UNION_PORTAL,
    RADIO_EGYPT_NOW,
    ENN_NEWS_CENTER
}

/**
 * حالة صلاحية الإدارة والتفويض المستقبلي (مقتصرة على OWNER حالياً وغير مفعّلة للتفويض).
 */
enum class EntityDelegationStatus(val labelArabic: String) {
    OWNER_ONLY_ACTIVE("إدارة حصرية للمالك OWNER حالياً"),
    DELEGATION_RESERVED_DISABLED("التفويض مجهّز معمارياً وغير مفعّل")
}

/**
 * بنية بيانات جاهزة للتفويض المستقبلي لإدارة كيان محدد بقرار المالك.
 * ملاحظة معمارية: الحقل isEnabled مقيد بقيمة false في المرحلة الثالثة ولا يُفعّل إلا باعتماد لاحق.
 */
data class EntityDelegationSlot(
    val entityId: String = "",
    val roleLabel: String = "منسق كيان مفوّض (مستقبلي)",
    val assignedAdminUid: String = "",
    val assignedAdminEmail: String = "",
    val assignedAdminName: String = "",
    val allowedCapabilities: List<String> = listOf("EDIT_ENTITY_OVERVIEW", "PUBLISH_ENTITY_UPDATE"),
    val isEnabled: Boolean = false,
    val delegatedByOwnerUid: String = "",
    val architectureNote: String = "مجهّز للتفعيل المستقبلي بقرار المالك فقط — غير مفعّل حالياً"
)

data class EntityAnnouncement(
    val id: String = "",
    val entityId: String = "",
    val title: String = "",
    val summary: String = "",
    val date: String = "",
    val isPinned: Boolean = false
)

data class OfficialEntity(
    val id: String = "",
    val slug: String = "",
    val displayOrder: Int = 0,
    val name: String = "",
    val shortName: String = "",
    val tagline: String = "",
    val category: EntityCategory = EntityCategory.COMMUNITY_INITIATIVE,
    val status: String = "نشطة ومستمرة",
    val summary: String = "",
    val vision: String = "",
    val objectives: List<String> = emptyList(),
    val beneficiariesOrScope: String = "",
    val logoKey: String = "",
    val externalUrl: String = "",
    val facebookUrl: String = "",
    val isVisible: Boolean = true,
    val isFeatured: Boolean = true,
    val specialRoute: EntitySpecialRoute = EntitySpecialRoute.STANDARD,
    val announcements: List<EntityAnnouncement> = emptyList(),
    val delegationStatus: EntityDelegationStatus = EntityDelegationStatus.OWNER_ONLY_ACTIVE,
    val futureDelegationSlot: EntityDelegationSlot = EntityDelegationSlot(),
    val updatedAt: String = ""
) {
    fun toInitiativeItem(): InitiativeItem = InitiativeItem(
        id = id,
        name = name,
        description = summary,
        objectives = objectives.joinToString(" • "),
        status = status,
        beneficiariesCount = beneficiariesOrScope,
        imageUrl = logoKey
    )
}

data class MediaUnionApplication(
    val id: String = "",
    val referenceCode: String = "",
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val governorate: String = "",
    val mediaSpecialty: String = "الصحافة الإلكترونية",
    val organizationOrPlatform: String = "",
    val yearsOfExperience: String = "",
    val portfolioUrl: String = "",
    val membershipType: String = "عضو عامل",
    val notes: String = "",
    val submittedAt: String = "",
    val status: String = "قيد المراجعة لدى لجنة القيد",
    val reviewerNotes: String = ""
)

object MediaUnionConstants {
    val membershipTypes = listOf(
        "عضو عامل",
        "عضو منتسب",
        "عضو شرفي / قيادي",
        "متدرب إعلامي"
    )

    val mediaSpecialties = listOf(
        "الصحافة الإلكترونية",
        "الصحافة المطبوعة",
        "الإذاعة والتلفزيون",
        "الإعداد والتقديم البرامجي",
        "الإعلام الرقمي وصناعة المحتوى",
        "العلاقات العامة والاتصال المؤسسي",
        "التصوير الصحفي والمونتاج"
    )

    val reviewStatuses = listOf(
        "قيد المراجعة لدى لجنة القيد",
        "مقبول مبدئياً",
        "مطلوب استكمال مستندات",
        "معتمد كعضو مؤسس",
        "معتذر عن القبول"
    )
}

data class RadioProgramItem(
    val id: String = "",
    val title: String = "",
    val host: String = "",
    val schedule: String = "",
    val category: String = "",
    val description: String = ""
)

data class RadioStationConfig(
    val stationName: String = "إذاعة راديو مصر الآن (RNN)",
    val tagline: String = "صوت الوعي الوطني والإعلام المهني المسؤول",
    val broadcastStatus: String = "قيد التجهيز التشغيلي للبث المباشر",
    val isLiveStreamConfigured: Boolean = false,
    val liveStreamUrl: String = "",
    val officialNotice: String = "يجري حالياً استكمال التجهيزات الفنية واعتماد رابط البث المباشر الرسمي؛ وسيُفعّل مشغل الاستماع المباشر فور اعتماده من المالك دون أي روابط تجريبية أو وهمية.",
    val programs: List<RadioProgramItem> = DefaultRadioPrograms.list,
    val updatedAt: String = ""
) {
    val hasValidLiveStream: Boolean
        get() = isLiveStreamConfigured &&
            (liveStreamUrl.trim().startsWith("https://") || liveStreamUrl.trim().startsWith("http://"))
}

object DefaultRadioPrograms {
    val list: List<RadioProgramItem> = listOf(
        RadioProgramItem(
            id = "rnn_prog_1",
            title = "نبض المواطن",
            host = "فريق التحرير الإذاعي – RNN",
            schedule = "الأحد والثلاثاء • 07:00 مساءً بتوقيت القاهرة",
            category = "خدمي ومجتمعي",
            description = "مساحة إذاعية مباشرة لعرض شكاوى المواطنين ومبادرات التكافل والتواصل الميداني مع الجهات المعنية."
        ),
        RadioProgramItem(
            id = "rnn_prog_2",
            title = "ملفات القيادة وإدارة الأزمات",
            host = "المستشار د. محمد صالح حنفي",
            schedule = "الاثنين • 09:00 مساءً بتوقيت القاهرة",
            category = "استراتيجي وحواري",
            description = "تحليلات معمّقة حول الاتصال الاستراتيجي، إدارة السمعة المؤسسية، وتفنيد الشائعات بمهنية ومسؤولية."
        ),
        RadioProgramItem(
            id = "rnn_prog_3",
            title = "شباب مصر 2030",
            host = "وحدة تمكين الشباب والقيادات",
            schedule = "الأربعاء • 08:00 مساءً بتوقيت القاهرة",
            category = "تنموي وشبابي",
            description = "تسليط الضوء على النماذج الشبابية الملهمة والمشروعات التنموية ومبادرات التغيير الإيجابي في المحافظات."
        ),
        RadioProgramItem(
            id = "rnn_prog_4",
            title = "قيم وأخلاق",
            host = "مبادرة أنفعكم للناس",
            schedule = "الخميس • 06:30 مساءً بتوقيت القاهرة",
            category = "قيمي وأسري",
            description = "حلقات توعوية لإحياء القيم المجتمعية وتماسك الأسرة المصرية ونشر ثقافة التضامن الإنساني."
        )
    )
}

/**
 * السجل المرجعي الرسمي للكيانات الاثني عشر المعتمدة وشعاراتها الأصلية.
 * - يستبعد نهائياً «قاوم أنت مش لوحدك» من القائمة النشطة.
 * - يعتمد شعار «مبادرة معاً للتغيير» الملون فقط.
 * - يعتمد شعار «شبكة أخبار مصر الآن ENN» الموجود بالفعل في الموارد (ic_enn_logo).
 */
object OfficialEntityCatalog {

    const val LOGO_ANFAAKUM = "logo_entity_anfaakum"
    const val LOGO_ANTI_CORRUPTION = "logo_entity_anti_corruption"
    const val LOGO_FUTURE_LEADERS_2030 = "logo_entity_future_leaders_2030"
    const val LOGO_ENN = "ic_enn_logo"
    const val LOGO_EGYPT_WITHOUT_CANCER = "logo_entity_egypt_without_cancer"
    const val LOGO_EGYPTIAN_LEADERS_PARTY = "logo_entity_egyptian_leaders_party"
    const val LOGO_ANTI_HARASSMENT = "logo_entity_anti_harassment"
    const val LOGO_TOGETHER_FOR_CHANGE = "logo_entity_together_for_change"
    const val LOGO_LESSA_ELDONIA_BKHAIR = "logo_entity_lessa_eldonia_bkhair"
    const val LOGO_RADIO_RNN = "logo_entity_radio_rnn"
    const val LOGO_MEDIA_UNION = "logo_entity_media_union"
    const val LOGO_TAWAZON = "logo_entity_tawazon"

    @DrawableRes
    fun resolveLogoRes(logoKey: String): Int = when (logoKey.trim().lowercase()) {
        LOGO_ANFAAKUM -> R.drawable.logo_entity_anfaakum
        LOGO_ANTI_CORRUPTION -> R.drawable.logo_entity_anti_corruption
        LOGO_FUTURE_LEADERS_2030 -> R.drawable.logo_entity_future_leaders_2030
        LOGO_ENN -> R.drawable.ic_enn_logo
        LOGO_EGYPT_WITHOUT_CANCER -> R.drawable.logo_entity_egypt_without_cancer
        LOGO_EGYPTIAN_LEADERS_PARTY -> R.drawable.logo_entity_egyptian_leaders_party
        LOGO_ANTI_HARASSMENT -> R.drawable.logo_entity_anti_harassment
        LOGO_TOGETHER_FOR_CHANGE -> R.drawable.logo_entity_together_for_change
        LOGO_LESSA_ELDONIA_BKHAIR -> R.drawable.logo_entity_lessa_eldonia_bkhair
        LOGO_RADIO_RNN -> R.drawable.logo_entity_radio_rnn
        LOGO_MEDIA_UNION -> R.drawable.logo_entity_media_union
        LOGO_TAWAZON -> R.drawable.logo_entity_tawazon
        else -> R.drawable.msh_official_logo
    }

    @DrawableRes
    fun resolveLogoForEntityOrInitiative(idOrKey: String, name: String): Int {
        val k = idOrKey.trim().lowercase()
        val n = name.trim()
        return when {
            k == LOGO_ANFAAKUM || k == "entity_anfaakum" || k == "init-1" || n.contains("أنفعكم") -> R.drawable.logo_entity_anfaakum
            k == LOGO_ANTI_CORRUPTION || k == "entity_anti_corruption" || n.contains("الفساد") -> R.drawable.logo_entity_anti_corruption
            k == LOGO_FUTURE_LEADERS_2030 || k == "entity_future_leaders_2030" || n.contains("ائتلاف") || n.contains("2030") -> R.drawable.logo_entity_future_leaders_2030
            k == LOGO_ENN || k == "entity_enn_network" || n.contains("أخبار مصر") || n.contains("ENN") -> R.drawable.ic_enn_logo
            k == LOGO_EGYPT_WITHOUT_CANCER || k == "entity_egypt_without_cancer" || k == "init-4" || n.contains("سرطان") -> R.drawable.logo_entity_egypt_without_cancer
            k == LOGO_EGYPTIAN_LEADERS_PARTY || k == "entity_egyptian_leaders_party" || n.contains("حزب القيادات") -> R.drawable.logo_entity_egyptian_leaders_party
            k == LOGO_ANTI_HARASSMENT || k == "entity_anti_harassment" || k == "init-6" || n.contains("التحرش") || n.contains("الأطفال") -> R.drawable.logo_entity_anti_harassment
            k == LOGO_TOGETHER_FOR_CHANGE || k == "entity_together_for_change" || k == "init-2" || n.contains("للتغيير") -> R.drawable.logo_entity_together_for_change
            k == LOGO_LESSA_ELDONIA_BKHAIR || k == "entity_lessa_eldonia_bkhair" || k == "init-3" || n.contains("الدنيا بخير") -> R.drawable.logo_entity_lessa_eldonia_bkhair
            k == LOGO_RADIO_RNN || k == "entity_radio_rnn" || n.contains("راديو") || n.contains("RNN") -> R.drawable.logo_entity_radio_rnn
            k == LOGO_MEDIA_UNION || k == "entity_media_union" || n.contains("اتحاد إعلاميين") -> R.drawable.logo_entity_media_union
            k == LOGO_TAWAZON || k == "entity_tawazon" || k == "init-7" || n.contains("توازن") -> R.drawable.logo_entity_tawazon
            else -> R.drawable.msh_official_logo
        }
    }

    val entities: List<OfficialEntity> = listOf(
        OfficialEntity(
            id = "entity_anfaakum",
            slug = "anfaakum-lelnas",
            displayOrder = 1,
            name = "مبادرة أنفعكم للناس لإحياء القيم والأخلاق",
            shortName = "أنفعكم للناس",
            tagline = "قيمنا ننهض بها.. وبأخلاقنا نغيّر",
            category = EntityCategory.COMMUNITY_INITIATIVE,
            status = "نشطة ومستمرة",
            summary = "مبادرة مجتمعية شاملة لإحياء القيم والأخلاق وتفعيل التكافل الأسري ومساندة الشباب والأسر المتعففة بروح التعاون والترابط.",
            vision = "بناء مجتمع متماسك يسوده العطاء والاحترام والتكافل الإنساني المستدام.",
            objectives = listOf(
                "إحياء منظومة القيم والأخلاق الإيجابية في الأسرة والشارع المصري",
                "دعم الأسر المتعففة وتيسير متطلبات الحياة الكريمة للشباب",
                "نشر ثقافة التعاون والترابط المجتمعي بين كافة فئات المجتمع"
            ),
            beneficiariesOrScope = "نطاق جمهوري • المحافظات",
            logoKey = LOGO_ANFAAKUM,
            facebookUrl = "https://www.facebook.com/share/1F5YLRSGi3/",
            announcements = listOf(
                EntityAnnouncement(
                    id = "ann_anfaakum_1",
                    entityId = "entity_anfaakum",
                    title = "فتح باب التطوع والتنسيق الميداني للمرحلة الجديدة",
                    summary = "ترحب المبادرة بانضمام المتطوعين ومنسقي المحافظات للمشاركة في برامج التوعية والتكافل.",
                    date = "نوفمبر 2026",
                    isPinned = true
                )
            ),
            futureDelegationSlot = EntityDelegationSlot(entityId = "entity_anfaakum")
        ),
        OfficialEntity(
            id = "entity_anti_corruption",
            slug = "anti-corruption-campaign",
            displayOrder = 2,
            name = "الحملة الوطنية لمكافحة الفساد الإداري والمالي بمصر",
            shortName = "مكافحة الفساد",
            tagline = "نزاهة.. شفافية.. ومساءلة مؤسسية",
            category = EntityCategory.NATIONAL_CAMPAIGN,
            status = "حملة وطنية نشطة",
            summary = "حملة توعوية ورقابية مجتمعية تستهدف ترسيخ قيم النزاهة والشفافية الإدارية والمالية، وتعزيز وعي المواطنين بآليات الحوكمة الرشيدة.",
            vision = "مؤسسات أكثر شفافية وكفاءة تحمي المال العام وحقوق المواطنين.",
            objectives = listOf(
                "نشر ثقافة النزاهة والشفافية ومكافحة أوجه الفساد الإداري والمالي",
                "توعية المواطنين بمسارات الإبلاغ القانوني والرقابي المعتمدة",
                "دعم مبادرات الحوكمة والتحول الرقمي لتقليص فرص الفساد"
            ),
            beneficiariesOrScope = "توعية ورقابة مجتمعية",
            logoKey = LOGO_ANTI_CORRUPTION,
            facebookUrl = "https://www.facebook.com/share/1A6FCxoJ9E/",
            futureDelegationSlot = EntityDelegationSlot(entityId = "entity_anti_corruption")
        ),
        OfficialEntity(
            id = "entity_future_leaders_2030",
            slug = "future-leaders-2030",
            displayOrder = 3,
            name = "ائتلاف قادة المستقبل – قائمة مستقبل مصر 2030",
            shortName = "قادة المستقبل 2030",
            tagline = "معاً نحو مصر أقوى.. أكثر تنمية واستدامة",
            category = EntityCategory.POLITICAL_COALITION,
            status = "ائتلاف وطني نشط",
            summary = "ائتلاف وطني تنموي يجمع الكفاءات والقيادات الشبابية والمجتمعية للمساهمة الإيجابية في مسار التنمية المستدامة ورؤية مصر 2030.",
            vision = "إعداد جيل قيادي وطني واعٍ يشارك بفاعلية في صياغة مستقبل التنمية المستدامة.",
            objectives = listOf(
                "اكتشاف وتأهيل القيادات الشابة والكفاءات الوطنية في المحافظات",
                "تقديم رؤى ومبادرات عملية مساندة لأهداف التنمية المستدامة 2030",
                "تعزيز المشاركة المجتمعية الإيجابية والحوار الوطني البنّاء"
            ),
            beneficiariesOrScope = "قيادات وشباب المحافظات",
            logoKey = LOGO_FUTURE_LEADERS_2030,
            facebookUrl = "https://www.facebook.com/share/1EvtTNJhVh/",
            futureDelegationSlot = EntityDelegationSlot(entityId = "entity_future_leaders_2030")
        ),
        OfficialEntity(
            id = "entity_enn_network",
            slug = "egypt-now-news-enn",
            displayOrder = 4,
            name = "شبكة أخبار مصر الآن (ENN)",
            shortName = "شبكة أخبار مصر الآن",
            tagline = "تغطية إخبارية مهنية مسؤولة على مدار الساعة",
            category = EntityCategory.MEDIA_NETWORK,
            status = "منصة إعلامية عاملة",
            summary = "البوابة الإخبارية والشبكة الإعلامية الرسمية التي يرأسها المستشار الدكتور محمد صالح حنفي لتقديم التغطيات الصحفية، التحليلات، وبيانات الرأي العام بمهنية ومصداقية.",
            vision = "تقديم إعلام رقمي مصري رصين يلتزم بالدقة المهنية ويواجه الشائعات بالحقائق الموثّقة.",
            objectives = listOf(
                "تقديم الأخبار والتقارير الميدانية والتحليلات الموضوعية بدقة وسرعة",
                "إتاحة منصة رصينة لمقالات الرأي والبيانات الرسمية والتغطيات الوطنية",
                "تأهيل الكوادر الصحفية الشابة وفق معايير التحقق والتحرير المهني"
            ),
            beneficiariesOrScope = "بوابة إخبارية ومنصات رقمية",
            logoKey = LOGO_ENN,
            externalUrl = "https://egyptnownews.com/",
            facebookUrl = "https://www.facebook.com/share/1FF8XmuywA/",
            specialRoute = EntitySpecialRoute.ENN_NEWS_CENTER,
            futureDelegationSlot = EntityDelegationSlot(entityId = "entity_enn_network")
        ),
        OfficialEntity(
            id = "entity_egypt_without_cancer",
            slug = "egypt-without-cancer",
            displayOrder = 5,
            name = "مبادرة مصر بلا سرطان",
            shortName = "مصر بلا سرطان",
            tagline = "الوعي والكشف المبكر طوق نجاة وأمل جديد",
            category = EntityCategory.COMMUNITY_INITIATIVE,
            status = "نشطة ومستمرة",
            summary = "مبادرة إنسانية وصحية تستهدف نشر ثقافة الكشف المبكر عن الأورام وتقديم المساندة المعنوية والتوعوية والتوجيهية لمحاربي السرطان وأسرهم.",
            vision = "رفع معدلات الوعي بالكشف المبكر وتخفيف الأعباء النفسية والاجتماعية عن المرضى وذويهم.",
            objectives = listOf(
                "إطلاق حملات توعية مستمرة حول أهمية الفحص الدوري والكشف المبكر",
                "تقديم الدعم المعنوي والمجتمعي لمحاربي السرطان وأسرهم",
                "التنسيق مع المبادرات الصحية والمؤسسات الخيرية لتيسير الوصول للرعاية"
            ),
            beneficiariesOrScope = "توعية صحية ودعم إنساني",
            logoKey = LOGO_EGYPT_WITHOUT_CANCER,
            facebookUrl = "https://www.facebook.com/share/19raZWFkCb/",
            futureDelegationSlot = EntityDelegationSlot(entityId = "entity_egypt_without_cancer")
        ),
        OfficialEntity(
            id = "entity_egyptian_leaders_party",
            slug = "egyptian-leaders-party",
            displayOrder = 6,
            name = "حزب القيادات المصرية (تحت التأسيس)",
            shortName = "حزب القيادات المصرية",
            tagline = "قيادة واعية.. عمل مؤسسي.. ووطن قوي",
            category = EntityCategory.POLITICAL_COALITION,
            status = "تحت التأسيس",
            summary = "مشروع حزبي وطني تحت التأسيس يهدف إلى استقطاب الكفاءات المهنية والقيادية وبناء برنامج عملي متوازن للتنمية الإدارية والاقتصادية والاجتماعية.",
            vision = "ترسيخ ممارسة سياسية مؤسسية حديثة تقوم على الكفاءة والانتماء الوطني وخدمة المواطن.",
            objectives = listOf(
                "استكمال مسار التأسيس القانوني والتنظيمي وبناء الأمانات النوعية",
                "إعداد برامج ورؤى عملية في الإصلاح الإداري والتنمية المجتمعية",
                "تأهيل كوادر سياسية ومجتمعية قادرة على تمثيل قضايا المواطنين بمسؤولية"
            ),
            beneficiariesOrScope = "مشروع حزبي وطني تحت التأسيس",
            logoKey = LOGO_EGYPTIAN_LEADERS_PARTY,
            facebookUrl = "https://www.facebook.com/share/1Pi2QF6DiB/",
            futureDelegationSlot = EntityDelegationSlot(entityId = "entity_egyptian_leaders_party")
        ),
        OfficialEntity(
            id = "entity_anti_harassment",
            slug = "anti-harassment-child-protection",
            displayOrder = 7,
            name = "الحملة الوطنية ضد التحرش واضطهاد الأطفال",
            shortName = "حماية الطفولة ومكافحة التحرش",
            tagline = "طفولة آمنة.. مجتمع واعٍ يحمي أبناءه",
            category = EntityCategory.NATIONAL_CAMPAIGN,
            status = "حملة وطنية نشطة",
            summary = "حملة وطنية توعوية ومجتمعية للدفاع عن سلامة الأطفال ومناهضة التحرش والاضطهاد، وتوفير الإرشاد الأسري والتوجيه القانوني والنفسي الوقائي.",
            vision = "بيئة أسرية ومدرسية ومجتمعية آمنة تصون كرامة الطفل وتحمي النشء من أي انتهاك.",
            objectives = listOf(
                "رفع وعي الأسر والمؤسسات التعليمية بآليات حماية الأطفال والوقاية من التحرش",
                "تقديم التوجيه المجتمعي والإرشاد لطرق الإبلاغ الرسمية السريعة",
                "مناهضة التنمر والاضطهاد وبناء ثقافة احترام حقوق الطفل"
            ),
            beneficiariesOrScope = "حماية الأسرة والطفولة",
            logoKey = LOGO_ANTI_HARASSMENT,
            facebookUrl = "https://www.facebook.com/share/19mbMgFbLa/",
            futureDelegationSlot = EntityDelegationSlot(entityId = "entity_anti_harassment")
        ),
        OfficialEntity(
            id = "entity_together_for_change",
            slug = "together-for-change",
            displayOrder = 8,
            name = "مبادرة معاً للتغيير",
            shortName = "معاً للتغيير",
            tagline = "مجتمع واعٍ.. تنمية مستدامة.. مستقبل أفضل",
            category = EntityCategory.COMMUNITY_INITIATIVE,
            status = "نشطة ومستمرة",
            summary = "مبادرة وطنية تنموية لتمكين الشباب وصقل المهارات القيادية والاتصالية، وتحفيز العمل التطوعي المنظم لخدمة قضايا التنمية المستدامة.",
            vision = "شباب مبادر يمتلك أدوات الوعي والقيادة لصناعة تغيير إيجابي ملموس في مجتمعه.",
            objectives = listOf(
                "تأهيل الشباب بمهارات القيادة والحوار وإدارة المبادرات المجتمعية",
                "تعزيز ثقافة التطوع المسؤول والمشاركة في مشروعات التنمية المحلية",
                "ربط الطاقات الشبابية ببرامج التدريب والتوجيه المهني"
            ),
            beneficiariesOrScope = "الشباب والقيادات المجتمعية",
            logoKey = LOGO_TOGETHER_FOR_CHANGE,
            facebookUrl = "https://www.facebook.com/share/1G3ZexU8Hb/",
            futureDelegationSlot = EntityDelegationSlot(entityId = "entity_together_for_change")
        ),
        OfficialEntity(
            id = "entity_lessa_eldonia_bkhair",
            slug = "lessa-eldonia-bkhair",
            displayOrder = 9,
            name = "مبادرة لسة الدنيا بخير",
            shortName = "لسة الدنيا بخير",
            tagline = "أمل.. دعم.. تضامن.. حياة أفضل",
            category = EntityCategory.COMMUNITY_INITIATIVE,
            status = "نشطة ومستمرة",
            summary = "مبادرة تكافلية وإغاثية لنشر الأمل وتقديم المساندة الإنسانية والعينية للحالات الأولى بالرعاية والأسر الأكثر احتياجاً في القرى والمناطق المختلفة.",
            vision = "تعزيز روح التضامن الإنساني وإدخال البهجة والأمان على الأسر الأولى بالرعاية.",
            objectives = listOf(
                "تنظيم قوافل الدعم الإنساني والمساعدات العينية للأسر الأكثر احتياجاً",
                "ربط المقتدرين والمتطوعين بالحالات المستحقة بآلية منظمة وموثّقة",
                "تعزيز قيم الأمل والتراحم المجتمعي في مواجهة التحديات المعيشية"
            ),
            beneficiariesOrScope = "تكافل ودعم إنساني مباشر",
            logoKey = LOGO_LESSA_ELDONIA_BKHAIR,
            facebookUrl = "https://www.facebook.com/share/1HnNqtp8WF/",
            futureDelegationSlot = EntityDelegationSlot(entityId = "entity_lessa_eldonia_bkhair")
        ),
        OfficialEntity(
            id = "entity_radio_rnn",
            slug = "radio-egypt-now-rnn",
            displayOrder = 10,
            name = "إذاعة راديو مصر الآن (RNN)",
            shortName = "راديو مصر الآن RNN",
            tagline = "صوت الوعي الوطني والإعلام المهني المسؤول",
            category = EntityCategory.MEDIA_NETWORK,
            status = "قيد التجهيز التشغيلي للبث",
            summary = "الذراع الإذاعي الرسمي المكمّل لشبكة أخبار مصر الآن (ENN)، لتقديم البرامج الحوارية، التوعوية، وملفات المواطن عبر بث رقمي منضبط ومحتوى صوتي هادف.",
            vision = "منصة إذاعية رقمية حديثة تقرّب صوت المواطن وتقدّم محتوى صوتياً هادفاً وموثوقاً.",
            objectives = listOf(
                "إطلاق خريطة برامج إذاعية خدمية وحوارية وتوعوية متكاملة",
                "توفير مساحة تفاعلية منظمة لصوت المواطن ومبادرات الشباب",
                "بناء أرشيف صوتي مهني للقاءات والمداخلات والندوات الوطنية"
            ),
            beneficiariesOrScope = "محطة إذاعية رقمية رسمية",
            logoKey = LOGO_RADIO_RNN,
            facebookUrl = "https://www.facebook.com/share/1F3uLiC9eb/",
            specialRoute = EntitySpecialRoute.RADIO_EGYPT_NOW,
            futureDelegationSlot = EntityDelegationSlot(entityId = "entity_radio_rnn")
        ),
        OfficialEntity(
            id = "entity_media_union",
            slug = "egyptian-media-union",
            displayOrder = 11,
            name = "اتحاد إعلاميين مصر (تحت التأسيس)",
            shortName = "اتحاد إعلاميين مصر",
            tagline = "مظلة مهنية لتطوير وتأهيل الكوادر الإعلامية",
            category = EntityCategory.SYNDICATE_UNION,
            status = "تحت التأسيس • استقبال طلبات العضوية",
            summary = "كيان مهني إعلامي تحت التأسيس يجمع الصحفيين والإعلاميين وصنّاع المحتوى الملتزمين بميثاق الشرف الإعلامي، ويوفّر بوابة منظمة لتسجيل طلبات العضوية والتأهيل.",
            vision = "الارتقاء بالكفاءة المهنية والأخلاقية للعاملين بالحقل الإعلامي وبناء شبكة تعاون مهني رصينة.",
            objectives = listOf(
                "استقبال وتصنيف طلبات العضوية للكوادر الإعلامية والصحفية عبر البوابة الرسمية",
                "تنظيم دورات وورش عمل متخصصة في الإعلام الرقمي وإدارة الأزمات والتحقق",
                "تعزيز الالتزام بميثاق الشرف الإعلامي ودعم التواصل المهني بين الأعضاء"
            ),
            beneficiariesOrScope = "بوابة عضوية وتأهيل إعلامي",
            logoKey = LOGO_MEDIA_UNION,
            facebookUrl = "https://www.facebook.com/share/1CFsUGgNnn/",
            specialRoute = EntitySpecialRoute.MEDIA_UNION_PORTAL,
            announcements = listOf(
                EntityAnnouncement(
                    id = "ann_media_union_1",
                    entityId = "entity_media_union",
                    title = "فتح بوابة تسجيل طلبات العضوية التأسيسية",
                    summary = "يمكن للصحفيين والإعلاميين والباحثين تقديم طلبات العضوية إلكترونياً عبر بوابة الاتحاد داخل التطبيق.",
                    date = "نوفمبر 2026",
                    isPinned = true
                )
            ),
            futureDelegationSlot = EntityDelegationSlot(entityId = "entity_media_union")
        ),
        OfficialEntity(
            id = "entity_tawazon",
            slug = "tawazon-initiative",
            displayOrder = 12,
            name = "مبادرة توازن (التوازن أساس الاستقرار)",
            shortName = "مبادرة توازن",
            tagline = "التوازن أساس الاستقرار",
            category = EntityCategory.COMMUNITY_INITIATIVE,
            status = "نشطة ومستمرة",
            summary = "مبادرة وطنية ومهنية تستهدف تحقيق التوازن الاقتصادي والمعيشي والنفسي والمؤسسي، ودعم الاستقرار الأسري والمهني عبر برامج توعوية واستشارية عملية.",
            vision = "مجتمع متوازن ومستقر يجمع بين الكفاءة المهنية وجودة الحياة والوعي الاقتصادي الرشيد.",
            objectives = listOf(
                "نشر الوعي بإدارة الموارد الأسرية والمهنية لتحقيق الاستقرار المستدام",
                "تقديم برامج إرشادية للقيادات والكوادر لتحقيق التوازن بين العمل والحياة",
                "دعم المبادرات الهادفة لتعزيز الاستقرار الاجتماعي والاقتصادي"
            ),
            beneficiariesOrScope = "استقرار أسري ومهني ومجتمعي",
            logoKey = LOGO_TAWAZON,
            facebookUrl = "https://www.facebook.com/share/14uu4Gy3UJ7/",
            futureDelegationSlot = EntityDelegationSlot(entityId = "entity_tawazon")
        )
    )
}
