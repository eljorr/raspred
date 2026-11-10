package com.example.raspred.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.raspred.R;

public class SimpleAdapter extends RecyclerView.Adapter<SimpleAdapter.VH> {

    public interface Binder {
        int count();
        void bind(VH h, int pos);
    }

    public interface OnClick {
        void onClick(int pos);
    }

    public interface OnLongClick {
        void onLongClick(int pos);
    }

    private final LayoutInflater inf;
    private final Binder binder;
    private OnClick onClick;
    private OnLongClick onLongClick;

    public SimpleAdapter(@NonNull Context c, Binder b) {
        inf = LayoutInflater.from(c);
        binder = b;
    }

    public void setOnClick(OnClick o) {
        onClick = o;
    }

    public void setOnLongClick(OnLongClick o) {
        onLongClick = o;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(inf.inflate(R.layout.item_simple, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        binder.bind(h, pos);
    }

    @Override
    public int getItemCount() {
        return binder.count();
    }

    public class VH extends RecyclerView.ViewHolder {
        public final TextView tvTitle;
        public final TextView tvSub;
        public final View stripe;
        public final TextView badge;

        public VH(@NonNull View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tvTitle);
            tvSub = v.findViewById(R.id.tvSub);
            stripe = v.findViewById(R.id.stripe);
            badge = v.findViewById(R.id.tvStatusBadge);

            // По умолчанию статусная полоса и бейдж скрыты —
            // списки магазинов/СВ/ТМЦ их не показывают
            stripe.setVisibility(View.GONE);
            badge.setVisibility(View.GONE);

            v.setOnClickListener(x -> {
                if (onClick != null) onClick.onClick(getAdapterPosition());
            });
            v.setOnLongClickListener(x -> {
                if (onLongClick != null) onLongClick.onLongClick(getAdapterPosition());
                return true;
            });
        }
    }
}
