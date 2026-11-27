package com.example.data

import com.example.model.*

object SampleDataProvider {

    const val DEMO_NOTICE = "نموذج استعراضي تجريبي (بيانات توضيحية أولية)"

    /**
     * الأرشيف الصحفي والإعلامي المعتمد للمستشار الدكتور محمد صالح حنفي
     * يشمل الأخبار، المقالات، التصريحات، واللقاءات المنشورة في مختلف المنصات الرسمية والإعلامية.
     */
    val sampleNews = listOf(
        NewsArticle(
            id = "hanafy-news-101",
            title = "المستشار د. محمد صالح حنفي يدشن مبادرة «أنفعكم للناس» لدعم وتيسير سبل التكافل المجتمعي",
            summary = "إطلاق حزمة متكاملة من البرامج الإنسانية والمساندة المجتمعية لتيسير بناء الأسرة المتماسكة ودعم الحالات الأكثر احتياجاً بتنسيق مع منظمات المجتمع المدني.",
            fullContent = "أعلن المستشار الدكتور محمد صالح حنفي عن إطلاق مبادرة «أنفعكم للناس» كبرنامج مجتمعي مستدام يستهدف مد يد العون للأسر والشباب، وتفعيل المسؤولية الاجتماعية من خلال تيسير سبل التكافل وتقديم الدعم الإنساني والاستشاري.\n\nوأكد المستشار د. محمد صالح حنفي أن خدمة المواطنين وتخفيف الأعباء المعيشية تمثل أولوية وطنية ورسالة إنسانية نبيلة تستوجب تضافر جهود الجميع، مشيراً إلى أن المبادرة تتضمن مسارات متعددة لدعم الشباب وتيسير الزواج وتقديم الرعاية للحالات الإنسانية العاجلة.",
            category = "المبادرات والحملات",
            publishedDate = "30 أكتوبر 2026",
            imageUrl = "local://logo_entity_anfaakum",
            originalUrl = "",
            source = "شبكة أخبار مصر الآن ENN",
            isUrgent = false,
            isDraft = false,
            readingTimeMinutes = 4,
            isVisible = true,
            isVerifiedPersonal = true,
            reviewStatus = "معتمد"
        ),
        NewsArticle(
            id = "hanafy-news-102",
            title = "المستشار الدكتور محمد صالح حنفي: بناء الاستراتيجيات الاتصالية وإدارة الأزمات ركيزة الثقة المؤسسية",
            summary = "تصريحات استراتيجية تؤكد على أهمية الاستجابة السريعة والشفافية في تفنيد الشائعات واحتواء الأزمات الإعلامية الكبرى.",
            fullContent = "أكد المستشار الدكتور محمد صالح حنفي، خبير إدارة الأزمات والاتصال الاستراتيجي، أن إدارة السمعة المؤسسية لم تعد ترفاً إدارياً بل ضرورة حتمية لحماية المنظمات والشخصيات العامة من المخاطر الرقمية وحملات التضليل.\n\nوأوضح د. محمد صالح حنفي أن التعامل مع الأزمات يتطلب تشكيل خلايا طوارئ فورية تعتمد على البيانات الدقيقة وسرعة الإحاطة بالرأي العام، مؤكداً أن غياب الرواية الرسمية الواضحة يفتح المجال لانتشار الشائعات وتفاقم تداعيات الأزمة.",
            category = "التصريحات والمواقف",
            publishedDate = "28 أكتوبر 2026",
            imageUrl = "local://img_hanafy_official_desk",
            originalUrl = "",
            source = "شبكة أخبار مصر الآن ENN",
            isUrgent = true,
            isDraft = false,
            readingTimeMinutes = 3,
            isVisible = true,
            isVerifiedPersonal = true,
            reviewStatus = "معتمد"
        ),
        NewsArticle(
            id = "hanafy-news-103",
            title = "لقاء متلفز: المستشار محمد صالح حنفي يستعرض أسس الظهور التلفزيوني الاحترافي وصناعة الرسالة المقنعة",
            summary = "حوار تلفزيوني موسع يحلل لغة الجسد أمام الكاميرا، وإدارة المقابلات الساخنة، وتقنيات الإلقاء الصوتي المؤثر للقيادات والمتحدثين.",
            fullContent = "حل المستشار الدكتور محمد صالح حنفي ضيفاً على شاشة التلفزيون في لقاء حواري خاص تناول خلاله أسرار الظهور الإعلامي الناجح للقيادات التنفيذية والمتحدثين الرسميين.\n\nوتناول اللقاء كيفية السيطرة على الانفعالات أثناء الحوارات الحية المباغتة، وضبط نبرة الصوت ولغة الجسد لتوصيل الرسالة بدقة وثقة، مع استعراض نماذج عملية لكبار القادة في المحافل الدولية.",
            category = "اللقاءات والمقابلات",
            publishedDate = "22 أكتوبر 2026",
            imageUrl = "local://img_hanafy_honorary_podium",
            originalUrl = "",
            source = "شبكة أخبار مصر الآن ENN",
            isUrgent = false,
            isDraft = false,
            readingTimeMinutes = 5,
            isVisible = true,
            isVerifiedPersonal = true,
            reviewStatus = "معتمد"
        ),
        NewsArticle(
            id = "hanafy-news-104",
            title = "المستشار د. محمد صالح حنفي يكتب: التحول الرقمي وأخلاقيات صناعة المحتوى في عصر الذكاء الاصطناعي",
            summary = "مقال رأي استراتيجي يناقش فرص وتحديات توظيف أدوات التوليد الرقمي وضوابط حماية الخصوصية ومصداقية الكلمة الصحفية.",
            fullContent = "كتب المستشار الدكتور محمد صالح حنفي مقالاً تحليلياً استعرض فيه التطورات الهائلة في تقنيات الذكاء الاصطناعي وتأثيرها على صناعة الإعلام والرأي العام.\n\nوشدد المستشار على أن التقنية الحديثة يجب أن تظل أداة مساندة للعقل البشري وليس بديلاً عن الحس الإنساني والمعايير الأخلاقية، محذراً من الاستخدام غير المنضبط للتوليد الرقمي دون تدقيق تحريري ومسؤولية مهنية واضحة.",
            category = "المقالات والآراء",
            publishedDate = "18 أكتوبر 2026",
            imageUrl = "local://editorial_neutral_opinion",
            originalUrl = "",
            source = "شبكة أخبار مصر الآن ENN",
            isUrgent = false,
            isDraft = false,
            readingTimeMinutes = 4,
            isVisible = true,
            isVerifiedPersonal = true,
            reviewStatus = "معتمد"
        ),
        NewsArticle(
            id = "hanafy-news-105",
            title = "مسيرة مهنية رائدة: تكريم المستشار الدكتور محمد صالح حنفي تقديراً لعطائه في خدمة قضايا المواطنين والإعلام",
            summary = "منح المستشار درع التميز القيادي في حفل موسع حضره نخبة من القيادات الإعلامية والإدارية والمجتمعية.",
            fullContent = "في احتفالية مهيبة، تم تكريم المستشار الدكتور محمد صالح حنفي تقديراً لمسيرته الحافلة بالعطاء المهني والاستشاري والمجتمعي، ودوره البارز في تدشين مبادرات نوعية تخدم المواطنين في مختلف المحافظات.\n\nوأعرب المستشار د. محمد صالح حنفي عن امتنانه لهذا التقدير، مؤكداً أن التكريم الحقيقي هو الأثر الطيب الذي يلمسه المواطن في تيسير معاملاته ونيل حقوقه المشروعة.",
            category = "السيرة والمسيرة المهنية",
            publishedDate = "10 أكتوبر 2026",
            imageUrl = "local://enn_fallback_news_banner",
            originalUrl = "",
            source = "شبكة أخبار مصر الآن ENN",
            isUrgent = false,
            isDraft = false,
            readingTimeMinutes = 3,
            isVisible = true,
            isVerifiedPersonal = true,
            reviewStatus = "معتمد"
        ),
        NewsArticle(
            id = "hanafy-news-106",
            title = "مشاركة المستشار د. محمد صالح حنفي في الملتقى السنوي للعلاقات العامة والاتصال الإنساني",
            summary = "المستشار يلقي الكلمة الرئيسية للمؤتمر حول دور المسؤولية المجتمعية في تعزيز الانتماء الوطني والتماسك الداخلي.",
            fullContent = "شارك المستشار الدكتور محمد صالح حنفي في أعمال الملتقى السنوي للعلاقات العامة والاتصال المؤسسي، حيث ألقى ورقة عمل تناولت أبعاد المسؤولية الاجتماعية وأهمية التواصل المباشر مع المواطنين لبناء جسور الثقة المتبادلة.\n\nوشهد الملتقى نقاشات تفاعلية حول التجارب الميدانية للمبادرات التمكينية وكيفية قياس أثرها التنموي المستدام.",
            category = "الفعاليات والمشاركات",
            publishedDate = "04 أكتوبر 2026",
            imageUrl = "local://editorial_neutral_forum",
            originalUrl = "",
            source = "شبكة أخبار مصر الآن ENN",
            isUrgent = false,
            isDraft = false,
            readingTimeMinutes = 3,
            isVisible = true,
            isVerifiedPersonal = true,
            reviewStatus = "معتمد"
        ),
        NewsArticle(
            id = "hanafy-news-107",
            title = "مسودة إعلامية: إطلاق الفوج الثاني لمنحة تدريب الكوادر الصحفية الشابة",
            summary = "مادة صحفية قيد المراجعة والتدقيق الداخلي بمكتب المستشار قبل اعتمادها للنشر على المنصات الرسمية.",
            fullContent = "مسودة إعلامية داخلية تتضمن شروط وضوابط الالتحاق بالفوج الثاني لمنحة التدريب المتخصصة في الصحافة الاستقصائية والظهور التلفزيوني للمتفوقين.",
            category = "الأخبار الإعلامية",
            publishedDate = "28 أكتوبر 2026",
            imageUrl = "local://editorial_neutral_press",
            originalUrl = "",
            source = "وحدة الدراسات والتدريب",
            isUrgent = false,
            isDraft = true,
            readingTimeMinutes = 2,
            isVisible = true,
            isVerifiedPersonal = true,
            reviewStatus = "مكتشف بانتظار المراجعة"
        )
    )

