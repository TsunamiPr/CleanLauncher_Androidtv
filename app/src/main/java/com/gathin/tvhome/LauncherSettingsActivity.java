package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.widget.Toast;

import java.io.File;
import java.text.DateFormat;
import java.util.Date;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Remote-friendly settings owned by the launcher; system settings stay one row away. */
public final class LauncherSettingsActivity extends Activity {
    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // locale
    }

    static final String EXTRA_REORDER = "com.gathin.tvhome.extra.REORDER_FROM_SETTINGS";
    private SharedPreferences choices;
    private final TextView[] columnChoices = new TextView[Config.MAX_COLUMNS - Config.MIN_COLUMNS + 1];
    private final TextView[] rowChoices = new TextView[4];
    private static final int[] DOCK_OPACITIES = {100, 70, 50, 30};
    private final TextView[] dockChoices = new TextView[DOCK_OPACITIES.length];
    private final TextView[] shapeChoices = new TextView[4];
    private final TextView[] cornerChoices = new TextView[3];
    private final TextView[] contentChoices = new TextView[2];
    private final TextView[] zoomChoices = new TextView[3];
    private final TextView[] borderChoices = new TextView[3];
    private final TextView[] glossChoices = new TextView[2];
    private TextView showAllChoice;
    private TextView lunarChoice, ambientChoice, sharpChoice, displayInfoChoice;
    private static final int[] DOCK_OFFSETS = {-30, -15, 0, 15, 30, 45, 60};
    private final TextView[] dockOffsetChoices = new TextView[DOCK_OFFSETS.length];
    private TileStyle style;
    private static final int REQUEST_WALLPAPER_SCREEN = 4110;
    private TextView wallpaperChoice;
    private TextView animationsChoice;
    private TextView advancedChoice;
    private TextView followThemeChoice;
    private TextView openOnStartChoice;
    private int columns;
    private int rowsBelowDock;
    private int dockOpacity;
    private boolean animations;
    private boolean advancedEffects;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_launcher_settings);
        choices = getSharedPreferences(Config.SETTINGS_NAME, MODE_PRIVATE);
        Config config = Config.load(this);
        View reorderChoice = findViewById(R.id.reorderChoice);
        reorderChoice.setVisibility(config.launcherSettingsButton ? View.VISIBLE : View.GONE);
        reorderChoice.setOnClickListener(v -> {
            setResult(RESULT_OK, new Intent().putExtra(EXTRA_REORDER, true));
            finish();
        });
        columns = config.columns;
        rowsBelowDock = config.rowsBelowDock;
        dockOpacity = config.dockOpacity;
        animations = config.animations;
        advancedEffects = config.animations && config.advancedEffects;

        int[] ids = {R.id.columns3, R.id.columns4, R.id.columns5, R.id.columns6, R.id.columns7, R.id.columns8};
        for (int i = 0; i < ids.length; i++) {
            final int value = i + Config.MIN_COLUMNS;
            columnChoices[i] = findViewById(ids[i]);
            columnChoices[i].setOnClickListener(v -> {
                if (columns == value) return;
                columns = value;
                choices.edit().putInt("columns", value).apply();
                changed();
                refresh();
            });
        }
        int[] rowIds = {R.id.rows0, R.id.rows1, R.id.rows2, R.id.rows3};
        for (int i = 0; i < rowIds.length; i++) {
            final int value = i;
            rowChoices[i] = findViewById(rowIds[i]);
            rowChoices[i].setOnClickListener(v -> {
                if (rowsBelowDock == value) return;
                rowsBelowDock = value;
                choices.edit().putInt(Config.ROWS_BELOW_DOCK_KEY, value).apply();
                changed();
                refresh();
            });
        }
        int[] dockIds = {R.id.dock100, R.id.dock70, R.id.dock50, R.id.dock30};
        for (int i = 0; i < dockIds.length; i++) {
            final int value = DOCK_OPACITIES[i];
            dockChoices[i] = findViewById(dockIds[i]);
            dockChoices[i].setOnClickListener(v -> {
                if (dockOpacity == value) return;
                dockOpacity = value;
                choices.edit().putInt(Config.DOCK_OPACITY_KEY, value).apply();
                changed();
                refresh();
            });
        }
        style = TileStyle.load(this);
        int[] shapeIds = {R.id.shape0, R.id.shape1, R.id.shape2, R.id.shape3};
        for (int i = 0; i < shapeIds.length; i++) {
            final int value = i;
            shapeChoices[i] = findViewById(shapeIds[i]);
            shapeChoices[i].setOnClickListener(v -> {
                if (style.shape != value) saveStyle(style.withShape(value));
            });
        }
        int[] cornerIds = {R.id.corner0, R.id.corner1, R.id.corner2};
        for (int i = 0; i < cornerIds.length; i++) {
            final int value = i;
            cornerChoices[i] = findViewById(cornerIds[i]);
            cornerChoices[i].setOnClickListener(v -> {
                if (style.corner != value) saveStyle(style.withCorner(value));
            });
        }
        int[] contentIds = {R.id.content0, R.id.content1};
        for (int i = 0; i < contentIds.length; i++) {
            final boolean iconOnly = i == 1;
            contentChoices[i] = findViewById(contentIds[i]);
            contentChoices[i].setOnClickListener(v -> {
                if (style.iconOnly != iconOnly) saveStyle(style.withIconOnly(iconOnly));
            });
        }
        int[] zoomIds = {R.id.zoom0, R.id.zoom1, R.id.zoom2};
        for (int i = 0; i < zoomIds.length; i++) {
            final int value = i;
            zoomChoices[i] = findViewById(zoomIds[i]);
            zoomChoices[i].setOnClickListener(v -> {
                if (style.iconZoom != value) saveStyle(style.withIconZoom(value));
            });
        }
        int[] borderIds = {R.id.border0, R.id.border1, R.id.border2};
        for (int i = 0; i < borderIds.length; i++) {
            final int value = i;
            borderChoices[i] = findViewById(borderIds[i]);
            borderChoices[i].setOnClickListener(v -> {
                if (style.border != value) saveStyle(style.withBorder(value));
            });
        }
        int[] glossIds = {R.id.gloss0, R.id.gloss1};
        for (int i = 0; i < glossIds.length; i++) {
            final boolean gloss = i == 1;
            glossChoices[i] = findViewById(glossIds[i]);
            glossChoices[i].setOnClickListener(v -> {
                if (style.gloss != gloss) saveStyle(style.withGloss(gloss));
            });
        }
        showAllChoice = findViewById(R.id.showAllChoice);
        showAllChoice.setOnClickListener(v -> {
            choices.edit().putBoolean(LibraryApps.KEY_SHOW_ALL, !LibraryApps.showAll(this)).apply();
            changed();
            refresh();
        });
        findViewById(R.id.hiddenAppsChoice).setOnClickListener(v -> showAppVisibilityPicker());
        lunarChoice = findViewById(R.id.lunarChoice);
        lunarChoice.setOnClickListener(v -> {
            choices.edit().putBoolean(Config.LUNAR_KEY, !choices.getBoolean(Config.LUNAR_KEY,
                    getResources().getBoolean(R.bool.lunar_date))).apply();
            changed();
            refresh();
        });
        sharpChoice = findViewById(R.id.sharpChoice);
        sharpChoice.setOnClickListener(v -> {
            choices.edit().putBoolean(Config.IMAGE_SHARP_KEY, !choices.getBoolean(Config.IMAGE_SHARP_KEY, false)).apply();
            changed();
            refresh();
        });
        displayInfoChoice = findViewById(R.id.displayInfoChoice);
        displayInfoChoice.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle(R.string.display_info_title).setMessage(displayDetails())
                .setPositiveButton(android.R.string.ok, null).show());
        ambientChoice = findViewById(R.id.ambientChoice);
        ambientChoice.setOnClickListener(v -> {
            choices.edit().putBoolean(Config.AMBIENT_GLOW_KEY, !choices.getBoolean(Config.AMBIENT_GLOW_KEY,
                    getResources().getBoolean(R.bool.ambient_glow))).apply();
            changed();
            refresh();
        });
        int[] dockOffsetIds = {R.id.dockoff0, R.id.dockoff1, R.id.dockoff2, R.id.dockoff3, R.id.dockoff4, R.id.dockoff5, R.id.dockoff6};
        for (int i = 0; i < dockOffsetIds.length; i++) {
            final int value = DOCK_OFFSETS[i];
            dockOffsetChoices[i] = findViewById(dockOffsetIds[i]);
            dockOffsetChoices[i].setOnClickListener(v -> {
                choices.edit().putInt(Config.DOCK_OFFSET_KEY, value).apply();
                changed();
                refresh();
            });
        }
        // Mirror text alignment without globally opting the launcher into RTL. Numeric rows
        // still need explicit ordering in Android's no-supportsRtl compatibility mode.
        if (getResources().getBoolean(R.bool.rtl_menu_bar))
            findViewById(android.R.id.content).setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        if (getResources().getBoolean(R.bool.rtl_app_grid)) {
            reverseRow(columnChoices);
            reverseRow(rowChoices);
            reverseRow(dockChoices);
        }
        wallpaperChoice = findViewById(R.id.wallpaperChoice);
        wallpaperChoice.setOnClickListener(v -> startActivityForResult(
                new Intent(this, WallpaperSettingsActivity.class), REQUEST_WALLPAPER_SCREEN));
        animationsChoice = findViewById(R.id.animationsChoice);
        animationsChoice.setOnClickListener(v -> {
            animations = !animations;
            if (!animations) advancedEffects = false;
            choices.edit().putBoolean("animations", animations)
                    .putBoolean("advanced_effects", advancedEffects).apply();
            changed();
            refresh();
        });
        advancedChoice = findViewById(R.id.advancedChoice);
        advancedChoice.setOnClickListener(v -> {
            if (advancedEffects) {
                setAdvanced(false);
            } else {
                new AlertDialog.Builder(this)
                        .setTitle(R.string.advanced_effects)
                        .setMessage(R.string.advanced_effects_warning)
                        .setPositiveButton(R.string.enable, (dialog, which) -> setAdvanced(true))
                        .setNegativeButton(android.R.string.cancel, null)
                        .show();
            }
        });
        openOnStartChoice = findViewById(R.id.openOnStartChoice);
        if (config.openOnStartChoice) {
            openOnStartChoice.setVisibility(View.VISIBLE);
            openOnStartChoice.setOnClickListener(v -> showOpenOnStartPicker());
        }
        followThemeChoice = findViewById(R.id.followThemeChoice);
        followThemeChoice.setOnClickListener(v -> {
            if (!hasOnTvChoices()) return;
            choices.edit().remove("columns").remove(Config.ROWS_BELOW_DOCK_KEY).remove("animations")
                    .remove("advanced_effects").remove(Config.WALLPAPER_CHOICE_KEY)
                    .remove(Config.DOCK_OPACITY_KEY).remove(OpenOnStart.KEY)
                    .remove(TileStyle.KEY_SHAPE).remove(TileStyle.KEY_CORNER).remove(TileStyle.KEY_ICON_ONLY)
                    .remove(TileStyle.KEY_ICON_ZOOM).remove(TileStyle.KEY_BORDER).remove(TileStyle.KEY_GLOSS)
                    .remove(LibraryApps.KEY_SHOW_ALL).remove(Config.LUNAR_KEY).remove(Config.AMBIENT_GLOW_KEY).remove(Config.IMAGE_SHARP_KEY)
                    .remove(Config.WALLPAPER_MODE_KEY).remove(Config.WALLPAPER_INTERVAL_KEY)
                    .remove(Config.WALLPAPER_ORDER_KEY).remove(Config.DOCK_OFFSET_KEY).commit();
            style = TileStyle.load(this);
            Config current = Config.load(this);
            columns = current.columns;
            rowsBelowDock = current.rowsBelowDock;
            dockOpacity = current.dockOpacity;
            animations = current.animations;
            advancedEffects = current.animations && current.advancedEffects;
            changed();
            refresh();
        });
        findViewById(R.id.defaultHomeChoice).setOnClickListener(v -> {
            Toast.makeText(this, R.string.home_settings_help, Toast.LENGTH_LONG).show();
            open(new Intent(Settings.ACTION_HOME_SETTINGS));
        });
        findViewById(R.id.tvSettingsChoice).setOnClickListener(v ->
                open(SystemSettings.intent(this, Settings.ACTION_SETTINGS)));
        refresh();
        if (config.launcherSettingsButton) reorderChoice.requestFocus();
        else columnChoices[Math.max(0, Math.min(columns - Config.MIN_COLUMNS, columnChoices.length - 1))].requestFocus();
    }

    private void reverseRow(TextView[] views) {
        LinearLayout row = (LinearLayout) views[0].getParent();
        row.removeAllViews();
        for (int i = views.length - 1; i >= 0; i--) row.addView(views[i]);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_WALLPAPER_SCREEN && resultCode == RESULT_OK) setResult(RESULT_OK);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (style != null) refresh();   // the wallpaper screen may have changed the summary
    }

    /**
     * Every app the TV can open, by name, with a tick for the ones Home shows. A change is saved at once and
     * Home rebuilds when settings close. Hidden apps are the owner's list (LibraryApps), kept apart from the theme's.
     */
    private void showAppVisibilityPicker() {
        PackageManager pm = getPackageManager();
        java.util.Map<String, String> labels = new java.util.HashMap<>();
        Intent[] queries = {
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)};
        for (Intent query : queries) {
            for (ResolveInfo r : pm.queryIntentActivities(query, 0)) {
                String pkg = r.activityInfo.packageName;
                if (pkg.equals(getPackageName()) || labels.containsKey(pkg)) continue;
                labels.put(pkg, String.valueOf(r.loadLabel(pm)));
            }
        }
        List<String> packages = new ArrayList<>(labels.keySet());
        Collections.sort(packages, (a, b) -> labels.get(a).compareToIgnoreCase(labels.get(b)));
        java.util.Set<String> hidden = LibraryApps.loadRemoved(this);
        String[] names = new String[packages.size()];
        boolean[] shown = new boolean[packages.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = labels.get(packages.get(i));
            shown[i] = !hidden.contains(packages.get(i));
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.hidden_apps_title)
                .setMultiChoiceItems(names, shown, (dialog, which, checked) -> {
                    if (LibraryApps.setHidden(this, packages.get(which), !checked)) {
                        changed();
                    } else {
                        ((AlertDialog) dialog).getListView().setItemChecked(which, !checked);
                        Toast.makeText(this, R.string.library_save_failed, Toast.LENGTH_LONG).show();
                    }
                })
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    /** Off, then every app with a TV entry point by name. Saved at once; it is read on the next boot. */
    private void showOpenOnStartPicker() {
        PackageManager pm = getPackageManager();
        List<String[]> apps = new ArrayList<>();
        Intent tv = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        for (ResolveInfo r : pm.queryIntentActivities(tv, 0)) {
            String pkg = r.activityInfo.packageName;
            if (pkg.equals(getPackageName())) continue;
            boolean seen = false;
            for (String[] a : apps) seen |= a[1].equals(pkg);
            if (!seen) apps.add(new String[]{r.loadLabel(pm).toString(), pkg});
        }
        Collections.sort(apps, (a, b) -> a[0].compareToIgnoreCase(b[0]));
        String[] labels = new String[apps.size() + 1];
        labels[0] = getString(R.string.off);
        String current = choices.getString(OpenOnStart.KEY, "");
        int checked = 0;
        for (int i = 0; i < apps.size(); i++) {
            labels[i + 1] = apps.get(i)[0];
            if (apps.get(i)[1].equals(current)) checked = i + 1;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.open_on_start_label)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    if (which == 0) choices.edit().remove(OpenOnStart.KEY).apply();
                    else {
                        OpenOnStart.skipThisBoot(this);
                        choices.edit().putString(OpenOnStart.KEY, apps.get(which - 1)[1]).apply();
                    }
                    refresh();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /** The picked app's name, its package when it is gone, or Off. */
    private String openOnStartLabel() {
        String pkg = choices.getString(OpenOnStart.KEY, "");
        if (pkg.isEmpty()) return getString(R.string.off);
        try {
            PackageManager pm = getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return pkg;
        }
    }

    private static int indexOf(List<File> images, String name) {
        if (name == null) return -1;
        for (int i = 0; i < images.size(); i++) {
            if (images.get(i).getName().equals(name)) return i;
        }
        return -1;
    }

    /**
     * A choice was saved. Home rebuilds when it next resumes because the change count moved, whether these
     * settings are left with Back or with the remote's Home button (which cancels the activity result).
     */
    private void changed() {
        setResult(RESULT_OK);
        choices.edit().putLong(Config.SETTINGS_REVISION_KEY,
                choices.getLong(Config.SETTINGS_REVISION_KEY, 0) + 1).apply();
    }

    /** Saves the tile look (shape, corners, content, icon size) and rebuilds Home with it. */
    private void saveStyle(TileStyle next) {
        style = next;
        choices.edit().putInt(TileStyle.KEY_SHAPE, next.shape).putInt(TileStyle.KEY_CORNER, next.corner)
                .putBoolean(TileStyle.KEY_ICON_ONLY, next.iconOnly).putInt(TileStyle.KEY_ICON_ZOOM, next.iconZoom)
                .putInt(TileStyle.KEY_BORDER, next.border).putBoolean(TileStyle.KEY_GLOSS, next.gloss).apply();
        changed();
        refresh();
    }

    private void setAdvanced(boolean enabled) {
        advancedEffects = enabled;
        choices.edit().putBoolean("advanced_effects", enabled).apply();
        changed();
        refresh();
    }

    private void refresh() {
        for (int i = 0; i < columnChoices.length; i++) {
            columnChoices[i].setSelected(columns == i + Config.MIN_COLUMNS);
        }
        for (int i = 0; i < shapeChoices.length; i++) shapeChoices[i].setSelected(style.shape == i);
        for (int i = 0; i < cornerChoices.length; i++) {
            cornerChoices[i].setSelected(style.corner == i);
            cornerChoices[i].setAlpha(style.circle() ? 0.5f : 1f);   // a circle has no corners to round
        }
        contentChoices[0].setSelected(!style.iconOnly);
        contentChoices[1].setSelected(style.iconOnly);
        for (int i = 0; i < zoomChoices.length; i++) zoomChoices[i].setSelected(style.iconZoom == i);
        for (int i = 0; i < borderChoices.length; i++) borderChoices[i].setSelected(style.border == i);
        glossChoices[0].setSelected(!style.gloss);
        glossChoices[1].setSelected(style.gloss);
        lunarChoice.setText(getString(R.string.lunar_state, getString(
                choices.getBoolean(Config.LUNAR_KEY, getResources().getBoolean(R.bool.lunar_date)) ? R.string.on : R.string.off)));
        sharpChoice.setText(getString(R.string.sharp_state,
                getString(choices.getBoolean(Config.IMAGE_SHARP_KEY, false) ? R.string.on : R.string.off)));
        displayInfoChoice.setText(getString(R.string.display_info_state, displaySummary()));
        ambientChoice.setText(getString(R.string.ambient_state, getString(
                choices.getBoolean(Config.AMBIENT_GLOW_KEY, getResources().getBoolean(R.bool.ambient_glow)) ? R.string.on : R.string.off)));
        int dockOffset = choices.getInt(Config.DOCK_OFFSET_KEY, 0);
        for (int i = 0; i < dockOffsetChoices.length; i++) dockOffsetChoices[i].setSelected(dockOffset == DOCK_OFFSETS[i]);
        showAllChoice.setText(getString(R.string.show_all_state,
                getString(LibraryApps.showAll(this) ? R.string.on : R.string.off)));
        for (int i = 0; i < rowChoices.length; i++) {
            rowChoices[i].setSelected(rowsBelowDock == i);
        }
        for (int i = 0; i < dockChoices.length; i++) {
            dockChoices[i].setSelected(dockOpacity == DOCK_OPACITIES[i]);
        }
        animationsChoice.setText(getString(R.string.animations_state,
                getString(animations ? R.string.on : R.string.off)));
        advancedChoice.setText(getString(R.string.advanced_effects_state,
                getString(advancedEffects ? R.string.on : R.string.off)));
        advancedChoice.setEnabled(animations);
        advancedChoice.setAlpha(animations ? 1f : 0.5f);
        wallpaperChoice.setText(getString(R.string.wallpaper_state, WallpaperSettingsActivity.summary(this, choices)));
        openOnStartChoice.setText(getString(R.string.open_on_start_state, openOnStartLabel()));
        followThemeChoice.setSelected(!hasOnTvChoices());
    }

    /** What the box really sends out (the display mode) next to what Home draws at (the window): a mismatch means the TV scales it. */
    private int[] outputSize() {
        android.view.Display display = getWindowManager().getDefaultDisplay();
        android.graphics.Point real = new android.graphics.Point();
        display.getRealSize(real);
        android.view.Display.Mode mode = display.getMode();
        return new int[]{Math.max(real.x, mode.getPhysicalWidth()), Math.max(real.y, mode.getPhysicalHeight())};
    }

    private String displaySummary() {
        android.util.DisplayMetrics m = getResources().getDisplayMetrics();
        return m.widthPixels + "\u00D7" + m.heightPixels + " \u00B7 " + m.densityDpi + " dpi";
    }

    private String displayDetails() {
        android.view.Display display = getWindowManager().getDefaultDisplay();
        android.util.DisplayMetrics m = getResources().getDisplayMetrics();
        android.view.Display.Mode mode = display.getMode();
        int[] out = outputSize();
        String verdict = out[0] > m.widthPixels * 1.2f
                ? getString(R.string.display_info_scaled, m.widthPixels, m.heightPixels, out[0], out[1])
                : getString(R.string.display_info_native);
        return getString(R.string.display_info_body, m.widthPixels, m.heightPixels, m.densityDpi,
                mode.getPhysicalWidth(), mode.getPhysicalHeight(), Math.round(display.getRefreshRate()),
                android.os.Build.VERSION.RELEASE, android.os.Build.MODEL) + "\n\n" + verdict;
    }

    private boolean hasOnTvChoices() {
        return choices.contains("columns") || choices.contains(Config.ROWS_BELOW_DOCK_KEY)
                || choices.contains("animations") || choices.contains("advanced_effects")
                || choices.contains(Config.WALLPAPER_CHOICE_KEY) || choices.contains(Config.DOCK_OPACITY_KEY)
                || choices.contains(OpenOnStart.KEY) || choices.contains(TileStyle.KEY_SHAPE)
                || choices.contains(TileStyle.KEY_CORNER) || choices.contains(TileStyle.KEY_ICON_ONLY)
                || choices.contains(TileStyle.KEY_ICON_ZOOM) || choices.contains(TileStyle.KEY_BORDER)
                || choices.contains(TileStyle.KEY_GLOSS) || choices.contains(LibraryApps.KEY_SHOW_ALL)
                || choices.contains(Config.LUNAR_KEY) || choices.contains(Config.AMBIENT_GLOW_KEY) || choices.contains(Config.IMAGE_SHARP_KEY)
                || choices.contains(Config.WALLPAPER_MODE_KEY) || choices.contains(Config.WALLPAPER_INTERVAL_KEY)
                || choices.contains(Config.WALLPAPER_ORDER_KEY) || choices.contains(Config.DOCK_OFFSET_KEY);
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, R.string.not_available, Toast.LENGTH_LONG).show();
        }
    }
}
