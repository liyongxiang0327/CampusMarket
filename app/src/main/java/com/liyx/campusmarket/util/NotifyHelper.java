package com.liyx.campusmarket.util;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

public final class NotifyHelper {
    public static final String AUTHORITY = "com.liyx.campusmarket.provider";
    public static final Uri PRODUCT_URI = Uri.parse("content://" + AUTHORITY + "/product");
    public static final Uri CART_URI = Uri.parse("content://" + AUTHORITY + "/cart");
    public static final Uri ORDER_URI = Uri.parse("content://" + AUTHORITY + "/order");
    public static final String ACTION_DATA_CHANGED = "com.liyx.campusmarket.ACTION_DATA_CHANGED";
    public static final String EXTRA_CHANGE_TYPE = "change_type";

    private NotifyHelper() {}

    /** Provider 完成数据写入后发送全局自定义广播（notifyChange 由 Provider 自己调用）。 */
    public static void sendChangeBroadcast(Context ctx, String changeType) {
        Intent intent = new Intent(ctx, com.liyx.campusmarket.receiver.DataChangeReceiver.class);
        intent.setAction(ACTION_DATA_CHANGED);
        intent.putExtra(EXTRA_CHANGE_TYPE, changeType);
        ctx.sendBroadcast(intent);
    }

    /** 未经过 Provider 的表（cart/order）变更时，同时发 notifyChange 与全局广播。 */
    public static void notifyDataChanged(Context ctx, String changeType) {
        Uri target = "cart".equals(changeType) ? CART_URI : ("order".equals(changeType) ? ORDER_URI : PRODUCT_URI);
        ctx.getContentResolver().notifyChange(target, null);
        sendChangeBroadcast(ctx, changeType);
    }
}
