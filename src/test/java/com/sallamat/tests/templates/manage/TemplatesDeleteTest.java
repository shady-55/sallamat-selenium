package com.sallamat.tests.templates.manage;

import com.sallamat.base.TemplatesListTest;
import org.testng.annotations.Test;

// ============================================================
//  القوالب – حذف القالب (السلة الحمرا جنب كل قالب)  – templates/manage/02-delete.spec.ts
// ============================================================
public class TemplatesDeleteTest extends TemplatesListTest {

    @Test(description = "cancel on the delete dialog keeps the template")
    public void cancelKeepsTemplate() {
        templatesList.findTemplate(template.name());
        templatesList.clickDelete(template.name());

        templatesList.deleteDialog.getByRole("button", "إلغاء").click();
        templatesList.deleteDialog.shouldBeHidden();
        templatesList.card(template.name()).shouldBeVisible();
    }

    @Test(description = "delete button removes the template from the list")
    public void deleteRemovesTemplate() {
        templatesList.findTemplate(template.name());
        templatesList.deleteTemplate(template.name());

        // بعد الحذف القالب يختفي من نتيجة البحث
        templatesList.search(template.name());
        templatesList.card(template.name()).shouldHaveCount(0, 30000);
    }
}