    val sampleProjects = listOf(
        ProjectItem(
            id = "proj-1",
            name = "المنصة الرقمية للاستشارات وإدارة الأزمات",
            description = "تطوير نظام الربط الإلكتروني وحجز المواعيد واستقبال ملفات الأزمات المؤسسية بتشفير عالي.",
            manager = "المستشار د. محمد صالح حنفي",
            startDate = "01 سبتمبر 2026",
            deadline = "15 نوفمبر 2026",
            priority = "قصوى",
            status = "قيد التنفيذ",
            completionPercentage = 85,
            notes = "تم إنجاز الربط السحابي ومراجعة واجهات المستخدمين.",
            subtasksCount = 6,
            completedSubtasksCount = 5
        ),
        ProjectItem(
            id = "proj-2",
            name = "مبادرة «أنفعكم للناس» - المرحلة الميدانية الثانية",
            description = "توزيع حقائب الدعم والمساعدات العاجلة للأسر المتعففة وتيسير متطلبات الزواج لـ 50 حالة.",
            manager = "السكرتارية التنفيذية",
            startDate = "15 أكتوبر 2026",
            deadline = "10 نوفمبر 2026",
            priority = "عالية",
            status = "قيد التنفيذ",
            completionPercentage = 60,
            notes = "التحقق الميداني من الحالات تم بنسبة 100%، وجاري توريد التجهيزات.",
            subtasksCount = 5,
            completedSubtasksCount = 3
        ),
        ProjectItem(
            id = "proj-3",
            name = "دبلوم الظهور التلفزيوني والإلقاء التنفيذي",
            description = "إعداد المنهجية التطبيقية وتجهيز القاعات الافتراضية وجدولة الجلسات التدريبية المباشرة.",
            manager = "وحدة التدريب والاستشارات",
            startDate = "01 أكتوبر 2026",
            deadline = "25 أكتوبر 2026",
            priority = "عالية",
            status = "مكتملة",
            completionPercentage = 100,
            notes = "اكتملت جميع المحاضرات وتخرج الدفعة الأولى من المتدربين.",
            subtasksCount = 8,
            completedSubtasksCount = 8
        ),
        ProjectItem(
            id = "proj-4",
            name = "تطوير منظومة الربط المباشر لشكاوى واستغاثات المواطنين",
            description = "أتمتة استقبال الشكاوى وتصنيفها آلياً وتتبع الإجراءات مع الجهات المعنية.",
            manager = "فريق الدعم الفني والمتابعة",
            startDate = "20 أكتوبر 2026",
            deadline = "05 نوفمبر 2026",
            priority = "متوسطة",
            status = "متأخرة",
            completionPercentage = 40,
            notes = "تحتاج لتدخل المالك لاعتماد نموذج الرد الموحد.",
            subtasksCount = 4,
            completedSubtasksCount = 1
        )
    )

