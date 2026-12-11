package dev.matt.modernpill;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.BatteryManager;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Modern Pill — interfaz.
 *
 * Un solo sistema de diseño: una escala tipográfica, una retícula de espaciado y dos paletas
 * (clara / oscura) que SOLO afectan a esta app. La píldora de SystemUI no cambia.
 */
public class MainActivity extends Activity {

    private static final String TAG = "ModernPill";
    private static final String PREFS_LANG = "ui_lang";
    private static final String KEY_LANG = "lang";
    private static final String PREFS_THEME = "modernpill_app_theme";
    private static final String KEY_DARK = "dark_mode";
    private static final String KEY_TAB = "tab";

    /** Ajustes que cambian el dibujo de la píldora: refrescan la muestra al instante. */
    private static final String[] PREVIEW_KEYS = {
            PillConfig.K_COLOR, PillConfig.K_LOW, PillConfig.K_BOLT, PillConfig.K_ANIM,
            PillConfig.K_TEXT_STYLE, PillConfig.K_SAVER_STYLE, PillConfig.K_CHARGE_STYLE, PillConfig.K_SCALE
    };

    private boolean darkMode = false;
    private int currentTab = 0;
    private PillDrawable previewPill;
    private View previewPillView;
    private Map<String, Integer> settingsCache;

    // ---- paleta clara ----
    private static final int LIGHT_BG = 0xFFF4F6FB;
    private static final int LIGHT_SURFACE = 0xFFFFFFFF;
    private static final int LIGHT_SOFT = 0xFFF3F5FA;
    private static final int LIGHT_TEXT = 0xFF0F172A;
    private static final int LIGHT_MUTED = 0xFF6C7A91;
    private static final int LIGHT_BORDER = 0xFFE3E8F1;
    private static final int LIGHT_ACCENT = 0xFF4F46E5;
    private static final int LIGHT_ACCENT_SOFT = 0xFFEDEEFE;
    private static final int LIGHT_HEADER_A = 0xFF4F46E5;
    private static final int LIGHT_HEADER_B = 0xFF2F6FE4;

    // ---- paleta oscura ----
    private static final int DARK_BG = 0xFF070B16;
    private static final int DARK_SURFACE = 0xFF121A2B;
    private static final int DARK_SOFT = 0xFF0C1322;
    private static final int DARK_TEXT = 0xFFF3F6FC;
    private static final int DARK_MUTED = 0xFF95A3B9;
    private static final int DARK_BORDER = 0xFF22304A;
    private static final int DARK_ACCENT = 0xFF9AA2FF;
    private static final int DARK_ACCENT_SOFT = 0xFF1B2340;
    private static final int DARK_HEADER_A = 0xFF1A2138;
    private static final int DARK_HEADER_B = 0xFF2A3457;

    // ---- maqueta de barra de estado (siempre oscura) ----
    private static final int MOCK_BG = 0xFF070C18;
    private static final int MOCK_INK = 0xFFE8EEFA;

    private static final int[] TAB_ICONS = {
            R.drawable.ic_tab_home, R.drawable.ic_tab_look,
            R.drawable.ic_tab_status, R.drawable.ic_tab_more
    };
    private static final int[] TAB_LABELS = {
            R.string.tab_home, R.string.tab_look, R.string.tab_status, R.string.tab_more
    };

    private final View[] panels = new View[4];
    private final LinearLayout[] tabItems = new LinearLayout[4];
    private final ImageView[] tabIcons = new ImageView[4];
    private final TextView[] tabLabels = new TextView[4];

    private final Typeface regular = Typeface.create("sans-serif", Typeface.NORMAL);
    private final Typeface medium = Typeface.create("sans-serif-medium", Typeface.NORMAL);

