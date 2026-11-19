package com.example.raspred.ui;

import android.os.Bundle;
import android.widget.Toast;

import com.example.raspred.R;

public class AfhnActivity extends BaseNavActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_afhn);
        setTitle("АФН");

        findViewById(R.id.afFab).setOnClickListener(v ->
                Toast.makeText(this, "Форма акта в разработке",
                        Toast.LENGTH_SHORT).show());
    }
}
