package com.example.raspred.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.raspred.R;

public class GroupedAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface Binder {
        int count();
        boolean isSection(int pos);
        void bindSection(SectionVH h, int pos);
        void bindRecord(RecordVH h, int pos);
    }

    public interface OnSectionClick { void onClick(int pos); }
    public interface OnRecordClick { void onClick(int pos); }
    public interface OnRecordLongClick { void onLongClick(int pos); }
    public interface OnBadgeClick { void onClick(int pos); }

    private final LayoutInflater inf;
    private final Binder binder;
    private OnSectionClick onSection;
    private OnRecordClick onRecord;
    private OnRecordLongClick onRecordLong;
    private OnBadgeClick onBadge;

    public GroupedAdapter(@NonNull Context c, Binder b) {
        inf = LayoutInflater.from(c);
        binder = b;
    }

    public void setOnSectionClick(OnSectionClick o) { onSection = o; }
    public void setOnRecordClick(OnRecordClick o) { onRecord = o; }
    public void setOnRecordLongClick(OnRecordLongClick o) { onRecordLong = o; }
    public void setOnBadgeClick(OnBadgeClick o) { onBadge = o; }

    public class SectionVH extends RecyclerView.ViewHolder {
        public final TextView tvSection;

        public SectionVH(@NonNull View v) {
            super(v);
            tvSection = v.findViewById(R.id.tvSection);
            v.setOnClickListener(x -> {
                if (onSection != null) onSection.onClick(getAdapterPosition());
            });
        }
    }

    public class RecordVH extends RecyclerView.ViewHolder {
        public final TextView tvTitle;
        public final TextView tvSub;
        public final TextView badge;
        public final View stripe;

        public RecordVH(@NonNull View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tvTitle);
            tvSub = v.findViewById(R.id.tvSub);
            badge = v.findViewById(R.id.tvStatusBadge);
            stripe = v.findViewById(R.id.stripe);
            stripe.setVisibility(View.GONE);
            badge.setVisibility(View.GONE);

            v.setOnClickListener(x -> {
                if (onRecord != null) onRecord.onClick(getAdapterPosition());
            });
            v.setOnLongClickListener(x -> {
                if (onRecordLong != null) onRecordLong.onLongClick(getAdapterPosition());
                return true;
            });
            badge.setOnClickListener(x -> {
                if (onBadge != null) onBadge.onClick(getAdapterPosition());
            });
        }
    }

    @Override
    public int getItemViewType(int pos) {
        return binder.isSection(pos) ? 0 : 1;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == 0)
            return new SectionVH(inf.inflate(R.layout.item_section, parent, false));
        return new RecordVH(inf.inflate(R.layout.item_simple, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int pos) {
        if (h instanceof SectionVH) binder.bindSection((SectionVH) h, pos);
        else binder.bindRecord((RecordVH) h, pos);
    }

    @Override
    public int getItemCount() {
        return binder.count();
    }
}
