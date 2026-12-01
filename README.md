# Sallamat – Selenium (Java + TestNG)

نفس تستات مشروع Playwright بالظبط، بس مكتوبة بـ **Selenium WebDriver + Java + TestNG + Maven** عشان تشتغل على **IntelliJ IDEA**.

---

## 1) أول مرة – الفتح في IntelliJ

1. IntelliJ ➜ **File ➜ Open** ➜ اختار الفولدر `Sallamat-Selenium` (أو ملف `pom.xml`) ➜ **Open as Project**.
2. IntelliJ هيقرا `pom.xml` وينزّل المكتبات لوحده (Maven) – استنى لحد ما يخلص (شريط التحميل تحت).
3. **File ➜ Project Structure ➜ Project ➜ SDK**: اختار JDK 17 أو أحدث (عندك 24 و 25 جاهزين).
4. لازم يكون **Google Chrome** متسطب. الـ chromedriver بيتنزّل أوتوماتيك (Selenium Manager) أول مرة.

> لو الكلام العربي ظهر `???` في الـ Console:
> **Run ➜ Edit Configurations ➜ Edit configuration templates ➜ TestNG ➜ VM options**
> واكتب: `-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8`

---

## 2) التشغيل

| عايز تشغّل | من IntelliJ | من الـ Terminal |
|---|---|---|
| **كل التستات** | كليك يمين على `testng.xml` ➜ **Run** (أو اختار *All Tests (testng.xml)* من فوق) | `mvn test` |
| جزء معين (عملاء / حملات ...) | كليك يمين على أي ملف في `suites/` ➜ **Run** | `mvn test -Dsuite=suites/customers.xml` |
| كلاس واحد | افتح الكلاس ➜ ▶️ الأخضر جنب اسم الكلاس | `mvn test -Dtest=LoginTest` |
| تيست واحد | ▶️ الأخضر جنب الـ method | `mvn test -Dtest=LoginTest#loginWithValidCredentials` |
| من غير ما البراوزر يظهر | *All Tests - Headless* | `mvn test -DHEADLESS=1` |

**إعدادات اختيارية** (VM options في IntelliJ بـ `-D...` أو Environment variables):

| الإعداد | المعنى |
|---|---|
| `HEADLESS=1` | البراوزر من غير واجهة |
| `KEEP_OPEN=1` | البراوزر يفضل مفتوح بعد التيست (بديل `page.pause()`) |
| `SHOW_SECRETS=1` | يظهر الباسوورد والتوكن في طباعة الـ APIs |
| `API_LOG_BODY=3000` | طول الـ Response اللي بيتطبع (الافتراضي 1200) |
| `ACTION_TIMEOUT` / `EXPECT_TIMEOUT` | الانتظار بالـ ms (الافتراضي 30000 / 10000) |

---

## 3) الريبورت

- **`target/reports/Sallamat-Selenium-Report.html`** ➜ افتحه في البراوزر (كل تيست + الخطأ + Screenshot لو فشل).
- `target/surefire-reports/` ➜ ريبورت TestNG العادي.
- `target/test-output/` ➜ الـ Screenshots والملفات اللي التستات عملتها (زي ملف الإكسل).
- كل API call بيتطبع في الـ Console بنفس شكل Playwright (`▸ Payload` / `▸ Response`).

---

## 4) بيانات الدخول

`src/test/resources/testdata/testdata.json` (نفس الملف بتاع مشروع Playwright – اتنسخ زي ما هو).
الملف ده في `.gitignore` – النموذج في `testdata.example.json`.

---

## 5) شكل المشروع

```
Sallamat-Selenium/
├── pom.xml                      ← المكتبات (Selenium / TestNG / Jackson / POI / ExtentReports)
├── testng.xml                   ← كل التستات
├── suites/                      ← auth / ads / campaigns / customers / settings / templates / widget
├── .run/                        ← Run configurations جاهزة لـ IntelliJ
└── src/test/
    ├── resources/
    │   ├── assets/              ← الصور / الفيديو / الـ PDF اللي بتترفع
    │   ├── testdata/            ← testdata.json
    │   └── js/                  ← سكريبتات بتشتغل جوه البراوزر (الـ network + اللوكيتورز)
    └── java/com/sallamat/
        ├── core/                ← المحرك فوق Selenium (Browser / Page / Loc / NetworkRecorder / Waits)
        ├── base/                ← BaseTest + الـ fixtures (لوجين مشترك / فتح القوائم) + الريبورت
        ├── pages/               ← الـ Page Objects (نفس أسامي Playwright)
        ├── utils/               ← طباعة الـ APIs / الإكسل / API client
        └── tests/               ← التستات
```

