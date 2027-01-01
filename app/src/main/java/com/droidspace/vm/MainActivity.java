package com.droidspace.vm;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.droidspace.core.VirtualCore;
import com.droidspace.core.model.CompatReport;
import com.droidspace.core.model.VirtualAppInfo;
import java.util.List;

public class MainActivity extends Activity {
    private static final int REQ_PICK_APP = 2001;

    private int selectedUserId = 0;
    private LinearLayout gridContainer;
    private LinearLayout spaceRow;
    private TextView statusText;
    private VirtualCore core;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        core = VirtualCore.get();
        setContentView(buildUi());
        refreshUi();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_APP && resultCode == RESULT_OK) {
            refreshUi();
        }
    }

    private ScrollView buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#F5F7FA"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(36), dp(16), dp(28));

        TextView title = new TextView(this);
        title.setText("DroidSpace VM");
        title.setTextSize(24f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.parseColor("#111827"));
        root.addView(title);

        CompatReport r = core.runCompatibilityCheck();
        TextView subtitle = new TextView(this);
        subtitle.setText("API " + r.sdkInt + " • " + r.pageSizeKb + " KB page • Native " + (r.nativeLoaded ? "OK" : "Fallback"));
        subtitle.setTextSize(12.5f);
        subtitle.setTextColor(Color.parseColor("#16A34A"));
        subtitle.setPadding(0, dp(2), 0, dp(14));
        root.addView(subtitle);

        // Space selector tabs
        spaceRow = new LinearLayout(this);
        spaceRow.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(spaceRow, withMargin(0, 0, 0, dp(14)));

        // Action button -> full-screen AppPickerActivity with icons + A-Z + APK import
        Button addBtn = pillButton("+  Thêm app / Nhập APK vào Space", "#22C55E", "#FFFFFF");
        addBtn.setOnClickListener(v -> {
            Intent i = new Intent(this, AppPickerActivity.class);
            i.putExtra(AppPickerActivity.EXTRA_USER_ID, selectedUserId);
            startActivityForResult(i, REQ_PICK_APP);
        });
        root.addView(addBtn, withMargin(0, 0, 0, dp(16)));

        statusText = new TextView(this);
        statusText.setTextColor(Color.parseColor("#6B7280"));
        statusText.setTextSize(12.5f);
        statusText.setPadding(dp(4), 0, 0, dp(10));
        root.addView(statusText);

        gridContainer = new LinearLayout(this);
        gridContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(gridContainer);

        scroll.addView(root);
        return scroll;
    }

    private void refreshUi() {
        spaceRow.removeAllViews();
        for (int i = 0; i < 3; i++) {
            final int id = i;
            boolean active = (id == selectedUserId);
            Button b = pillButton(
                    "Space #" + id,
                    active ? "#2563EB" : "#E5E7EB",
                    active ? "#FFFFFF" : "#374151"
            );
            b.setOnClickListener(v -> {
                selectedUserId = id;
                refreshUi();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(40), 1f);
            lp.setMargins(i == 0 ? 0 : dp(4), 0, i == 2 ? 0 : dp(4), 0);
            spaceRow.addView(b, lp);
        }

        gridContainer.removeAllViews();
        List<VirtualAppInfo> apps = core.listClonedApps(selectedUserId);
        statusText.setText("Space #" + selectedUserId + " — " + apps.size() + " ứng dụng (nhấn giữ để xóa)");

        if (apps.isEmpty()) {
            LinearLayout emptyBox = card("#FFFFFF");
            emptyBox.setGravity(Gravity.CENTER);
            TextView empty = new TextView(this);
            empty.setText("Chưa có ứng dụng nào.\nNhấn \"+ Thêm app / Nhập APK\" để chọn app có biểu tượng hoặc tải file .apk.");
            empty.setTextColor(Color.parseColor("#6B7280"));
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(12), dp(24), dp(12), dp(24));
            emptyBox.addView(empty);
            gridContainer.addView(emptyBox);
            return;
        }

        // 3-column launcher grid with REAL app icons
        int cols = 3;
        for (int i = 0; i < apps.size(); i += cols) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 0; c < cols; c++) {
                int idx = i + c;
                LinearLayout.LayoutParams cellLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                cellLp.setMargins(c == 0 ? 0 : dp(5), 0, c == cols - 1 ? 0 : dp(5), dp(10));
                if (idx < apps.size()) {
                    row.addView(buildAppTile(apps.get(idx)), cellLp);
                } else {
                    row.addView(new LinearLayout(this), cellLp);
                }
            }
            gridContainer.addView(row);
        }
    }

    private LinearLayout buildAppTile(VirtualAppInfo app) {
        LinearLayout tile = card("#FFFFFF");
        tile.setGravity(Gravity.CENTER_HORIZONTAL);
        tile.setPadding(dp(10), dp(14), dp(10), dp(12));

        ImageView icon = new ImageView(this);
        icon.setImageDrawable(core.loadAppIcon(app.packageName, app.apkPath));
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(52), dp(52));
        tile.addView(icon, iconLp);

        TextView name = new TextView(this);
        name.setText(app.label);
        name.setTextSize(12.5f);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTextColor(Color.parseColor("#111827"));
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, dp(8), 0, dp(2));
        tile.addView(name);

        TextView badge = new TextView(this);
        badge.setText(app.is16KbAligned ? "16KB • :p" + app.assignedSlot : "4KB • :p" + app.assignedSlot);
        badge.setTextSize(10f);
        badge.setTextColor(Color.parseColor(app.is16KbAligned ? "#16A34A" : "#D97706"));
        tile.addView(badge);

        tile.setOnClickListener(v -> core.launchVirtualApp(this, app.packageName, app.userId));
        tile.setOnLongClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle(app.label)
                    .setMessage("Xóa dữ liệu của " + app.packageName + " khỏi Space #" + app.userId + "?")
                    .setPositiveButton("Xóa", (d, w) -> {
                        core.uninstallVirtualApp(app.packageName, app.userId);
                        Toast.makeText(this, "Đã xóa " + app.label, Toast.LENGTH_SHORT).show();
                        refreshUi();
                    })
                    .setNegativeButton("Hủy", null)
                    .show();
            return true;
        });
        return tile;
    }

    private LinearLayout card(String hexBg) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(hexBg));
        bg.setCornerRadius(dp(16));
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setBackground(bg);
        ll.setElevation(4f);
        ll.setPadding(dp(14), dp(14), dp(14), dp(14));
        return ll;
    }

    private Button pillButton(String text, String hexBg, String hexText) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(hexBg));
        bg.setCornerRadius(dp(20));
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.parseColor(hexText));
        b.setBackground(bg);
        return b;
    }

    private LinearLayout.LayoutParams withMargin(int l, int t, int r, int b) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(l, t, r, b);
        return lp;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
