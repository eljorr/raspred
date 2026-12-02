package com.example.raspred.ui;

import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.FrameLayout;

import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;
import com.example.raspred.R;

public abstract class BaseNavActivity extends AppCompatActivity {

    protected boolean isRootScreen = false;
    protected boolean showReportItem = false;
    private DrawerLayout drawer;
    private FrameLayout navContent;

    @Override
    protected void onCreate(android.os.Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // контент ставится подклассом через setContentView(layout)
    }

    @Override
    public void setContentView(int layoutResID) {
        super.setContentView(R.layout.activity_nav);

        Toolbar toolbar = findViewById(R.id.navToolbar);
        setSupportActionBar(toolbar);

        drawer = findViewById(R.id.drawer);
        navContent = findViewById(R.id.navContent);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawer, toolbar,
                R.string.nav_drawer_open, R.string.nav_drawer_close);
        drawer.addDrawerListener(toggle);

        if (!isRootScreen) {
            // не корневой экран: стрелка «Назад» вместо гамбургера,
            // боковая панель остаётся доступной свайпом от края
            toggle.setDrawerIndicatorEnabled(false);
            toggle.syncState();
            toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
            toolbar.setNavigationOnClickListener(v -> finish());
        } else {
            toggle.syncState(); // рисует «три полоски» слева от заголовка
        }

        NavigationView nav = findViewById(R.id.navView);
        nav.setNavigationItemSelectedListener(item -> {
            boolean handled = NavHelper.handle(this, item);
            drawer.closeDrawer(GravityCompat.START);
            return handled;
        });

        LayoutInflater.from(this).inflate(layoutResID, navContent, true);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        MenuItem rep = menu.findItem(R.id.action_report);
        if (rep != null) rep.setVisible(showReportItem);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (NavHelper.handle(this, item)) return true;
        return super.onOptionsItemSelected(item);
    }
}