    val sampleInitiatives: List<InitiativeItem> =
        OfficialEntityCatalog.entities.map { it.toInitiativeItem() }

    val samplePayments = listOf(
        PaymentRecord(
            id = "pay-01",
            serviceType = "استشارة إدارة أزمة وسمعة",
            amount = 12000.0,
            currency = "EGP",
            date = "30 أكتوبر 2026",
            paymentMethod = "إنستاباي (InstaPay)",
            referenceNumber = "INSTA-8921104",
            status = "معتمد",
            reviewerName = "المسؤول المالي للمكتب",
            notes = "تم التحقق من مطابقة الإشعار لحساب المركز الرسمي."
        ),
        PaymentRecord(
            id = "pay-02",
            serviceType = "التسجيل في دبلوم الظهور التلفزيوني",
            amount = 4500.0,
            currency = "EGP",
            date = "29 أكتوبر 2026",
            paymentMethod = "محفظة إلكترونية (فودافون كاش)",
            referenceNumber = "VODA-441209",
            status = "معتمد",
            reviewerName = "منسق الدورات",
            notes = "تم إرسال رابط القاعة الافتراضية للمتدرب."
        ),
        PaymentRecord(
            id = "pay-03",
            serviceType = "رعاية مؤسسية ونشر مقال",
            amount = 8000.0,
            currency = "EGP",
            date = "31 أكتوبر 2026",
            paymentMethod = "إنستاباي (InstaPay)",
            referenceNumber = "INSTA-992134",
            status = "قيد المراجعة",
            reviewerName = "السكرتارية التنفيذية",
            notes = "بانتظار تأكيد إيداع المبلغ بحساب المبادرة."
        )
    )

