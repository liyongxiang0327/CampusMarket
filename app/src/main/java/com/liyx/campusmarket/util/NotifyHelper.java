package com.liyx.campusmarket.util;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

public final class NotifyHelper {
    public static final String AUTHORITY = "com.liyx.campusmarket.provider";
    public static final Uri PRODUCT_URI = Uri.parse("content://" + AUTHORITY + "/product");
    public static final String ACTION_DATA_CHANGED = "com.liyx.campusmarket.ACTION_DATA_CHANGED";
    public static final String EXTRA_CHANGE_TYPE = "change_type";

    private NotifyHelper() {}

    /** 同时触发 ContentProvider 的 notifyChange 与全局自定义广播。 */
    public static void notifyDataChanged(Context ctx, String changeType) {
        Context app = ctx.getApplicationContext();
        ContentResolver cr = app.getContentResolver();
        Uri target = PRODUCT_URI;
        if ("cart".equals(changeType)) {
            target = Uri.parse("content://" + AUTHORITY + "/cart");
        } else if ("order".equals(changeType)) {
            target = Uri.parse("content://" + AUTHORITY + "/order");
        }
        cr.notifyChange(target, null);

        Intent intent = new Intent(ACTION_DATA_CHANGED);
        intent.setPackage(app.getPackageName());
        intent.putExtra(EXTRA_CHANGE_TYPE, changeType);
        app.sendBroadcast(intent);
    }
}
