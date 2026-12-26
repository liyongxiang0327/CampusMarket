package com.liyx.campusmarket.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.liyx.campusmarket.data.model.User;
import com.liyx.campusmarket.util.FormatUtils;
import com.liyx.campusmarket.util.SecurityUtils;

public class UserDao {
    private final DBHelper helper;

    public UserDao(Context context) {
        this.helper = DBHelper.getInstance(context);
    }

    public long register(String account, String password, String nickname, String phone) {
        if (account == null || !account.trim().matches("[a-zA-Z0-9_]{4,20}")) {
            throw new IllegalArgumentException("账号需为 4~20 位字母、数字或下划线");
        }
        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("密码长度至少 6 位");
        }
        if (nickname == null || nickname.trim().isEmpty()) {
            throw new IllegalArgumentException("昵称不能为空");
        }
        if (phone != null && !phone.trim().isEmpty() && !FormatUtils.isValidPhone(phone)) {
            throw new IllegalArgumentException("手机号格式不正确（需 11 位大陆手机号）");
        }
        if (findByAccount(account.trim()) != null) {
            throw new IllegalArgumentException("该账号已被注册");
        }
        ContentValues cv = new ContentValues();
        cv.put("account", account.trim());
        cv.put("password_hash", SecurityUtils.hashPassword(password));
        cv.put("nickname", nickname.trim());
        cv.put("phone", phone == null ? "" : phone.trim());
        cv.put("created_at", System.currentTimeMillis());
        long id = helper.getWritableDatabase().insertOrThrow(DbContract.USER, null, cv);
        return id;
    }

    public User login(String account, String password) {
        if (account == null || password == null) return null;
        String hash = SecurityUtils.hashPassword(password);
        String sql = "SELECT * FROM user WHERE account=? AND password_hash=?";
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, new String[]{account.trim(), hash})) {
            return c.moveToFirst() ? readUser(c) : null;
        }
    }

    public User findByAccount(String account) {
        String sql = "SELECT * FROM user WHERE account=?";
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, new String[]{account})) {
            return c.moveToFirst() ? readUser(c) : null;
        }
    }

    public User getById(long id) {
        String sql = "SELECT * FROM user WHERE id=?";
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(id)})) {
            return c.moveToFirst() ? readUser(c) : null;
        }
    }

    public int updateProfile(long userId, String nickname, String phone) {
        if (nickname == null || nickname.trim().isEmpty()) {
            throw new IllegalArgumentException("昵称不能为空");
        }
        if (phone != null && !phone.trim().isEmpty() && !FormatUtils.isValidPhone(phone)) {
            throw new IllegalArgumentException("手机号格式不正确");
        }
        ContentValues cv = new ContentValues();
        cv.put("nickname", nickname.trim());
        cv.put("phone", phone == null ? "" : phone.trim());
        return helper.getWritableDatabase().update(DbContract.USER, cv, "id=?",
                new String[]{String.valueOf(userId)});
    }

    private User readUser(Cursor c) {
        User u = new User();
        u.id = c.getLong(c.getColumnIndexOrThrow("id"));
        u.account = c.getString(c.getColumnIndexOrThrow("account"));
        u.nickname = c.getString(c.getColumnIndexOrThrow("nickname"));
        u.phone = c.getString(c.getColumnIndexOrThrow("phone"));
        u.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
        return u;
    }
}