    val sampleCourses = listOf(
        CourseItem(
            id = "course-1",
            title = "دبلوم الظهور الإعلامي والإلقاء التلفزيوني الاحترافي",
            instructor = "المستشار الدكتور محمد صالح حنفي",
            hours = 24,
            sessionsCount = 8,
            level = "متقدم / تنفيذي",
            description = "تدريب عملي ومكثف على لغة الجسد، إدارة المقابلات التلفزيونية الحية، التعامل مع الأسئلة المباغتة، وصياغة الرسائل المؤثرة.",
            syllabus = listOf(
                "استراتيجيات السيطرة على لغة الجسد أمام الكاميرا",
                "تقنيات الإلقاء الصوتي والتلوين النغمي المقنع",
                "التعامل مع الأزمات والمقابلات الساخنة على الهواء",
                "صياغة الكلمات الرسمية والبيانات المؤثرة"
            )
        ),
        CourseItem(
            id = "course-2",
            title = "إدارة السمعة والأزمات الإعلامية للمؤسسات والشخصيات العامة",
            instructor = "المستشار الدكتور محمد صالح حنفي وفريق الاستشارات",
            hours = 18,
            sessionsCount = 6,
            level = "متوسط إلى متقدم",
            description = "منهجية علمية لرصد المخاطر الإعلامية، بناء خطط الطوارئ الاتصالية، واحتواء الحملات المضللة بسرعة واحترافية.",
            syllabus = listOf(
                "مصفوفة تقييم المخاطر وتوقع الأزمات",
                "تشكيل خلايا الأزمة وتوزيع الأدوار",
                "كتابة البيانات الرسمية لتفنيد الشائعات",
                "دراسة حالات واقعية لأزمات محلية ودولية"
            )
        ),
        CourseItem(
            id = "course-3",
            title = "الصحافة الرقمية وصناعة المحتوى التحريري الاستراتيجي",
            instructor = "قسم الدراسات الإعلامية",
            hours = 16,
            sessionsCount = 6,
            level = "عام للصحفيين والباحثين",
            description = "أدوات السرد القصصي الصحفي الحديث، التحقق من الأخبار الرقمية، وتوظيف أدوات الذكاء الاصطناعي بوعي أخلاقي.",
            syllabus = listOf(
                "أحدث قوالب الكتابة الصحفية للمنصات التفاعلية",
                "أدوات التحقق مفتوح المصدر (OSINT) في الإعلام",
                "الذكاء الاصطناعي كأداة بحثية ومساندة",
                "صياغة العناوين الجذابة دون الوقوع في التضليل"
            )
        )
    )

    val sampleTasks = listOf(
        OfficeTask(
            id = "task-1",
            title = "مراجعة واعتماد كشف الحالات الإنسانية لمبادرة «أنفعكم للناس»",
            assignee = "المستشار العام",
            deadline = "اليوم - 2:00 م",
            priority = "قصوى",
            isCompleted = false,
            department = "المكتب التنفيذي",
            status = "قيد التنفيذ",
            isToday = true,
            isUrgent = true,
            notes = "كشف يتضمن 12 حالة عاجلة تتطلب قرار المالك."
        ),
        OfficeTask(
            id = "task-2",
            title = "تدقيق 5 مقالات مرسلة عبر البوابة الرقمية تمهيداً للنشر",
            assignee = "مدير التحرير",
            deadline = "اليوم - 5:00 م",
            priority = "متوسط",
            isCompleted = false,
            department = "هيئة التحرير",
            status = "قيد التنفيذ",
            isToday = true,
            isUrgent = false,
            notes = "مقالات إعلامية وإدارية تتطلب مراجعة التوثيق."
        ),
        OfficeTask(
            id = "task-3",
            title = "إعداد التقرير الإحصائي لشكاوى المواطنين لشهر أكتوبر",
            assignee = "السكرتارية التنفيذية",
            deadline = "أمس - 12:00 م",
            priority = "عالية",
            isCompleted = false,
            department = "خدمة المواطنين",
            status = "متأخرة",
            isToday = false,
            isUrgent = true,
            notes = "متأخرة عن الموعد وتحتاج لاستكمال إفادات لجنة الشكاوى."
        ),
        OfficeTask(
            id = "task-4",
            title = "تجهيز القاعة الافتراضية للجلسة الاستشارية المباشرة",
            assignee = "الدعم الفني",
            deadline = "24 أكتوبر",
            priority = "عاجل",
            isCompleted = true,
            department = "التدريب الرقمي",
            status = "مكتملة",
            isToday = false,
            isUrgent = false,
            notes = "تم اختبار البث والربط التقني بنجاح."
        ),
        OfficeTask(
            id = "task-5",
            title = "مراجعة عروض الأسعار وإيصالات الدفع لحملات الرعاية",
            assignee = "المدير المالي للمكتب",
            deadline = "اليوم - 3:00 م",
            priority = "قصوى",
            isCompleted = false,
            department = "الإدارة المالية",
            status = "قيد التنفيذ",
            isToday = true,
            isUrgent = true,
            notes = "يتطلب التحقق من إشعارات إنستاباي ومطابقتها."
        ),
        OfficeTask(
            id = "task-6",
            title = "تحديث جداول مواعيد المقابلات الدورية مع الشخصيات العامة",
            assignee = "السكرتارية التنفيذية",
            deadline = "23 أكتوبر",
            priority = "متوسط",
            isCompleted = true,
            department = "شؤون المقر",
            status = "مكتملة",
            isToday = false,
            isUrgent = false,
            notes = "تم تأكيد المواعيد عبر رسائل واتساب المعتمدة."
        )
    )

