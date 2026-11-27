# بوابة التخزين السحابي الآمنة — MSH Storage Gateway (`msh-storage-gateway`)

بوابة Cloudflare Workers Free تربط تطبيق Android بحاوية Backblaze B2 الخاصة:
- اسم الحاوية: `msh-command-center-vault-2026` (تظل **خاصة بالكامل Private**).
- اسم Worker: `msh-storage-gateway`.
- العنوان المعتمد: `https://msh-storage-gateway.mohamed4saleh9.workers.dev`.

## 1. إنشاء Application Key بأضيق صلاحيات على Backblaze B2 (يدوياً)
> **تحذير**: يُمنع تماماً استخدام Master Application Key في الإنتاج، كما يرفض الكود تلقائياً أي مفتاح غير مقيد بالحاوية (`b2_master_key_forbidden`) أو يحمل صلاحيات إدارة مفاتيح/حاويات (`b2_overprivileged_key_rejected`).

- **الطريقة الأدق (بـ 3 صلاحيات فقط دون `deleteFiles` عبر أداة `b2` CLI):**
  ```bash
  b2 key create --bucket msh-command-center-vault-2026 msh-storage-gateway-key readFiles,writeFiles,listFiles
  ```
- **أو من لوحة Backblaze B2 Web Console:**
  1. افتح **B2 Cloud Storage → Application Keys → Add a New Application Key**.
  2. **Name of Key**: `msh-storage-gateway-key`.
  3. **Allow access to Bucket(s)**: اختر حصرياً `msh-command-center-vault-2026`.
  4. **Type of Access**: `Read and Write` (واحفظ `keyID` و`applicationKey` مباشرة؛ لا تنسخهما إلى المحادثة أو الكود).
  5. افتح **B2 Cloud Storage → Buckets** وانسخ **Bucket ID** الخاص بالحاوية `msh-command-center-vault-2026` وتأكد أن إعدادها **Private**.

## 2. ضبط أسرار Cloudflare Worker ونشر الكود (يدوياً)
من لوحة **Cloudflare Dashboard → Workers & Pages → `msh-storage-gateway` → Settings → Variables and Secrets** (أو عبر `wrangler` من داخل `cloudflare-worker-storage/`):

```bash
npx wrangler secret put B2_KEY_ID
npx wrangler secret put B2_APPLICATION_KEY
npx wrangler secret put B2_BUCKET_ID
npx wrangler deploy
```

> المتغيرات غير السرية (`B2_BUCKET_NAME`, `FIREBASE_PROJECT_ID`, `OWNER_UID`, `OWNER_EMAIL`) مضبوطة بالفعل في `wrangler.toml`.

## 3. اختبارات التحقق الفعلية بعد النشر
```bash
# 1) فحص الجاهزية العامة (يجب أن يعيد 200 وconfigured: true)
curl -i https://msh-storage-gateway.mohamed4saleh9.workers.dev/health

# 2) التحقق من رفض الطلب غير المصرح به (يجب أن يعيد 401)
curl -i "https://msh-storage-gateway.mohamed4saleh9.workers.dev/v1/files/exists?key=complaints/test.pdf"

# 3) اختبار المصادقة الفعلية مع Backblaze B2 (يتطلب Firebase ID Token لحساب OWNER)
curl -i -H "Authorization: Bearer <OWNER_FIREBASE_ID_TOKEN>" \
  https://msh-storage-gateway.mohamed4saleh9.workers.dev/v1/files/health-b2

# 4) اختبار رفع وتنزيل ملف اختبار غير حساس (باستخدام OWNER Firebase ID Token)
curl -i -X POST \
  -H "Authorization: Bearer <OWNER_FIREBASE_ID_TOKEN>" \
  -H "Content-Type: application/pdf" \
  -H "X-File-Folder: complaints" \
  -H "X-Entity-Id: smoke-test" \
  -H "X-File-Name: b2-smoke.pdf" \
  --data-binary "MSH-B2-LIVE-TEST" \
  https://msh-storage-gateway.mohamed4saleh9.workers.dev/v1/files/upload
```
