package com.sallamat.utils;

import org.testng.Reporter;
import org.testng.SkipException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** حاجات صغيرة مشتركة بين التستات */
public final class TestUtils {

    private TestUtils() {}

    /** YYYY-MM-DD */
    public static String fmt(LocalDate d) {
        return d.toString();
    }

    public static String today() {
        return fmt(LocalDate.now());
    }

    public static String firstOfMonth() {
        return fmt(LocalDate.now().withDayOfMonth(1));
    }

    /** ملحوظة في الريبورت (بديل test.info().annotations.push) */
    public static void note(String text) {
        System.out.println("📝 " + text);
        Reporter.log("📝 " + text);
    }

    /** test.skip(condition, reason) */
    public static void skipIf(boolean condition, String reason) {
        if (condition) throw new SkipException(reason);
    }

    public static List<String> sortedAsc(List<String> values) {
        List<String> copy = new ArrayList<>(values);
        Collections.sort(copy);
        return copy;
    }

    public static List<String> sortedDesc(List<String> values) {
        List<String> copy = sortedAsc(values);
        Collections.reverse(copy);
        return copy;
    }
}