    val sampleAppointments = listOf(
        AppointmentItem("apt-1", "جلسة استشارية إعلامية خاصة", "د. خالد السعيد", "مؤسسة التطوير الإعلامي", "اليوم", "11:00 صباحاً", "قاعة الاجتماعات الرسمية", "مؤكد"),
        AppointmentItem("apt-2", "مقابلة وفد شباب مبادرة «معاً للتغيير»", "أ. مريم الدوسري", "ملتقى القيادات الشابة", "غداً", "01:30 ظهراً", "المقر التنفيذي", "مؤكد"),
        AppointmentItem("apt-3", "مراجعة تقييمية مع الفريق التحريري للمركز", "رئيس التحرير وفريق العمل", "المكتب الإعلامي", "بعد غد", "10:00 صباحاً", "القاعة الافتراضية", "بانتظار التأكيد"),
        AppointmentItem("apt-4", "لقاء ممثلي التحالف الوطني للعمل الأهلي", "المستشار الإداري للمؤسسة", "وفد التنسيق", "الأسبوع القادم", "04:00 عصراً", "مقر الاستقبال الرئيسي", "مؤكد")
    )

    val sampleDecisions = listOf(
        DecisionItem(
            id = "dec-2026-88",
            decisionNumber = "قرار رقم (88) لسنة 2026",
            title = "تشكيل لجنة مراجعة شكاوى المواطنين وفرز الحالات الإنسانية",
            date = "19 أكتوبر 2026",
            issuedBy = "المستشار د. محمد صالح حنفي",
            summary = "إلزام اللجنة بتقديم إفادة خطية خلال 48 ساعة من تسجيل أي استغاثة عاجلة.",
            category = "توجيهات إدارية",
            assignedTo = "لجنة الشكاوى والسكرتارية",
            deadline = "05 نوفمبر 2026",
            status = "قيد التنفيذ"
        ),
        DecisionItem(
            id = "dec-2026-87",
            decisionNumber = "قرار رقم (87) لسنة 2026",
            title = "تحديث ضوابط نشر المقالات واستقبال المواد الفكرية في البوابة",
            date = "12 أكتوبر 2026",
            issuedBy = "المستشار د. محمد صالح حنفي",
            summary = "اعتماد سياسة التدقيق التحريري المسبق ومنع النشر التلقائي لأي محتوى قبل إجازته رسمياً.",
            category = "سياسة النشر والتحرير",
            assignedTo = "مدير التحرير",
            deadline = "20 أكتوبر 2026",
            status = "منجز"
        ),
        DecisionItem(
            id = "dec-2026-86",
            decisionNumber = "قرار رقم (86) لسنة 2026",
            title = "إطلاق منحة التدريب الصحفي المجاني للمتفوقين ورعاية الموهوبين",
            date = "01 أكتوبر 2026",
            issuedBy = "المستشار د. محمد صالح حنفي",
            summary = "تخصيص مقاعد مجانية في دورات الظهور التلفزيوني للكوادر الشابة المتميزة.",
            category = "المبادرات المجتمعية",
            assignedTo = "إدارة التدريب",
            deadline = "15 نوفمبر 2026",
            status = "معلق"
        )
    )

    val sampleClientRecords = listOf(
        ClientRecord(
            id = "cli-01",
            clientName = "شركة النخبة للحلول الإعلامية",
            serviceType = "حملة إعلانية وترويج مؤسسي",
            quotationRef = "QUO-2026-104",
            quotationAmount = "15,000 ج.م",
            approvalStatus = "معتمد",
            paymentRef = "PAY-REF-89211",
            paymentStatus = "تم السداد (إنستاباي)",
            deliveryStatus = "جاري إعداد خطة النشر"
        ),
        ClientRecord(
            id = "cli-02",
            clientName = "المركز العربي للدراسات والبحوث",
            serviceType = "استشارة إدارة أزمة وسمعة مؤسسية",
            quotationRef = "QUO-2026-098",
            quotationAmount = "22,500 ج.م",
            approvalStatus = "معتمد نهائياً",
            paymentRef = "PAY-CONF-55104",
            paymentStatus = "مؤكد ومودع",
            deliveryStatus = "تسليم التقرير الاستراتيجي"
        ),
        ClientRecord(
            id = "cli-03",
            clientName = "المجموعة الدولية للإعلام والتواصل",
            serviceType = "دورة تدريبية مخصصة للكوادر التنفيذية",
            quotationRef = "QUO-2026-112",
            quotationAmount = "18,000 ج.م",
            approvalStatus = "قيد دراسة العميل",
            paymentRef = "--- (بانتظار الاعتماد)",
            paymentStatus = "معلق",
            deliveryStatus = "بانتظار تأكيد الموعد"
        )
    )

    val sampleInternalMessages = listOf(
        InternalMessage(
            id = "msg-1",
            senderName = "السكرتارية التنفيذية",
            senderRole = "مكتب المستشار",
            subject = "تقرير المتابعة الصباحي لمهام ومواعيد اليوم",
            snippet = "تم تجهيز ملفات المواعيد وجدول المقابلات المعتمد مع وفد شباب مبادرة معاً للتغيير.",
            timestamp = "منذ 25 دقيقة",
            isUnread = true
        ),
        InternalMessage(
            id = "msg-2",
            senderName = "مدير التحرير",
            senderRole = "المكتب الإعلامي",
            subject = "تدقيق البيان الصحفي لمبادرة «أنفعكم للناس»",
            snippet = "تم إرسال البيان لـ 14 منصة وصحيفة رسمية ومتابعة ردود الأفعال الميدانية.",
            timestamp = "منذ ساعتين",
            isUnread = true
        ),
        InternalMessage(
            id = "msg-3",
            senderName = "إدارة التدريب",
            senderRole = "وحدة الدورات",
            subject = "اكتمال مقاعد الفوج الجديد لدبلوم الظهور التلفزيوني",
            snippet = "وصل عدد المسجلين للحد الأقصى للقاعة الافتراضية وجاهزون لبدء الجلسات.",
            timestamp = "اليوم 09:30 ص",
            isUnread = false
        )
    )

