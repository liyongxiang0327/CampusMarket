package com.liyx.campusmarket.ui;

import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.liyx.campusmarket.R;
import com.liyx.campusmarket.adapter.CartAdapter;
import com.liyx.campusmarket.data.CartDao;
import com.liyx.campusmarket.data.model.CartItem;
import com.liyx.campusmarket.util.FormatUtils;
import com.liyx.campusmarket.util.NotifyHelper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class CartActivity extends BaseActivity {
    private final List<CartItem> items = new ArrayList<>();
    private CartDao cartDao;
    private CartAdapter adapter;
    private android.widget.CheckBox cbAll;
    private android.widget.TextView tvTotal, tvEmpty;
    private boolean updatingUi = false;

    private final ContentObserver observer = new ContentObserver(new Handler(Looper.getMainLooper())) {
        @Override public void onChange(boolean selfChange, Uri uri) { reload(); }
    };
    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) { reload(); }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart);
        setupActionBar("我的购物车");
        cartDao = new CartDao(this);
        cbAll = findViewById(R.id.cbAll);
        tvTotal = findViewById(R.id.tvCartTotal);
        tvEmpty = findViewById(R.id.tvCartEmpty);

        RecyclerView rv = findViewById(R.id.rvCart);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CartAdapter(items, new CartAdapter.OnCartListener() {
            @Override public void onCheck(CartItem item, boolean checked) {
                cartDao.setChecked(item.id, checked);
            }
            @Override public void onQuantity(CartItem item, int delta) {
                cartDao.changeQuantity(item.id, delta);
            }
            @Override public void onDelete(CartItem item) {
                new AlertDialog.Builder(CartActivity.this)
                        .setTitle("移除购物车商品")
                        .setMessage("确定将「" + item.productName + "」移出购物车吗？")
                        .setNegativeButton("取消", null)
                        .setPositiveButton("移除", (d, w) -> cartDao.deleteCartItem(item.id))
                        .show();
            }
        });
        rv.setAdapter(adapter);

        cbAll.setOnCheckedChangeListener((btn, checked) -> {
            if (!updatingUi) cartDao.setAllChecked(currentUid(), checked);
        });

        findViewById(R.id.btnCheckout).setOnClickListener(v -> {
            int checkedCount = 0;
            for (CartItem it : items) if (it.checked) checkedCount++;
            if (checkedCount == 0) {
                toast("请至少勾选一件商品再结算");
                return;
            }
            startActivity(new Intent(this, CheckoutActivity.class));
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        getContentResolver().registerContentObserver(NotifyHelper.CART_URI, true, observer);
        ContextCompat.registerReceiver(this, receiver,
                new IntentFilter(NotifyHelper.ACTION_DATA_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED);
        reload();
    }

    @Override
    protected void onStop() {
        getContentResolver().unregisterContentObserver(observer);
        unregisterReceiver(receiver);
        super.onStop();
    }

    private void reload() {
        if (cartDao == null || isFinishing()) return;
        List<CartItem> fresh = cartDao.getCartItems(currentUid());
        items.clear();
        items.addAll(fresh);
        adapter.notifyDataSetChanged();

        BigDecimal total = BigDecimal.ZERO;
        int checked = 0;
        for (CartItem it : items) {
            if (it.checked) {
                checked++;
                total = total.add(BigDecimal.valueOf(it.price).multiply(BigDecimal.valueOf(it.quantity)));
            }
        }
        updatingUi = true;
        cbAll.setChecked(!items.isEmpty() && checked == items.size());
        updatingUi = false;
        tvTotal.setText("合计：¥ " + FormatUtils.formatMoney(total.doubleValue()));
        tvEmpty.setVisibility(items.isEmpty() ? android.view.View.VISIBLE : android.view.View.GONE);
        ((android.widget.TextView) findViewById(R.id.tvCartTip)).setText(
                "购物车共 " + items.size() + " 行 / 勾选 " + checked + " 行（广播与 notifyChange 实时刷新）");
    }
}
