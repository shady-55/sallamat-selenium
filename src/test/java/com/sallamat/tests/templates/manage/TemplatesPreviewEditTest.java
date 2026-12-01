package com.sallamat.tests.templates.manage;

import com.sallamat.base.TemplatesListTest;
import com.sallamat.core.ApiResponse;
import com.sallamat.core.Page;
import org.testng.annotations.Test;

import java.util.List;
import java.util.regex.Pattern;

import static org.testng.Assert.assertTrue;

// ============================================================
//  القوالب – معاينة القالب ➜ تعديل القالب ➜ إرسال للمراجعة  – templates/manage/01-preview-edit.spec.ts
//  (كل تيست بيشتغل على قالب جديد بيعمله بنفسه)
// ============================================================
public class TemplatesPreviewEditTest extends TemplatesListTest {

    @Test(description = "preview shows the template details and can be closed")
    public void previewShowsDetails() {
        templatesList.findTemplate(template.name());
        templatesList.openPreview(template.name());

        templatesList.previewDialog.shouldContainText(template.name());
        templatesList.previewDialog.shouldContainText(template.body());

        templatesList.closePreview();
    }

    @Test(description = "edit template data then send for review")
    public void editThenSendForReview() {
        String header = "Edited Header", body = "Edited Body", footer = "Edited Footer";

        templatesList.findTemplate(template.name());
        templatesList.openEdit(template.name());

        // الحقول الحالية بتظهر بالداتا القديمة
        templatesList.bodyTextarea.shouldHaveValue(template.body());

        templatesList.editFields(header, body, footer);
        templatesList.bodyTextarea.shouldHaveValue(body);

        // إرسال للمراجعة ➜ لازم يتبعت الـ request بنجاح
        Pattern templateUrl = Pattern.compile("template", Pattern.CASE_INSENSITIVE);
        Page.ResponseWaiter saved = page.expectResponse(
                r -> templateUrl.matcher(r.url()).find() && List.of("PUT", "PATCH", "POST").contains(r.method()),
                60000, "template save");
        templatesList.submitForReview();
        ApiResponse res = saved.get();
        assertTrue(res.status() < 400, "Saving the template failed: " + res.status());

        // نرجع للقائمة ونتأكد إن المحتوى الجديد ظهر في المعاينة
        templatesList.openFromSidebar();
        templatesList.findTemplate(template.name());
        templatesList.openPreview(template.name());
        templatesList.previewDialog.shouldContainText(body);
    }
}