    val sampleStaffRoles = listOf(
        StaffRole(id = "role-1", role = "OWNER", title = "المستشار العام ورئيس المركز", holderName = "المستشار د. محمد صالح حنفي", department = OfficialDepartments.EXECUTIVE_OFFICE, accessScope = "صلاحيات كاملة شاملة القرارات والاعتماد المالي والإداري"),
        StaffRole(id = "role-2", role = "SECRETARY", title = "مدير المكتب والمتابعة التنفيذية", holderName = "أ. عبد الرحمن المنصور", department = OfficialDepartments.EXECUTIVE_OFFICE, accessScope = "إدارة المواعيد، المراسلات، وتوزيع التكليفات اليومية"),
        StaffRole(id = "role-3", role = "EDITORIAL_MANAGER", title = "مدير التحرير والمتحدث الرسمي", holderName = "د. سامي القحطاني", department = OfficialDepartments.NEWS_PUBLISHING, accessScope = "إجازة المواد الصحفية، متابعة الأرشيف، والنشر"),
        StaffRole(id = "role-4", role = "DEPARTMENT_MANAGER", title = "مدير قسم شكاوى المواطنين", holderName = "أ. نهى الشمري", department = OfficialDepartments.CITIZEN_COMPLAINTS, accessScope = "إشراف ومتابعة شكاوى واستغاثات المواطنين"),
        StaffRole(id = "role-5", role = "EDITOR", title = "محرر ومسؤول التحرير الصحفي", holderName = "أ. طارق الشناوي", department = OfficialDepartments.NEWS_PUBLISHING, accessScope = "إعداد وتدقيق الأخبار والتقارير الصحفية"),
        StaffRole(id = "role-6", role = "DEPARTMENT_MANAGER", title = "مدير قسم الاستشارات الإعلامية", holderName = "أ. ماجد العتيبي", department = OfficialDepartments.MEDIA_CONSULTING, accessScope = "إدارة طلبات الاستشارات والسمعة المؤسسية")
    )

    val sampleDailyNotes = listOf(
        DailyNote(
            id = "note-1",
            title = "متابعة تجهيز بيان التكافل المجتمعي الرسمي",
            content = "التنسيق مع إدارة النشر الإخباري بشبكة أخبار مصر الآن ENN حول مواعيد نشر البيان الصحفي المعتمد وتوزيعه على المنصات الإخبارية.",
            privacyLevel = "OWNER_ONLY",
            department = OfficialDepartments.EXECUTIVE_OFFICE,
            assignedToUid = "",
            assignedToName = "خاص بالمستشار د. محمد صالح حنفي",
            createdByUid = "owner-uid",
            createdByName = "المستشار د. محمد صالح حنفي",
            createdAt = "اليوم 09:00 ص",
            priority = "عاجل",
            isCompleted = false
        ),
        DailyNote(
            id = "note-2",
            title = "فحص استغاثات المواطنين الواردة من محافظة الجيزة",
            content = "التدقيق الميداني في شكاوى المرافق والخدمات المقدمة صباح اليوم ورفع تقرير عاجل للمكتب التنفيذي قبل نهاية الدوام.",
            privacyLevel = "DEPARTMENT",
            department = OfficialDepartments.CITIZEN_COMPLAINTS,
            assignedToUid = "",
            assignedToName = "فريق خدمة المواطنين",
            createdByUid = "sec-uid",
            createdByName = "السكرتارية التنفيذية",
            createdAt = "اليوم 10:15 ص",
            priority = "عاجل",
            isCompleted = false
        ),
        DailyNote(
            id = "note-3",
            title = "جدولة مواعيد مقابلات دورة الظهور التلفزيوني",
            content = "تأكيد انضمام المتدربين المسجلين في القاعة الافتراضية وإرسال روابط المنصة ومواد الحقيبة التدريبية عبر البريد الإلكتروني.",
            privacyLevel = "EMPLOYEE",
            department = OfficialDepartments.TRAINING_COURSES,
            assignedToUid = "emp-training",
            assignedToName = "أ. منسق التدريب الرقمي",
            createdByUid = "dept-head",
            createdByName = "مدير قسم التدريب والدورات",
            createdAt = "أمس 04:30 م",
            priority = "متوسط",
            isCompleted = true
        ),
        DailyNote(
            id = "note-4",
            title = "مراجعة عقود رعاية الحملة الإعلانية الربع سنوية",
            content = "إعداد عروض الأسعار النهائية للجهات المتقدمة بطلبات الرعاية وإرسال إيصالات الدفع الموثقة عبر إنستاباي للمراجعة المالية.",
            privacyLevel = "DEPARTMENT",
            department = OfficialDepartments.ADVERTISING_SPONSORSHIP,
            assignedToUid = "",
            assignedToName = "فريق الإعلانات والرعايات",
            createdByUid = "sec-uid",
            createdByName = "السكرتارية التنفيذية",
            createdAt = "منذ يومين",
            priority = "عادي",
            isCompleted = true
        )
    )

