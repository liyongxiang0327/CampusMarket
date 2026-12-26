package com.liyx.campusmarket.data.model;

import java.util.ArrayList;
import java.util.List;

public class OrderRecord {
    public long id;
    public String orderNo;
    public long userId;
    public String receiver;
    public String phone;
    public String address;
    public double totalAmount;
    public String status;
    public long createdAt;
    public List<OrderItem> items = new ArrayList<>();
}
