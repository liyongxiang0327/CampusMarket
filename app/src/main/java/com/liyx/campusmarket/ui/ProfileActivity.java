package com.liyx.campusmarket.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.liyx.campusmarket.R;
import com.liyx.campusmarket.adapter.ProductAdapter;
import com.liyx.campusmarket.data.ProductDao;
import com.liyx.campusmarket.data.UserDao;
import com.liyx.campusmarket.data.model.Product;
import com.liyx.campusmarket.data.model.User;
import com.liyx.campusmarket.util.PrefUtils;

import java.util.ArrayList;
import java.util.List;

public class ProfileActivity extends BaseActivity {
    private static final int REQ_EDIT = 8001;
    private final List<Product> mine = new ArrayList<>();
    private ProductAdapter adapter;
    private ProductDao productDao;
    private UserDao userDao;
    private EditText etNick, etPhone;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        setupActionBar("个人中心");
        productDao = new ProductDao(this);
        userDao = new UserDao(this);
        etNick = findViewById(R.id.etProfileNick);
        etPhone = findViewById(R.id.etProfilePhone);

        adapter = new ProductAdapter(mine, currentUid(), new ProductAdapter.OnActionListener() {
            @Override public void onClick(Product p) {
                Intent intent = new Intent(ProfileActivity.this, ProductDetailActivity.class);
                intent.putExtra("product_id", p.id);
                startActivity(intent);
            }
            @Override public void onEdit(Product p) {
                Intent intent = new Intent(ProfileActivity.this, ProductEditActivity.class);
                intent.putExtra("product_id", p.id);
                startActivityForResult(intent, REQ_EDIT);
            }
            @Override public void onDelete(Product p) {
                new AlertDialog.Builder(ProfileActivity.this)
                        .setTitle("删除我的发布")
                        .setMessage("确定删除「" + p.name + "」吗？")
                        .setNegativeButton("取消", null)
                        .setPositiveButton("删除", (d, w) -> productDao.deleteProduct(p.id))
                        .show();
            }
        });
        RecyclerView rv = findViewById(R.id.rvMyProducts);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        findViewById(R.id.btnSaveProfile).setOnClickListener(v -> {
            try {
                userDao.updateProfile(currentUid(), etNick.getText().toString(), etPhone.getText().toString());
                toast("个人资料已保存");
                reload();
            } catch (IllegalArgumentException e) {
                toast(e.getMessage());
            }
        });
        findViewById(R.id.btnProfileOrders).setOnClickListener(v ->
                startActivity(new Intent(this, OrderListActivity.class)));
        findViewById(R.id.btnLogout).setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("退出登录确认")
                    .setMessage("退出后将清除本地登录态（SharedPreferences），是否继续？")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("退出登录", (d, w) -> {
                        PrefUtils.logout(this);
                        Intent intent = new Intent(this, LoginActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                        finish();
                    })
                    .show();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        User u = userDao.getById(currentUid());
        if (u != null) {
            etNick.setText(u.nickname);
            etPhone.setText(u.phone);
            ((TextView) findViewById(R.id.tvProfileInfo)).setText(
                    "账号：" + u.account + "   用户ID：" + u.id + "\n昵称与手机号支持修改并写入 user 表");
        }
        List<Product> list = productDao.queryProducts(null, null, "最新发布", currentUid(), null);
        mine.clear();
        mine.addAll(list);
        adapter.notifyDataSetChanged();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        reload();
    }
}
