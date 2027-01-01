package com.droidspace.vm;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import com.droidspace.core.VirtualCore;
import com.droidspace.core.model.VirtualAppInfo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Clean light Clone-App picker matching modern Multi-Space apps:
 * - Real app icons, app name, green circular (+) button
 * - Search bar + "Hiện tất cả ứng dụng" toggle (user vs system apps)
 * - Grouped A-Z headers + right-side A-Z quick-jump sidebar
 * - External .APK file import via SAF (ACTION_OPEN_DOCUMENT)
 */
public class AppPickerActivity extends Activity {
    public static final String EXTRA_USER_ID = "extra_user_id";
    private static final int REQ_IMPORT_APK = 4001;

    private int userId = 0;
    private boolean showAllApps = false;
    private String searchQuery = "";

    private final List<ApplicationInfo> allApps = new ArrayList<>();
    private final List<RowItem> rows = new ArrayList<>();
    private final Map<String, Integer> sectionPositions = new LinkedHashMap<>();

    private ListView listView;
    private PickerAdapter adapter;
    private PackageManager pm;

    private static class RowItem {
        final boolean isHeader;
        final String header;
        final ApplicationInfo appInfo;
        final String label;

        RowItem(String header) {
            this.isHeader = true;
            this.header = header;
            this.appInfo = null;
            this.label = "";
        }

        RowItem(ApplicationInfo appInfo, String label) {
            this.isHeader = false;
            this.header = "";
            this.appInfo = appInfo;
            this.label = label;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        userId = getIntent().getIntExtra(EXTRA_USER_ID, 0);
        pm = getPackageManager();

        setContentView(buildUi());
        loadInstalledApps();
    }

    private View buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);