    val sampleOfficialDocuments = listOf(
        com.example.model.OfficialDocument(
            id = "doc-1",
            title = "خطاب رسمي لتنسيق بروتوكول التعاون التدريبي مع النقابة",
            referenceCode = "DOC-2026-001",
            category = "خطاب رسمي",
            department = "المكتب التنفيذي",
            privacyScope = "ALL",
            fileUrl = "https://example.com/docs/protocol_training_2026.pdf",
            fileType = "PDF",
            dateIssued = "2026-11-05",
            uploaderName = "المستشار د. محمد صالح حنفي",
            uploaderUid = "CNafwbZtPpNLNpIbHeYQcLgvKp83",
            notes = "معتمد وموجه إلى الأمانة العامة"
        ),
        com.example.model.OfficialDocument(
            id = "doc-2",
            title = "محضر اجتماع لجنة التحكيم التحريري لشبكة أخبار مصر الآن ENN",
            referenceCode = "DOC-2026-002",
            category = "محضر اجتماع",
            department = "المكتب الإعلامي",
            privacyScope = "EXECUTIVE_OFFICE",
            fileUrl = "https://example.com/docs/meeting_editorial_board.pdf",
            fileType = "PDF",
            dateIssued = "2026-11-03",
            uploaderName = "السكرتارية التنفيذية",
            uploaderUid = "sec-1",
            notes = "توثيق آليات اعتماد مقالات الرأي وتحديثات البوابة"
        ),
        com.example.model.OfficialDocument(
            id = "doc-3",
            title = "عقد رعاية الباقة البلاتينية للمؤتمر السنوي للتطوير الإداري",
            referenceCode = "DOC-2026-003",
            category = "عقد رسمي",
            department = "الإعلانات والرعايات",
            privacyScope = "OWNER_ONLY",
            fileUrl = "https://example.com/docs/contract_sponsorship_platinum.pdf",
            fileType = "PDF",
            dateIssued = "2026-10-28",
            uploaderName = "المستشار د. محمد صالح حنفي",
            uploaderUid = "CNafwbZtPpNLNpIbHeYQcLgvKp83",
            notes = "عقد سري مالي مخصص لرعاية الحملة"
        )
    )

    val sampleCrmContacts = listOf(
        com.example.model.CrmContact(
            id = "crm-1",
            fullName = "أ. أحمد فاروق الشريف",
            organization = "مؤسسة الأهرام الصحفية",
            jobTitle = "مدير تحرير الشؤون الاقتصادية",
            phone = "+20 100 123 4567",
            email = "a.farouk@ahram.org.eg",
            category = "صحفي / إعلامي",
            department = "المكتب الإعلامي",
            notes = "تنسيق تغطيات المبادرات واللقاءات التلفزيونية",
            tags = listOf("إعلام", "صحافة", "تلفزيون"),
            lastContactDate = "2026-11-04",
            totalInteractions = 6,
            isVip = true
        ),
        com.example.model.CrmContact(
            id = "crm-2",
            fullName = "د. نادية عبد الرحمن محمود",
            organization = "الأكاديمية العربية للعلوم الإدارية",
            jobTitle = "عميد معهد الدراسات التخصصية",
            phone = "+20 111 888 9999",
            email = "n.abdelrahman@aast.edu",
            category = "جهة رسمية",
            department = "التدريب والدورات",
            notes = "اعتماد الشهادات المشتركة لدورات القيادة والأزمات",
            tags = listOf("أكاديمي", "تدريب", "شهادات"),
            lastContactDate = "2026-11-02",
            totalInteractions = 4,
            isVip = true
        ),
        com.example.model.CrmContact(
            id = "crm-3",
            fullName = "م. خالد سالم المنياوي",
            organization = "شركة النيل للتطوير والاستثمار",
            jobTitle = "رئيس قطاع التسويق والرعايات",
            phone = "+20 122 555 7777",
            email = "k.salem@nileinvest.com",
            category = "مؤسسة راعية",
            department = "الإعلانات والرعايات",
            notes = "طلب رعاية للمبادرات المجتمعية وإعلانات ENN",
            tags = listOf("رعاية", "إعلانات", "تمويل"),
            lastContactDate = "2026-10-30",
            totalInteractions = 3,
            isVip = false
        )
    )

