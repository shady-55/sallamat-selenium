package com.sallamat.pages;

import com.sallamat.core.ApiResponse;
import com.sallamat.core.Page;
import com.sallamat.utils.ApiLogFormat;
import com.sallamat.utils.ApiLogFormat.ApiCall;
import com.sallamat.utils.ApiLogFormat.NewItemsTracker;

import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

/**
 * BasePage – كل الـ Page Objects بتورث منه.
 * فيه الحاجات المشتركة: الـ page + طباعة الـ APIs في التيرمنال.
 *
 * بوب أب "ما هو الجديد في سلامات" بيتقفل أوتوماتيك من السكريبت المحقون (js/injected.js)
 * – بديل page.addLocatorHandler في Playwright.
 */
public abstract class BasePage {

    private static final Pattern AUTH = Pattern.compile("/api/auth/(callback|session|csrf|providers|signin|signout|_log|error)\\b");
    private static final Pattern FILE_TYPES = Pattern.compile("spreadsheet|octet-stream|excel|pdf|image|video");
    private static final List<String> READ_METHODS = List.of("GET", "HEAD", "OPTIONS");

    protected final Page page;

    protected BasePage(Page page) {
        this.page = page;
    }

    public Page page() {
        return page;
    }

    // ============= API Logging =============

    /** enableApiLogging() – وضع "الأكشن بس" (newOnly = true) */
    public void enableApiLogging() {
        enableApiLogging(null, true);
    }

    /**
     * بيطبع كل API call في التيرمنال مرة واحدة بس، بشكل: Payload / Response.
     * newOnly = true ➜ الداتا اللي التيست عملها بس:
     *   - الأكشن نفسه (POST / PUT / PATCH / DELETE) + الملفات اللي بتتحمل
     *   - الـ lists بعد الأكشن ➜ العناصر الجديدة بس
     *   - أي request فشل (4xx / 5xx)
     *   - مش بيطبع: داتا تحميل الصفحة ولا طلبات اللوجين
     * newOnly = false ➜ كل الـ API calls (زي الفلاتر)
     *
     * @param urlFilter اطبع بس الـ URLs اللي بتطابق الـ Regex (null = الكل)
     */
    public void enableApiLogging(Pattern urlFilter, boolean newOnly) {
        if (isLoggingEnabled()) return;
        markLoggingEnabled();
        boolean fullResponse = newOnly;
        NewItemsTracker tracker = newOnly ? new NewItemsTracker() : null;

        if (tracker != null) {
            page.onRequest(req -> {
                if (isApi(req.url) && !READ_METHODS.contains(req.method) && !AUTH.matcher(req.url).find()) {
                    tracker.markAction(req.start);
                }
            });
        }

        page.onResponse(res -> {
            if (isMuted()) return;
            String url = res.url;
            if (!isApi(url)) return;
            if (urlFilter != null && !urlFilter.matcher(url).find()) return;

            boolean isFile = res.isFile || FILE_TYPES.matcher(res.contentType).find();
            if (!isFile && !res.contentType.contains("json")) return;      // API = JSON بس

            boolean failed = res.status >= 400;
            if (tracker != null && !failed && AUTH.matcher(url).find()) return;

            ApiCall call = ApiCall.from(res);
            call.resultOk = true;
            call.fullResponse = fullResponse;
            if (tracker != null && !failed && !isFile && READ_METHODS.contains(res.method)) {
                String[] filtered = tracker.filter(url, res.text);
                if (filtered != null) {
                    if (filtered[0].isEmpty()) return;                    // list مفيهاش جديد
                    call.responseText = filtered[0];
                    call.resultLine = filtered[1];
                }
            }
            ApiLogFormat.print(call);
        });
    }

    private static boolean isApi(String url) {
        return !url.contains("_rsc=");
    }

    /** إيقاف طباعة الـ APIs مؤقتًا (مثلًا بعد تغيير الباسوورد كل الـ requests بترجع 401 متوقع) */
    public void muteApiLogging() {
        page.setApiLoggingMuted(true);
    }

    public void unmuteApiLogging() {
        page.setApiLoggingMuted(false);
    }

    private boolean isMuted() {
        return page.isApiLoggingMuted();
    }

    private boolean isLoggingEnabled() {
        return page.isApiLoggingEnabled();
    }

    private void markLoggingEnabled() {
        page.setApiLoggingEnabled();
    }

    /** الملفات المرفوعة بتظهر في الـ Payload أوتوماتيك (السكريبت المحقون بيقرا الـ FormData) */
    protected void rememberUpload(Path filePath) {
        // مش محتاجين حاجة هنا – موجود عشان نفس شكل مشروع Playwright
    }

    /** بيستنى الـ response ويرجّعه – اختصار للـ Page Objects */
    protected ApiResponse waitFor(Page.ResponseWaiter waiter) {
        return waiter.get();
    }
}