        // Top bar
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(12), dp(36), dp(16), dp(12));
        topBar.setBackgroundColor(Color.WHITE);

        TextView backBtn = new TextView(this);
        backBtn.setText("←");
        backBtn.setTextSize(22f);
        backBtn.setTextColor(Color.parseColor("#111827"));
        backBtn.setPadding(dp(8), dp(4), dp(14), dp(4));
        backBtn.setOnClickListener(v -> finish());
        topBar.addView(backBtn);

        TextView title = new TextView(this);
        title.setText("Chọn app nhân bản (Space #" + userId + ")");
        title.setTextSize(18f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.parseColor("#111827"));
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        topBar.addView(title, titleLp);

        Button importBtn = new Button(this);
        importBtn.setText("+ APK");
        importBtn.setAllCaps(false);
        importBtn.setTextSize(12f);
        importBtn.setTextColor(Color.WHITE);
        GradientDrawable importBg = new GradientDrawable();
        importBg.setColor(Color.parseColor("#2563EB"));
        importBg.setCornerRadius(dp(16));
        importBtn.setBackground(importBg);
        importBtn.setPadding(dp(12), 0, dp(12), 0);
        importBtn.setOnClickListener(v -> openApkFilePicker());
        topBar.addView(importBtn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)));

        root.addView(topBar);

        // Search input
        EditText search = new EditText(this);
        search.setHint("Tìm tên app hoặc package...");
        search.setSingleLine(true);
        search.setTextSize(14f);
        search.setTextColor(Color.parseColor("#111827"));
        search.setHintTextColor(Color.parseColor("#9CA3AF"));
        GradientDrawable searchBg = new GradientDrawable();
        searchBg.setColor(Color.parseColor("#F3F4F6"));
        searchBg.setCornerRadius(dp(12));
        search.setBackground(searchBg);
        search.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        searchLp.setMargins(dp(16), 0, dp(16), dp(8));
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString().trim().toLowerCase(Locale.ROOT) : "";
                rebuildRows();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        root.addView(search, searchLp);

        // Show all apps switch row
        LinearLayout toggleRow = new LinearLayout(this);
        toggleRow.setOrientation(LinearLayout.HORIZONTAL);
        toggleRow.setGravity(Gravity.CENTER_VERTICAL);
        toggleRow.setPadding(dp(16), dp(6), dp(16), dp(8));

        TextView toggleLabel = new TextView(this);
        toggleLabel.setText("Hiện tất cả ứng dụng (gồm hệ thống)");
        toggleLabel.setTextSize(14f);
        toggleLabel.setTypeface(Typeface.DEFAULT_BOLD);
        toggleLabel.setTextColor(Color.parseColor("#1F2937"));
        toggleRow.addView(toggleLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(this);
        sw.setChecked(false);
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
            showAllApps = isChecked;
            rebuildRows();
        });
        toggleRow.addView(sw);
        root.addView(toggleRow);

        View divider = new View(this);
        divider.setBackgroundColor(Color.parseColor("#E5E7EB"));
        root.addView(divider, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));

        // Main content: ListView + right A-Z index bar
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.HORIZONTAL);

        listView = new ListView(this);
        listView.setDivider(null);
        listView.setFastScrollEnabled(false);
        adapter = new PickerAdapter();
        listView.setAdapter(adapter);
        body.addView(listView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        // A-Z jump sidebar
        LinearLayout indexBar = new LinearLayout(this);
        indexBar.setOrientation(LinearLayout.VERTICAL);
        indexBar.setGravity(Gravity.CENTER);
        indexBar.setPadding(dp(4), dp(8), dp(6), dp(8));
        String letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ#";
        for (int i = 0; i < letters.length(); i++) {
            final String ch = String.valueOf(letters.charAt(i));
            TextView tv = new TextView(this);
            tv.setText(ch);
            tv.setTextSize(9.5f);
            tv.setTextColor(Color.parseColor("#6B7280"));
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(dp(2), 0, dp(2), 0);
            tv.setOnClickListener(v -> {
                Integer pos = sectionPositions.get(ch);
                if (pos != null) listView.setSelection(pos);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(18), 0, 1f);
            indexBar.addView(tv, lp);
        }
        body.addView(indexBar, new LinearLayout.LayoutParams(dp(24), ViewGroup.LayoutParams.MATCH_PARENT));

        root.addView(body, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return root;
    }

    private void loadInstalledApps() {
        allApps.clear();
        List<ApplicationInfo> apps = Build.VERSION.SDK_INT >= 33
                ? pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
                : pm.getInstalledApplications(0);
        String self = getPackageName();
        for (ApplicationInfo info : apps) {
            if (!self.equals(info.packageName)) {
                allApps.add(info);
            }
        }
        allApps.sort(Comparator.comparing(a -> pm.getApplicationLabel(a).toString().toLowerCase(Locale.ROOT)));
        rebuildRows();
    }

    private void rebuildRows() {
        rows.clear();
        sectionPositions.clear();

        String lastSection = "";
        for (ApplicationInfo info : allApps) {
            boolean isSystem = (info.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            if (!showAllApps && isSystem) continue;

            String label = pm.getApplicationLabel(info).toString();
            if (!searchQuery.isEmpty()) {
                if (!label.toLowerCase(Locale.ROOT).contains(searchQuery)
                        && !info.packageName.toLowerCase(Locale.ROOT).contains(searchQuery)) {
                    continue;
                }
            }

            String first = label.isEmpty() ? "#" : label.substring(0, 1).toUpperCase(Locale.ROOT);
            if (first.charAt(0) < 'A' || first.charAt(0) > 'Z') first = "#";

            if (!first.equals(lastSection)) {
                lastSection = first;
                sectionPositions.put(first, rows.size());
                rows.add(new RowItem(first));
            }
            rows.add(new RowItem(info, label));
        }
        adapter.notifyDataSetChanged();
    }

    private void cloneApp(ApplicationInfo info, String label) {
        try {
            VirtualAppInfo cloned = VirtualCore.get().installFromHost(info.packageName, userId);
            Toast.makeText(this, "Đã thêm " + cloned.label + " vào Space #" + userId, Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();
        } catch (Exception e) {
            Toast.makeText(this, "Lỗi nhân bản: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void openApkFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/vnd.android.package-archive");
        startActivityForResult(intent, REQ_IMPORT_APK);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_IMPORT_APK && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                VirtualAppInfo cloned = VirtualCore.get().installFromUri(uri, userId);
                Toast.makeText(this, "Đã nhập APK: " + cloned.label, Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            } catch (Exception e) {
                Toast.makeText(this, "Lỗi nhập APK: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        }
    }

    private class PickerAdapter extends BaseAdapter {
        @Override public int getCount() { return rows.size(); }
        @Override public Object getItem(int position) { return rows.get(position); }
        @Override public long getItemId(int position) { return position; }
        @Override public int getViewTypeCount() { return 2; }
        @Override public int getItemViewType(int position) { return rows.get(position).isHeader ? 0 : 1; }
        @Override public boolean isEnabled(int position) { return !rows.get(position).isHeader; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            RowItem item = rows.get(position);
            if (item.isHeader) {
                TextView tv = convertView instanceof TextView ? (TextView) convertView : new TextView(AppPickerActivity.this);
                tv.setText(item.header);
                tv.setTextSize(13f);
                tv.setTypeface(Typeface.DEFAULT_BOLD);
                tv.setTextColor(Color.parseColor("#6B7280"));
                tv.setBackgroundColor(Color.parseColor("#F9FAFB"));
                tv.setPadding(dp(16), dp(6), dp(16), dp(6));
                return tv;
            }

            LinearLayout row = new LinearLayout(AppPickerActivity.this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(16), dp(10), dp(12), dp(10));
            row.setBackgroundColor(Color.WHITE);

            ImageView icon = new ImageView(AppPickerActivity.this);
            Drawable d = pm.getApplicationIcon(item.appInfo);
            icon.setImageDrawable(d);
            LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(44), dp(44));
            iconLp.setMargins(0, 0, dp(14), 0);
            row.addView(icon, iconLp);

            LinearLayout textCol = new LinearLayout(AppPickerActivity.this);
            textCol.setOrientation(LinearLayout.VERTICAL);

            TextView name = new TextView(AppPickerActivity.this);
            name.setText(item.label);
            name.setTextSize(15f);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            name.setTextColor(Color.parseColor("#111827"));
            name.setSingleLine(true);
            name.setEllipsize(TextUtils.TruncateAt.END);
            textCol.addView(name);

            TextView pkg = new TextView(AppPickerActivity.this);
            pkg.setText(item.appInfo.packageName);
            pkg.setTextSize(11.5f);
            pkg.setTextColor(Color.parseColor("#6B7280"));
            pkg.setSingleLine(true);
            pkg.setEllipsize(TextUtils.TruncateAt.END);
            textCol.addView(pkg);

            row.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView plus = new TextView(AppPickerActivity.this);
            plus.setText("+");
            plus.setTextSize(20f);
            plus.setTypeface(Typeface.DEFAULT_BOLD);
            plus.setTextColor(Color.WHITE);
            plus.setGravity(Gravity.CENTER);
            GradientDrawable plusBg = new GradientDrawable();
            plusBg.setShape(GradientDrawable.OVAL);
            plusBg.setColor(Color.parseColor("#22C55E"));
            plus.setBackground(plusBg);
            LinearLayout.LayoutParams plusLp = new LinearLayout.LayoutParams(dp(34), dp(34));
            plusLp.setMargins(dp(10), 0, 0, 0);
            plus.setOnClickListener(v -> cloneApp(item.appInfo, item.label));
            row.addView(plus, plusLp);

            row.setOnClickListener(v -> cloneApp(item.appInfo, item.label));
            return row;
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
