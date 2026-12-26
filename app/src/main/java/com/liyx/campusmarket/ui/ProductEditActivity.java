package com.liyx.campusmarket.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.liyx.campusmarket.R;
import com.liyx.campusmarket.data.ProductDao;
import com.liyx.campusmarket.data.model.Product;
import com.liyx.campusmarket.util.FormatUtils;
import com.liyx.campusmarket.util.ImageUtils;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ProductEditActivity extends BaseActivity {
    private static final int REQ_PICK_IMG = 6101;
    private static final int REQ_CAMERA_PERM = 6102;
    private static final int REQ_TAKE_PHOTO = 6103;

    private long productId = -1L;
    private Product editing;
    private String coverPath = "";
    private Uri cameraUri;

    private TextView tvTitle, tvError;
    private ImageView ivPreview;
    private EditText etName, etPrice, etDesc;
    private Spinner spCategory, spCondition, spStatus;
    private ProductDao productDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_edit);
        productId = getIntent().getLongExtra("product_id", -1L);
        setupActionBar(productId > 0 ? "编辑商品" : "发布闲置");
        productDao = new ProductDao(this);

        tvTitle = findViewById(R.id.tvEditTitle);
        tvError = findViewById(R.id.tvEditError);
        ivPreview = findViewById(R.id.ivPreview);
        etName = findViewById(R.id.etProdName);
        etPrice = findViewById(R.id.etProdPrice);
        etDesc = findViewById(R.id.etProdDesc);
        spCategory = findViewById(R.id.spEditCategory);
        spCondition = findViewById(R.id.spEditCondition);
        spStatus = findViewById(R.id.spEditStatus);

        List<String> statusList = Arrays.asList("在售", "已预订", "下架", "已售出");
        spStatus.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, statusList));

        if (productId > 0) {
            editing = productDao.getById(productId);
            if (editing != null) bindProduct(editing);
        } else {
            tvTitle.setText("发布新商品（录入后广播与 Provider 同步通知）");
        }

        findViewById(R.id.btnPickImage).setOnClickListener(v -> openAlbum());
        findViewById(R.id.btnTakePhoto).setOnClickListener(v -> tryOpenCamera());
        findViewById(R.id.btnSaveProduct).setOnClickListener(v -> saveProduct());
    }

    private void bindProduct(Product p) {
        tvTitle.setText("编辑商品（ID=" + p.id + "，保存后结果回传给列表页）");
        etName.setText(p.name);
        etPrice.setText(FormatUtils.formatMoney(p.price));
        etDesc.setText(p.description);
        coverPath = p.coverPath == null ? "" : p.coverPath;
        ImageUtils.loadCover(ivPreview, coverPath);
        setSpinnerSelection(spCategory, p.category);
        setSpinnerSelection(spCondition, p.conditionLevel);
        setSpinnerSelection(spStatus, p.status);
    }

    private void setSpinnerSelection(Spinner spinner, String value) {
        for (int i = 0; i < spinner.getCount(); i++) {
            if (value != null && value.equals(String.valueOf(spinner.getItemAtPosition(i)))) {
                spinner.setSelection(i);
                return;
            }
        }
    }

    private void openAlbum() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, REQ_PICK_IMG);
    }

    private void tryOpenCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, REQ_CAMERA_PERM);
            return;
        }
        launchCamera();
    }

    private void launchCamera() {
        try {
            File dir = new File(getCacheDir(), "camera");
            if (!dir.exists()) dir.mkdirs();
            File photoFile = new File(dir, "cam_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.CHINA).format(new Date()) + ".jpg");
            cameraUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", photoFile);
            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            intent.putExtra(MediaStore.EXTRA_OUTPUT, cameraUri);
            intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            startActivityForResult(intent, REQ_TAKE_PHOTO);
        } catch (Exception e) {
            toast("无法调起相机，已改用相册选图");
            openAlbum();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_CAMERA_PERM && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            launchCamera();
        } else if (requestCode == REQ_CAMERA_PERM) {
            toast("未授予相机权限，可改用相册选择图片");
        }
    }

    private void saveProduct() {
        String name = etName.getText().toString();
        String priceText = etPrice.getText().toString();
        String category = String.valueOf(spCategory.getSelectedItem());
        String err = FormatUtils.validateProduct(name, priceText, category);
        if (err != null) {
            tvError.setText("录入校验未通过：" + err);
            toast(err);
            return;
        }
        try {
            Product p = new Product();
            if (editing != null) p = editing;
            p.name = name.trim();
            p.price = Double.parseDouble(priceText.trim());
            p.category = category;
            p.conditionLevel = String.valueOf(spCondition.getSelectedItem());
            p.status = spEditStatusText();
            p.description = etDesc.getText().toString().trim();
            p.coverPath = coverPath;
            if (editing == null) {
                p.sellerId = currentUid();
                p.createdAt = System.currentTimeMillis();
                long newId = productDao.insertProduct(p);
                deliverResult(newId, "新增商品成功，新记录出现在列表首行");
            } else {
                productDao.updateProduct(p);
                deliverResult(p.id, "修改商品 #" + p.id + " 成功");
            }
        } catch (Exception e) {
            tvError.setText("保存失败：" + e.getMessage());
        }
    }

    private String spEditStatusText() {
        return String.valueOf(spStatus.getSelectedItem());
    }

    private void deliverResult(long id, String msg) {
        Intent result = new Intent();
        result.putExtra("product_id", id);
        result.putExtra("result_msg", msg);
        setResult(RESULT_OK, result);
        toast(msg);
        finish();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK) return;
        try {
            if (requestCode == REQ_PICK_IMG && data != null && data.getData() != null) {
                coverPath = ImageUtils.compressAndSaveUri(this, data.getData());
                ImageUtils.loadCover(ivPreview, coverPath);
                tvError.setText("");
                toast("图片已压缩并保存到私有目录");
            } else if (requestCode == REQ_TAKE_PHOTO && cameraUri != null) {
                coverPath = ImageUtils.compressAndSaveUri(this, cameraUri);
                ImageUtils.loadCover(ivPreview, coverPath);
                toast("拍照图片已压缩保存");
            }
        } catch (Exception e) {
            tvError.setText("图片处理失败：" + e.getMessage());
        }
    }
}