### Playwright ➜ Selenium (إيه اللي بقى فين)

| Playwright | Selenium (المشروع ده) |
|---|---|
| `tests/pages/*.ts` | `pages/*.java` – نفس الأسامي ونفس اللوكيتورز (XPath / CSS) |
| `page.locator / getByRole / getByText` | `page.locator / getByRole / getByText` (كلاس `Loc`) |
| `await expect(locator).toBeVisible()` | `locator.shouldBeVisible()` (بيستنى زي Playwright) |
| `expect.poll(...)` / `toPass` | `Waits.poll(...)` / `Waits.toPass(...)` |
| `page.waitForResponse(...)` | `page.expectResponse(...)` ➜ أكشن ➜ `.get()` |
| `page.on('response')` | `page.onResponse(...)` |
| `waitForLoadState('networkidle')` | `page.waitForNetworkIdle()` |
| بوب أب "ما هو الجديد في سلامات" (`addLocatorHandler`) | بيتقفل أوتوماتيك من `js/injected.js` |
| fixtures (`campaignsList`, `customersList`, ...) | `base/ManualListTest`, `AutoListTest`, `CustomersListTest`, `AdsListTest`, `TemplatesListTest` |
| `storageState` (login مرة لكل worker) | `SharedSessionTest` – login مرة واحدة للرن كله |
| `request` (API tests) | `utils/ApiClient` (Java HttpClient + كوكيز) |
| `exceljs` | Apache POI (`utils/ExcelHelper`) |
| `for (...) test(...)` | `@DataProvider` |
| `page.pause()` | `KEEP_OPEN=1` |

### التستات

| Playwright spec | Selenium class |
|---|---|
| auth/login.spec.ts | `tests/auth/LoginTest` |
| auth/login.api.spec.ts | `tests/auth/LoginApiTest` |
| ads/createAd.spec.ts | `tests/ads/CreateAdTest` |
| ads/filters/01-search | `tests/ads/AdsSearchTest` |
| ads/filters/02-all, 03-active, 04-inactive | `tests/ads/AdsTabsTest` |
| campaigns/autoCampaign / manualCampaign | `tests/campaigns/AutoCampaignTest` / `ManualCampaignTest` |
| campaigns/auto-filters/01..06 | `tests/campaigns/autofilters/Auto*Test` |
| campaigns/manual-filters/01..07 | `tests/campaigns/manualfilters/Manual*Test` |
| customers/uploadCustomers | `tests/customers/UploadCustomersTest` |
| customers/filters/01..07 | `tests/customers/filters/Customers*Test`, `CustomerTypeTest` |
| settings/change-password/01 | `tests/settings/ChangePasswordTest` |
| settings/change-password/02..05 | `tests/settings/ChangePasswordValidationTest` |
| templates/createTemplate.text/image/video/file | `tests/templates/CreateTemplateTest` |
| templates/manage/01, 02 | `tests/templates/manage/TemplatesPreviewEditTest`, `TemplatesDeleteTest` |
| whatsapp-widget/01, 04, 05, 06 | `tests/widget/WidgetSettingsTest` |
| whatsapp-widget/02, 03, 07 | `tests/widget/WidgetValidationTest` |
| whatsapp-widget/08 | `tests/widget/WidgetLogoUploadTest` |

⚠️ زي مشروع Playwright: تستات (تغيير الباسوورد / الودجت / الشعار) بتغيّر بيانات الأكونت فعلًا وبترجّعها في الآخر،
وتستات الإنشاء (إعلان / حملات / قوالب / رفع عملاء) بتعمل داتا جديدة على demo.
