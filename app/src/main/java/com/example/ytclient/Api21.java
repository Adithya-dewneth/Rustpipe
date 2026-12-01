package com.example.ytclient;

import android.content.res.ColorStateList;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.view.View;

/** Android 5.0+ only code, kept in its own class so old devices never load it. */
final class Api21 {
    private Api21() {}

    static Drawable ripple() {
        return new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), null, new ColorDrawable(0xFFFFFFFF));
    }

    static void setElevation(View v, float px) {
        v.setElevation(px);
    }
}
