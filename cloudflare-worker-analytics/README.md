# بوابة تسجيل أحداث الزيارات الآمنة — Cloudflare Workers Free

هذا المجلد يحتوي على كود **Cloudflare Worker** المستقل الخاص باستقبال وتوثيق أحداث الزيارات في مشروع **مركز القيادة والتواصل لخدمة المواطنين**، ضمن المنظومة المجانية المعتمدة فقط (**Android + Firebase Spark + Cloudflare Workers/Pages Free + Backblaze B2**).

> **تنبيه هام**: هذا الكود جاهز للتشغيل المحلي والاختبار فقط ولم يتم نشره تلقائياً. لا تضع أي أسرار أو مفاتيح في `wrangler.toml` أو داخل تطبيق Android أو Git.

---

## 1. إعداد حساب الخدمة بأقل صلاحيات ممكنة (Least-Privilege Service Account)

لإصدار **Firebase Custom Tokens** من داخل Worker بحيث تخضع كل كتابة لـ `firestore.rules` (دون أي تجاوز إداري لقاعدة البيانات):

1. من Google Cloud Console لمشروع Firebase، أنشئ Service Account جديداً مخصصاً حصراً لتوقيع الرموز، مثل:
   `msh-analytics-token-minter@<PROJECT_ID>.iam.gserviceaccount.com`
2. **صلاحيات IAM الموصى بها (الأقل إطلاقاً)**:
   - امنحه **فقط** دور `Service Account Token Creator` (`roles/iam.serviceAccountTokenCreator`) أو `Firebase Authentication Token Creator` اللازم لتوقيع Custom Tokens.
   - **يُمنع منعاً باتاً** منحه أدوار `Owner` أو `Editor` أو `Cloud Datastore User` أو `Firebase Admin` حتى لا يملك صلاحية تجاوز `firestore.rules` أو الوصول إلى أي مجموعة بيانات أخرى.
3. نزّل مفتاح JSON مرة واحدة لاستخراج `client_email` و `private_key` فقط، ثم احفظهما حصرياً داخل **Cloudflare Worker Secrets** واحذف ملف JSON من جهازك المحلي فوراً.

---

## 2. تفعيل Firebase App Check (مجاني على Firebase Spark)

1. من لوحة Firebase Console افتح **App Check**.
2. فعّل مزود **Play Integrity** لتطبيق Android (`com.aistudio.commandcenter.drhanafi`) — مجاني ضمن الحصة القياسية.
3. لبيئة الاختبار والتطوير فقط، أنشئ Debug Token واضبطه في **Secrets panel** تحت اسم `FIREBASE_APPCHECK_DEBUG_TOKEN` (لا تضعه في الكود أبداً).

---

## 3. ضبط الأسرار في Cloudflare Workers Free (حصراً عبر Secrets)

املأ القيم غير السرية في `wrangler.toml` (`FIREBASE_PROJECT_ID`, `FIREBASE_PROJECT_NUMBER`, `FIREBASE_ANDROID_APP_ID`, `ALLOWED_WEB_ORIGINS`)، ثم نفّذ الأوامر التالية من داخل مجلد `cloudflare-worker-analytics/`:

```bash
wrangler secret put FIREBASE_WEB_API_KEY
wrangler secret put FIREBASE_SA_CLIENT_EMAIL
wrangler secret put FIREBASE_SA_PRIVATE_KEY
wrangler secret put SERVER_MASTER_SECRET       # مفتاح عشوائي لا يقل عن 32 بايت
wrangler secret put DEVICE_SIGNING_SECRET      # مفتاح عشوائي منفصل لا يقل عن 32 بايت
# اختياري لمسار الويب المستقبلي على Cloudflare Pages:
wrangler secret put TURNSTILE_SECRET_KEY
```

---

## 4. تشغيل الاختبارات المحلية للـ Worker

```bash
cd cloudflare-worker-analytics
node --test test/worker.test.mjs
```

---

## 5. التقييم الأمني الصريح وحدود الحماية المتبقية

نلتزم بالشفافية التقنية الكاملة دون ادعاء حماية مطلقة:

1. **حدود Rate Limiting على الخطة المجانية**:
   - ذاكرة **Cloudflare Cache API** (`caches.default`) تعمل **على مستوى كل مركز بيانات (Per-Colo)** وليست مشتركة لحظياً بين جميع مراكز البيانات حول العالم.
   - عند ربط **Cloudflare Workers KV (المجاني)** (`RATE_LIMIT_KV` في `wrangler.toml`: 100 ألف قراءة و1000 كتابة يومياً مجاناً) يمتد التقييد بين مراكز البيانات بتوافق نهائي (**Eventually Consistent** وليس فورياً خلال المللي ثانية).
   - كما يمكن إضافة **قاعدة WAF Rate Limiting المجانية** من لوحة Cloudflare إذا كان Worker مربوطاً بنطاق مخصص.
   - **الضمان العالمي الحقيقي لمنع التضخيم** لكل جهاز/هدف يومياً هو فرض تفرد `eventId` المولّد خادمياً بـ `HMAC-SHA256` مع شرط `currentDocument.exists = false` في Firestore.
2. **حدود متبقية معروفة**:
   - إعادة إرسال نفس رمز App Check ضمن مدة صلاحيته القصيرة (قبل `exp`) مع نفس `deviceToken` يتم امتصاصها بالتفرد اليومي لـ `eventId` لنفس الهدف، لكن يمكن نظرياً إرسال أهداف مختلفة ضمن سقف المعدل المسموح لكل IP حتى انتهاء صلاحية الرمز.
   - الزيارات من عدة أجهزة حقيقية مختلفة عبر شبكات مختلفة لا يمكن تمييزها آلياً عن الزيارات الطبيعية دون جمع بيانات شخصية، وهو ما نتجنبه احتراماً للخصوصية.
3. **ربط التطبيق بعنوان Worker لاحقاً دون تعديل الكود**:
   - عبر `.env` / AI Studio Secrets: المفتاح `ANALYTICS_WORKER_BASE_URL=https://<your-worker>.workers.dev`
   - أو مباشرةً من شاشة **إحصائيات المالك (OWNER)** داخل التطبيق عبر زر **«إعداد عنوان بوابة Cloudflare Worker»**.
