package com.liyx.campusmarket.ui;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.widget.EditText;
import android.widget.TextView;

import com.liyx.campusmarket.R;
import com.liyx.campusmarket.data.CartDao;
import com.liyx.campusmarket.data.OrderDao;
import com.liyx.campusmarket.data.ProductDao;
import com.liyx.campusmarket.data.UserDao;
import com.liyx.campusmarket.data.model.CartItem;
import com.liyx.campusmarket.data.model.Product;
import com.liyx.campusmarket.data.model.User;
import com.liyx.campusmarket.util.FormatUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class CheckoutActivity extends BaseActivity {
    private static final int REQ_ACTION_PICK = 5001;
    private static final int REQ_CONTACTS_PAGE = 5002;

    private final List<CartItem> checkoutItems = new ArrayList<>();
    private OrderDao orderDao;
    private EditText etReceiver, etPhone, etAddress;
    private TextView tvError, tvContactSource;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checkout);
        setupActionBar("商品结算");
        orderDao = new OrderDao(this);

        etReceiver = findViewById(R.id.etReceiver);
        etPhone = findViewById(R.id.etCheckoutPhone);
        etAddress = findViewById(R.id.etAddress);
        tvError = findViewById(R.id.tvCheckoutError);
        tvContactSource = findViewById(R.id.tvContactSource);

        loadItems();

        User u = new UserDao(this).getById(currentUid());
        if (u != null) {
            etReceiver.setText(u.nickname);
            etPhone.setText(u.phone);
        }
        etAddress.setText("河南财经政法大学龙子湖校区6号宿舍楼302室");

        findViewById(R.id.btnFromContacts).setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI);
            startActivityForResult(intent, REQ_ACTION_PICK);
        });
        findViewById(R.id.btnContactsPage).setOnClickListener(v -> {
            Intent intent = new Intent(this, ContactsActivity.class);
            intent.putExtra("for_result", true);
            startActivityForResult(intent, REQ_CONTACTS_PAGE);
        });
        findViewById(R.id.btnSubmitOrder).setOnClickListener(v -> submitOrder());
    }

    private void loadItems() {
        long directId = getIntent().getLongExtra("direct_product_id", -1L);
        checkoutItems.clear();
        if (directId > 0) {
            Product p = new ProductDao(this).getById(directId);
            if (p != null) {
                CartItem it = new CartItem();
                it.id = -1;
                it.productId = p.id;
                it.productName = p.name;
                it.price = p.price;
                it.quantity = 1;
                it.coverPath = p.coverPath;
                it.productStatus = p.status;
                checkoutItems.add(it);
            }
        } else {
            List<CartItem> cartList = new CartDao(this).getCartItems(currentUid());
            for (CartItem it : cartList) if (it.checked) checkoutItems.add(it);
        }

        StringBuilder sb = new StringBuilder();
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem it : checkoutItems) {
            sb.append("• ").append(it.productName).append("  x").append(it.quantity)
                    .append("    ¥").append(FormatUtils.formatMoney(it.price * it.quantity)).append("\n");
            total = total.add(BigDecimal.valueOf(it.price).multiply(BigDecimal.valueOf(it.quantity)));
        }
        ((TextView) findViewById(R.id.tvCheckoutItems)).setText(sb.length() > 0 ? sb.toString().trim() : "暂无可结算商品");
        ((TextView) findViewById(R.id.tvCheckoutTotal)).setText("应付总额：¥ " + FormatUtils.formatMoney(total.doubleValue()));
    }

    private void submitOrder() {
        try {
            long orderId = orderDao.createOrder(
                    currentUid(),
                    checkoutItems,
                    etReceiver.getText().toString(),
                    etPhone.getText().toString(),
                    etAddress.getText().toString());
            toast("下单成功！订单事务已提交");
            Intent intent = new Intent(this, OrderDetailActivity.class);
            intent.putExtra("order_id", orderId);
            intent.putExtra("from_checkout", true);
            startActivity(intent);
            finish();
        } catch (IllegalArgumentException e) {
            tvError.setText("结算校验未通过：" + e.getMessage());
        } catch (Exception e) {
            tvError.setText("下单失败：" + e.getMessage());
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;

        if (requestCode == REQ_CONTACTS_PAGE) {
            String name = data.getStringExtra("name");
            String phone = data.getStringExtra("phone");
            if (name != null) etReceiver.setText(name);
            if (phone != null && !phone.isEmpty()) etPhone.setText(normalizePhone(phone));
            tvContactSource.setText("已通过 Intent 结果回传填入：姓名=" + name + "，电话=" + normalizePhone(phone));
        } else if (requestCode == REQ_ACTION_PICK && data.getData() != null) {
            handleActionPickResult(data.getData());
        }
    }

    /** 解析系统 ACTION_PICK 返回的 contact:// URI，提取姓名和手机号。 */
    private void handleActionPickResult(Uri contactUri) {
        String name = "";
        String contactId = "";
        try (Cursor c = getContentResolver().query(contactUri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idIdx = c.getColumnIndex(ContactsContract.Contacts._ID);
                int nameIdx = c.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME);
                if (idIdx >= 0) contactId = c.getString(idIdx);
                if (nameIdx >= 0) name = c.getString(nameIdx);
            }
        }
        String phone = "";
        if (!contactId.isEmpty()) {
            try (Cursor pc = getContentResolver().query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER},
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID + "=?",
                    new String[]{contactId}, null)) {
                if (pc != null && pc.moveToFirst()) phone = pc.getString(0);
            }
        }
        if (!name.isEmpty()) etReceiver.setText(name);
        if (!phone.isEmpty()) etPhone.setText(normalizePhone(phone));
        tvContactSource.setText("已通过系统 ACTION_PICK 读取联系人：" + contactUri + "\n姓名=" + name + "，电话=" + normalizePhone(phone));
    }

    private String normalizePhone(String raw) {
        if (raw == null) return "";
        String cleaned = raw.replaceAll("[\\s\\-()]", "");
        if (cleaned.startsWith("+86")) cleaned = cleaned.substring(3);
        return cleaned;
    }
}
