package com.nebula.cleaner;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.util.Locale;

public class MainActivity extends Activity {
    private LinearLayout root;
    private TextView status;
    private TextView cacheValue;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF10131D);
        getWindow().setNavigationBarColor(0xFF10131D);
        getWindow().getDecorView().setSystemUiVisibility(0);
        buildUi();
        refreshCache();
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(8), dp(8), dp(8), dp(8));
        return t;
    }

    private Button button(String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label); b.setAllCaps(false);
        b.setTextSize(15);
        b.setOnClickListener(v -> action.run());
        return b;
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(22), dp(20), dp(24));
        root.setBackgroundColor(0xFF10131D);
        scroll.addView(root);
        setContentView(scroll);

        root.addView(text("✦ NEBULA", 15, 0xFFFFC46B));
        root.addView(text("C L E A N E R", 27, 0xFFFFFFFF));
        root.addView(text("Умная очистка памяти", 14, 0xFF9BA6BC));

        TextView panel = text("КЭШ ЭТОГО ПРИЛОЖЕНИЯ", 13, 0xFFB8C2D8);
        root.addView(panel);
        cacheValue = text("Проверяем…", 32, 0xFFFFC46B);
        root.addView(cacheValue);
        root.addView(button("ОЧИСТИТЬ ДОСТУПНЫЙ КЭШ", () -> {
            long before = cacheSize(getCacheDir());
            deleteContents(getCacheDir());
            File ext = getExternalCacheDir();
            if (ext != null) deleteContents(ext);
            refreshCache();
            status.setText("Очищен кеш NEBULA CLEANER: " + format(before) +
                    ". Кеш других приложений Android защищает.");
        }));

        root.addView(text("МАКСИМАЛЬНАЯ ОЧИСТКА", 17, 0xFFFFFFFF));
        root.addView(button("Открыть настройки памяти", () -> openStorage()));
        root.addView(button("Открыть список приложений", () ->
                startActivity(new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS))));
        root.addView(button("Выбрать временные файлы для удаления", () -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION |
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(i, 41);
        }));
        root.addView(text("ПОДСКАЗКА", 13, 0xFFFFC46B));
        root.addView(text("Чтобы очистить кеш конкретного приложения: открой его в настройках Android → Память и кеш → Очистить кеш. Не нажимай «Очистить хранилище», если не хочешь сбрасывать данные приложения.", 13, 0xFFB8C2D8));
        status = text("Готов к работе. Личные фото и документы не трогаем.", 13, 0xFF72D6A0);
        root.addView(status);
        root.addView(text("Android 16 • Без Root • Без рекламы • Без регистрации", 11, 0xFF778198));
    }

    private void openStorage() {
        try { startActivity(new Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)); }
        catch (Exception e) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
    }

    private void refreshCache() {
        long size = cacheSize(getCacheDir());
        File ext = getExternalCacheDir();
        if (ext != null) size += cacheSize(ext);
        cacheValue.setText(format(size));
    }

    private long cacheSize(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long total = 0; File[] files = f.listFiles();
        if (files != null) for (File child : files) total += cacheSize(child);
        return total;
    }

    private void deleteContents(File f) {
        if (f == null || !f.exists()) return;
        File[] files = f.listFiles();
        if (files != null) for (File child : files) {
            if (child.isDirectory()) deleteContents(child);
            child.delete();
        }
    }

    private String format(long bytes) {
        if (bytes < 1024) return bytes + " Б";
        if (bytes < 1024L*1024) return String.format(Locale.getDefault(), "%.1f КБ", bytes/1024.0);
        return String.format(Locale.getDefault(), "%.1f МБ", bytes/(1024.0*1024.0));
    }

    @Override protected void onResume() { super.onResume(); if (cacheValue != null) refreshCache(); }
}
