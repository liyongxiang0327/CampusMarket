package com.liyx.campusmarket.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DBHelper extends SQLiteOpenHelper {
    private static volatile DBHelper instance;

    public static DBHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (DBHelper.class) {
                if (instance == null) {
                    instance = new DBHelper(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    private DBHelper(Context context) {
        super(context, DbContract.DB_NAME, null, DbContract.DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // SQLite 默认不开启外键约束，必须显式启用
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE user ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "account TEXT NOT NULL UNIQUE, "
                + "password_hash TEXT NOT NULL, "
                + "nickname TEXT NOT NULL, "
                + "phone TEXT DEFAULT '', "
                + "created_at INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE product ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "name TEXT NOT NULL, "
                + "price REAL NOT NULL CHECK(price > 0), "
                + "category TEXT NOT NULL, "
                + "condition_level TEXT NOT NULL, "
                + "description TEXT, "
                + "cover_path TEXT, "
                + "seller_id INTEGER NOT NULL, "
                + "status TEXT NOT NULL DEFAULT '在售', "
                + "created_at INTEGER NOT NULL, "
                + "FOREIGN KEY(seller_id) REFERENCES user(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE cart ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "user_id INTEGER NOT NULL, "
                + "product_id INTEGER NOT NULL, "
                + "quantity INTEGER NOT NULL DEFAULT 1 CHECK(quantity > 0), "
                + "checked INTEGER NOT NULL DEFAULT 1, "
                + "UNIQUE(user_id, product_id), "
                + "FOREIGN KEY(user_id) REFERENCES user(id) ON DELETE CASCADE, "
                + "FOREIGN KEY(product_id) REFERENCES product(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE \"order\" ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "order_no TEXT NOT NULL UNIQUE, "
                + "user_id INTEGER NOT NULL, "
                + "receiver TEXT NOT NULL, "
                + "phone TEXT NOT NULL, "
                + "address TEXT NOT NULL, "
                + "total_amount REAL NOT NULL CHECK(total_amount >= 0), "
                + "status TEXT NOT NULL DEFAULT '待收货', "
                + "created_at INTEGER NOT NULL, "
                + "FOREIGN KEY(user_id) REFERENCES user(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE order_item ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "order_id INTEGER NOT NULL, "
                + "product_id INTEGER, "
                + "product_name TEXT NOT NULL, "
                + "price_snapshot REAL NOT NULL, "
                + "quantity INTEGER NOT NULL CHECK(quantity > 0), "
                + "cover_snapshot TEXT, "
                + "FOREIGN KEY(order_id) REFERENCES \"order\"(id) ON DELETE CASCADE, "
                + "FOREIGN KEY(product_id) REFERENCES product(id) ON DELETE SET NULL)");

        db.execSQL("CREATE INDEX idx_product_category ON product(category)");
        db.execSQL("CREATE INDEX idx_product_seller ON product(seller_id)");
        db.execSQL("CREATE INDEX idx_order_user ON \"order\"(user_id)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // 课程设计首版无历史版本迁移，预留升级钩子
    }
}
