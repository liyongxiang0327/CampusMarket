package com.liyx.campusmarket.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.liyx.campusmarket.R;
import com.liyx.campusmarket.data.OrderDao;
import com.liyx.campusmarket.data.model.OrderItem;
import com.liyx.campusmarket.data.model.OrderRecord;
import com.liyx.campusmarket.util.FormatUtils;

public class OrderDetailActivity extends BaseActivity {
    private long orderId;
    private OrderDao orderDao;
    private OrderRecord order;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_detail);
        setupActionBar("订单详情");
        orderDao = new OrderDao(this);
        orderId = getIntent().getLongExtra("order_id", -1L);
        boolean fromCheckout = getIntent().getBooleanExtra("from_checkout", false);

        if (fromCheckout) {
            ((TextView) findViewById(R.id.tvOrderBanner)).setText(
                    "下单成功！SQLite 事务已提交，订单快照已写入 order_item 表");
        }
        findViewById(R.id.btnOrderConfirm).setOnClickListener(v -> {
            orderDao.updateOrderStatus(orderId, "已完成");
            toast("已确认收货，订单状态更新为「已完成」");
            reload();
        });
        findViewById(R.id.btnOrderBackList).setOnClickListener(v -> {
            startActivity(new Intent(this, OrderListActivity.class));
            finish();
        });
        reload();
    }

    private void reload() {
        order = orderDao.getOrderById(orderId);
        if (order == null) {
            toast("订单不存在");
            finish();
            return;
        }
        ((TextView) findViewById(R.id.tvOrderDetailInfo)).setText(
                "订单号：" + order.orderNo + "\n"
                        + "订单状态：" + order.status + "\n"
                        + "下单时间：" + FormatUtils.formatTime(order.createdAt) + "\n"
                        + "收货人：" + order.receiver + "（" + order.phone + "）\n"
                        + "收货地址：" + order.address + "\n"
                        + "实付总金额：¥ " + FormatUtils.formatMoney(order.totalAmount));

        LinearLayout container = findViewById(R.id.layoutOrderItems);
        container.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (OrderItem item : order.items) {
            android.view.View row = inflater.inflate(R.layout.item_two_line, container, false);
            ((TextView) row.findViewById(R.id.tvTitle)).setText(
                    item.productName + "   × " + item.quantity);
            ((TextView) row.findViewById(R.id.tvSub)).setText(
                    "成交价快照：¥ " + FormatUtils.formatMoney(item.priceSnapshot)
                            + "   小计：¥ " + FormatUtils.formatMoney(item.priceSnapshot * item.quantity)
                            + "\n关联商品ID：" + item.productId);
            container.addView(row);
        }
        ((Button) findViewById(R.id.btnOrderConfirm)).setVisibility("待收货".equals(order.status)
                ? android.view.View.VISIBLE : android.view.View.GONE);
    }
}
