# تشغيل مشروع Smart Waste (Java Servlets + MySQL + JavaScript) — Tomcat 11

## ما يلزمك
- **JDK 17 أو أحدث** (مطلوب لـ Tomcat 11)
- **MySQL Server + MySQL Workbench**
- **Tomcat 11** (الكود مكتوب بـ `jakarta.servlet` المناسب لـ Tomcat 10 وما بعده، ولا يعمل على Tomcat 9)
- **IntelliJ IDEA**

## 1) قاعدة البيانات (MySQL)
1. بعد تثبيت MySQL افتح **MySQL Workbench** واتصل بالسيرفر.
2. من `File > Open SQL Script` افتح الملف `sql/schema.sql` ثم اضغط زر البرق **Execute**.
3. هذا ينشئ قاعدة البيانات `smart_waste` وفيها الجداول الستة.
4. افتح `src/main/resources/db.properties` وغيّر `db.password` إلى كلمة سر MySQL عندك (والـ `db.user` لو مش `root`).

المستخدمون والمكافآت وبعض البيانات التجريبية تُضاف تلقائيًا أول مرة يعمل فيها النظام.

## 2) فتح المشروع في IntelliJ
1. `File > Open` واختر **فولدر `smart-waste`** (الذي فيه `pom.xml`).
2. اختر **Open as Project** وانتظر حتى يحمّل Maven المكتبات (مطلوب إنترنت).

## 3) ربط Tomcat وتشغيل المشروع
**إذا عندك IntelliJ Ultimate:**
1. `Run > Edit Configurations > + > Tomcat Server > Local`.
2. في **Application server** اضغط Configure واختر فولدر Tomcat 11.
3. في تبويب **Deployment** اضغط `+ > Artifact` واختر `smart-waste:war exploded`.
4. اجعل **Application context** هو `/smart-waste` ثم **Run**.

**إذا عندك IntelliJ Community (بدون Tomcat):**
1. افتح تبويب **Maven** على اليمين ثم `Lifecycle > package`.
2. سيظهر الملف `target/smart-waste.war`، انسخه إلى فولدر `webapps` داخل Tomcat.
3. شغّل `bin\startup.bat` من فولدر Tomcat.

## 4) افتح الموقع
`http://localhost:8080/smart-waste/`

| الدور | البريد | كلمة السر |
|---|---|---|
| Student | student@campus.edu | demo123 |
| Administrator | admin@campus.edu | demo123 |
| Worker | worker1@campus.edu | demo123 |
| Worker | worker2@campus.edu | demo123 |

## ماذا يحدث في النظام (للمناقشة)
- **الواجهة:** `webapp/index.html` و`css/style.css` و`js/app.js`، وتتصل بالسيرفر بـ `fetch` على العناوين `api/...`.
- **السيرفر:** كل Process في التصميم له Servlet:
  - `RequestServlet` للعملية 1.0 (طلبات الرفع)
  - `ScheduleServlet` للعملية 2.0 (الجدولة وتعيين العامل)
  - `CollectionServlet` للعملية 3.0 (تسجيل الوزن وتأكيد الجمع، وفيه منح النقاط مرة واحدة)
  - `PointsServlet` للعملية 4.0 (الرصيد والمكافآت)
  - `ReportServlet` للعملية 5.0 (التقارير)
  - `LoginServlet` لتسجيل الدخول، و`AuthFilter` يمنع أي طلب بدون تسجيل دخول
- **الداتابيز:** اسمها `smart_waste` على MySQL، والاتصال في `DB.java` باستخدام إعدادات `db.properties` (رابط JDBC `jdbc:mysql://localhost:3306/smart_waste` والـ Driver من Maven `mysql-connector-j`).
- **كلمات السر:** مخزنة كـ hash (PBKDF2) وليست نصًا عاديًا.
- **النقاط:** 10 نقاط لكل كجم، وتُمنح مرة واحدة عند تأكيد الجمع.

## مشاكل شائعة
- **`Database error: Access denied`** يعني كلمة سر MySQL في `db.properties` غير صحيحة.
- **`Communications link failure`** يعني MySQL غير شغّال.
- **`Unknown database 'smart_waste'`** يعني لم تشغّل `schema.sql`.
- **صفحة 404** تأكد من الـ Application context (`/smart-waste`).
- **Tomcat يعطي أخطاء `javax`/`jakarta`** تأكد أنك تستخدم Tomcat 10 أو أحدث وليس 9.
