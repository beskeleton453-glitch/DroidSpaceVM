package com.droidspace.core.proxy;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import com.droidspace.core.VirtualCore;
import com.droidspace.core.nativebridge.NativeSandbox;
import dalvik.system.DexClassLoader;
import java.io.File;

public class ProxyActivity extends Activity {
    public static final String EXTRA_TARGET_PKG = "extra_target_pkg";
    public static final String EXTRA_TARGET_LABEL = "extra_target_label";
    public static final String EXTRA_USER_ID = "extra_user_id";
    public static final String EXTRA_APK_PATH = "extra_apk_path";
    public static final String EXTRA_DATA_DIR = "extra_data_dir";

    public static class P0 extends ProxyActivity {}
    public static class P1 extends ProxyActivity {}
    public static class P2 extends ProxyActivity {}
    public static class P3 extends ProxyActivity {}

    public static Class<? extends ProxyActivity> forSlot(int slot) {
        switch (Math.abs(slot) % 4) {
            case 0: return P0.class;
            case 1: return P1.class;
            case 2: return P2.class;
            default: return P3.class;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final String pkg = getIntent().getStringExtra(EXTRA_TARGET_PKG);
        final String label = getIntent().getStringExtra(EXTRA_TARGET_LABEL);
        final int userId = getIntent().getIntExtra(EXTRA_USER_ID, 0);
        final String apkPath = getIntent().getStringExtra(EXTRA_APK_PATH);
        final String dataDir = getIntent().getStringExtra(EXTRA_DATA_DIR);

        String loaderStatus;
        try {
            File apkFile = new File(apkPath != null ? apkPath : "");
            apkFile.setReadOnly();
            File optDir = new File(dataDir, "oat");
            if (!optDir.exists()) optDir.mkdirs();
            File libDir = new File(apkFile.getParentFile(), "lib");
            new DexClassLoader(
                    apkFile.getAbsolutePath(),
                    optDir.getAbsolutePath(),
                    libDir.getAbsolutePath(),
                    getClassLoader());
            loaderStatus = "DEX Read-Only OK";
        } catch (Throwable t) {
            loaderStatus = "DEX Load: " + t.getClass().getSimpleName();
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.parseColor("#F5F7FA"));
        root.setPadding(56, 56, 56, 56);

        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.WHITE);
        cardBg.setCornerRadius(36f);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setBackground(cardBg);
        card.setElevation(8f);
        card.setPadding(48, 56, 48, 48);

        ImageView iconView = new ImageView(this);
        Drawable icon = VirtualCore.get().loadAppIcon(pkg, apkPath);
        iconView.setImageDrawable(icon);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(76), dp(76));
        card.addView(iconView, iconLp);

        TextView title = new TextView(this);
        title.setText(label != null ? label : pkg);
        title.setTextSize(20f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.parseColor("#111827"));
        title.setPadding(0, 24, 0, 4);
        card.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Space #" + userId + "  •  " + Application.getProcessName());
        sub.setTextSize(12f);
        sub.setTextColor(Color.parseColor("#16A34A"));
        card.addView(sub);

        TextView info = new TextView(this);
        info.setTextColor(Color.parseColor("#4B5563"));
        info.setTextSize(12.5f);
        info.setPadding(0, 28, 0, 28);
        info.setText(
                "Đã nạp gói vào vùng cô lập (" + loaderStatus + ", " +
                (NativeSandbox.getPageSizeBytes() / 1024) + " KB page).\n\n" +
                "Lưu ý: Để hiển thị giao diện Activity thật của app bên thứ ba ngay trong cửa sổ clone, " +
                "cần gắn thêm nhân hook Binder/ActivityThread đầy đủ (Bcore / BlackBox engine)."
        );
        card.addView(info);

        Button launchHost = pillButton("Mở app gốc trên máy", "#22C55E", "#FFFFFF");
        launchHost.setOnClickListener(v -> {
            Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
            if (launch != null) {
                startActivity(launch);
            } else {
                Toast.makeText(this, "App này không có Activity khởi chạy trực tiếp", Toast.LENGTH_SHORT).show();
            }
        });
        card.addView(launchHost, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));

        Button backBtn = pillButton("Quay lại Space", "#E5E7EB", "#111827");
        backBtn.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44));
        backLp.setMargins(0, dp(10), 0, 0);
        card.addView(backBtn, backLp);

        root.addView(card, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(root);
    }

    private Button pillButton(String text, String bgHex, String textHex) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(bgHex));
        bg.setCornerRadius(dp(24));
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.parseColor(textHex));
        b.setBackground(bg);
        return b;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
