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
import java.util.stream.Collectors;

import static org.testng.Assert.assertEquals;

/**
 * الأساس المشترك لصفحات قوائم الحملات (اليدوية والتلقائية):
 * مربع البحث + الفلاتر (popover) + نطاق التاريخ + قراءة الجدول.
 * الفلاتر بتتحفظ في الـ URL، فـ open() بيفتح الصفحة نضيفة من غير أي فلتر.
 *
 * أسماء الفلاتر زي ما هي مكتوبة فوق كل فلتر:
 * الحالة | الحدث | القالب | حالة القالب | المجموعة | نطاق التاريخ | الترتيب الزمني
 */
public abstract class CampaignsListPage extends BasePage {

    /** إعدادات كل صفحة قائمة حملات (يدوية / تلقائية) */
    public record Config(String url, String api, String searchPlaceholder, int nameColumn) {}

    public final Config config;

    // ============= Locators =============
    public final Loc searchInput;
    public final Loc openPopover;
    public final Loc dataRows;

    /** أول Response للحملات لما الصفحة اتفتحت (الترتيب الافتراضي: من الأحدث للأقدم) */
    public ApiResponse initialResponse;

    protected CampaignsListPage(Page page, Config config) {
        super(page);
        this.config = config;
        this.searchInput = page.locator("input[placeholder='" + config.searchPlaceholder() + "']");
        this.openPopover = page.locator("[data-slot='popover-content'][data-state='open']");
        // صفوف الداتا بس (كل صف فيه checkbox)
        this.dataRows = page.locator("table tbody tr").filterHas(page.getByRole("checkbox"));
    }

    /** زرار الفلتر (نسخة الديسكتوب – فيه نسخة موبايل مخفية بنتجاهلها) */
    public Loc filterTrigger(String label) {
        return page.locator("xpath=//*[(self::p or self::span) and normalize-space(text())='" + label + "' and contains(@class,'md:block')]"
                + "/following-sibling::div[not(contains(@class,'md:hidden'))]//button[@data-slot='popover-trigger']").first();
    }

    /** اختيار من جوه البوب أب المفتوح بالنص بالظبط */
    public Loc popoverOption(String text) {
        return openPopover.locator("xpath=.//span[normalize-space()='" + text + "']/..").first();
    }

    // ============= Navigation =============

    /** يفتح الصفحة من غير أي فلاتر ويستنى الجدول */
    public void open() {
        Page.ResponseWaiter loaded = waitForListApi(null);
        page.navigate(config.url());
        initialResponse = loaded.get();
        searchInput.shouldBeVisible(20000);
    }

    /** بيستنى الـ API بتاع القائمة (اختياري: لازم الـ URL يحتوي على جزء معين) */
    public Page.ResponseWaiter waitForListApi(String urlPart) {
        return page.expectResponse(res -> {
            String url = ApiResponse.decode(res.url()).replace('+', ' ');
            return url.contains(config.api()) && (urlPart == null || url.contains(urlPart)) && "GET".equals(res.method());
        }, 20000, config.api() + (urlPart == null ? "" : " " + urlPart));
    }

    // ============= Search =============

    /** يكتب في مربع البحث ويستنى نتيجة الـ API */
    public ApiResponse search(String text) {
        Page.ResponseWaiter res = waitForListApi("filter[name]=" + text);
        searchInput.fill(text);
        ApiResponse response = res.get();
        System.out.println("🔎 Search \"" + text + "\" ➜ " + response.status());
        return response;
    }

    public void clearSearch() {
        searchInput.fill("");
    }

    // ============= Filters =============

    public void openFilter(String label) {
        Loc trigger = filterTrigger(label);
        trigger.shouldBeVisible(15000);
        trigger.click();
        openPopover.shouldBeVisible(10000);
    }

    public void closeFilter() {
        page.press(Keys.ESCAPE);
        openPopover.shouldBeHidden(5000);
    }

    /** يرجّع كل الاختيارات اللي في الفلتر */
    public List<String> getFilterOptions(String label) {
        openFilter(label);
        // بعض الاختيارات (زي الأحداث) بتيجي من API منفصل – نستنى أول اختيار يظهر
        openPopover.locator("span").first().shouldBeVisible(15000);
        List<String> options = stableTexts(this::popoverTexts);
        closeFilter();
        return options;
    }

