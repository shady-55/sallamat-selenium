package com.sallamat.base;

import com.sallamat.core.Page;

/** أي تيست فيه براوزر مفتوح – عشان الريبورت ياخد screenshot لو فشل */
public interface HasPage {
    Page currentPage();
}
