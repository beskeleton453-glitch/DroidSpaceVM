package com.droidspace.core.proxy;

import android.app.Activity;
import android.app.Application;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.droidspace.core.nativebridge.NativeSandbox;
import dalvik.system.DexClassLoader;
import java.io.File;

public class ProxyActivity extends Activity {
    public static final String EXTRA_TARGET_PKG = "extra_target_pkg";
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

        String pkg = getIntent().getStringExtra(EXTRA_TARGET_PKG);
        int userId = getIntent().getIntExtra(EXTRA_USER_ID, 0);
        String apkPath = getIntent().getStringExtra(EXTRA_APK_PATH);
        String dataDir = getIntent().getStringExtra(EXTRA_DATA_DIR);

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
            loaderStatus = "DexClassLoader OK (Read-Only DCL)";
        } catch (Throwable t) {
            loaderStatus = "DEX Load: " + t.getClass().getSimpleName() + ": " + t.getMessage();
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.parseColor("#0B0F17"));
        root.setPadding(56, 56, 56, 56);

        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.parseColor("#131A26"));
        cardBg.setCornerRadius(32f);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(cardBg);
        card.setPadding(48, 48, 48, 48);

        TextView title = new TextView(this);
        title.setText("Sandbox Slot Running");
        title.setTextSize(22f);
        title.setTextColor(Color.parseColor("#4FD1C5"));

        TextView info = new TextView(this);
        info.setTextColor(Color.parseColor("#E2E8F0"));
        info.setTextSize(14f);
        info.setPadding(0, 28, 0, 0);
        info.setText(
                "Package: " + pkg + "\n" +
                "Space: #" + userId + "\n" +
                "Process: " + Application.getProcessName() + "\n" +
                "Page Size: " + (NativeSandbox.getPageSizeBytes() / 1024) + " KB\n" +
                "Data Dir: " + dataDir + "\n" +
                "Loader: " + loaderStatus
        );

        card.addView(title);
        card.addView(info);
        root.addView(card);
        setContentView(root);
    }
}
