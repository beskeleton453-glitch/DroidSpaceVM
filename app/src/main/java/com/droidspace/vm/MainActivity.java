package com.droidspace.vm;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.droidspace.core.VirtualCore;
import com.droidspace.core.model.CompatReport;
import com.droidspace.core.model.VirtualAppInfo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class MainActivity extends Activity {
    private int selectedUserId = 0;
    private LinearLayout listContainer;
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

    private ScrollView buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#0B0F17"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(44, 68, 44, 68);

        TextView title = new TextView(this);
        title.setText("DroidSpace VM");
        title.setTextSize(26f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.parseColor("#F1F5F9"));
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Android 15–17 Sandbox • 16KB Page Ready");
        subtitle.setTextSize(13f);
        subtitle.setTextColor(Color.parseColor("#4FD1C5"));
        subtitle.setPadding(0, 6, 0, 28);
        root.addView(subtitle);

        // Compatibility card
        CompatReport r = core.runCompatibilityCheck();
        LinearLayout compatCard = card("#1C2536");
        TextView compatTitle = new TextView(this);
        compatTitle.setText("API " + r.sdkInt + "  •  Page Size " + r.pageSizeKb + " KB  •  Native " + (r.nativeLoaded ? "OK" : "Fallback"));
        compatTitle.setTextSize(14f);
        compatTitle.setTypeface(Typeface.DEFAULT_BOLD);
        compatTitle.setTextColor(Color.parseColor("#F1F5F9"));
        TextView compatSub = new TextView(this);
        compatSub.setText(
                "Safer DCL (RO): " + (r.dclReadOnlyRequired ? "Bắt buộc" : "Tùy chọn") +
                "  |  Static Final Lock: " + (r.staticFinalLocked ? "Bật" : "Tắt") +
                "  |  BAL Hardened: " + (r.balHardened ? "Bật" : "Tắt"));
        compatSub.setTextSize(12f);
        compatSub.setTextColor(Color.parseColor("#CBD5E1"));
        compatSub.setPadding(0, 8, 0, 0);
        compatCard.addView(compatTitle);
        compatCard.addView(compatSub);
        root.addView(compatCard, withMargin(0, 0, 0, 24));

        // Space selector
        spaceRow = new LinearLayout(this);
        spaceRow.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(spaceRow, withMargin(0, 0, 0, 20));

        // Add app button
        Button addBtn = styledButton("+ Thêm ứng dụng vào Space", "#4FD1C5", "#0B0F17");
        addBtn.setOnClickListener(v -> openAppPicker());
        root.addView(addBtn, withMargin(0, 0, 0, 24));

        statusText = new TextView(this);
        statusText.setTextColor(Color.parseColor("#94A3B8"));
        statusText.setTextSize(12f);
        statusText.setPadding(0, 0, 0, 16);
        root.addView(statusText);

        listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(listContainer);

        scroll.addView(root);
        return scroll;
    }

    private void refreshUi() {
        spaceRow.removeAllViews();
        for (int i = 0; i < 3; i++) {
            final int id = i;
            boolean active = (id == selectedUserId);
            Button b = styledButton("Space #" + id, active ? "#818CF8" : "#1C2536", active ? "#0B0F17" : "#E2E8F0");
            b.setOnClickListener(v -> {
                selectedUserId = id;
                refreshUi();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(i == 0 ? 0 : 8, 0, i == 2 ? 0 : 8, 0);
            spaceRow.addView(b, lp);
        }

        listContainer.removeAllViews();
        List<VirtualAppInfo> apps = core.listClonedApps(selectedUserId);
        statusText.setText("Space #" + selectedUserId + ": " + apps.size() + " ứng dụng đã cô lập");

        if (apps.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Chưa có ứng dụng nào trong Space #" + selectedUserId + ".\nNhấn \"+ Thêm ứng dụng vào Space\" để bắt đầu.");
            empty.setTextColor(Color.parseColor("#64748B"));
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(24, 64, 24, 64);
            listContainer.addView(empty);
            return;
        }

        for (VirtualAppInfo app : apps) {
            LinearLayout c = card("#131A26");
            TextView name = new TextView(this);
            name.setText(app.label + "   [" + (app.is16KbAligned ? "16KB OK" : "4KB WARN") + "]");
            name.setTextSize(15f);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            name.setTextColor(app.is16KbAligned ? Color.parseColor("#34D399") : Color.parseColor("#FBBF24"));

            TextView meta = new TextView(this);
            meta.setText(app.packageName + "\nSlot :p" + app.assignedSlot + "  •  " + app.sizeMb + " MB");
            meta.setTextSize(12f);
            meta.setTextColor(Color.parseColor("#94A3B8"));
            meta.setPadding(0, 6, 0, 14);

            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);
            Button openBtn = styledButton("Mở", "#4FD1C5", "#0B0F17");
            openBtn.setOnClickListener(v -> {
                if (!core.launchVirtualApp(this, app.packageName, app.userId)) {
                    Toast.makeText(this, "Không thể mở " + app.label, Toast.LENGTH_SHORT).show();
                }
            });
            Button wipeBtn = styledButton("Xóa", "#334155", "#F8FAFC");
            wipeBtn.setOnClickListener(v -> {
                core.uninstallVirtualApp(app.packageName, app.userId);
                Toast.makeText(this, "Đã xóa " + app.label, Toast.LENGTH_SHORT).show();
                refreshUi();
            });
            LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp1.setMargins(0, 0, 10, 0);
            LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            actions.addView(openBtn, lp1);
            actions.addView(wipeBtn, lp2);

            c.addView(name);
            c.addView(meta);
            c.addView(actions);
            listContainer.addView(c, withMargin(0, 0, 0, 16));
        }
    }

    private void openAppPicker() {
        PackageManager pm = getPackageManager();
        List<ApplicationInfo> all = Build.VERSION.SDK_INT >= 33
                ? pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
                : pm.getInstalledApplications(0);
        List<ApplicationInfo> candidates = new ArrayList<>();
        String self = getPackageName();
        for (ApplicationInfo info : all) {
            if ((info.flags & ApplicationInfo.FLAG_SYSTEM) == 0 && !info.packageName.equals(self)) {
                candidates.add(info);
            }
        }
        candidates.sort(Comparator.comparing(a -> pm.getApplicationLabel(a).toString().toLowerCase()));
        if (candidates.isEmpty()) {
            Toast.makeText(this, "Không tìm thấy ứng dụng người dùng nào khác", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[candidates.size()];
        for (int i = 0; i < candidates.size(); i++) {
            labels[i] = pm.getApplicationLabel(candidates.get(i)) + "\n" + candidates.get(i).packageName;
        }
        new AlertDialog.Builder(this)
                .setTitle("Nhân bản vào Space #" + selectedUserId)
                .setItems(labels, (d, which) -> {
                    String pkg = candidates.get(which).packageName;
                    try {
                        VirtualAppInfo cloned = core.installFromHost(pkg, selectedUserId);
                        Toast.makeText(this, "Đã nhân bản " + cloned.label, Toast.LENGTH_SHORT).show();
                        refreshUi();
                    } catch (Exception e) {
                        Toast.makeText(this, "Lỗi: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                })
                .show();
    }

    private LinearLayout card(String hexBg) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(hexBg));
        bg.setCornerRadius(28f);
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setBackground(bg);
        ll.setPadding(36, 32, 36, 32);
        return ll;
    }

    private Button styledButton(String text, String hexBg, String hexText) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(hexBg));
        bg.setCornerRadius(22f);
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
}
