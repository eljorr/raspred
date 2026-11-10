package com.example.raspred.ui;

import android.content.Context;
import android.widget.ArrayAdapter;
import android.widget.Filter;
import android.widget.Filterable;

import java.util.ArrayList;
import java.util.List;

public class StrictPrefixArrayAdapter extends ArrayAdapter<String> implements Filterable {

    private final List<String> all;
    private final StrictFilter filter = new StrictFilter();

    public StrictPrefixArrayAdapter(Context c, List<String> items) {
        super(c, android.R.layout.simple_dropdown_item_1line, new ArrayList<>(items));
        all = new ArrayList<>(items);
    }

    @Override
    public Filter getFilter() {
        return filter;
    }

    private class StrictFilter extends Filter {
        @Override
        protected FilterResults performFiltering(CharSequence constraint) {
            List<String> res = new ArrayList<>();
            String q = constraint == null ? "" : constraint.toString().trim().toLowerCase();
            if (q.isEmpty()) {
                res.addAll(all);                       // пустой запрос — весь список
            } else {
                for (String s : all)
                    if (s != null && s.toLowerCase().startsWith(q)) res.add(s);
            }
            FilterResults fr = new FilterResults();
            fr.values = res;
            fr.count = res.size();
            return fr;
        }

        @Override
        protected void publishResults(CharSequence constraint, FilterResults results) {
            clear();
            if (results.values != null) {
                //noinspection unchecked
                addAll((List<String>) results.values);
            }
            notifyDataSetChanged();
        }
    }
}