    val sampleSocialPosts = listOf(
        com.example.model.SocialPost(
            id = "post-1",
            title = "بيان المستشار د. محمد صالح حنفي حول استراتيجيات إدارة الأزمات الإعلامية",
            content = "«العمل المؤسسي الرصين يتطلب استجابة سريعة وشفافة تُعلي مصلحة الوطن وتُرسخ ثقة المواطن في المعلومة الدقيقة والمهنية المعتمدة.»\n\nالمستشار الدكتور محمد صالح حنفي\nرئيس مركز القيادة والتواصل لخدمة المواطنين",
            targetPlatforms = listOf("Facebook", "LinkedIn", "Telegram"),
            demoType = "STATIC_SIGNATURE",
            imageUrl = "",
            linkUrl = "https://elmostachar-mohamedsaleh.com/",
            status = "تم النشر",
            scheduledAt = "2026-11-06 10:00",
            publishedAt = "2026-11-06 10:02",
            authorName = "المستشار د. محمد صالح حنفي",
            permalinks = mapOf("Facebook" to "https://facebook.com/share/post_1")
        ),
        com.example.model.SocialPost(
            id = "post-2",
            title = "إطلاق الدورة التدريبية المتقدمة: مهارات الظهور الإعلامي والاتصال الاستراتيجي",
            content = "يسر مركز القيادة والتواصل الإعلان عن فتح باب التسجيل في البرنامج التدريبي المعتمد تحت إشراف المستشار الدكتور محمد صالح حنفي.\nشهادات معتمدة ورش عمل مكثفة وحقيبة تدريبية شاملة.",
            targetPlatforms = listOf("Facebook", "Instagram", "WhatsApp"),
            demoType = "FULL_PROMOTIONAL_BANNER",
            imageUrl = "",
            linkUrl = "https://elmostachar-mohamedsaleh.com/training",
            status = "معتمد للنشر",
            scheduledAt = "2026-11-08 12:00",
            authorName = "فريق التدريب والإعلام"
        )
    )

    val sampleMediaCalendarEvents = listOf(
        com.example.model.MediaCalendarEvent(
            id = "cal-1",
            title = "مداخلة تلفزيونية في برنامج «مصر المستقبل» للحديث عن إدارة الأزمات",
            eventType = "لقاء متلفز",
            eventDate = "2026-11-09",
            eventTime = "08:30 م",
            officerInCharge = "المكتب الإعلامي",
            platformOrVenue = "قناة إخبارية رسمية",
            notes = "التركيز على محاور الاتصال المؤسسي الحديث والتحكيم المهني",
            priority = "عاجلة"
        ),
        com.example.model.MediaCalendarEvent(
            id = "cal-2",
            title = "نشر البيان الصحفي الدوري للمبادرات المجتمعية ومبادرة «أنفعكم للناس»",
            eventType = "بيان صحفي",
            eventDate = "2026-11-10",
            eventTime = "11:00 ص",
            officerInCharge = "شبكة أخبار مصر الآن ENN",
            platformOrVenue = "البوابة الإخبارية والمنصات الرسمية",
            notes = "إبراز حصاد المستفيدين والقوافل الإنسانية",
            priority = "متوسطة"
        ),
        com.example.model.MediaCalendarEvent(
            id = "cal-3",
            title = "بدء الجلسة الافتتاحية لدورة الصحافة الاستقصائية ومكافحة الشائعات",
            eventType = "موعد دورة تدريبية",
            eventDate = "2026-11-12",
            eventTime = "05:00 م",
            officerInCharge = "أ. منسق التدريب الرقمي",
            platformOrVenue = "القاعة الافتراضية المركزية",
            notes = "تأكيد رابط القاعة وإرسال كود الحضور للمتدربين",
            priority = "قصوى"
        )
    )

    val sampleStaffActivityLogs = listOf(
        com.example.model.StaffActivityLog(
            uid = "CNafwbZtPpNLNpIbHeYQcLgvKp83",
            email = "mohamed4saleh9@gmail.com",
            holderName = "المستشار د. محمد صالح حنفي",
            role = "OWNER",
            department = "المكتب التنفيذي",
            lastActiveAt = "نشط الآن (منذ دقيقتين)",
            lastLoginAt = "2026-11-07 00:15",
            status = "نشط",
            sessionDurationMinutes = 45,
            isOnline = true,
            lastAction = "اعتماد حزمة القرارات وإدارة الدورات"
        ),
        com.example.model.StaffActivityLog(
            uid = "sec-officer-1",
            email = "secretary@hanafy-office.eg",
            holderName = "أ. أماني مصطفى السعيد",
            role = "SECRETARY",
            department = "السكرتارية التنفيذية",
            lastActiveAt = "منذ 15 دقيقة",
            lastLoginAt = "2026-11-06 18:30",
            status = "نشط مؤخراً",
            sessionDurationMinutes = 120,
            isOnline = false,
            lastAction = "فرز وتصنيف شكاوى واستغاثات المواطنين"
        ),
        com.example.model.StaffActivityLog(
            uid = "editor-chief-1",
            email = "editor@egyptnownews.com",
            holderName = "أ. محمود عبد الهادي",
            role = "EDITORIAL_MANAGER",
            department = "المكتب الإعلامي",
            lastActiveAt = "منذ ساعتين",
            lastLoginAt = "2026-11-06 16:00",
            status = "نشط مؤخراً",
            sessionDurationMinutes = 80,
            isOnline = false,
            lastAction = "تحكيم مقالات الرأي واعتماد خبر جديد"
        ),
        com.example.model.StaffActivityLog(
            uid = "dept-training-mgr",
            email = "training@hanafy-office.eg",
            holderName = "د. عصام الدين فؤاد",
            role = "DEPARTMENT_MANAGER",
            department = "التدريب والدورات",
            lastActiveAt = "أمس 04:30 م",
            lastLoginAt = "2026-11-05 14:00",
            status = "غير نشط",
            sessionDurationMinutes = 55,
            isOnline = false,
            lastAction = "إضافة تفاصيل الحقيبة التدريبية للدورة"
        )
    )

    val sampleWisdomList: List<DailyWisdom>
        get() = WisdomLibraryCatalog.entries
}

