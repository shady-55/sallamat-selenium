package com.sallamat.base;

import com.sallamat.pages.CustomersListPage;
import com.sallamat.pages.TemplatePage;
import com.sallamat.pages.TemplatePage.AttachmentType;
import com.sallamat.pages.TemplatesListPage;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

import java.util.regex.Pattern;

/**
 * بديل templatesList.fixture.ts – تستات إدارة القوالب (معاينة / تعديل / حذف):
 * - نفس الـ session المشتركة (login مرة واحدة للكلاس)
 * - قبل كل تيست: قالب نصي جديد باسم فريد ➜ التيست بيشتغل عليه هو بس
 * - بيفتح صفحة القوالب
 * - بعد التيست: لو القالب لسه موجود بيتحذف أوتوماتيك
 */
public abstract class TemplatesListTest extends SharedSessionTest {

    protected TemplatesListPage templatesList;
    protected TemplatePage.Created template;

    @BeforeMethod(alwaysRun = true)
    public void createTemplateAndOpenList() {
        // template: قالب نصي جديد
        page.navigate(CustomersListPage.URL);
        TemplatePage templatePage = new TemplatePage(page);
        template = templatePage.createTemplate(AttachmentType.NONE, null, null, "Manage Header", "Manage Body", "Manage Footer");
        templatePage.submitTemplate();
        try {
            page.waitForURL(Pattern.compile("/templates/?(\\?.*)?$"), 60000);
        } catch (AssertionError ignored) {
            // مش لازم
        }

        // templatesList
        templatesList = new TemplatesListPage(page);
        templatesList.openFromSidebar();
        templatesList.enableApiLogging(Pattern.compile("template", Pattern.CASE_INSENSITIVE), true);
    }

    @AfterMethod(alwaysRun = true)
    public void deleteTemplateIfStillThere() {
        if (template == null) return;
        // تنضيف: لو القالب لسه موجود نحذفه (التنضيف مش لازم يوقّع التيست)
        try {
            page.navigate(CustomersListPage.URL);
            templatesList.openFromSidebar();
            templatesList.search(template.name());
            if (com.sallamat.core.Waits.until(5000, () -> templatesList.card(template.name()).isVisible())) {
                templatesList.deleteTemplate(template.name());
            }
        } catch (RuntimeException | AssertionError ignored) {
            // تجاهل
        }
        template = null;
    }
}
