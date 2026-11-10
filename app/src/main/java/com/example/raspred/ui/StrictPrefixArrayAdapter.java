package com.example.raspred.ui;

import android.content.Context;
import android.widget.ArrayAdapter;
import android.widget.Filter;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;

/** Подсказка работает только по началу слова: показывает коды, начинающиеся с введённого текста. */
public class StrictPrefixArrayAdapter extends ArrayAdapter<String> {

    private final List<String> items;

    public StrictPrefixArrayAdapter(@NonNull Context c, List<String> src) {
        super(c, android.R.layout.simple_dropdown_item_1line, new ArrayList<>());
        items = new ArrayList<>(src);
    }

    @NonNull
    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence cs) {
                FilterResults res = new FilterResults();
                String p = cs == null ? "" : cs.toString().trim().toLowerCase();
                List<String> out = new ArrayList<>();
                if (!p.isEmpty()) {
                    for (String s : items) {
                        if (s != null && s.toLowerCase().startsWith(p)) out.add(s);
                    }
                }
                res.values = out;
                res.count = out.size();
                return res;
            }

            @SuppressWarnings("unchecked")
            @Override
            protected void publishResults(CharSequence cs, FilterResults fr) {
                clear();
                if (fr.values != null) addAll((List<String>) fr.values);
                notifyDataSetChanged();
            }
        };
    }
}