    /** بيستنى لحد ما القائمة تثبت (نفس النتيجة مرتين ورا بعض) – بعض الاختيارات بتتحمل متأخر */
    static List<String> stableTexts(java.util.function.Supplier<List<String>> read) {
        List<String> previous = read.get();
        long deadline = System.currentTimeMillis() + 10000;
        while (System.currentTimeMillis() < deadline) {
            com.sallamat.core.Waits.sleep(700);
            List<String> now = read.get();
            if (now.equals(previous)) return now;
            previous = now;
        }
        return previous;
    }

    /** نصوص الـ span اللي جوه البوب أب المفتوح */
    public List<String> popoverTexts() {
        return openPopover.locator("span").allInnerTexts().stream().map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toList());
    }

    /**
     * يختار اختيار من فلتر ويستنى الـ API.
     * الفلاتر اللي فيها مربع بحث (القالب / المجموعة) بنكتب فيه الأول.
     */
    public ApiResponse selectFilter(String label, String option) {
        openFilter(label);

        Loc innerSearch = openPopover.locator("input");
        if (innerSearch.count() > 0) innerSearch.fill(option);

        Page.ResponseWaiter res = waitForListApi(null);
        popoverOption(option).click();
        ApiResponse response = res.get();
        closeFilter();

        System.out.println("🧩 Filter [" + label + "] = \"" + option + "\" ➜ " + response.status());
        return response;
    }

    /** نطاق التاريخ: بيضغط على يوم البداية ويوم النهاية (YYYY-MM-DD) في الكاليندر */
    public ApiResponse selectDateRange(String from, String to) {
        openFilter("نطاق التاريخ");
        // الانتظار بيبدأ قبل أول ضغطة: لو from = to (أول يوم في الشهر) أول ضغطة بس هي اللي بتبعت الـ request
        Page.ResponseWaiter res = waitForListApi("filter[date][from]=" + from + "&filter[date][to]=" + to);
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

    public List<String> getColumnValues(int column) {
        return dataRows.locator("td:nth-child(" + column + ")").allInnerTexts().stream().map(String::trim).collect(Collectors.toList());
    }

    public List<String> getNames() {
        return getColumnValues(config.nameColumn());
    }

    /** الأعمدة اللي بتتطبع في printTable – كل صفحة بتحددها */
    protected abstract Map<String, Integer> tableColumns();

    /** يطبع الجدول في التيرمنال */
    @SuppressWarnings("unchecked")
    public void printTable(String title) {
        Object raw = dataRows.evaluateAll(
                "(trs, cols) => trs.map((tr) => Object.fromEntries(Object.entries(cols).map(([key, i]) =>"
                        + " [key, (tr.querySelector('td:nth-child(' + i + ')') || {}).innerText?.trim() ?? ''])))",
                tableColumns());
        List<Map<String, Object>> rows = new ArrayList<>();
        if (raw instanceof List<?> l) for (Object o : l) rows.add(new LinkedHashMap<>((Map<String, Object>) o));
        System.out.println("\n📋 " + title + " – " + rows.size() + " row(s)");
        ConsoleTable.print(rows);
    }

    // ============= Assertions =============

    /** كل صف في العمود ده لازم قيمته = expected (لو الجدول فاضي بنرجّع false) */
    public boolean expectAllRows(int column, String expected) {
        List<String> values = getColumnValues(column);
        if (values.isEmpty()) return false;
        for (int i = 0; i < values.size(); i++) {
            assertEquals(values.get(i), expected, "Row " + (i + 1) + ": expected \"" + expected + "\" but got \"" + values.get(i) + "\"");
        }
        return true;
    }

    /** بيقرا قائمة الحملات من الـ Response (data.data) */
    public static List<JsonNode> campaignsFrom(ApiResponse res) {
        List<JsonNode> out = new ArrayList<>();
        Json.listOf(res.json()).forEach(out::add);
        return out;
    }

    protected static Map<String, Integer> columns(Object... kv) {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], (Integer) kv[i + 1]);
        return m;
    }
}
