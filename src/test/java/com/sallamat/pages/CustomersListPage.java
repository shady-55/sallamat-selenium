package com.sallamat.pages;

import com.fasterxml.jackson.databind.JsonNode;
import com.sallamat.core.ApiResponse;
import com.sallamat.core.Json;
import com.sallamat.core.Loc;
import com.sallamat.core.Page;
import com.sallamat.utils.ConsoleTable;
import org.openqa.selenium.Keys;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.testng.Assert.assertTrue;

/**
 * صفحة العملاء ➜ تاب "جهات الاتصال": مربع البحث + الفلاتر
 * (العملاء / تاريخ آخر تعديل / الحملات / النوع / الترتيب الزمني) + الجدول.
 * الفلاتر بتتحفظ في الـ URL، فـ open() بيفتح الصفحة نضيفة من غير أي فلتر.
 */
public class CustomersListPage extends BasePage {

    public static final String URL = "https://demo.sallamaat.com/customers";
    public static final String API = "/api/customers?";

    /**
     * أعمدة جدول العملاء (عنوان العمود زي ما هو في الجدول).
     * الأعمدة بتتغير حسب فلتر "العملاء" ➜ بنجيب العمود بالعنوان مش بالرقم.
     */
    public static final class COLUMN {
        public static final String NAME = "جهات الاتصال";
        public static final String PHONE = "رقم الهاتف";
        public static final String GENDER = "النوع";
        public static final String CAMPAIGN = "الحملة";
        public static final String UPDATED_AT = "تاريخ آخر تعديل";
        public static final String EMAIL = "البريد الإلكتروني";
        private COLUMN() {}
    }

    private static final Pattern PAGE_1 = Pattern.compile("[?&]page=1(&|$)");

    /** "أنثى" في الفلتر بتظهر "انثي" في الجدول والـ API ➜ بنوحّد الهمزات والياء قبل المقارنة */
    public static String normalizeArabic(String s) {
        return s.trim().replaceAll("[أإآ]", "ا").replace("ى", "ي").replace("ة", "ه");
    }

    // ============= Locators =============
    public final Loc searchInput;
    public final Loc openPopover;
    public final Loc dataRows;

    /** الـ Responses اللي اتحملت لما الصفحة اتفتحت (page=1 و page=2) – الترتيب الافتراضي */
    public final List<ApiResponse> initialResponses = new ArrayList<>();

    public CustomersListPage(Page page) {
        super(page);
        this.searchInput = page.locator("input[placeholder='ابحث باسم العميل أو رقم الهاتف']");
        this.openPopover = page.locator("[data-slot='popover-content'][data-state='open']");
        // صفوف الداتا بس (كل صف فيه checkbox)
        this.dataRows = page.locator("table tbody tr").filterHas(page.getByRole("checkbox"));
    }

    /** زرار الفلتر (نسخة الديسكتوب – فيه نسخة موبايل accordion مخفية بنتجاهلها) */
    public Loc filterTrigger(String label) {
        return page.locator("xpath=//*[(self::p or self::span) and normalize-space(text())='" + label + "']"
                + "/following-sibling::div[contains(@class,'md:block')]//button[@data-slot='popover-trigger']").first();
    }

    /** اختيار من جوه البوب أب المفتوح بالنص بالظبط */
    public Loc popoverOption(String text) {
        return openPopover.locator("xpath=.//span[normalize-space()='" + text + "']/..").first();
    }

    // ============= Navigation =============

    /** يفتح الصفحة من غير أي فلاتر ويستنى الجدول */
    public void open() {
        long since = System.currentTimeMillis() - 50;
        Page.ResponseWaiter loaded = waitForListApi(null);
        page.navigate(URL);
        loaded.get();
        searchInput.shouldBeVisible(45000);
        dataRows.first().shouldBeVisible(45000);
        page.waitForNetworkIdle();
        initialResponses.clear();
        initialResponses.addAll(page.net().responsesSince(since, this::isListResponse));
    }

    private boolean isListResponse(ApiResponse res) {
        return res.url().contains(API) && "GET".equals(res.method());
    }

    /** الـ URL بعد فك الـ encoding (+ = مسافة) */
    public static String decodeUrl(String url) {
        return ApiResponse.decode(url);
    }

    /** بيستنى الـ API بتاع القائمة (الصفحة الأولى) – اختياري: لازم الـ URL يحتوي على جزء معين */
    public Page.ResponseWaiter waitForListApi(String urlPart) {
        return page.expectResponse(res -> {
            if (!isListResponse(res)) return false;
            String url = decodeUrl(res.url());
            return PAGE_1.matcher(url).find() && (urlPart == null || url.contains(urlPart));
        }, 30000, API + (urlPart == null ? "" : " " + urlPart));
    }

    // ============= Search =============

    /** يكتب في مربع البحث ويستنى نتيجة الـ API */
    public ApiResponse search(String text) {
        Page.ResponseWaiter res = waitForListApi("filter[search]=" + text);
        searchInput.fill(text);
        ApiResponse response = res.get();
        System.out.println("🔎 Search \"" + text + "\" ➜ " + response.status());
        return response;
    }

    /** يمسح البحث (الصفحة ممكن ترجع الداتا المتخزنة من غير request جديد) */
    public void clearSearch() {
        searchInput.fill("");
        searchInput.shouldHaveValue("");
    }

