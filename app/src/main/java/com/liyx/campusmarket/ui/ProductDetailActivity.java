package com.liyx.campusmarket.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;

import com.liyx.campusmarket.R;
import com.liyx.campusmarket.data.CartDao;
import com.liyx.campusmarket.data.ProductDao;
import com.liyx.campusmarket.data.model.Product;
import com.liyx.campusmarket.util.FormatUtils;
import com.liyx.campusmarket.util.ImageUtils;
import com.liyx.campusmarket.util.NotifyHelper;

public class ProductDetailActivity extends BaseActivity {
    private long productId;
    private Product product;
    private ProductDao productDao;
    private CartDao cartDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_detail);
        setupActionBar("商品详情");
        productId = getIntent().getLongExtra("product_id", -1L);
        productDao = new ProductDao(this);
        cartDao = new CartDao(this);

        findViewById(R.id.btnAddCart).setOnClickListener(v -> addCart(false));
        findViewById(R.id.btnBuyNow).setOnClickListener(v -> buyNow());
        findViewById(R.id.btnContactSeller).setOnClickListener(v -> dialSeller());
        findViewById(R.id.btnShareProduct).setOnClickListener(v -> shareProduct());
        findViewById(R.id.btnProviderRead).setOnClickListener(v -> queryViaProvider());
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        product = productDao.getById(productId);
        if (product == null) {
            toast("商品不存在或已被删除");
            finish();
            return;
        }
        ((ImageView) findViewById(R.id.ivDetailCover)).setContentDescription(product.name + "封面");
        ImageUtils.loadCover((ImageView) findViewById(R.id.ivDetailCover), product.coverPath);
        ((TextView) findViewById(R.id.tvDetailName)).setText(product.name);
        ((TextView) findViewById(R.id.tvDetailStatus)).setText("【" + product.status + "】");
        ((TextView) findViewById(R.id.tvDetailPrice)).setText("¥ " + FormatUtils.formatMoney(product.price));
        ((TextView) findViewById(R.id.tvDetailTags)).setText("分类：" + product.category + "   |   成色：" + product.conditionLevel + "   |   ID：" + product.id);
        ((TextView) findViewById(R.id.tvDetailSeller)).setText(
                "卖家：" + (product.sellerName == null || product.sellerName.isEmpty() ? "校园用户" : product.sellerName)
                        + "\n联系电话：" + (product.sellerPhone == null || product.sellerPhone.isEmpty() ? "未填写" : product.sellerPhone)
                        + "\n发布时间：" + FormatUtils.formatTime(product.createdAt));
        ((TextView) findViewById(R.id.tvDetailDesc)).setText("商品描述：\n" + (product.description == null ? "" : product.description));
    }

    private void addCart(boolean goCart) {
        String err = cartDao.addToCart(currentUid(), product.id);
        if (err != null) {
            toast(err);
        } else {
            toast("已加入购物车（已触发数据变更广播）");
            if (goCart) startActivity(new Intent(this, CartActivity.class));
        }
    }

    private void buyNow() {
        if (!"在售".equals(product.status)) {
            toast("该商品当前状态为「" + product.status + "」，暂不可购买");
            return;
        }
        Intent intent = new Intent(this, CheckoutActivity.class);
        intent.putExtra("direct_product_id", product.id);
        startActivity(intent);
    }

    /** 隐式 Intent：ACTION_DIAL 调起系统拨号界面。 */
    private void dialSeller() {
        String phone = product.sellerPhone == null || product.sellerPhone.isEmpty() ? "13800001234" : product.sellerPhone;
        Intent intent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone));
        startActivity(intent);
    }

    private void shareProduct() {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "校园集市好物推荐");
        send.putExtra(Intent.EXTRA_TEXT, "【校园集市】" + product.name + " 仅售 ¥" + FormatUtils.formatMoney(product.price)
                + "（" + product.conditionLevel + "），卖家：" + product.sellerName);
        startActivity(Intent.createChooser(send, "分享商品给同学"));
    }

    /** 通过自定义 ContentProvider 的 URI 跨进程读取当前商品并展示原始返回数据。 */
    private void queryViaProvider() {
        StringBuilder sb = new StringBuilder();
        sb.append("查询 URI：").append(NotifyHelper.PRODUCT_URI.toString()).append("\n");
        sb.append("WHERE：id = ").append(product.id).append("\n\n");
        try (Cursor c = getContentResolver().query(NotifyHelper.PRODUCT_URI, null,
                "id=?", new String[]{String.valueOf(product.id)}, null)) {
            int count = c != null ? c.getCount() : 0;
            sb.append("ContentResolver 返回行数：").append(count).append("\n\n");
            if (c != null && c.moveToFirst()) {
                int nameIdx = c.getColumnIndexOrThrow("name");
                int priceIdx = c.getColumnIndexOrThrow("price");
                int catIdx = c.getColumnIndexOrThrow("category");
                int sellerIdx = c.getColumnIndexOrThrow("seller_id");
                int statusIdx = c.getColumnIndexOrThrow("status");
                sb.append("name = ").append(c.getString(nameIdx)).append("\n");
                sb.append("price = ").append(c.getDouble(priceIdx)).append("\n");
                sb.append("category = ").append(c.getString(catIdx)).append("\n");
                sb.append("seller_id = ").append(c.getLong(sellerIdx)).append("\n");
                sb.append("status = ").append(c.getString(statusIdx));
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("自定义 ContentProvider 读取结果")
                .setMessage(sb.toString())
                .setPositiveButton("知道了", null)
                .show();
    }
}
