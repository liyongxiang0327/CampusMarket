package com.liyx.campusmarket.ui;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.liyx.campusmarket.R;
import com.liyx.campusmarket.adapter.ProductAdapter;
import com.liyx.campusmarket.data.CartDao;
import com.liyx.campusmarket.data.ProductDao;
import com.liyx.campusmarket.data.UserDao;
import com.liyx.campusmarket.data.model.Product;
import com.liyx.campusmarket.data.model.User;
import com.liyx.campusmarket.util.NotifyHelper;
import com.liyx.campusmarket.util.PrefUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends BaseActivity {
    private final List<Product> products = new ArrayList<>();
    private ProductAdapter adapter;
    private TextView tvSync;
    private Button btnCart;
    private ProductDao productDao;
    private CartDao cartDao;

    private final ContentObserver productObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
        @Override public void onChange(boolean selfChange, Uri uri) {
            reloadData("ContentObserver 收到 notifyChange");
        }
    };

    private final BroadcastReceiver uiReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            String type = intent.getStringExtra(NotifyHelper.EXTRA_CHANGE_TYPE);
            reloadData("收到全局广播（" + type + "）");
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        productDao = new ProductDao(this);
        cartDao = new CartDao(this);
        tvSync = findViewById(R.id.tvMainSyncInfo);
        btnCart = findViewById(R.id.btnNavCart);

        RecyclerView rv = findViewById(R.id.rvMainRecommend);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ProductAdapter(products, currentUid(), new ProductAdapter.OnActionListener() {
            @Override public void onClick(Product p) {
                Intent intent = new Intent(MainActivity.this, ProductDetailActivity.class);
                intent.putExtra("product_id", p.id);
                startActivity(intent);
            }
            @Override public void onEdit(Product p) {
                Intent intent = new Intent(MainActivity.this, ProductEditActivity.class);
                intent.putExtra("product_id", p.id);
                startActivity(intent);
            }
            @Override public void onDelete(Product p) {
                openListWithToast();
            }
        });
        rv.setAdapter(adapter);

        bindNavButtons();
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 900);
        }
    }

    private void bindNavButtons() {
        findViewById(R.id.btnNavList).setOnClickListener(v ->
                startActivity(new Intent(this, ProductListActivity.class)));
        findViewById(R.id.btnNavPublish).setOnClickListener(v ->
                startActivity(new Intent(this, ProductEditActivity.class)));
        btnCart.setOnClickListener(v ->
                startActivity(new Intent(this, CartActivity.class)));
        findViewById(R.id.btnNavOrders).setOnClickListener(v ->
                startActivity(new Intent(this, OrderListActivity.class)));
        findViewById(R.id.btnNavContacts).setOnClickListener(v ->
                startActivity(new Intent(this, ContactsActivity.class)));
        findViewById(R.id.btnNavNetwork).setOnClickListener(v ->
                startActivity(new Intent(this, NetworkActivity.class)));
        findViewById(R.id.btnNavChat).setOnClickListener(v ->
                startActivity(new Intent(this, ChatBotActivity.class)));
        findViewById(R.id.btnNavProfile).setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));
        findViewById(R.id.btnNavSettings).setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));

        findViewById(R.id.btnHomeSearch).setOnClickListener(v -> {
            String kw = ((TextView) findViewById(R.id.etHomeSearch)).getText().toString();
            Intent intent = new Intent(this, ProductListActivity.class);
            intent.putExtra("keyword", kw);
            startActivity(intent);
        });
    }

    private void openListWithToast() {
        toast("请在商品大厅或列表页操作删除，详情页查看信息");
        startActivity(new Intent(this, ProductListActivity.class));
    }

    @Override
    protected void onStart() {
        super.onStart();
        getContentResolver().registerContentObserver(NotifyHelper.PRODUCT_URI, true, productObserver);
        getContentResolver().registerContentObserver(NotifyHelper.CART_URI, true, productObserver);
        ContextCompat.registerReceiver(this, uiReceiver,
                new IntentFilter(NotifyHelper.ACTION_DATA_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED);
        reloadData("onStart 加载");
    }

    @Override
    protected void onStop() {
        getContentResolver().unregisterContentObserver(productObserver);
        unregisterReceiver(uiReceiver);
        super.onStop();
    }

    private void reloadData(String reason) {
        if (isFinishing()) return;
        List<Product> fresh = productDao.queryProducts(null, null, PrefUtils.getSortMode(this), null, "在售");
        products.clear();
        products.addAll(fresh);
        adapter.notifyDataSetChanged();
        User u = new UserDao(this).getById(currentUid());
        if (u != null) {
            ((TextView) findViewById(R.id.tvWelcomeUser)).setText(
                    "你好，" + u.nickname + "（账号 " + u.account + "）· 今天想淘点什么？");
        }
        btnCart.setText("购物车\n(" + cartDao.countItems(currentUid()) + ")");
        String time = new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date());
        tvSync.setText("在售 " + fresh.size() + " 件 | 最近刷新：" + reason + "（" + time + "）");
    }
}
