package com.sallamat.pages;

import com.sallamat.core.Loc;
import com.sallamat.core.Page;
import com.sallamat.core.Waits;
import com.sallamat.utils.ConsoleTable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * صفحة "اختر الإعلانات" (صندوق الإعلان):
 * مربع البحث + تابات (الكل / مفعّلة / غير مفعّلة) + كروت الإعلانات.
 * كل كارت فيه: العنوان، التاريخ، سويتش "الحالة"، تعديل، حذف.
 */
public class AdsListPage extends BasePage {

    /** تابات الفلترة فوق قائمة الإعلانات – الشدّة (ّ) ممكن تكون مكتوبة أو لأ ➜ بنقبل الاتنين */
    public enum AdsTab {
        ALL("الكل", "^\\s*الكل\\s*$"),
        ACTIVE("مفعّلة", "^\\s*مفعّ?لة\\s*$"),
        INACTIVE("غير مفعّلة", "^\\s*غير\\s+مفعّ?لة\\s*$");

        public final String label;
        final Pattern pattern;

        AdsTab(String label, String regex) {
            this.label = label;
            this.pattern = Pattern.compile(regex);
        }
    }

    /** إعلان زي ما هو ظاهر في الكارت */
    public record AdCard(String title, String date, boolean active) {}

    // ============= Locators =============
    public final Loc adBoxLink;      // صندوق الإعلان (السيدبار)
    public final Loc pageTitle;      // اختر الإعلانات
    public final Loc searchInput;    // ابحث عن إعلان......
    public final Loc cards;          // كروت الإعلانات (كارت لكل سويتش)

    public AdsListPage(Page page) {
        super(page);
        this.adBoxLink = page.locator("//p[contains(text(),'صندوق الإعلان')]");
        this.pageTitle = page.locator("xpath=//*[normalize-space(text())='اختر الإعلانات']").first();
        this.searchInput = page.locator("input[placeholder^='ابحث عن إعلان']");
        // أقرب div للسويتش فيه زرار "حذف" = الكارت
        this.cards = page.locator("xpath=//button[@role='switch']/ancestor::div[.//button[contains(normalize-space(),'حذف')]][1]");
    }

    public Loc tab(AdsTab tab) {
        // مش شرط التاب يكون <button> أو role=tab (ممكن div/span/p) ➜ نبحث بالنص مباشرة
        return page.getByText(tab.pattern).first();
    }

    public Loc switchOf(Loc card) {
        return card.locator("button[role='switch']").first();
    }

    // ============= Navigation =============

    /** (بعد اللوجين) يضغط على تاب "صندوق الإعلان" في السيدبار ويستنى الكروت */
    public void openFromSidebar() {
        adBoxLink.shouldBeVisible(45000);
        // الكليك ممكن يضيع لو حصل قبل ما الصفحة تتهيأ (hydration) ➜ نعيده لحد ما صفحة الإعلانات تظهر
        Waits.toPass(60000, () -> {
            adBoxLink.click();
            searchInput.shouldBeVisible(8000);
        });
        cards.first().shouldBeVisible(45000);
        page.waitForNetworkIdle();
    }

    // ============= Tabs =============

    public void selectTab(AdsTab name) {
        Loc tab = tab(name);
        tab.shouldBeVisible(15000);
        tab.click();
        page.waitForNetworkIdle();
        System.out.println("🧩 Tab [" + name.label + "]");
    }

    // ============= Search =============

    public void search(String text) {
        searchInput.fill(text);
        page.waitForNetworkIdle();
        System.out.println("🔎 Search \"" + text + "\"");
    }

    public void clearSearch() {
        searchInput.fill("");
        searchInput.shouldHaveValue("");
        page.waitForNetworkIdle();
    }

    // ============= Cards =============

    public int getCardsCount() {
        return cards.count();
    }

    /** يقرا كل الكروت الظاهرة: العنوان (أول سطر) + التاريخ + حالة السويتش */
    @SuppressWarnings("unchecked")
    public List<AdCard> getCards() {
        // قراءة كل الكروت في call واحد (أسرع ومفيش stale elements لو القائمة اتعملها re-render)
        Object raw = cards.evaluateAll(
                "(els) => els.map((el) => {"
                        + " const lines = el.innerText.split('\\n').map((l) => l.trim()).filter(Boolean);"
                        + " const sw = el.querySelector(\"button[role='switch']\");"
                        + " const state = sw ? (sw.getAttribute('aria-checked') || sw.getAttribute('data-state')) : null;"
                        + " return { title: lines[0] || '', date: lines.find((l) => /\\d{4}-\\d{2}-\\d{2}/.test(l)) || '',"
                        + "          active: state === 'true' || state === 'checked' };"
                        + "})",
                null);
        List<AdCard> out = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object o : list) {
                Map<String, Object> m = (Map<String, Object>) o;
                out.add(new AdCard(String.valueOf(m.get("title")), String.valueOf(m.get("date")), Boolean.TRUE.equals(m.get("active"))));
            }
        }
        return out;
    }

    /** يطبع الكروت في التيرمنال */
    public void printCards(String title) {
        List<AdCard> list = getCards();
        System.out.println("\n📋 " + title + " – " + list.size() + " ad(s)");
        List<Map<String, Object>> rows = new ArrayList<>();
        for (AdCard c : list) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("title", c.title());
            r.put("date", c.date());
            r.put("active", c.active() ? "✅" : "⛔");
            rows.add(r);
        }
        ConsoleTable.print(rows);
    }
}
