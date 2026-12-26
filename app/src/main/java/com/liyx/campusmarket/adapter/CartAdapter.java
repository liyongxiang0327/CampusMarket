package com.liyx.campusmarket.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.liyx.campusmarket.R;
import com.liyx.campusmarket.data.model.CartItem;
import com.liyx.campusmarket.util.FormatUtils;
import com.liyx.campusmarket.util.ImageUtils;

import java.util.List;

public class CartAdapter extends RecyclerView.Adapter<CartAdapter.VH> {
    public interface OnCartListener {
        void onCheck(CartItem item, boolean checked);
        void onQuantity(CartItem item, int delta);
        void onDelete(CartItem item);
    }

    private final List<CartItem> data;
    private final OnCartListener listener;

    public CartAdapter(List<CartItem> data, OnCartListener listener) {
        this.data = data;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_cart, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        CartItem item = data.get(position);
        h.tvName.setText(item.productName);
        h.tvPrice.setText("¥ " + FormatUtils.formatMoney(item.price));
        h.tvStatus.setText("商品状态：" + item.productStatus);
        h.tvQty.setText(String.valueOf(item.quantity));
        h.cbCheck.setOnCheckedChangeListener(null);
        h.cbCheck.setChecked(item.checked);
        ImageUtils.loadCover(h.ivCover, item.coverPath);

        h.cbCheck.setOnCheckedChangeListener((btn, checked) -> listener.onCheck(item, checked));
        h.btnMinus.setOnClickListener(v -> listener.onQuantity(item, -1));
        h.btnPlus.setOnClickListener(v -> listener.onQuantity(item, 1));
        h.btnDel.setOnClickListener(v -> listener.onDelete(item));
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        CheckBox cbCheck;
        ImageView ivCover;
        TextView tvName, tvPrice, tvStatus, btnMinus, tvQty, btnPlus;
        View btnDel;

        VH(View v) {
            super(v);
            cbCheck = v.findViewById(R.id.cbCheck);
            ivCover = v.findViewById(R.id.ivCover);
            tvName = v.findViewById(R.id.tvName);
            tvPrice = v.findViewById(R.id.tvPrice);
            tvStatus = v.findViewById(R.id.tvStatus);
            btnMinus = v.findViewById(R.id.btnMinus);
            tvQty = v.findViewById(R.id.tvQty);
            btnPlus = v.findViewById(R.id.btnPlus);
            btnDel = v.findViewById(R.id.btnDel);
        }
    }
}
