package com.liyx.campusmarket.util;

import android.content.Context;
import android.content.SharedPreferences;

public final class PrefUtils {
    private static final String SP_SESSION = "session_sp";
    private static final String SP_SETTING = "settings_sp";

    private PrefUtils() {}

    private static SharedPreferences session(Context ctx) {
        return ctx.getSharedPreferences(SP_SESSION, Context.MODE_PRIVATE);
    }

    private static SharedPreferences setting(Context ctx) {
        return ctx.getSharedPreferences(SP_SETTING, Context.MODE_PRIVATE);
    }

    public static void saveLogin(Context ctx, long userId, String account, String nickname, boolean remember) {
        session(ctx).edit()
                .putLong("user_id", userId)
                .putString("account", account)
                .putString("nickname", nickname)
                .putBoolean("remember", remember)
                .apply();
    }

    /** 当前会话中的登录用户 ID（运行期页面跳转始终有效）。 */
    public static long getLoginUserId(Context ctx) {
        return session(ctx).getLong("user_id", -1L);
    }

    /** 下次冷启动是否自动登录。 */
    public static boolean canAutoLogin(Context ctx) {
        return session(ctx).getBoolean("remember", false) && getLoginUserId(ctx) > 0;
    }

    public static boolean isRememberChecked(Context ctx) {
        return session(ctx).getBoolean("remember", true);
    }

    public static String getLastAccount(Context ctx) {
        return session(ctx).getString("account", "");
    }

    public static void clearAutoLoginOnColdStart(Context ctx) {
        if (!isRememberChecked(ctx)) {
            session(ctx).edit().remove("user_id").apply();
        }
    }

    public static void logout(Context ctx) {
        session(ctx).edit().clear().apply();
    }

    public static boolean isDarkMode(Context ctx) {
        return setting(ctx).getBoolean("dark_mode", false);
    }

    public static void setDarkMode(Context ctx, boolean enabled) {
        setting(ctx).edit().putBoolean("dark_mode", enabled).apply();
    }

    public static boolean isNotifyEnabled(Context ctx) {
        return setting(ctx).getBoolean("notify_enabled", true);
    }

    public static void setNotifyEnabled(Context ctx, boolean enabled) {
        setting(ctx).edit().putBoolean("notify_enabled", enabled).apply();
    }

    public static String getSortMode(Context ctx) {
        return setting(ctx).getString("sort_mode", "最新发布");
    }

    public static void setSortMode(Context ctx, String mode) {
        setting(ctx).edit().putString("sort_mode", mode).apply();
    }

    public static int getRemindIntervalMin(Context ctx) {
        return setting(ctx).getInt("remind_minutes", 30);
    }

    public static void setRemindIntervalMin(Context ctx, int minutes) {
        setting(ctx).edit().putInt("remind_minutes", minutes).apply();
    }
}