    // ============= Filters =============

    public void openFilter(String label) {
        Loc trigger = filterTrigger(label);
        trigger.shouldBeVisible(15000);
        trigger.click();
        openPopover.shouldBeVisible(10000);
    }

    public void closeFilter() {
        if (openPopover.count() == 0) return;
        page.press(Keys.ESCAPE);
        openPopover.shouldBeHidden(5000);
    }

    /** يرجّع كل الاختيارات اللي في الفلتر */
    public List<String> getFilterOptions(String label) {
        openFilter(label);
        // الحملات بتيجي من API منفصل ("جاري التحميل...") – نستنى أول اختيار يظهر
        openPopover.locator("span").first().shouldBeVisible(30000);
        List<String> options = CampaignsListPage.stableTexts(() -> openPopover.locator("span").allInnerTexts().stream()
                .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toList()));
        closeFilter();
        return options;
    }

    /** فلتر بيختار اختيار واحد (العملاء / النوع / الترتيب الزمني) ويستنى الـ API */
    public ApiResponse selectFilter(String label, String option, String urlPart) {
        openFilter(label);
        Page.ResponseWaiter res = waitForListApi(urlPart);
        popoverOption(option).click();
        ApiResponse response = res.get();
        closeFilter();
        System.out.println("🧩 Filter [" + label + "] = \"" + option + "\" ➜ " + response.status());
        return response;
    }

    /** فلتر "الحملات": بيدوّر على الحملة ويعلّم عليها ➜ حفظ */
    public ApiResponse selectCampaigns(List<String> names) {
        openFilter("الحملات");
        Loc innerSearch = openPopover.locator("input[placeholder='ابحث عن حملة']");
        for (String name : names) {
            innerSearch.fill(name);
            Loc option = openPopover.locator(
                    "xpath=.//span[normalize-space()='" + name + "']/following-sibling::button[@role='checkbox']").first();
            option.shouldBeVisible(30000);
            option.click();
            option.shouldHaveAttribute("data-state", "checked");
        }
        Page.ResponseWaiter res = waitForListApi("filter[campaign_ids]");
        openPopover.getByRole("button", "حفظ").click();
        ApiResponse response = res.get();
        closeFilter();
        System.out.println("🧩 Filter [الحملات] = " + names + " ➜ " + response.status());
        return response;
    }

    /** تاريخ آخر تعديل: بيضغط على يوم البداية ويوم النهاية (YYYY-MM-DD) في الكاليندر */
    public ApiResponse selectDateRange(String from, String to) {
        openFilter("تاريخ آخر تعديل");
        // الانتظار بيبدأ قبل أول ضغطة: لو from = to (أول يوم في الشهر) أول ضغطة بس هي اللي بتبعت الـ request
        Page.ResponseWaiter res = waitForListApi("filter[updated_at][from]=" + from + "&filter[updated_at][to]=" + to);
        openPopover.locator("td[data-day='" + from + "'] button").click();
        if (!from.equals(to)) openPopover.locator("td[data-day='" + to + "'] button").click();
        ApiResponse response = res.get();
        closeFilter();
        System.out.println("📅 Date range " + from + " ➜ " + to);
        return response;
    }

    // ============= Table =============

    public int getRowsCount() {
        return dataRows.count();
    }

    private List<String> headers() {
        return page.locator("table thead th").allInnerTexts().stream().map(String::trim).collect(Collectors.toList());
    }

    /** رقم العمود (td – بيبدأ من 1) من عنوانه في الـ thead */
    public int columnIndex(String header) {
        List<String> headers = headers();
        int i = headers.indexOf(header);
        assertTrue(i >= 0, "Column \"" + header + "\" not found in [" + String.join(" | ", headers) + "]");
        return i + 1;
    }

    public List<String> getColumnValues(String header) {
        if (dataRows.count() == 0) return new ArrayList<>();
        int column = columnIndex(header);
        return dataRows.locator("td:nth-child(" + column + ")").allInnerTexts().stream().map(String::trim).collect(Collectors.toList());
    }

    /** يطبع الجدول في التيرمنال */
    @SuppressWarnings("unchecked")
    public void printTable(String title) {
        Object raw = dataRows.evaluateAll(
                "(trs, hs) => trs.map((tr) => Object.fromEntries(hs.map((h, i) => [h, (tr.children[i] && tr.children[i].innerText || '').trim()])"
                        + ".filter(([h]) => h)))",
                headers());
        List<Map<String, Object>> rows = new ArrayList<>();
        if (raw instanceof List<?> l) for (Object o : l) rows.add(new LinkedHashMap<>((Map<String, Object>) o));
        System.out.println("\n📋 " + title + " – " + rows.size() + " row(s)");
        ConsoleTable.print(rows);
    }

    /** بيقرا قائمة العملاء من الـ Response (data.data) */
    public static List<JsonNode> customersFrom(ApiResponse res) {
        List<JsonNode> out = new ArrayList<>();
        Json.listOf(res.json()).forEach(out::add);
        return out;
    }

    /** الاسم الكامل (first_name + last_name) */
    public static String fullName(JsonNode c) {
        return (Json.text(c, "first_name") + " " + Json.text(c, "last_name"));
    }
}
