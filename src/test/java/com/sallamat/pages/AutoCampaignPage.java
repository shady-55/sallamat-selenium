package com.sallamat.pages;

import com.sallamat.core.Loc;
import com.sallamat.core.Page;
import com.sallamat.core.Waits;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class AutoCampaignPage extends BasePage {

    // القالب اللي بيتختار دايمًا
    public static final String DEFAULT_TEMPLATE_NAME = "fffffffffffff";

    public record Result(String name, String description, String templateName) {}

    // ============= Locators =============
    public final Loc autoCampaignsLink;        // الحملات التلقائية (السيدبار)
    public final Loc createAutoCampaignButton; // إنشاء حملة تلقائية
    public final Loc nameInput;                // اسم الحملة
    public final Loc descriptionInput;         // وصف الحملة
    public final Loc optionItem;               // العنصر (p) اللي بنضغط عليه بعد الوصف
    public final Loc nextButton;               // التالي
    public final Loc activateCampaignButton;   // تفعيل الحملة

    // ============= Constructor =============
    public AutoCampaignPage(Page page) {
        super(page);
        this.autoCampaignsLink = page.locator("//p[contains(text(),'الحملات التلقائية')]");
        this.createAutoCampaignButton = page.locator("//span[contains(text(),'إنشاء حملة تلقائية')]");
        this.nameInput = page.locator("//input[@id='name-input']");
        this.descriptionInput = page.locator("//input[@id='description-input']");
        this.optionItem = page.locator(
                "//p[@class='duration-200 ease-in-out text-sm max-sm:text-xs font-normal transition-colors text-black group-hover:text-gray-900']").first();
        this.nextButton = page.locator("//button[contains(text(),'التالي')]");
        this.activateCampaignButton = page.locator("//button[contains(text(),'تفعيل الحملة')]");
    }

    /** عنوان القالب h3 بالاسم بالظبط */
    public Loc templateTitle(String name) {
        return page.locator("//h3[normalize-space()='" + name + "']").first();
    }

    /** الشيك بوكس اللي في نفس كارت القالب (أقرب أب فيه checkbox) */
    public Loc templateCheckbox(String name) {
        return page.locator("//h3[normalize-space()='" + name + "']"
                + "/ancestor::*[.//input[@type='checkbox'] or .//*[@role='checkbox']][1]"
                + "//*[self::input[@type='checkbox'] or @role='checkbox']").first();
    }

    // ============= Actions =============

    /** فتح الحملات التلقائية من السيدبار */
    public void openAutoCampaigns() {
        autoCampaignsLink.shouldBeVisible(15000);
        autoCampaignsLink.click();
    }

    /** الضغط على إنشاء حملة تلقائية */
    public void clickCreateAutoCampaign() {
        createAutoCampaignButton.shouldBeVisible(15000);
        createAutoCampaignButton.click();
    }

    /** كتابة اسم الحملة */
    public void fillName(String name) {
        nameInput.shouldBeVisible(15000);
        nameInput.fill(name);
        nameInput.shouldHaveValue(name);
    }

    /** كتابة وصف الحملة */
    public void fillDescription(String description) {
        descriptionInput.shouldBeVisible(15000);
        descriptionInput.fill(description);
        descriptionInput.shouldHaveValue(description);
    }

    /** الضغط على العنصر (p) */
    public void selectOption() {
        optionItem.shouldBeVisible(15000);
        optionItem.click();
    }

    /**
     * اختيار القالب (دايمًا fffffffffffff):
     * بيدوّر على الـ h3 ويضغط عليه، وبعدين يعلّم على الشيك بوكس لو مش متعلّم.
     */
    public String selectTemplate(String name) {
        page.waitForNetworkIdle();

        // القوالب متقسمة صفحات – نبحث بالاسم عشان القالب يظهر حتى لو مش في الصفحة الأولى
        Loc searchInput = page.getByPlaceholder("البحث باسم القالب...");
        if (Waits.until(10000, searchInput::isVisible)) {
            searchInput.fill(name);
            page.waitForNetworkIdle();
        }

        Loc title = templateTitle(name);
        try {
            title.shouldBeVisible(20000);
        } catch (AssertionError e) {
            // نطبع القوالب الظاهرة فعلًا عشان نعرف هل القالب مش موجود ولا الخطوة نفسها غلط
            List<String> visible = page.locator("h3").allInnerTexts().stream()
                    .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toList());
            throw new AssertionError("Template \"" + name + "\" was not found in the auto-campaign templates step.\n"
                    + "URL: " + page.url() + "\n"
                    + "Search box present: " + searchInput.isVisible() + "\n"
                    + "Visible h3 titles (" + visible.size() + "): "
                    + (visible.isEmpty() ? "<none>" : String.join(" | ", visible.subList(0, Math.min(30, visible.size())))), e);
        }
        title.scrollIntoViewIfNeeded();
        title.click();

        Loc checkbox = templateCheckbox(name);
        if (checkbox.count() > 0) {
            // الضغط على الـ h3 ممكن يكون علّم عليه بالفعل
            if (!isChecked(checkbox)) checkbox.forceClick();
            Waits.poll("Checkbox of \"" + name + "\" is not checked", 10000, () -> isChecked(checkbox), v -> v);
        } else {
            System.out.println("⚠️  مفيش checkbox ظاهر في كارت \"" + name + "\" – اتعمل اختيار بالضغط على العنوان بس");
        }

        System.out.println("✅ Selected template: " + name);
        return name;
    }

    private boolean isChecked(Loc checkbox) {
        Object v = checkbox.evaluate("(el) => el.getAttribute('aria-checked') === 'true'"
                + " || el.getAttribute('data-state') === 'checked' || el.checked === true", null);
        return Boolean.TRUE.equals(v);
    }

    /** التالي */
    public void clickNext() {
        nextButton.shouldBeVisible(15000);
        nextButton.shouldBeEnabled(15000);
        nextButton.click();
        page.waitForNetworkIdle();
    }

    /** تفعيل الحملة */
    public void activateCampaign() {
        activateCampaignButton.shouldBeVisible(15000);
        activateCampaignButton.shouldBeEnabled(15000);
        activateCampaignButton.click();
    }

    /**
     * Flow كامل:
     * الحملات التلقائية ➜ إنشاء حملة تلقائية ➜ الاسم ➜ الوصف ➜ الحدث (p) ➜ التالي ➜
     * القالب fffffffffffff + الشيك بوكس ➜ (التالي لو موجود) ➜ تفعيل الحملة
     */
    public Result createAutoCampaign(String name, String description, String templateName) {
        if (name == null) name = "Auto Campaign " + System.currentTimeMillis() + "_" + (int) (Math.random() * 9999);
        if (description == null) description = "Automated auto-campaign description";
        if (templateName == null) templateName = DEFAULT_TEMPLATE_NAME;

        openAutoCampaigns();
        clickCreateAutoCampaign();
        fillName(name);
        fillDescription(description);
        // الحدث: "تم إنشاء عميل" ➜ التالي (القوالب في الخطوة اللي بعدها)
        selectOption();
        clickNext();

        // اختيار القالب + الشيك بوكس
        selectTemplate(templateName);

        // لو "تفعيل الحملة" مش ظاهر لسه، نضغط التالي كمان مرة
        if (!activateCampaignButton.isVisible() && nextButton.isVisible()) clickNext();
        activateCampaign();

        return new Result(name, description, templateName);
    }

    /** للطباعة */
    public static Map<String, String> asMap(Result r) {
        return Map.of("name", r.name(), "description", r.description(), "templateName", r.templateName());
    }
}
