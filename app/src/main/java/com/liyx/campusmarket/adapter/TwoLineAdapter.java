package com.liyx.campusmarket.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.liyx.campusmarket.R;

import java.util.ArrayList;
import java.util.List;

public class TwoLineAdapter extends RecyclerView.Adapter<TwoLineAdapter.VH> {
    public interface OnItemClick {
        void onClick(String title, String sub, int position);
    }

    public static class Row {
        public final String title;
        public final String sub;
        public Row(String title, String sub) {
            this.title = title;
            this.sub = sub;
        }
    }

    private final List<Row> rows;
    private final OnItemClick listener;

    public TwoLineAdapter(OnItemClick listener) {
        this.rows = new ArrayList<>();
        this.listener = listener;
    }

    public void submit(List<Row> newRows) {
        rows.clear();
        rows.addAll(newRows);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_two_line, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Row r = rows.get(position);
        h.tvTitle.setText(r.title);
        h.tvSub.setText(r.sub);
        h.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onClick(r.title, r.sub, h.getAdapterPosition());
        });
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle, tvSub;
        VH(View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tvTitle);
            tvSub = v.findViewById(R.id.tvSub);
        }
    }
}
