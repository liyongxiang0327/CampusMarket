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
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.liyx.campusmarket.R;
import com.liyx.campusmarket.adapter.ProductAdapter;
import com.liyx.campusmarket.data.ProductDao;
import com.liyx.campusmarket.data.model.Product;
import com.liyx.campusmarket.util.NotifyHelper;
import com.liyx.campusmarket.util.PrefUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ProductListActivity extends BaseActivity {
    private static final int REQ_EDIT = 3001;
    private static final int REQ_ADD = 3002;

    private final List<Product> data = new ArrayList<>();
    private ProductAdapter adapter;
    private ProductDao productDao;
    private EditText etSearch;
    private Spinner spCategory, spStatus, spSort;
    private CheckBox cbOnlyMine;
    private TextView tvCount, tvBroadcast;
    private boolean uiReady = false;
    private String lastSyncTip = "监听已启动（ContentObserver + 广播）";

    private final ContentObserver providerObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
        @Override public void onChange(boolean selfChange, Uri uri) {
            reloadData("ContentObserver 收到 notifyChange 自动刷新");
        }
    };

    private final BroadcastReceiver listReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            String type = intent.getStringExtra(NotifyHelper.EXTRA_CHANGE_TYPE);
            reloadData("收到全局广播刷新（类型：" + type + "）");
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_list);
        setupActionBar("商品大厅");
        productDao = new ProductDao(this);

        etSearch = findViewById(R.id.etSearch);
        spCategory = findViewById(R.id.spCategory);
        spStatus = findViewById(R.id.spStatus);
        spSort = findViewById(R.id.spSort);
        cbOnlyMine = findViewById(R.id.cbOnlyMine);
        tvCount = findViewById(R.id.tvListCount);
        tvBroadcast = findViewById(R.id.tvListBroadcast);

        spCategory.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                getResources().getStringArray(R.array.categories)));
        spStatus.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                getResources().getStringArray(R.array.status_filter)));
        spSort.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                getResources().getStringArray(R.array.sort_modes)));

        String initCategory = getIntent().getStringExtra("category");
        if (initCategory != null) {
            int idx = java.util.Arrays.asList(getResources().getStringArray(R.array.categories)).indexOf(initCategory);
            if (idx >= 0) spCategory.setSelection(idx);
        }
        String initKw = getIntent().getStringExtra("keyword");
        if (initKw != null) etSearch.setText(initKw);
        if (getIntent().getBooleanExtra("mine_only", false)) cbOnlyMine.setChecked(true);

        String[] sorts = getResources().getStringArray(R.array.sort_modes);
        int sortIdx = java.util.Arrays.asList(sorts).indexOf(PrefUtils.getSortMode(this));
        spSort.setSelection(sortIdx >= 0 ? sortIdx : 0);

        adapter = new ProductAdapter(data, currentUid(), new ProductAdapter.OnActionListener() {
            @Override public void onClick(Product p) {
                Intent intent = new Intent(ProductListActivity.this, ProductDetailActivity.class);
                intent.putExtra("product_id", p.id);
                startActivity(intent);
            }
            @Override public void onEdit(Product p) {
                Intent intent = new Intent(ProductListActivity.this, ProductEditActivity.class);
                intent.putExtra("product_id", p.id);
                startActivityForResult(intent, REQ_EDIT);
            }
            @Override public void onDelete(Product p) {
                confirmDelete(p, -1);
            }
        });

        RecyclerView rv = findViewById(R.id.rvProducts);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);
        setupSwipeDelete(rv);

        SwipeRefreshLayout swipe = findViewById(R.id.swipeRefresh);
        swipe.setColorSchemeResources(R.color.orange_primary);
        swipe.setOnRefreshListener(() -> {
            reloadData("下拉刷新手势触发重新查询");
            swipe.setRefreshing(false);
        });

        findViewById(R.id.btnSearch).setOnClickListener(v -> reloadData("关键词查询条件生效"));
        findViewById(R.id.btnResetSearch).setOnClickListener(v -> {
            etSearch.setText("");
            cbOnlyMine.setChecked(false);
            spCategory.setSelection(0);
            spStatus.setSelection(0);
            reloadData("已重置全部筛选条件");
        });
        findViewById(R.id.btnPublishNew).setOnClickListener(v ->
                startActivityForResult(new Intent(this, ProductEditActivity.class), REQ_ADD));
        findViewById(R.id.btnListToCart).setOnClickListener(v ->
                startActivity(new Intent(this, CartActivity.class)));

        AdapterView.OnItemSelectedListener spinnerListener = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (uiReady) {
                    String sort = spSort.getSelectedItem().toString();
                    PrefUtils.setSortMode(ProductListActivity.this, sort);
                    reloadData("筛选/排序条件变更（排序已持久化到 SP）");
                }
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        };
        spCategory.setOnItemSelectedListener(spinnerListener);
        spStatus.setOnItemSelectedListener(spinnerListener);
        spSort.setOnItemSelectedListener(spinnerListener);
        cbOnlyMine.setOnCheckedChangeListener((btn, checked) -> {
            if (uiReady) reloadData("“只看我的发布”筛选变更");
        });

        uiReady = true;
        reloadData("首次进入页面查询");
    }

    private void setupSwipeDelete(RecyclerView rv) {
        ItemTouchHelper helper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder vh, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }
            @Override public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int pos = viewHolder.getAdapterPosition();
                if (pos < 0 || pos >= data.size()) return;
                Product p = data.get(pos);
                // 立即还原行位置，避免取消确认框时界面残留空白
                adapter.notifyItemChanged(pos);
                if (p.sellerId != currentUid()) {
                    toast("只能滑动删除自己发布的商品");
                    lastSyncTip = "拦截非本人商品滑动删除";
                    reloadData(lastSyncTip);
                } else {
                    confirmDelete(p, pos);
                }
            }
        });
        helper.attachToRecyclerView(rv);
    }

    private void confirmDelete(Product p, int pos) {
        new AlertDialog.Builder(this)
                .setTitle("删除确认")
                .setMessage("确定要删除商品「" + p.name + "」（ID=" + p.id + "，¥" + p.price + "）吗？\n删除后不可恢复，关联购物车项也会级联清理。")
                .setNegativeButton("取消", (dialog, which) -> {
                    lastSyncTip = "已取消删除，列表数量保持不变";
                    reloadData(lastSyncTip);
                    toast("已取消删除");
                })
                .setPositiveButton("确认删除", (dialog, which) -> {
                    productDao.deleteProduct(p.id);
                    lastSyncTip = "删除商品 #" + p.id + " 成功";
                    reloadData(lastSyncTip);
                    toast("已删除并通过 Provider 发出 notifyChange 与广播");
                })
                .show();
    }

    @Override
    protected void onStart() {
        super.onStart();
        getContentResolver().registerContentObserver(NotifyHelper.PRODUCT_URI, true, providerObserver);
        ContextCompat.registerReceiver(this, listReceiver,
                new IntentFilter(NotifyHelper.ACTION_DATA_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    @Override
    protected void onStop() {
        getContentResolver().unregisterContentObserver(providerObserver);
        unregisterReceiver(listReceiver);
        super.onStop();
    }

    private void reloadData(String reason) {
        if (productDao == null || spCategory.getAdapter() == null) return;
        String kw = etSearch.getText().toString();
        String category = String.valueOf(spCategory.getSelectedItem());
        String statusObj = String.valueOf(spStatus.getSelectedItem());
        String status = "全部状态".equals(statusObj) ? null : statusObj;
        String sort = String.valueOf(spSort.getSelectedItem());
        Long sellerId = cbOnlyMine.isChecked() ? currentUid() : null;

        List<Product> fresh = productDao.queryProducts(kw, category, sort, sellerId, status);
        if (adapter != null) adapter.refreshData(fresh);
        if (tvCount != null) tvCount.setText("共 " + fresh.size() + " 条记录");
        if (tvBroadcast != null) {
            String time = new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date());
            String tip = reason != null ? reason : lastSyncTip;
            tvBroadcast.setText("实时同步：" + tip + "（" + time + "）");
            lastSyncTip = tip;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if ((requestCode == REQ_EDIT || requestCode == REQ_ADD) && resultCode == RESULT_OK && data != null) {
            String msg = data.getStringExtra("result_msg");
            if (msg == null) msg = "操作成功";
            // Intent 结果回传：刷新列表并在顶部明确显示回传结果
            reloadData("Intent 结果回传 → " + msg);
            toast("收到回传结果：" + msg);
        }
    }
}
