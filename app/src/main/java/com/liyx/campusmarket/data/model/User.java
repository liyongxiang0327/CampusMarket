package com.liyx.campusmarket.data.model;

public class User {
    public long id;
    public String account;
    public String nickname;
    public String phone;
    public long createdAt;

    public User() {}

    public User(long id, String account, String nickname, String phone) {
        this.id = id;
        this.account = account;
        this.nickname = nickname;
        this.phone = phone;
    }
}
