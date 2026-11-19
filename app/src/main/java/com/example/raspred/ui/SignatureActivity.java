package com.example.raspred.ui;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.io.FileOutputStream;

public class SignatureActivity extends AppCompatActivity {

    private DrawView dv;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setTitle("Подпись СТ");

        int p = (int) (16 * getResources().getDisplayMetrics().density);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(p, p, p, p);

        TextView hint = new TextView(this);
        hint.setText("Нарисуйте подпись пальцем в рамке");
        root.addView(hint);

        dv = new DrawView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        lp.topMargin = p;
        lp.bottomMargin = p;
        dv.setLayoutParams(lp);
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.WHITE);
        gd.setStroke(2, Color.GRAY);
        dv.setBackground(gd);
        root.addView(dv);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button bClear = new Button(this);
        bClear.setText("Очистить");
        bClear.setOnClickListener(v -> dv.clear());
        Button bSave = new Button(this);
        bSave.setText("Сохранить");
        bSave.setOnClickListener(v -> save());
        row.addView(bClear, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(bSave, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(row);

        setContentView(root);
    }

    private void save() {
        if (dv.isEmpty()) {
            Toast.makeText(this, "Нарисуйте подпись", Toast.LENGTH_SHORT).show();
            return;
        }
        Bitmap bm = dv.toBitmap();
        try {
            File f = new File(getFilesDir(), "signature.png");
            FileOutputStream fo = new FileOutputStream(f);
            bm.compress(Bitmap.CompressFormat.PNG, 100, fo);
            fo.close();
            Toast.makeText(this, "Подпись сохранена", Toast.LENGTH_SHORT).show();
            finish();
        } catch (Exception e) {
            Toast.makeText(this, "Ошибка сохранения", Toast.LENGTH_SHORT).show();
        }
    }

    private static class DrawView extends View {
        private final Path path = new Path();
        private final Paint paint = new Paint();
        private float lastX, lastY;

        DrawView(android.content.Context c) {
            super(c);
            paint.setColor(Color.BLACK);
            paint.setStrokeWidth(6f * getResources().getDisplayMetrics().density);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setAntiAlias(true);
        }

        boolean isEmpty() { return path.isEmpty(); }

        void clear() {
            path.reset();
            invalidate();
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX(), y = e.getY();
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    path.moveTo(x, y);
                    lastX = x;
                    lastY = y;
                    break;
                case MotionEvent.ACTION_MOVE: {
                    float mx = (lastX + x) / 2, my = (lastY + y) / 2;
                    path.quadTo(lastX, lastY, mx, my);
                    lastX = x;
                    lastY = y;
                    break;
                }
                case MotionEvent.ACTION_UP:
                    path.lineTo(x, y);
                    break;
            }
            invalidate();
            return true;
        }

        @Override
        protected void onDraw(Canvas c) {
            c.drawPath(path, paint);
        }

        Bitmap toBitmap() {
            android.graphics.RectF b = new android.graphics.RectF();
            path.computeBounds(b, true);
            float pad = 8 * getResources().getDisplayMetrics().density;
            float left = Math.max(0, b.left - pad);
            float top = Math.max(0, b.top - pad);
            float right = Math.min(getWidth(), b.right + pad);
            float bottom = Math.min(getHeight(), b.bottom + pad);
            int w = Math.max(1, Math.round(right - left));
            int h = Math.max(1, Math.round(bottom - top));
            Bitmap bm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bm);
            c.translate(-left, -top);
            c.drawPath(path, paint);
            return bm;
        }
    }
}