    @Override
    protected void attachBaseContext(Context base) {
        int lang = base.getSharedPreferences(PREFS_LANG, MODE_PRIVATE).getInt(KEY_LANG, 0);
        Context context = base;
        if (lang == 1 || lang == 2) {
            Configuration cfg = new Configuration(base.getResources().getConfiguration());
            cfg.setLocale(lang == 1 ? new Locale("es") : Locale.ENGLISH);
            context = base.createConfigurationContext(cfg);
        }
        super.attachBaseContext(context);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        darkMode = prefsTheme().getBoolean(KEY_DARK, false);
        setTheme(darkMode ? R.style.Theme_ModernPill_Dark : R.style.Theme_ModernPill);
        super.onCreate(savedInstanceState);
        buildUi(savedInstanceState);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_TAB, currentTab);
    }

    private SharedPreferences prefsTheme() { return getSharedPreferences(PREFS_THEME, MODE_PRIVATE); }
    private SharedPreferences prefsLang() { return getSharedPreferences(PREFS_LANG, MODE_PRIVATE); }

    // ---------- escala y color ----------
    private int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private int alpha(int color, int a) { return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color)); }
    private int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }

    private int backgroundColor() { return darkMode ? DARK_BG : LIGHT_BG; }
    private int surfaceColor() { return darkMode ? DARK_SURFACE : LIGHT_SURFACE; }
    private int softColor() { return darkMode ? DARK_SOFT : LIGHT_SOFT; }
    private int textColor() { return darkMode ? DARK_TEXT : LIGHT_TEXT; }
    private int mutedColor() { return darkMode ? DARK_MUTED : LIGHT_MUTED; }
    private int borderColor() { return darkMode ? DARK_BORDER : LIGHT_BORDER; }
    private int accentColor() { return darkMode ? DARK_ACCENT : LIGHT_ACCENT; }
    private int accentSoftColor() { return darkMode ? DARK_ACCENT_SOFT : LIGHT_ACCENT_SOFT; }
    private int headerStart() { return darkMode ? DARK_HEADER_A : LIGHT_HEADER_A; }
    private int headerEnd() { return darkMode ? DARK_HEADER_B : LIGHT_HEADER_B; }

    private LinearLayout.LayoutParams wrap() { return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); }
    private LinearLayout.LayoutParams top(int value) { LinearLayout.LayoutParams p = wrap(); p.topMargin = dp(value); return p; }
    private LinearLayout.LayoutParams weight(float w) { return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w); }

    private GradientDrawable rounded(int fill, int stroke, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        if (stroke != Color.TRANSPARENT) g.setStroke(dp(1), stroke);
        return g;
    }

    /** Degradado del encabezado (solo esquinas inferiores) o de un botón (todas). */
    private GradientDrawable gradient(int from, int to, int radiusDp, boolean bottomOnly) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[] { from, to });
        float r = dp(radiusDp);
        g.setCornerRadii(bottomOnly
                ? new float[] { 0, 0, 0, 0, r, r, r, r }
                : new float[] { r, r, r, r, r, r, r, r });
        return g;
    }

    /** Ripple redondeado: feedback al pulsar filas y botones. */
    private Drawable ripple(int color, int radiusDp) {
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(dp(radiusDp));
        return new RippleDrawable(ColorStateList.valueOf(color), null, mask);
    }

    private View hairline() {
        View v = new View(this);
        v.setBackgroundColor(borderColor());
        return v;
    }

    // ---------- texto ----------
    private TextView label(String s, float size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(bold ? medium : regular);
        return t;
    }

    private TextView caption(String s) {
        TextView t = label(s, 12, mutedColor(), false);
        t.setLineSpacing(dp(2), 1f);
        return t;
    }

    private TextView sectionLabel(int textRes) {
        TextView t = label(getString(textRes).toUpperCase(Locale.getDefault()), 11, mutedColor(), true);
        t.setLetterSpacing(0.14f);
        return t;
    }

    private void styleChip(TextView t, boolean accent) {
        t.setTextSize(11);
        t.setTypeface(medium);
        t.setTextColor(accent ? accentColor() : mutedColor());
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(9), dp(4), dp(9), dp(4));
        t.setMinWidth(dp(52));
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setMaxWidth(dp(196));
        t.setBackground(rounded(accent ? accentSoftColor() : softColor(), Color.TRANSPARENT, 9));
    }

    private TextView chip(String s, boolean accent) {
        TextView t = label(s, 11, mutedColor(), true);
        styleChip(t, accent);
        return t;
    }

    // ---------- estado ----------
    private Map<String, Integer> readSettings() {
        Map<String, Integer> stored = PillConfig.readAll(getContentResolver());
        return stored != null ? stored : new HashMap<String, Integer>();
    }

    private int getSetting(String key, int def) {
        if (settingsCache == null) settingsCache = readSettings();
        Integer v = settingsCache.get(key);
        return v != null ? v : def;
    }

    private void putSetting(String key, int value) {
        try {
            PillConfig.write(getContentResolver(), key, value);
            settingsCache = readSettings();
            refreshPreview(key);
        } catch (Throwable t) {
            Log.w(TAG, "no se pudo guardar " + key, t);
        }
    }

    private void setLanguage(int lang) { prefsLang().edit().putInt(KEY_LANG, lang).apply(); recreate(); }

    /** Modo oscuro SOLO de esta app. No toca PillConfig ni la píldora. */
    private void setDarkMode(boolean enabled) {
        darkMode = enabled;
        prefsTheme().edit().putBoolean(KEY_DARK, enabled).apply();
        recreate();
    }

    // ---------- encabezado ----------
    private View header() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(18), dp(20), dp(22));
        box.setBackground(gradient(headerStart(), headerEnd(), 26, true));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);

        TextView title = label(getString(R.string.header_title), 23, Color.WHITE, true);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        titles.addView(title, wrap());

        TextView subtitle = label(getString(R.string.header_subtitle), 11.5f, alpha(Color.WHITE, 200), false);
        subtitle.setPadding(0, dp(2), 0, 0);
        titles.addView(subtitle, wrap());

        row.addView(titles, weight(1f));
        row.addView(languageChip());
        box.addView(row, wrap());

        TextView tagline = label(getString(R.string.header_tagline), 12.5f, alpha(Color.WHITE, 226), false);
        tagline.setLineSpacing(dp(2), 1f);
        tagline.setPadding(0, dp(14), 0, 0);
        box.addView(tagline, wrap());
        return box;
    }

    private View languageChip() {
        int lang = prefsLang().getInt(KEY_LANG, 0);
        String code = lang == 2 ? "EN" : "ES";
        TextView b = label(code, 12, Color.WHITE, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(12), dp(7), dp(12), dp(7));
        b.setBackground(rounded(alpha(Color.WHITE, 40), alpha(Color.WHITE, 80), 11));
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showLanguageMenu(v); }
        });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.leftMargin = dp(12);
        b.setLayoutParams(p);
        return b;
    }

    private void showLanguageMenu(View anchor) {
        PopupMenu m = new PopupMenu(this, anchor);
        m.getMenu().add(0, 1, 0, R.string.lang_spanish);
        m.getMenu().add(0, 2, 1, R.string.lang_english);
        m.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            @Override public boolean onMenuItemClick(MenuItem item) {
                if (item.getItemId() == 1) setLanguage(1);
                else if (item.getItemId() == 2) setLanguage(2);
                return true;
            }
        });
        m.show();
    }

    // ---------- piezas ----------
    private LinearLayout card(int titleRes) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18), dp(16), dp(18), dp(6));
        c.setBackground(rounded(surfaceColor(), borderColor(), 20));
        TextView title = sectionLabel(titleRes);
        title.setPadding(dp(2), 0, 0, dp(2));
        c.addView(title, wrap());
        return c;
    }

    private void addRow(LinearLayout card, View row) {
        if (card.getChildCount() > 1) card.addView(hairline(), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        card.addView(row, wrap());
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(13), 0, dp(13));
        return r;
    }

    private LinearLayout rowTexts(int labelRes, int hintRes) {
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(label(getString(labelRes), 15, textColor(), true), wrap());
        if (hintRes != 0) {
            TextView hint = caption(getString(hintRes));
            hint.setPadding(0, dp(3), dp(12), 0);
            texts.addView(hint, wrap());
        }
        return texts;
    }

    private View toggleRow(int labelRes, int hintRes, boolean checked, View.OnClickListener onToggle) {
        LinearLayout r = row();
        r.addView(rowTexts(labelRes, hintRes), weight(1f));
        final Toggle toggle = new Toggle();
        toggle.setChecked(checked, false);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.leftMargin = dp(12);
        toggle.setLayoutParams(p);
        toggle.setOnClickListener(onToggle);
        r.addView(toggle);
        // Toda la fila responde al toque, no solo el interruptor.
        r.setClickable(true);
        r.setBackground(ripple(alpha(accentColor(), 55), 14));
        r.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggle.performClick(); }
        });
        return r;
    }

    private void addToggle(LinearLayout card, int labelRes, int hintRes, final String key, int def) {
        addRow(card, toggleRow(labelRes, hintRes, getSetting(key, def) != 0, new View.OnClickListener() {
            @Override public void onClick(View v) { putSetting(key, ((Toggle) v).isChecked() ? 1 : 0); }
        }));
    }

    private void addSeek(LinearLayout card, int labelRes, int hintRes, final String key,
                         final int min, int max, int def, final String unit, final String[] names) {
        addSeek(card, getString(labelRes), hintRes == 0 ? null : getString(hintRes), key, min, max, def, unit, names);
    }

    private void addSeek(LinearLayout card, String labelText, String hintText, final String key,
                         final int min, int max, int def, final String unit, final String[] names) {
        LinearLayout block = new LinearLayout(this);
        block.setOrientation(LinearLayout.VERTICAL);
        block.setPadding(0, dp(13), 0, dp(10));

        final TextView value = chip("", true);
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(label(labelText, 15, textColor(), true), weight(1f));
        head.addView(value);
        block.addView(head, wrap());

        if (hintText != null) {
            TextView hint = caption(hintText);
            hint.setPadding(0, dp(3), 0, 0);
            block.addView(hint, wrap());
        }

        SeekBar seek = new SeekBar(this);
        seek.setMax(max - min);
        int current = clamp(getSetting(key, def), min, max);
        seek.setProgress(current - min);
        value.setText(describe(current, unit, names, min));
        seek.setSplitTrack(false);
        seek.setProgressTintList(ColorStateList.valueOf(accentColor()));
        seek.setThumbTintList(ColorStateList.valueOf(accentColor()));
        seek.setProgressBackgroundTintList(ColorStateList.valueOf(borderColor()));
        seek.setPadding(dp(14), 0, dp(14), 0);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                value.setText(describe(progress + min, unit, names, min));
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { putSetting(key, bar.getProgress() + min); }
        });
        block.addView(seek, top(2));
        addRow(card, block);
    }

    private String describe(int value, String unit, String[] names, int min) {
        if (names == null) return value + unit;
        return names[clamp(value - min, 0, names.length - 1)];
    }

    private TextView action(int textRes, boolean primary, View.OnClickListener l) {
        TextView b = label(getString(textRes), 13.5f, primary ? Color.WHITE : accentColor(), true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(16), dp(13), dp(16), dp(13));
        Drawable fill = primary
                ? gradient(headerStart(), headerEnd(), 14, false)
                : rounded(Color.TRANSPARENT, alpha(accentColor(), 90), 14);
        b.setBackground(new RippleDrawable(
                ColorStateList.valueOf(alpha(primary ? Color.WHITE : accentColor(), primary ? 70 : 45)), fill, null));
        b.setFocusable(true);
        b.setOnClickListener(l);
        return b;
    }

    // ---------- muestra en la barra ----------
    private int[] batteryState() {
        int level = 76;
        int charging = 0;
        try {
            Intent i = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (i != null) {
                int l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int s = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                if (l >= 0 && s > 0) level = Math.round(l * 100f / s);
                int st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                charging = (st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL) ? 1 : 0;
            }
        } catch (Throwable ignored) { }
        return new int[] { level, charging };
    }

    /** La píldora se dibuja a su tamaño real, como en la barra de estado. */
    private void applyPillSize() {
        if (previewPillView == null || previewPill == null) return;
        ViewGroup.LayoutParams lp = previewPillView.getLayoutParams();
        lp.width = previewPill.widthPx();
        lp.height = previewPill.heightPx();
        previewPillView.setLayoutParams(lp);
    }

    private void refreshPreview(String key) {
        if (previewPill == null) return;
        for (String previewKey : PREVIEW_KEYS) {
            if (!previewKey.equals(key)) continue;
            applyPreviewConfig(previewPill);
            applyPillSize();
            previewPillView.invalidate();
            return;
        }
    }

    private LinearLayout previewCard() {
        LinearLayout card = card(R.string.section_preview);
        card.setPadding(dp(18), dp(16), dp(18), dp(14));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(16), dp(12), dp(16), dp(12));
        bar.setBackground(rounded(MOCK_BG, Color.TRANSPARENT, 18));

        String now = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        bar.addView(label(now, 12, MOCK_INK, true), weight(1f));

        final PillDrawable pill = new PillDrawable(getResources().getDisplayMetrics().density,
                new PillDrawable.ColorSource() { @Override public int foreground() { return MOCK_INK; } });
        previewPill = pill;
        applyPreviewConfig(pill);

        final int[] state = batteryState();
        final boolean[] charging = { state[1] == 1 };
        pill.setState(state[0], charging[0], false);

        final View pillView = new View(this) {
            @Override protected void onDraw(Canvas canvas) {
                pill.setBounds(0, 0, getWidth(), getHeight());
                pill.draw(canvas);
            }
        };
        previewPillView = pillView;
        pillView.setFocusable(true);
        bar.addView(pillView, new LinearLayout.LayoutParams(pill.widthPx(), pill.heightPx()));
        applyPillSize();

        View.OnClickListener flip = new View.OnClickListener() {
            @Override public void onClick(View v) {
                charging[0] = !charging[0];
                pill.setState(state[0], charging[0], false);
                applyPillSize();
                pillView.invalidate();
            }
        };
        bar.setClickable(true);
        bar.setOnClickListener(flip);
        pillView.setOnClickListener(flip);

        card.addView(bar, wrap());
        TextView hint = caption(getString(R.string.preview_hint));
        hint.setPadding(0, dp(10), 0, dp(2));
        card.addView(hint, wrap());
        return card;
    }

    /** La muestra usa los ajustes reales, no valores fijos. */
    private void applyPreviewConfig(PillDrawable pill) {
        int colorIdx = clamp(getSetting(PillConfig.K_COLOR, 0), 0, PillConfig.COLORS.length - 1);
        pill.configure(clamp(getSetting(PillConfig.K_SCALE, 100), 70, 140) / 100f,
                clamp(getSetting(PillConfig.K_LOW, 15), 5, 30),
                PillConfig.COLORS[colorIdx],
                getSetting(PillConfig.K_ANIM, 1) != 0,
                getSetting(PillConfig.K_BOLT, 1) != 0,
                true,
                clamp(getSetting(PillConfig.K_TEXT_STYLE, 2), 0, 2),
                clamp(getSetting(PillConfig.K_SAVER_STYLE, 0), 0, 1),
                clamp(getSetting(PillConfig.K_CHARGE_STYLE, 0), 0, 1));
    }

    // ---------- paneles ----------
    private ScrollView panel() {
        ScrollView s = new ScrollView(this);
        s.setFillViewport(true);
        s.setBackgroundColor(backgroundColor());
        s.setClipToPadding(false);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(16), dp(16), dp(26));
        s.addView(content, wrap());
        s.setTag(content);
        return s;
    }

    private LinearLayout content(ScrollView s) { return (LinearLayout) s.getTag(); }

    private void buildUi(Bundle savedInstanceState) {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(backgroundColor());
        setContentView(root);

        root.addView(header(), wrap());

        FrameLayout holder = new FrameLayout(this);

        // Inicio
        ScrollView home = panel();
        LinearLayout hc = content(home);
        hc.addView(previewCard(), wrap());
        LinearLayout general = card(R.string.section_general);
        addToggle(general, R.string.setting_pill, R.string.hint_pill, PillConfig.K_ENABLED, 1);
        addToggle(general, R.string.setting_animations, R.string.hint_animations, PillConfig.K_ANIM, 1);
        addToggle(general, R.string.setting_bolt, R.string.hint_bolt, PillConfig.K_BOLT, 1);
        addToggle(general, R.string.setting_inside, R.string.hint_inside, PillConfig.K_INSIDE, 1);
        hc.addView(general, top(12));

        // Apariencia
        ScrollView look = panel();
        LinearLayout lc = content(look);
        LinearLayout lookCard = card(R.string.section_look);
        addSeek(lookCard, R.string.setting_number_style, R.string.hint_number_style, PillConfig.K_TEXT_STYLE,
                0, 2, 2, "", getResources().getStringArray(R.array.number_styles));
        addSeek(lookCard, R.string.setting_saver_style, R.string.hint_saver_style, PillConfig.K_SAVER_STYLE,
                0, 1, 0, "", getResources().getStringArray(R.array.saver_styles));
        addSeek(lookCard, R.string.setting_charge_style, R.string.hint_charge_style, PillConfig.K_CHARGE_STYLE,
                0, 1, 0, "", getResources().getStringArray(R.array.charge_styles));
        addSeek(lookCard, R.string.setting_size, R.string.hint_size, PillConfig.K_SCALE, 70, 140, 100, "%", null);
        addSeek(lookCard, R.string.setting_low, R.string.hint_low, PillConfig.K_LOW, 5, 30, 15, "%", null);
        addSeek(lookCard, R.string.setting_charge_color, R.string.hint_color, PillConfig.K_COLOR,
                0, PillConfig.COLORS.length - 1, 0, "", getResources().getStringArray(R.array.charging_colors));
        LinearLayout.LayoutParams presetParams = top(4);
        presetParams.bottomMargin = dp(10);
        lookCard.addView(action(R.string.button_preset, true, new View.OnClickListener() {
            @Override public void onClick(View v) { applyPreset(); }
        }), presetParams);
        lc.addView(lookCard, wrap());

        // Barra
        ScrollView bar = panel();
        LinearLayout bc = content(bar);
        LinearLayout barCard = card(R.string.section_status);
        TextView barNote = caption(getString(R.string.note_status));
        barNote.setPadding(0, dp(8), 0, dp(4));
        barCard.addView(barNote, wrap());
        addSeek(barCard, R.string.setting_extra_margin, R.string.hint_extra_margin, PillConfig.K_SB_EXTRA, 0, 28, 0, " dp", null);
        bc.addView(barCard, wrap());

        // Más
        ScrollView more = panel();
        LinearLayout mc = content(more);
        LinearLayout display = card(R.string.section_display);
        addRow(display, toggleRow(R.string.dark_mode, R.string.hint_dark_mode, darkMode, new View.OnClickListener() {
            @Override public void onClick(View v) { setDarkMode(((Toggle) v).isChecked()); }
        }));
        mc.addView(display, wrap());

        LinearLayout notif = card(R.string.section_notifications);
        TextView notifNote = caption(getString(R.string.note_notifications));
        notifNote.setPadding(0, dp(8), 0, dp(4));
        notif.addView(notifNote, wrap());
        addToggle(notif, R.string.setting_ui_tweaks, R.string.hint_ui_tweaks, PillConfig.K_UI_ON, 0);
        String[] uiLabels = getResources().getStringArray(R.array.ui_labels);
        int count = Math.min(uiLabels.length, PillConfig.UI_KEYS.length);
        for (int i = 0; i < count; i++) {
            addSeek(notif, uiLabels[i], null, PillConfig.UI_KEYS[i], PillConfig.UI_MIN[i], PillConfig.UI_MAX[i], 100, "%", null);
        }
        addToggle(notif, R.string.setting_dimen_log, R.string.hint_dimen_log, PillConfig.K_SB_LOG, 0);
        mc.addView(notif, top(12));

        LinearLayout about = card(R.string.section_about);
        LinearLayout aboutBody = new LinearLayout(this);
        aboutBody.setOrientation(LinearLayout.VERTICAL);
        aboutBody.setPadding(0, dp(10), 0, dp(4));
        TextView aboutText = caption(getString(R.string.about_text));
        aboutText.setTextColor(textColor());
        aboutText.setAlpha(0.86f);
        aboutBody.addView(aboutText, wrap());
        TextView version = label(getString(R.string.about_version), 11, mutedColor(), true);
        version.setLetterSpacing(0.04f);
        aboutBody.addView(version, top(10));
        aboutBody.addView(action(R.string.button_reset, false, new View.OnClickListener() {
            @Override public void onClick(View v) { confirmReset(); }
        }), top(14));
        about.addView(aboutBody, wrap());
        mc.addView(about, top(12));

        panels[0] = home;
        panels[1] = look;
        panels[2] = bar;
        panels[3] = more;
        for (View p : panels) {
            holder.addView(p, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        root.addView(holder, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(tabBar(), wrap());
        selectTab(savedInstanceState != null ? savedInstanceState.getInt(KEY_TAB, 0) : 0);
    }

    private View tabBar() {
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackgroundColor(surfaceColor());
        outer.addView(hairline(), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), dp(7), dp(10), dp(9));
        for (int i = 0; i < TAB_LABELS.length; i++) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            p.leftMargin = dp(4);
            p.rightMargin = dp(4);
            row.addView(tab(i), p);
        }
        outer.addView(row, wrap());
        return outer;
    }

    private View tab(int index) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.setPadding(dp(6), dp(8), dp(6), dp(8));
        item.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { selectTab(index); }
        });

        ImageView icon = new ImageView(this);
        icon.setImageResource(TAB_ICONS[index]);
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(22), dp(22)));

        TextView text = label(getString(TAB_LABELS[index]), 10, mutedColor(), true);
        text.setGravity(Gravity.CENTER);
        text.setSingleLine(true);
        text.setPadding(0, dp(4), 0, 0);

        item.addView(icon);
        item.addView(text);
        item.setContentDescription(getString(TAB_LABELS[index]));

        tabItems[index] = item;
        tabIcons[index] = icon;
        tabLabels[index] = text;
        return item;
    }

    private void selectTab(int index) {
        currentTab = index;
        for (int i = 0; i < panels.length; i++) {
            boolean selected = i == index;
            panels[i].setVisibility(selected ? View.VISIBLE : View.GONE);
            tabLabels[i].setTextColor(selected ? accentColor() : mutedColor());
            tabIcons[i].setColorFilter(selected ? accentColor() : mutedColor());
            tabItems[i].setBackground(rounded(selected ? accentSoftColor() : Color.TRANSPARENT, Color.TRANSPARENT, 16));
        }
    }

    private void confirmReset() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.reset_title)
                .setMessage(R.string.reset_message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.reset_confirm, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) { resetDefaults(); }
                })
                .show();
    }

    private void applyPreset() {
        putSetting(PillConfig.K_ENABLED, 1);
        putSetting(PillConfig.K_INSIDE, 1);
        putSetting(PillConfig.K_TEXT_STYLE, 2);
        putSetting(PillConfig.K_SAVER_STYLE, 0);
        putSetting(PillConfig.K_CHARGE_STYLE, 1);
        putSetting(PillConfig.K_SCALE, 100);
        putSetting(PillConfig.K_LOW, 15);
        putSetting(PillConfig.K_SB_EXTRA, 10);
        recreate();
    }

    private void resetDefaults() {
        putSetting(PillConfig.K_UI_ON, 0);
        putSetting(PillConfig.K_SB_LOG, 0);
        for (String key : PillConfig.UI_KEYS) putSetting(key, 100);
        putSetting(PillConfig.K_ENABLED, 1);
        putSetting(PillConfig.K_ANIM, 1);
        putSetting(PillConfig.K_BOLT, 1);
        putSetting(PillConfig.K_INSIDE, 1);
        putSetting(PillConfig.K_SCALE, 100);
        putSetting(PillConfig.K_LOW, 15);
        putSetting(PillConfig.K_COLOR, 0);
        putSetting(PillConfig.K_TEXT_STYLE, 2);
        putSetting(PillConfig.K_SB_EXTRA, 0);
        putSetting(PillConfig.K_SAVER_STYLE, 0);
        putSetting(PillConfig.K_CHARGE_STYLE, 0);
        recreate();
    }

    /** Interruptor propio: pista tipo píldora + perilla, coherente en claro y oscuro. */
    private final class Toggle extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF track = new RectF();
        private boolean checked;
        private float pos;
        private ValueAnimator anim;

        Toggle() {
            super(MainActivity.this);
            setClickable(true);
            setFocusable(true);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        boolean isChecked() { return checked; }

        void setChecked(boolean value, boolean animate) {
            if (checked == value && pos == (value ? 1f : 0f)) return;
            checked = value;
            float target = value ? 1f : 0f;
            if (anim != null) anim.cancel();
            if (!animate) { pos = target; invalidate(); return; }
            anim = ValueAnimator.ofFloat(pos, target);
            anim.setDuration(150);
            anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override public void onAnimationUpdate(ValueAnimator a) {
                    pos = (Float) a.getAnimatedValue();
                    invalidate();
                }
            });
            anim.start();
        }

        @Override public boolean performClick() {
            setChecked(!checked, true);
            return super.performClick();
        }

        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            setMeasuredDimension(dp(46), dp(28));
        }

        @Override protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            float inset = h * 0.09f;
            track.set(0, inset, w, h - inset);
            float radius = track.height() / 2f;

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(checked ? accentColor() : (darkMode ? 0xFF2A374F : 0xFFD6DEEA));
            canvas.drawRoundRect(track, radius, radius, paint);

            float knob = radius - dp(2.4f);
            float cx = track.left + radius + (track.width() - 2f * radius) * pos;
            paint.setColor(Color.WHITE);
            paint.setShadowLayer(dp(2f), 0, dp(1f), 0x33000000);
            canvas.drawCircle(cx, track.centerY(), knob, paint);
            paint.clearShadowLayer();
        }
    }
}
