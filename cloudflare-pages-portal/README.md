# البوابة الرقمية العامة — Cloudflare Pages (`cloudflare-pages-portal`)

بوابة ويب مستقلة وثابتة (Static HTML/CSS/JS) جاهزة للنشر المجاني على **Cloudflare Pages Free** دون التأثير على استضافة موقع شبكة أخبار مصر الآن ENN على Hostinger ودون شراء أي نطاق مدفوع.

## المزايا والضوابط الأمنية
- هوية بصرية مطابقة للتطبيق (كحلي ملكي، بترولي، ذهبي شامبين، عاجي دافئ).
- دعم كامل للعربية (RTL) والإنجليزية (LTR).
- جميع الكيانات الـ 12 بروابطها الرسمية على فيسبوك + القنوات الشخصية الست الموثقة + رابط موقع ENN على Hostinger.
- صفر مفاتيح سرية، صفر اتصال مباشر بـ Firestore أو Backblaze الخاص، وصفر استخدام لـ `innerHTML`.
- ملف `_headers` يفرض سياسة أمن محتوى صارمة (CSP).

## النشر التجريبي المجاني على Cloudflare Pages (نطاق `*.pages.dev` مجاني)
```bash
npx wrangler pages deploy cloudflare-pages-portal --project-name=msh-official-portal
```
بعد النشر أضف عنوان `https://msh-official-portal.pages.dev` إلى `ALLOWED_WEB_ORIGINS` في `cloudflare-worker-storage/wrangler.toml` و`cloudflare-worker-analytics/wrangler.toml` عند الحاجة.
