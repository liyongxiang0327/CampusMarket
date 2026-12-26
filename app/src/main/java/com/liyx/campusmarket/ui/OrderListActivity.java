package com.liyx.campusmarket.ui;

import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.view.View;

import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.liyx.campusmarket.R;
import com.liyx.campusmarket.adapter.OrderAdapter;
import com.liyx.campusmarket.data.OrderDao;
import com.liyx.campusmarket.data.model.OrderRecord;
import com.liyx.campusmarket.util.NotifyHelper;

import java.util.ArrayList;
import java.util.List;

public class OrderListActivity extends BaseActivity {
    private final List<OrderRecord> orders = new ArrayList<>();
    private OrderDao orderDao;
    private OrderAdapter adapter;

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) { reload(); }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_list);
        setupActionBar("我的订单");
        orderDao = new OrderDao(this);

        RecyclerView rv = findViewById(R.id.rvOrders);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new OrderAdapter(orders, new OrderAdapter.OnOrderListener() {
            @Override public void onDetail(OrderRecord order) { openDetail(order.id, false); }
            @Override public void onConfirm(OrderRecord order) {
                new AlertDialog.Builder(OrderListActivity.this)
                        .setTitle("确认收货")
                        .setMessage("确认订单 " + order.orderNo + " 的商品已线下验收无误？")
                        .setNegativeButton("取消", null)
                        .setPositiveButton("确认", (d, w) -> {
                            orderDao.updateOrderStatus(order.id, "已完成");
                            reload();
                        })
                        .show();
            }
        });
        rv.setAdapter(adapter);
    }

    private void openDetail(long orderId, boolean fromCheckout) {
        Intent intent = new Intent(this, OrderDetailActivity.class);
        intent.putExtra("order_id", orderId);
        intent.putExtra("from_checkout", fromCheckout);
        startActivity(intent);
    }

    @Override
    protected void onStart() {
        super.onStart();
        ContextCompat.registerReceiver(this, receiver,
                new IntentFilter(NotifyHelper.ACTION_DATA_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED);
        reload();
    }

    @Override
    protected void onStop() {
        unregisterReceiver(receiver);
        super.onStop();
    }

    private void reload() {
        List<OrderRecord> fresh = orderDao.getOrdersByUser(currentUid());
        orders.clear();
        orders.addAll(fresh);
        adapter.notifyDataSetChanged();
        double sum = 0;
        for (OrderRecord o : fresh) sum += o.totalAmount;
        ((android.widget.TextView) findViewById(R.id.tvOrderSummary)).setText(
                "共 " + fresh.size() + " 笔订单，累计交易额 ¥ " + String.format(java.util.Locale.CHINA, "%.2f", sum));
        findViewById(R.id.tvOrderEmpty).setVisibility(fresh.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
