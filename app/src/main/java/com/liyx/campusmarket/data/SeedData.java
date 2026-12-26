package com.liyx.campusmarket.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

public final class SeedData {
    private SeedData() {}

    /** 首次启动写入演示账号与商品，重复启动不重复插入。 */
    public static void ensureSeed(Context context) {
        DBHelper helper = DBHelper.getInstance(context);
        try (Cursor c = helper.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM user", null)) {
            if (c.moveToFirst() && c.getInt(0) > 0) return;
        }

        UserDao userDao = new UserDao(context);
        long u1 = userDao.register("202434076224", "123456", "李勇翔", "13800001234");
        long u2 = userDao.register("seller02", "123456", "校园小铺", "13900005678");
        long u3 = userDao.register("xiaoming", "123456", "小明同学", "13711112222");

        Object[][] rows = {
                {"Android 移动应用开发实战教材", 32.50, "教材书籍", "99新", "上学期课程用书，几乎全新无笔记，附送课后习题答案整理 PDF，校园内面交。", "res:ic_p_book1", u2},
                {"高等数学（下册）第七版同济教材", 18.00, "教材书籍", "95新", "考研与期末复习通用，书角轻微磨损，内页干净。", "res:ic_p_math", u1},
                {"华为 FreeBuds 蓝牙耳机", 159.00, "数码电子", "95新", "降噪正常、续航约 6 小时，配件齐全，因换耳机闲置。", "res:ic_p_earbud", u3},
                {"87 键青轴机械键盘", 89.00, "数码电子", "9成新", "手感清脆、无按键失灵，宿舍换静音键盘所以出掉，送拔键器。", "res:ic_p_keyboard", u1},
                {"LED 充电护眼台灯", 28.00, "生活用品", "9成新", "三档色温可调，宿舍断电也能用两小时，带原装充电线。", "res:ic_p_lamp", u1},
                {"捷安特校园通勤自行车", 420.00, "运动户外", "8成新", "大三买来代步，刹车已新换，送车锁和打气筒，东区自提。", "res:ic_p_bike", u3},
                {"24 英寸 IPS 高清显示器", 399.00, "数码电子", "95新", "1080P 75Hz，写代码看论文神器，箱说齐全，仅支持校内自提。", "res:ic_p_monitor", u2},
                {"大学英语四六级听力耳机", 15.00, "教材书籍", "9成新", "可调频 FM，已贴频道刻度贴，附送两节新电池。", "res:ic_p_cet", u3},
                {"宿舍人体工学靠背椅", 65.00, "生活用品", "9成新", "高度可调，坐垫无塌陷，因搬校外公寓转出。", "res:ic_p_chair", u2},
                {"尤尼克斯羽毛球拍双拍", 120.00, "运动户外", "99新", "只打过三次社团活动，手胶已缠好，送半桶羽毛球。", "res:ic_p_badminton", u3}
        };

        android.database.sqlite.SQLiteDatabase db = helper.getWritableDatabase();
        long now = System.currentTimeMillis();
        for (int i = 0; i < rows.length; i++) {
            Object[] r = rows[i];
            ContentValues cv = new ContentValues();
            cv.put("name", (String) r[0]);
            cv.put("price", (Double) r[1]);
            cv.put("category", (String) r[2]);
            cv.put("condition_level", (String) r[3]);
            cv.put("description", (String) r[4]);
            cv.put("cover_path", (String) r[5]);
            cv.put("seller_id", (Long) r[6]);
            cv.put("status", "在售");
            cv.put("created_at", now - (rows.length - i) * 3600000L);
            db.insert(DbContract.PRODUCT, null, cv);
        }
    }
}
