package com.sokoon.player;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final int BG = Color.rgb(16, 13, 29);
    private static final int PANEL = Color.rgb(33, 26, 53);
    private static final int PANEL_2 = Color.rgb(43, 34, 66);
    private static final int PURPLE = Color.rgb(167, 139, 250);
    private static final int GOLD = Color.rgb(243, 200, 121);
    private static final int TEXT = Color.rgb(247, 243, 255);
    private static final int MUTED = Color.rgb(170, 162, 195);
    private static final int GREEN = Color.rgb(120, 213, 174);
    private static final int RED = Color.rgb(255, 135, 151);

    private LinearLayout root;
    private LinearLayout content;
    private EditText editor;
    private TextView status;
    private TextView currentTitle;
    private SharedPreferences prefs;
    private final ExecutorService parserExecutor = Executors.newSingleThreadExecutor();
    private final ExecutorService exportExecutor = Executors.newSingleThreadExecutor();
    private int selectedTab = 0;
    private String currentScoreTitle = "لم تُحمّل مقطوعة بعد";
    private String pendingExportName = "مقطوعة سكون";
    private static final int REQUEST_WRITE_MUSIC = 81;

    private static final String DEMO = "{\n" +
        "  \"title\": \"رحلة المحارب\",\n" +
        "  \"bpm\": 110,\n" +
        "  \"beatsPerBar\": 4,\n" +
        "  \"bars\": 8,\n" +
        "  \"tracks\": [\n" +
        "    {\"instrument\":\"drums\",\"volume\":0.85,\"notes\":[{\"note\":\"kick\",\"beat\":0,\"length\":0.5},{\"note\":\"hat\",\"beat\":1,\"length\":0.25},{\"note\":\"snare\",\"beat\":2,\"length\":0.5},{\"note\":\"hat\",\"beat\":3,\"length\":0.25},{\"note\":\"kick\",\"beat\":4,\"length\":0.5},{\"note\":\"snare\",\"beat\":6,\"length\":0.5},{\"note\":\"crash\",\"beat\":16,\"length\":2}]},\n" +
        "    {\"instrument\":\"guitar\",\"volume\":0.65,\"notes\":[{\"note\":\"E3\",\"beat\":0,\"length\":2},{\"note\":\"G3\",\"beat\":2,\"length\":2},{\"note\":\"A3\",\"beat\":4,\"length\":2},{\"note\":\"B3\",\"beat\":6,\"length\":2},{\"note\":\"E4\",\"beat\":16,\"length\":3},{\"note\":\"G4\",\"beat\":20,\"length\":3},{\"note\":\"A4\",\"beat\":24,\"length\":3},{\"note\":\"E4\",\"beat\":28,\"length\":4}]},\n" +
        "    {\"instrument\":\"bass\",\"volume\":0.6,\"notes\":[{\"note\":\"E2\",\"beat\":0,\"length\":4},{\"note\":\"G2\",\"beat\":4,\"length\":4},{\"note\":\"A2\",\"beat\":8,\"length\":4},{\"note\":\"B2\",\"beat\":12,\"length\":4},{\"note\":\"E2\",\"beat\":16,\"length\":4},{\"note\":\"G2\",\"beat\":20,\"length\":4},{\"note\":\"A2\",\"beat\":24,\"length\":4},{\"note\":\"E2\",\"beat\":28,\"length\":4}]},\n" +
        "    {\"instrument\":\"brass\",\"volume\":0.35,\"notes\":[{\"note\":\"E4\",\"beat\":16,\"length\":3},{\"note\":\"G4\",\"beat\":20,\"length\":3},{\"note\":\"A4\",\"beat\":24,\"length\":3},{\"note\":\"E5\",\"beat\":28,\"length\":4}]}\n" +
        "  ]\n" +
        "}";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);
        prefs = getSharedPreferences("sokoon_settings", MODE_PRIVATE);
        buildShell();
        showTab(0);
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 72);
        }
    }

    private void buildShell() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(16), dp(10), dp(16), dp(8));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(4), dp(8), dp(4), dp(12));
        TextView logo = text("♫", 28, GOLD, true);
        header.addView(logo, new LinearLayout.LayoutParams(dp(42), dp(44)));
        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);
        brand.addView(text("سكون", 23, TEXT, true));
        brand.addView(text("استوديو الموسيقى", 11, MUTED, false));
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        TextView badge = text("يعمل دون إنترنت", 10, GOLD, true);
        badge.setBackground(round(PANEL_2, 24));
        badge.setPadding(dp(11), dp(8), dp(11), dp(8));
        header.addView(badge);
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setBackground(round(PANEL, 20));
        nav.setPadding(dp(4), dp(7), dp(4), dp(7));
        String[] labels = {"المشغّل", "الأكواد", "المكتبة", "الإعدادات"};
        String[] icons = {"♫", "{ }", "▤", "⚙"};
        for (int i = 0; i < labels.length; i++) {
            final int tab = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            TextView icon = text(icons[i], 18, i == selectedTab ? GOLD : MUTED, true);
            TextView label = text(labels[i], 10, i == selectedTab ? TEXT : MUTED, i == selectedTab);
            item.addView(icon);
            item.addView(label);
            item.setPadding(dp(8), dp(4), dp(8), dp(4));
            item.setOnClickListener(v -> showTab(tab));
            nav.addView(item, new LinearLayout.LayoutParams(0, dp(54), 1));
        }
        root.addView(nav, new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);
    }

    private void showTab(int tab) {
        selectedTab = tab;
        status = null;
        currentTitle = null;
        content.removeAllViews();
        if (tab == 0) showPlayer();
        else if (tab == 1) showEditor();
        else if (tab == 2) showLibrary();
        else showSettings();
        rebuildNavigation();
    }

    private void rebuildNavigation() {
        // The bottom navigation is recreated with the same native layout in buildShell.
        // Keep selected tab state stable; button labels remain accessible and tappable.
        View nav = ((ViewGroup)root).getChildAt(2);
        if (!(nav instanceof LinearLayout)) return;
        LinearLayout row = (LinearLayout)nav;
        String[] labels = {"المشغّل", "الأكواد", "المكتبة", "الإعدادات"};
        String[] icons = {"♫", "{ }", "▤", "⚙"};
        row.removeAllViews();
        for (int i = 0; i < 4; i++) {
            final int tab = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.addView(text(icons[i], 18, i == selectedTab ? GOLD : MUTED, true));
            item.addView(text(labels[i], 10, i == selectedTab ? TEXT : MUTED, i == selectedTab));
            item.setPadding(dp(8), dp(4), dp(8), dp(4));
            item.setOnClickListener(v -> showTab(tab));
            row.addView(item, new LinearLayout.LayoutParams(0, dp(54), 1));
        }
    }

    private void showPlayer() {
        TextView heading = text("مساحة الاستماع", 21, TEXT, true);
        add(heading, 0, 4);
        add(text("استمع إلى مقطوعاتك التي أنشأتها من الأكواد.", 12, MUTED, false), 0, 18);

        LinearLayout hero = card();
        hero.setGravity(Gravity.CENTER);
        hero.setPadding(dp(18), dp(26), dp(18), dp(26));
        TextView emblem = text("♫", 58, GOLD, true);
        emblem.setGravity(Gravity.CENTER);
        hero.addView(emblem, new LinearLayout.LayoutParams(-1, dp(92)));
        currentTitle = text(currentScoreTitle, 20, TEXT, true);
        currentTitle.setGravity(Gravity.CENTER);
        hero.addView(currentTitle);
        hero.addView(text("مشغّل المقطوعات الأصلي", 12, MUTED, false));
        add(hero, 0, 14);

        status = text("الصق مقطوعة من شاشة الأكواد ثم اضغط تشغيل.", 12, MUTED, false);
        status.setGravity(Gravity.CENTER);
        add(status, 0, 12);

        LinearLayout controls = new LinearLayout(this);
        controls.setGravity(Gravity.CENTER);
        controls.addView(actionButton("▶ تشغيل", PURPLE, v -> playScore()));
        controls.addView(space(8));
        controls.addView(actionButton("Ⅱ إيقاف مؤقت", PANEL_2, v -> sendAction(SokoonPlaybackService.ACTION_PAUSE, null)));
        controls.addView(space(8));
        controls.addView(actionButton("■ إيقاف", PANEL_2, v -> sendAction(SokoonPlaybackService.ACTION_STOP, null)));
        add(controls, 0, 14);

        LinearLayout tips = card();
        tips.setPadding(dp(15), dp(14), dp(15), dp(14));
        tips.addView(text("تشغيل سريع وخفيف", 14, GOLD, true));
        tips.addView(text("الصوت يُولّد في محرك Java مستقل عن الواجهة، ويمكن إبقاء المقطوعة تعمل عند الانتقال إلى تطبيق آخر.", 12, MUTED, false));
        add(tips, 0, 14);
        Button edit = actionButton("فتح محرّر المقطوعات", PANEL_2, v -> showTab(1));
        add(edit, 0, 12);
    }

    private void showEditor() {
        add(text("محرّر المقطوعات", 21, TEXT, true), 0, 4);
        add(text("الصق كود JSON. الفحص والتشغيل يتمان في Java، دون WebView.", 12, MUTED, false), 0, 12);
        editor = new EditText(this);
        editor.setTextColor(TEXT);
        editor.setHintTextColor(MUTED);
        editor.setHint("الصق كود المقطوعة هنا...");
        editor.setTextSize(12);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setGravity(Gravity.TOP | Gravity.LEFT);
        editor.setTextDirection(View.TEXT_DIRECTION_LTR);
        editor.setSingleLine(false);
        editor.setHorizontallyScrolling(true);
        editor.setPadding(dp(13), dp(13), dp(13), dp(13));
        editor.setMinLines(14);
        editor.setBackground(round(Color.rgb(14, 11, 25), 15));
        String saved = prefs.getString("last_score", "");
        editor.setText(saved.isEmpty() ? DEMO : saved);
        add(editor, 0, 10);
        LinearLayout row = new LinearLayout(this);
        row.addView(actionButton("فحص الكود", PANEL_2, v -> validateEditor()), new LinearLayout.LayoutParams(0, dp(48), 1));
        row.addView(space(7));
        row.addView(actionButton("تشغيل", PURPLE, v -> playScore()), new LinearLayout.LayoutParams(0, dp(48), 1));
        add(row, 0, 8);
        LinearLayout row2 = new LinearLayout(this);
        row2.addView(actionButton("حفظ في المكتبة", PANEL_2, v -> saveScoreDialog()), new LinearLayout.LayoutParams(0, dp(46), 1));
        row2.addView(space(7));
        row2.addView(actionButton("مقطوعة تجريبية", PANEL_2, v -> { editor.setText(DEMO); toast("تم إدراج المقطوعة التجريبية"); }), new LinearLayout.LayoutParams(0, dp(46), 1));
        add(row2, 0, 8);
        add(actionButton("تجربة الإيقاع الحديث · الميزات الجديدة", GOLD, v -> loadModernDemo()), 0, 8);
        add(actionButton("حفظ WAV في تطبيقات الموسيقى", GOLD, v -> exportWavDialog()), 0, 8);
        add(actionButton("تحكم بالمسارات · Mute / Solo", PANEL_2, v -> showTrackControls()), 0, 8);
        status = text("قاموس " + InstrumentCatalog.size() +
            " اسم آلة · 64 صوتًا متزامنًا · Velocity وSidechain وGlide وFX · مقاطع متكررة · عينات طبول قصيرة.", 11, MUTED, false);
        add(status, 0, 10);
        add(actionButton("عرض قاموس الآلات الموسيقية", PANEL_2, v -> showInstrumentCatalog()), 0, 8);
    }



    private void loadModernDemo() {
        if (editor == null) return;
        try (InputStream input = getAssets().open("modern-groove.json");
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            String raw = output.toString("UTF-8");
            editor.setText(raw);
            prefs.edit().putString("last_score", raw).apply();
            if (status != null) status.setText("تم تحميل مثال الإيقاع الحديث. افحصه ثم شغّله.");
            toast("تم إدراج مثال Velocity وSidechain وGlide والمقاطع المتكررة");
        } catch (Exception e) {
            toast("تعذر تحميل المثال المضمّن: " + e.getMessage());
        }
    }

    private void showTrackControls() {
        if (editor == null) return;
        try {
            JSONObject scoreRoot = new JSONObject(editor.getText().toString());
            JSONArray tracks = scoreRoot.optJSONArray("tracks");
            if (tracks == null || tracks.length() == 0) {
                toast("لا توجد مسارات لإدارتها.");
                return;
            }

            ScrollView scroll = new ScrollView(this);
            LinearLayout list = new LinearLayout(this);
            list.setOrientation(LinearLayout.VERTICAL);
            list.setPadding(dp(6), dp(8), dp(6), dp(8));
            CheckBox[] muteChecks = new CheckBox[tracks.length()];
            CheckBox[] soloChecks = new CheckBox[tracks.length()];

            for (int i = 0; i < tracks.length(); i++) {
                JSONObject track = tracks.optJSONObject(i);
                if (track == null) continue;
                String name = track.optString("name",
                    track.optString("instrument", "المسار " + (i + 1)));
                LinearLayout row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(8), dp(5), dp(8), dp(5));
                row.setBackground(round(PANEL, 12));

                TextView label = text((i + 1) + ". " + name, 12, TEXT, true);
                row.addView(label, new LinearLayout.LayoutParams(0, -2, 1));

                CheckBox mute = new CheckBox(this);
                mute.setText("كتم");
                mute.setTextColor(MUTED);
                mute.setTextSize(11);
                mute.setMinHeight(dp(44));
                mute.setChecked(track.optBoolean("mute", false));
                row.addView(mute);

                CheckBox solo = new CheckBox(this);
                solo.setText("Solo");
                solo.setTextColor(GOLD);
                solo.setTextSize(11);
                solo.setMinHeight(dp(44));
                solo.setChecked(track.optBoolean("solo", false));
                solo.setOnCheckedChangeListener((button, checked) -> {
                    if (checked) mute.setChecked(false);
                });
                mute.setOnCheckedChangeListener((button, checked) -> {
                    if (checked) solo.setChecked(false);
                });
                row.addView(solo);

                muteChecks[i] = mute;
                soloChecks[i] = solo;
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
                params.bottomMargin = dp(7);
                list.addView(row, params);
            }
            scroll.addView(list);

            new AlertDialog.Builder(this)
                .setTitle("كتم وعزل المسارات")
                .setMessage("كتم يمنع المسار من العزف. Solo يعزف المسار المحدد وحده، ويمكن عزل أكثر من مسار.")
                .setView(scroll)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("تطبيق", (dialog, which) -> {
                    try {
                        for (int i = 0; i < tracks.length(); i++) {
                            JSONObject track = tracks.optJSONObject(i);
                            if (track == null) continue;
                            if (muteChecks[i] != null) track.put("mute", muteChecks[i].isChecked());
                            if (soloChecks[i] != null) track.put("solo", soloChecks[i].isChecked());
                        }
                        String updated = scoreRoot.toString(2);
                        editor.setText(updated);
                        prefs.edit().putString("last_score", updated).apply();
                        if (status != null) status.setText("تم تحديث كتم وعزل المسارات. شغّل المقطوعة لسماع التغيير.");
                        toast("تم تطبيق إعدادات المسارات");
                    } catch (JSONException e) {
                        toast("تعذر حفظ إعدادات المسارات.");
                    }
                })
                .show();
        } catch (Exception e) {
            toast("افحص كود JSON أولًا قبل إدارة المسارات: " + e.getMessage());
        }
    }

    private void showInstrumentCatalog() {
        StringBuilder rows = new StringBuilder();
        for (String name : InstrumentCatalog.names()) {
            rows.append(name).append("   ·   ").append(instrumentFamilyLabel(InstrumentCatalog.family(name))).append("\n");
        }
        ScrollView scroll = new ScrollView(this);
        TextView list = text(rows.toString(), 12, TEXT, false);
        list.setTypeface(Typeface.MONOSPACE);
        list.setPadding(dp(14), dp(12), dp(14), dp(12));
        scroll.addView(list);
        new AlertDialog.Builder(this)
            .setTitle("قاموس الآلات · " + InstrumentCatalog.size())
            .setView(scroll)
            .setPositiveButton("إغلاق", null)
            .show();
    }

    private String instrumentFamilyLabel(int family) {
        switch (family) {
            case 1: return "بيانو";
            case 2: return "وتريات قوسية";
            case 3: return "فلوت وصفير";
            case 4: return "أجراس وآلات مطروقة";
            case 5: return "نفخ خشبي";
            case 6: return "باس";
            case 7: return "أورغن وخلفيات";
            case 8: return "وترية بالنقر";
            case 9: return "نحاسيات";
            case 10: return "سينث إلكتروني";
            case 11: return "مفاتيح كهربائية";
            case 12: return "آلات حرة الريشة";
            case 15: return "أصوات وكورال";
            case 20: return "إيقاع وطبول";
            default: return "صوت مركّب";
        }
    }

    private void showLibrary() {
        add(text("مكتبتي", 21, TEXT, true), 0, 4);
        add(text("المقطوعات التي تحفظها هنا تبقى على هاتفك.", 12, MUTED, false), 0, 14);
        JSONArray items = readLibrary();
        if (items.length() == 0) {
            LinearLayout empty = card();
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(15), dp(28), dp(15), dp(28));
            empty.addView(text("♫", 38, GOLD, true));
            empty.addView(text("مكتبتك ما زالت فارغة", 16, TEXT, true));
            empty.addView(text("افتح محرر الأكواد واحفظ أول مقطوعة.", 12, MUTED, false));
            add(empty, 0, 12);
            add(actionButton("إنشاء مقطوعة", PURPLE, v -> showTab(1)), 0, 8);
            return;
        }
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            if (item == null) continue;
            final String name = item.optString("name", "مقطوعة");
            final String json = item.optString("json", "");
            LinearLayout tile = card();
            tile.setPadding(dp(13), dp(12), dp(13), dp(12));
            LinearLayout top = new LinearLayout(this);
            top.setGravity(Gravity.CENTER_VERTICAL);
            top.addView(text("♫", 25, GOLD, true), new LinearLayout.LayoutParams(dp(42), -2));
            LinearLayout names = new LinearLayout(this);
            names.setOrientation(LinearLayout.VERTICAL);
            names.addView(text(name, 14, TEXT, true));
            names.addView(text("مقطوعة محفوظة · أكواد JSON", 10, MUTED, false));
            top.addView(names, new LinearLayout.LayoutParams(0, -2, 1));
            tile.addView(top);
            LinearLayout actions = new LinearLayout(this);
            actions.addView(actionButton("فتح", PANEL_2, v -> { showTab(1); if (editor != null) editor.setText(json); }), new LinearLayout.LayoutParams(0, dp(42), 1));
            actions.addView(space(6));
            actions.addView(actionButton("تشغيل", PURPLE, v -> playJson(json, name)), new LinearLayout.LayoutParams(0, dp(42), 1));
            actions.addView(space(6));
            actions.addView(actionButton("حذف", Color.rgb(94, 39, 58), v -> deleteLibraryItem(name, json)), new LinearLayout.LayoutParams(0, dp(42), 1));
            tile.addView(actions);
            add(tile, 0, 10);
        }
    }

    private void showSettings() {
        add(text("الإعدادات", 21, TEXT, true), 0, 4);
        add(text("تحكم في تجربة الاستماع.", 12, MUTED, false), 0, 15);
        LinearLayout box = card();
        box.setPadding(dp(15), dp(16), dp(15), dp(16));
        box.addView(text("مستوى الصوت", 15, TEXT, true));
        SeekBar seek = new SeekBar(this);
        seek.setMax(100);
        seek.setProgress(prefs.getInt("volume", 78));
        seek.setProgressTintList(android.content.res.ColorStateList.valueOf(PURPLE));
        seek.setThumbTintList(android.content.res.ColorStateList.valueOf(GOLD));
        box.addView(seek);
        TextView volumeLabel = text(seek.getProgress() + "%", 12, GOLD, true);
        box.addView(volumeLabel);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int value, boolean user) {
                volumeLabel.setText(value + "%");
                prefs.edit().putInt("volume", value).apply();
                sendAction(SokoonPlaybackService.ACTION_VOLUME, value / 100f);
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        add(box, 0, 12);
        LinearLayout about = card();
        about.setPadding(dp(15), dp(15), dp(15), dp(15));
        about.addView(text("حول سكون", 15, GOLD, true));
        about.addView(text("الإصدار الأول · محرك صوت Java · لا يحتاج إلى اتصال إنترنت لتشغيل المقطوعات.", 12, MUTED, false));
        add(about, 0, 10);
    }

    private void validateEditor() {
        if (editor == null) return;
        final String raw = editor.getText().toString();
        if (status != null) status.setText("جارٍ فحص الكود...");
        parserExecutor.execute(() -> {
            try {
                ScoreParser.Score score = ScoreParser.parse(raw);
                runOnUiThread(() -> {
                    currentScoreTitle = score.title;
                    if (status != null) status.setText("الكود سليم ✓ · " + score.events.size() + " نغمة · " +
                        Math.round(score.durationSeconds) + " ثانية");
                    toast("الكود سليم وجاهز للتشغيل");
                    prefs.edit().putString("last_score", raw).apply();
                });
            } catch (Exception e) {
                runOnUiThread(() -> { if (status != null) status.setText("خطأ: " + e.getMessage()); toast(e.getMessage()); });
            }
        });
    }

    private void playScore() {
        if (editor == null) {
            String raw = prefs.getString("last_score", DEMO);
            playJson(raw, "مقطوعة سكون");
            return;
        }
        playJson(editor.getText().toString(), "مقطوعة جديدة");
    }

    private void playJson(String raw, String fallbackName) {
        if (status != null) status.setText("جارٍ تجهيز الصوت...");
        parserExecutor.execute(() -> {
            try {
                ScoreParser.Score parsed = ScoreParser.parse(raw);
                prefs.edit().putString("last_score", raw).apply();
                runOnUiThread(() -> {
                    currentScoreTitle = parsed.title.isEmpty() ? fallbackName : parsed.title;
                    Intent intent = new Intent(this, SokoonPlaybackService.class)
                        .setAction(SokoonPlaybackService.ACTION_PLAY)
                        .putExtra(SokoonPlaybackService.EXTRA_SCORE, raw)
                        .putExtra(SokoonPlaybackService.EXTRA_VOLUME, prefs.getInt("volume", 78) / 100f);
                    startPlaybackService(intent);
                    toast("بدأ تشغيل: " + currentScoreTitle);
                    if (selectedTab == 0 && currentTitle != null) currentTitle.setText(currentScoreTitle);
                    if (status != null) status.setText("يعزف الآن: " + currentScoreTitle);
                });
            } catch (Exception e) {
                runOnUiThread(() -> { if (status != null) status.setText("لم يتم التشغيل: " + e.getMessage()); toast(e.getMessage()); });
            }
        });
    }

    private void startPlaybackService(Intent intent) {
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent);
        else startService(intent);
    }

    private void sendAction(String action, Float value) {
        Intent intent = new Intent(this, SokoonPlaybackService.class).setAction(action);
        if (value != null) intent.putExtra(SokoonPlaybackService.EXTRA_VOLUME, value);
        try {
            if (SokoonPlaybackService.ACTION_STOP.equals(action)) {
                stopService(new Intent(this, SokoonPlaybackService.class));
            } else {
                startService(intent);
            }
        } catch (Exception e) { toast("افتح مقطوعة أولًا لبدء المشغّل."); }
    }

    private void exportWavDialog() {
        if (editor == null) return;
        EditText name = new EditText(this);
        name.setSingleLine(true);
        name.setHint("اسم الملف الصوتي");
        name.setTextColor(TEXT);
        name.setHintTextColor(MUTED);
        name.setText("مقطوعة سكون");
        new AlertDialog.Builder(this)
            .setTitle("تصدير المقطوعة إلى WAV")
            .setMessage("سيُنشأ ملف WAV بجودة خفيفة 22.05 kHz ثم يُحفظ في Music/Sokoon ويُفهرس في مكتبة الموسيقى. الحجم التقريبي 5 ميبيبايت لكل دقيقة.")
            .setView(name)
            .setNegativeButton("إلغاء", null)
            .setPositiveButton("بدء التحويل", (d, w) -> {
                pendingExportName = name.getText().toString().trim();
                if (pendingExportName.isEmpty()) pendingExportName = "مقطوعة سكون";
                if (Build.VERSION.SDK_INT < 29 && Build.VERSION.SDK_INT >= 23 &&
                    checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQUEST_WRITE_MUSIC);
                } else {
                    startWavExport(pendingExportName);
                }
            }).show();
    }

    private void startWavExport(String fileName) {
        if (editor == null) return;
        final String raw = editor.getText().toString();
        if (status != null) status.setText("جارٍ تجهيز التحويل...");
        exportExecutor.execute(() -> {
            try {
                ScoreParser.Score score = ScoreParser.parse(raw);
                String result = WavExporter.exportToMusic(getApplicationContext(), score, fileName,
                    prefs.getInt("volume", 78) / 100f,
                    percent -> runOnUiThread(() -> {
                        if (status != null) status.setText("تحويل الصوت إلى WAV: " + percent + "%");
                    }));
                runOnUiThread(() -> {
                    if (status != null) status.setText(result);
                    toast(result);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (status != null) status.setText("تعذر التصدير: " + e.getMessage());
                    toast("تعذر التصدير: " + e.getMessage());
                });
            }
        });
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_WRITE_MUSIC) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startWavExport(pendingExportName);
            } else {
                toast("لم تمنح إذن التخزين؛ لم يتم حفظ الملف.");
            }
        }
    }

    private void saveScoreDialog() {
        if (editor == null) return;
        EditText name = new EditText(this);
        name.setSingleLine(true);
        name.setHint("اسم المقطوعة");
        name.setTextColor(TEXT);
        name.setHintTextColor(MUTED);
        name.setText("مقطوعة جديدة");
        new AlertDialog.Builder(this)
            .setTitle("حفظ في المكتبة")
            .setView(name)
            .setNegativeButton("إلغاء", null)
            .setPositiveButton("حفظ", (d, w) -> {
                String json = editor.getText().toString();
                try { ScoreParser.Score parsed = ScoreParser.parse(json); saveLibraryItem(name.getText().toString().trim(), json, parsed.title); }
                catch (Exception e) { toast("افحص الكود أولًا: " + e.getMessage()); }
            }).show();
    }

    private JSONArray readLibrary() {
        try { return new JSONArray(prefs.getString("library", "[]")); }
        catch (JSONException e) { return new JSONArray(); }
    }

    private void saveLibraryItem(String name, String json, String title) {
        JSONArray old = readLibrary();
        JSONArray updated = new JSONArray();
        try {
            for (int i = 0; i < old.length(); i++) {
                JSONObject item = old.optJSONObject(i);
                if (item != null && !item.optString("json").equals(json)) updated.put(item);
            }
            JSONObject added = new JSONObject();
            added.put("name", name.isEmpty() ? title : name);
            added.put("json", json);
            updated.put(added);
            prefs.edit().putString("library", updated.toString()).apply();
            toast("تم حفظ المقطوعة في مكتبتك");
            showTab(2);
        } catch (JSONException e) { toast("تعذر حفظ المقطوعة."); }
    }

    private void deleteLibraryItem(String name, String json) {
        JSONArray old = readLibrary();
        JSONArray updated = new JSONArray();
        for (int i = 0; i < old.length(); i++) {
            JSONObject item = old.optJSONObject(i);
            if (item != null && !(item.optString("name").equals(name) && item.optString("json").equals(json))) updated.put(item);
        }
        prefs.edit().putString("library", updated.toString()).apply();
        showTab(2);
        toast("تم حذف المقطوعة");
    }

    private LinearLayout card() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackground(round(PANEL, 19));
        return layout;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setIncludeFontPadding(true);
        return view;
    }

    private Button actionButton(String label, int color, View.OnClickListener click) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(12);
        button.setAllCaps(false);
        button.setTextColor((color == GOLD || color == PURPLE) ? BG : TEXT);
        button.setMinHeight(dp(44));
        button.setPadding(dp(10), dp(5), dp(10), dp(5));
        button.setBackground(round(color, 13));
        button.setOnClickListener(click);
        return button;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private View space(int widthDp) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(widthDp), dp(1)));
        return v;
    }

    private void add(View view, int bottom, int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(bottom);
        p.topMargin = dp(top);
        content.addView(view, p);
    }

    private int dp(float value) { return (int)(value * getResources().getDisplayMetrics().density + .5f); }

    private void toast(String message) {
        Toast.makeText(this, message == null ? "حدث خطأ" : message, Toast.LENGTH_LONG).show();
    }

    @Override protected void onPause() {
        if (editor != null) prefs.edit().putString("last_score", editor.getText().toString()).apply();
        super.onPause();
    }

    @Override protected void onDestroy() {
        parserExecutor.shutdownNow();
        exportExecutor.shutdownNow();
        super.onDestroy();
    }
}
