package com.liyx.campusmarket.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.liyx.campusmarket.R;
import com.liyx.campusmarket.data.model.Product;
import com.liyx.campusmarket.util.FormatUtils;
import com.liyx.campusmarket.util.ImageUtils;

import java.util.List;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.VH> {
    public interface OnActionListener {
        void onClick(Product product);
        void onEdit(Product product);
        void onDelete(Product product);
    }

    private final List<Product> data;
    private final long currentUserId;
    private final OnActionListener listener;

    public ProductAdapter(List<Product> data, long currentUserId, OnActionListener listener) {
        this.data = data;
        this.currentUserId = currentUserId;
        this.listener = listener;
    }

    public void refreshData(List<Product> newData) {
        data.clear();
        data.addAll(newData);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_product, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Product p = data.get(position);
        h.tvName.setText(p.name);
        h.tvMeta.setText(p.category + " · " + p.conditionLevel + " · " + p.status);
        h.tvSeller.setText("卖家：" + (p.sellerName == null || p.sellerName.isEmpty() ? "校园用户" : p.sellerName));
        h.tvPrice.setText("¥ " + FormatUtils.formatMoney(p.price));
        ImageUtils.loadCover(h.ivCover, p.coverPath);

        boolean mine = p.sellerId == currentUserId;
        h.btnEdit.setVisibility(mine ? View.VISIBLE : View.GONE);
        h.btnDelete.setVisibility(mine ? View.VISIBLE : View.GONE);

        h.itemView.setOnClickListener(v -> listener.onClick(p));
        h.btnEdit.setOnClickListener(v -> listener.onEdit(p));
        h.btnDelete.setOnClickListener(v -> listener.onDelete(p));
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView ivCover;
        TextView tvName, tvMeta, tvSeller, tvPrice;
        View btnEdit, btnDelete;

        VH(View itemView) {
            super(itemView);
            ivCover = itemView.findViewById(R.id.ivCover);
            tvName = itemView.findViewById(R.id.tvName);
            tvMeta = itemView.findViewById(R.id.tvMeta);
            tvSeller = itemView.findViewById(R.id.tvSeller);
            tvPrice = itemView.findViewById(R.id.tvPrice);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}
