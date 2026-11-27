# بوابة البيانات — Cloudflare Worker + D1 (مجاني)

قاعدة بيانات SQLite مجانية (Cloudflare D1) خلف Worker يخزّن مستندات JSON.
كل المسارات تتطلب Firebase ID Token خاص بالمالك (نفس قاعدة `msh-storage-gateway`). لا أسرار داخل الكود.

## الإعداد (مرة واحدة)
```bash
cd cloudflare-worker-data
npx wrangler login
npx wrangler d1 create msh-command-center-db      # انسخ database_id إلى wrangler.toml
npx wrangler d1 migrations apply msh-command-center-db --remote
npx wrangler deploy
```

## النشر التلقائي من GitHub
أضف في الريبو: Settings → Secrets and variables → Actions:
- `CLOUDFLARE_API_TOKEN` (صلاحيات: Workers Scripts:Edit + D1:Edit)
- `CLOUDFLARE_ACCOUNT_ID`

بعدها أي push على `main` يغيّر `cloudflare-worker-data/` يشغّل الاختبارات ثم المايجريشن ثم النشر (`.github/workflows/deploy-data-worker.yml`).

## الواجهة (Authorization: Bearer <Firebase ID token>)
| الطريقة | المسار | الوظيفة |
|---|---|---|
| GET | `/health` | فحص (عام) |
| GET | `/v1/data/{collection}?limit=50&before=<ms>` | قائمة (الأحدث أولاً) |
| POST | `/v1/data/{collection}` | إنشاء بمعرّف تلقائي |
| GET/PUT/DELETE | `/v1/data/{collection}/{id}` | قراءة / إنشاء-أو-تحديث / حذف |

القيود: اسم المجموعة `[A-Za-z0-9_-]{1,64}`، الحد الأقصى للمستند 256KB، والجسم كائن JSON.

## الاختبار
`npm test`
