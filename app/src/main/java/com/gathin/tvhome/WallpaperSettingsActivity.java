package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * One screen for everything about the wallpaper: a single picture, automatic change (interval, order, several
 * pictures or a whole folder) or none. Every change is saved at once and Home rebuilds when it next resumes.
 * The pictures live in the wallpapers folder (see {@link WallpaperImport}); the choices in "launcher_settings".
 */
public final class WallpaperSettingsActivity extends Activity {
    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));
    }

    private static final int REQUEST_ONE = 4107, REQUEST_MANY = 4108, REQUEST_FOLDER = 4109;
    private static final int MODE_SINGLE = 0, MODE_AUTO = 1, MODE_OFF = 2;
    private static final int PER_ROW = 4;

    private static final ExecutorService LOADER = Executors.newFixedThreadPool(2);
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(24 * 1024 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };
    private final Handler ui = new Handler(Looper.getMainLooper());

    private SharedPreferences choices;
    private int uiMode;
    private List<File> images = new ArrayList<>();
    private LinearLayout left;
    private TextView statusView, previewLabel, previewEmpty;
    private ThumbView previewImage;

    /** An ImageView that remembers which picture it was asked for, so a slow load never lands on a reused view. */
    private static final class ThumbView extends ImageView {
        String want;

        ThumbView(Context context) {
            super(context);
            setScaleType(ScaleType.CENTER_CROP);
        }
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        choices = getSharedPreferences(Config.SETTINGS_NAME, MODE_PRIVATE);
        uiMode = currentMode(choices);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF101419);
        scroll.setFillViewport(true);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(48), dp(28), dp(48), dp(28));
        scroll.addView(page, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = text(getString(R.string.wp_title), 30, 0xFFFFFFFF);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        statusView = text("", 16, 0xFF7FD69D);
        statusView.setGravity(Gravity.END);
        header.addView(statusView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        page.addView(header);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.HORIZONTAL);
        left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        body.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams rightParams = new LinearLayout.LayoutParams(dp(280),
                ViewGroup.LayoutParams.WRAP_CONTENT);
        rightParams.setMarginStart(dp(32));
        rightParams.topMargin = dp(22);
        body.addView(buildPreview(), rightParams);
        page.addView(body);

        setContentView(scroll);
        render();
    }

    /** The small "screen": the wallpaper with a clock and a dock on it, as Home will look. */
    private View buildPreview() {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        FrameLayout box = new FrameLayout(this);
        box.setBackgroundColor(0xFF1A2028);
        box.setClipToOutline(true);
        box.setOutlineProvider(roundOutline(dp(12)));
        previewImage = new ThumbView(this);
        box.addView(previewImage, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        previewEmpty = text(getString(R.string.wp_empty), 14, 0xFF8A97A3);
        previewEmpty.setGravity(Gravity.CENTER);
        box.addView(previewEmpty, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        TextView clock = text("09:30", 18, 0xFFFFFFFF);
        clock.setTypeface(Typeface.DEFAULT_BOLD);
        clock.setShadowLayer(6f, 0f, 1f, 0x88000000);
        FrameLayout.LayoutParams clockParams = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START);
        clockParams.setMargins(dp(10), dp(8), 0, 0);
        box.addView(clock, clockParams);
        LinearLayout dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 5; i++) {
            View pill = new View(this);
            GradientDrawable shape = new GradientDrawable();
            shape.setColor(0x55FFFFFF);
            shape.setCornerRadius(dp(3));
            pill.setBackground(shape);
            LinearLayout.LayoutParams pillParams = new LinearLayout.LayoutParams(dp(20), dp(12));
            pillParams.setMargins(dp(3), 0, dp(3), 0);
            dock.addView(pill, pillParams);
        }
        box.addView(dock, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
        ((FrameLayout.LayoutParams) dock.getLayoutParams()).bottomMargin = dp(6);
        column.addView(box, new LinearLayout.LayoutParams(dp(280), dp(158)));
        previewLabel = text("", 14, 0xFFACB8C1);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        labelParams.topMargin = dp(8);
        column.addView(previewLabel, labelParams);
        return column;
    }

    // ---------------------------------------------------------------- state

    /** What the saved choices amount to: slideshow, off, or a single picture (also the theme's own default). */
    private static int currentMode(SharedPreferences p) {
        if (Config.WALLPAPER_SLIDESHOW.equals(p.getString(Config.WALLPAPER_MODE_KEY, null))) return MODE_AUTO;
        if (WallpaperRotation.CHOICE_NONE.equals(p.getString(Config.WALLPAPER_CHOICE_KEY, null))) return MODE_OFF;
        return MODE_SINGLE;
    }

    /** The one-line summary shown on the settings page and at the top of this screen. */
    static String summary(Context c, SharedPreferences p) {
        if (currentMode(p) == MODE_AUTO) {
            String order = p.getString(Config.WALLPAPER_ORDER_KEY, WallpaperRotation.ORDER_SHUFFLE);
            return c.getString(R.string.wp_sum_auto,
                    intervalLabel(c, WallpaperRotation.clampInterval(p.getInt(Config.WALLPAPER_INTERVAL_KEY, 0))),
                    c.getString(WallpaperRotation.ORDER_SEQUENTIAL.equals(order)
                            ? R.string.order_sequential : R.string.order_shuffle));
        }
        String choice = p.getString(Config.WALLPAPER_CHOICE_KEY, null);
        if (WallpaperRotation.CHOICE_NONE.equals(choice)) return c.getString(R.string.wallpaper_none);
        return choice != null ? c.getString(R.string.wp_sum_single) : c.getString(R.string.wallpaper_theme_default);
    }

    static String intervalLabel(Context c, int minutes) {
        return minutes % 60 == 0 ? c.getString(R.string.slideshow_every_hours, minutes / 60)
                : c.getString(R.string.slideshow_every_minutes, minutes);
    }

    private File wallpaperDir() {
        File root = Config.dir(this);
        return root == null ? null : new File(root, "wallpapers");
    }

    private List<File> collection() {
        return new ArrayList<>(WallpaperRotation.images(wallpaperDir()));
    }

    private boolean hasPicked() {
        for (File f : images) if (WallpaperImport.savedAt(f.getName()) >= 0) return true;
        return false;
    }

    /** A choice was saved: Home rebuilds when it next resumes because the change count moved. */
    private void changed() {
        setResult(RESULT_OK);
        choices.edit().putLong(Config.SETTINGS_REVISION_KEY,
                choices.getLong(Config.SETTINGS_REVISION_KEY, 0) + 1).apply();
    }

    private void selectMode(int mode) {
        uiMode = mode;
        SharedPreferences.Editor edit = choices.edit();
        if (mode == MODE_SINGLE) {
            edit.remove(Config.WALLPAPER_MODE_KEY);
            String current = choices.getString(Config.WALLPAPER_CHOICE_KEY, null);
            if ((current == null || WallpaperRotation.CHOICE_NONE.equals(current)) && !images.isEmpty()) {
                edit.putString(Config.WALLPAPER_CHOICE_KEY, images.get(0).getName());
            }
        } else if (mode == MODE_AUTO) {
            // With no pictures yet the screen still shows the Add tiles; the slideshow starts with the first import.
            if (!images.isEmpty()) {
                edit.remove(Config.WALLPAPER_CHOICE_KEY).putString(Config.WALLPAPER_MODE_KEY, Config.WALLPAPER_SLIDESHOW)
                        .putInt(Config.WALLPAPER_INTERVAL_KEY,
                                WallpaperRotation.clampInterval(choices.getInt(Config.WALLPAPER_INTERVAL_KEY, 0)));
            }
        } else {
            edit.remove(Config.WALLPAPER_MODE_KEY).putString(Config.WALLPAPER_CHOICE_KEY, WallpaperRotation.CHOICE_NONE);
        }
        edit.apply();
        changed();
        render();
    }

    private void useSingle(File file) {
        uiMode = MODE_SINGLE;
        choices.edit().remove(Config.WALLPAPER_MODE_KEY).putString(Config.WALLPAPER_CHOICE_KEY, file.getName()).apply();
        changed();
        Toast.makeText(this, R.string.wallpaper_applied, Toast.LENGTH_SHORT).show();
        render();
    }

    private void useThemeDefault() {
        uiMode = MODE_SINGLE;
        choices.edit().remove(Config.WALLPAPER_MODE_KEY).remove(Config.WALLPAPER_CHOICE_KEY).apply();
        changed();
        Toast.makeText(this, R.string.wallpaper_applied, Toast.LENGTH_SHORT).show();
        render();
    }

    // ---------------------------------------------------------------- drawing

    private void render() {
        View focused = getCurrentFocus();
        final String focusKey = focused != null && focused.getTag() instanceof String ? (String) focused.getTag() : null;
        images = collection();
        statusView.setText(getString(R.string.wp_status, summary(this, choices)));
        left.removeAllViews();

        left.addView(label(getString(R.string.wp_mode)));
        LinearLayout modes = new LinearLayout(this);
        modes.setOrientation(LinearLayout.HORIZONTAL);
        modes.addView(chip(getString(R.string.wp_mode_single), uiMode == MODE_SINGLE, "m0", true, v -> selectMode(MODE_SINGLE)));
        modes.addView(chip(getString(R.string.wp_mode_auto), uiMode == MODE_AUTO, "m1", true, v -> selectMode(MODE_AUTO)));
        modes.addView(chip(getString(R.string.wp_mode_off), uiMode == MODE_OFF, "m2", true, v -> selectMode(MODE_OFF)));
        left.addView(modes);

        String current = choices.getString(Config.WALLPAPER_CHOICE_KEY, null);
        if (uiMode == MODE_SINGLE) {
            left.addView(label(getString(R.string.wp_choose_single)));
            List<View> tiles = new ArrayList<>();
            tiles.add(actionTile("t_device", "📁", getString(R.string.wp_pick_device), v -> pickOne()));
            tiles.add(actionTile("t_default", "↺", getString(R.string.wp_use_default), v -> useThemeDefault()));
            addImageTiles(tiles, current);
            addGrid(tiles);
            left.addView(hint(getString(R.string.wp_single_hint)));
        } else if (uiMode == MODE_AUTO) {
            left.addView(label(getString(R.string.wp_collection, images.size())));
            List<View> tiles = new ArrayList<>();
            tiles.add(actionTile("t_many", "+", getString(R.string.wp_add_several), v -> pickMany()));
            tiles.add(actionTile("t_folder", "📁", getString(R.string.wp_add_folder), v -> pickFolder()));
            addImageTiles(tiles, null);
            addGrid(tiles);
            if (hasPicked()) {
                LinearLayout clearRow = new LinearLayout(this);
                clearRow.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                p.topMargin = dp(6);
                clearRow.addView(chip(getString(R.string.wp_clear), false, "clear", false, v -> confirmClear()));
                left.addView(clearRow, p);
            }
            left.addView(label(getString(R.string.wp_interval)));
            int saved = WallpaperRotation.clampInterval(choices.getInt(Config.WALLPAPER_INTERVAL_KEY, 0));
            int[] minutes = WallpaperRotation.INTERVAL_CHOICES;
            for (int start = 0; start < minutes.length; start += PER_ROW) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                for (int i = start; i < Math.min(minutes.length, start + PER_ROW); i++) {
                    final int value = minutes[i];
                    TextView c = chip(intervalLabel(this, value), saved == value, "i" + value, true, v -> {
                        SharedPreferences.Editor edit = choices.edit().putInt(Config.WALLPAPER_INTERVAL_KEY, value);
                        if (!images.isEmpty()) edit.putString(Config.WALLPAPER_MODE_KEY, Config.WALLPAPER_SLIDESHOW);
                        edit.apply();
                        changed();
                        render();
                    });
                    row.addView(c);
                }
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                p.topMargin = start == 0 ? 0 : dp(8);
                left.addView(row, p);
            }
            left.addView(label(getString(R.string.wp_order)));
            String order = choices.getString(Config.WALLPAPER_ORDER_KEY, WallpaperRotation.ORDER_SHUFFLE);
            LinearLayout orders = new LinearLayout(this);
            orders.setOrientation(LinearLayout.HORIZONTAL);
            orders.addView(chip(getString(R.string.order_shuffle), !WallpaperRotation.ORDER_SEQUENTIAL.equals(order),
                    "o0", true, v -> setOrder(WallpaperRotation.ORDER_SHUFFLE)));
            orders.addView(chip(getString(R.string.order_sequential), WallpaperRotation.ORDER_SEQUENTIAL.equals(order),
                    "o1", true, v -> setOrder(WallpaperRotation.ORDER_SEQUENTIAL)));
            orders.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 2f));
            left.addView(orders);
        } else {
            left.addView(hint(getString(R.string.wp_off_hint)));
        }

        int shown = 0;
        if (uiMode == MODE_SINGLE && current != null) shown = indexOf(current);
        showPreview(Math.max(0, shown));

        View again = focusKey == null ? null : left.findViewWithTag(focusKey);
        if (again == null) again = left.findViewWithTag(uiMode == MODE_SINGLE ? "m0" : uiMode == MODE_AUTO ? "m1" : "m2");
        if (again != null && (focusKey != null || getCurrentFocus() == null)) again.requestFocus();
    }

    private void setOrder(String order) {
        choices.edit().putString(Config.WALLPAPER_ORDER_KEY, order).apply();
        changed();
        render();
    }

    private int indexOf(String name) {
        for (int i = 0; i < images.size(); i++) if (images.get(i).getName().equals(name)) return i;
        return -1;
    }

    private void addImageTiles(List<View> tiles, String selectedName) {
        for (int i = 0; i < images.size(); i++) {
            final int index = i;
            File file = images.get(i);
            tiles.add(imageTile("p" + i, file, file.getName().equals(selectedName), index));
        }
    }

    private void addGrid(List<View> tiles) {
        for (int start = 0; start < tiles.size(); start += PER_ROW) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int i = start; i < Math.min(tiles.size(), start + PER_ROW); i++) row.addView(tiles.get(i));
            left.addView(row);
        }
    }

    private View imageTile(String key, File file, boolean selected, final int index) {
        FrameLayout tile = tileBase(key, v -> openViewer(index));
        tile.setSelected(selected);
        ThumbView image = new ThumbView(this);
        tile.addView(image, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        loadInto(image, file, 400);
        if (selected) {
            TextView tick = text("✓", 13, 0xFFFFFFFF);
            tick.setTypeface(Typeface.DEFAULT_BOLD);
            tick.setGravity(Gravity.CENTER);
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(0xFF4DAE6D);
            tick.setBackground(dot);
            FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.TOP | Gravity.END);
            p.setMargins(0, dp(5), dp(5), 0);
            tile.addView(tick, p);
        }
        tile.setOnFocusChangeListener((v, has) -> {
            if (has) showPreview(index);
        });
        return tile;
    }

    private View actionTile(String key, String icon, String caption, View.OnClickListener click) {
        FrameLayout tile = tileBase(key, click);
        tile.setBackgroundResource(R.drawable.settings_choice_bg);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        TextView plus = text(icon, 22, 0xFF7FD69D);
        plus.setGravity(Gravity.CENTER);
        box.addView(plus);
        TextView words = text(caption, 12, 0xFFFFFFFF);
        words.setGravity(Gravity.CENTER);
        words.setPadding(dp(4), 0, dp(4), 0);
        box.addView(words);
        tile.addView(box, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        return tile;
    }

    private FrameLayout tileBase(String key, View.OnClickListener click) {
        FrameLayout tile = new FrameLayout(this);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(120), dp(68));
        p.setMargins(0, 0, dp(10), dp(10));
        tile.setLayoutParams(p);
        tile.setFocusable(true);
        tile.setClickable(true);
        tile.setTag(key);
        tile.setOnClickListener(click);
        tile.setClipToOutline(true);
        tile.setOutlineProvider(roundOutline(dp(10)));
        tile.setForeground(ring());
        return tile;
    }

    /** Green ring for the picture in use, light ring for the focused tile; nothing otherwise. */
    private StateListDrawable ring() {
        StateListDrawable list = new StateListDrawable();
        list.addState(new int[]{android.R.attr.state_focused}, stroke(0xFFB9E7C7));
        list.addState(new int[]{android.R.attr.state_selected}, stroke(0xFF4DAE6D));
        list.addState(new int[]{}, new GradientDrawable());
        return list;
    }

    private GradientDrawable stroke(int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(0x00000000);
        shape.setStroke(dp(3), color);
        shape.setCornerRadius(dp(10));
        return shape;
    }

    private static ViewOutlineProvider roundOutline(final int radius) {
        return new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        };
    }

    private void showPreview(int index) {
        if (images.isEmpty() || index < 0 || index >= images.size()) {
            previewImage.want = null;
            previewImage.setImageDrawable(null);
            previewEmpty.setVisibility(View.VISIBLE);
            previewLabel.setText("");
            return;
        }
        previewEmpty.setVisibility(View.GONE);
        loadInto(previewImage, images.get(index), 800);
        previewLabel.setText(getString(R.string.wp_preview, index + 1, images.size()));
    }

    // ---------------------------------------------------------------- big viewer

    private void openViewer(final int start) {
        if (images.isEmpty()) return;
        final int[] at = {Math.max(0, Math.min(start, images.size() - 1))};
        final Dialog dialog = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0B0E12);
        root.setPadding(dp(40), dp(24), dp(40), dp(24));
        final ThumbView big = new ThumbView(this);
        big.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(big, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        final TextView caption = text("", 16, 0xFFACB8C1);
        caption.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams capParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        capParams.topMargin = dp(10);
        capParams.bottomMargin = dp(10);
        root.addView(caption, capParams);

        final Runnable[] show = new Runnable[1];
        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        TextView previous = chip("‹", false, "v_prev", false, v -> {
            at[0] = (at[0] + images.size() - 1) % images.size();
            show[0].run();
        });
        TextView set = chip(getString(R.string.wp_set), false, "v_set", true, v -> {
            useSingle(images.get(at[0]));
            dialog.dismiss();
        });
        TextView delete = chip(getString(R.string.wp_delete), false, "v_del", true, v -> {
            File file = images.get(at[0]);
            if (file.delete()) {
                if (file.getName().equals(choices.getString(Config.WALLPAPER_CHOICE_KEY, null))) {
                    choices.edit().remove(Config.WALLPAPER_CHOICE_KEY).apply();
                }
                images = collection();
                if (images.isEmpty()) {
                    choices.edit().remove(Config.WALLPAPER_MODE_KEY).apply();
                }
                changed();
                render();
                if (images.isEmpty()) {
                    dialog.dismiss();
                    return;
                }
                at[0] = Math.min(at[0], images.size() - 1);
                show[0].run();
            }
        });
        TextView close = chip(getString(R.string.wp_close), false, "v_close", true, v -> dialog.dismiss());
        TextView next = chip("›", false, "v_next", false, v -> {
            at[0] = (at[0] + 1) % images.size();
            show[0].run();
        });
        for (TextView arrow : new TextView[]{previous, next}) {
            arrow.setMinWidth(dp(64));
            arrow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        }
        buttons.addView(previous);
        buttons.addView(set);
        buttons.addView(delete);
        buttons.addView(close);
        buttons.addView(next);
        root.addView(buttons);
        show[0] = () -> {
            loadInto(big, images.get(at[0]), 1600);
            caption.setText(getString(R.string.wp_viewer_caption, at[0] + 1, images.size()));
        };
        show[0].run();
        dialog.setContentView(root);
        dialog.show();
        set.requestFocus();
    }

    // ---------------------------------------------------------------- adding and clearing pictures

    private void pickOne() {
        String[] actions = {Intent.ACTION_OPEN_DOCUMENT, Intent.ACTION_GET_CONTENT};
        for (String action : actions) {
            try {
                startActivityForResult(new Intent(action).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),
                        REQUEST_ONE);
                return;
            } catch (ActivityNotFoundException | SecurityException ignored) {
                // try the next way of asking
            }
        }
        noPicker();
    }

    private void pickMany() {
        try {
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("image/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true), REQUEST_MANY);
        } catch (ActivityNotFoundException | SecurityException e) {
            noPicker();
        }
    }

    private void pickFolder() {
        try {
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), REQUEST_FOLDER);
        } catch (ActivityNotFoundException | SecurityException e) {
            noPicker();
        }
    }

    /** The TV may have no file picker (Google TV ships without); then say where to copy files. */
    private void noPicker() {
        File dir = wallpaperDir();
        Toast.makeText(this, getString(R.string.wallpaper_pick_missing,
                dir == null ? "Android/data/" + getPackageName() + "/files/wallpapers" : dir.getAbsolutePath()),
                Toast.LENGTH_LONG).show();
    }

    private void confirmClear() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.wp_confirm_clear)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    int removed = WallpaperImport.clearPicked(getApplicationContext());
                    images = collection();
                    if (images.isEmpty()) choices.edit().remove(Config.WALLPAPER_MODE_KEY).apply();
                    changed();
                    Toast.makeText(this, getString(R.string.pictures_cleared, removed), Toast.LENGTH_SHORT).show();
                    render();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;
        final Context app = getApplicationContext();
        final List<Uri> picked = new ArrayList<>();
        final Uri tree = requestCode == REQUEST_FOLDER ? data.getData() : null;
        if (requestCode == REQUEST_MANY) {
            if (data.getClipData() != null) {
                for (int i = 0; i < data.getClipData().getItemCount() && picked.size() < WallpaperImport.KEEP; i++) {
                    picked.add(data.getClipData().getItemAt(i).getUri());
                }
            } else if (data.getData() != null) {
                picked.add(data.getData());
            }
        } else if (requestCode == REQUEST_ONE) {
            if (data.getData() == null) return;
            picked.add(data.getData());
        } else if (tree == null) {
            return;
        }
        final boolean single = requestCode == REQUEST_ONE;
        Toast.makeText(this, R.string.wallpaper_importing, Toast.LENGTH_SHORT).show();
        // Decoding and saving photos takes a while; keep it off the UI thread.
        new Thread(() -> {
            List<Uri> uris = tree != null ? WallpaperImport.imagesInTree(app, tree) : picked;
            int added = 0;
            String lastName = null;
            for (Uri uri : uris) {
                String name = WallpaperImport.save(app, uri);
                if (name != null) {
                    added++;
                    lastName = name;
                }
            }
            final int count = added;
            final String last = lastName;
            ui.post(() -> {
                if (isDestroyed()) return;
                if (count == 0) {
                    Toast.makeText(this, single ? R.string.wallpaper_pick_failed : R.string.pictures_none,
                            Toast.LENGTH_LONG).show();
                    return;
                }
                images = collection();
                if (single) {
                    useSingle(new File(wallpaperDir(), last));
                    return;
                }
                SharedPreferences.Editor edit = choices.edit();
                if (uiMode == MODE_AUTO) {
                    edit.remove(Config.WALLPAPER_CHOICE_KEY).putString(Config.WALLPAPER_MODE_KEY, Config.WALLPAPER_SLIDESHOW)
                            .putInt(Config.WALLPAPER_INTERVAL_KEY,
                                    WallpaperRotation.clampInterval(choices.getInt(Config.WALLPAPER_INTERVAL_KEY, 0)));
                }
                edit.apply();
                changed();
                Toast.makeText(this, getString(R.string.pictures_added, count), Toast.LENGTH_SHORT).show();
                render();
            });
        }, "wallpaper-import").start();
    }

    // ---------------------------------------------------------------- picture loading

    private void loadInto(final ThumbView view, final File file, final int maxSide) {
        final String key = file.getAbsolutePath() + "@" + file.lastModified() + "@" + maxSide;
        view.want = key;
        Bitmap cached = CACHE.get(key);
        if (cached != null) {
            view.setImageBitmap(cached);
            return;
        }
        view.setImageDrawable(null);
        LOADER.execute(() -> {
            Bitmap bitmap = decode(file, maxSide);
            if (bitmap == null) return;
            CACHE.put(key, bitmap);
            ui.post(() -> {
                if (key.equals(view.want)) view.setImageBitmap(bitmap);
            });
        });
    }

    private static Bitmap decode(File file, int maxSide) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            int sample = 1;
            while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2;
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = sample;
            return BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        } catch (RuntimeException | OutOfMemoryError e) {
            return null;
        }
    }

    // ---------------------------------------------------------------- small view helpers

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private TextView text(String value, int sp, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        view.setTextColor(color);
        return view;
    }

    private TextView label(String value) {
        TextView view = text(value, 16, 0xFFACB8C1);
        view.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        ((LinearLayout.LayoutParams) view.getLayoutParams()).setMargins(dp(2), dp(20), 0, dp(8));
        return view;
    }

    private TextView hint(String value) {
        TextView view = text(value, 14, 0xFF8A97A3);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(8);
        view.setLayoutParams(p);
        return view;
    }

    private TextView chip(String value, boolean selected, String key, boolean weighted, View.OnClickListener click) {
        TextView view = text(value, 18, 0xFFFFFFFF);
        view.setGravity(Gravity.CENTER);
        view.setSingleLine(true);
        view.setPadding(dp(16), 0, dp(16), 0);
        view.setBackgroundResource(R.drawable.settings_choice_bg);
        view.setFocusable(true);
        view.setClickable(true);
        view.setSelected(selected);
        view.setTag(key);
        view.setOnClickListener(click);
        LinearLayout.LayoutParams p = weighted
                ? new LinearLayout.LayoutParams(0, dp(52), 1f)
                : new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(52));
        p.setMarginEnd(dp(10));
        view.setLayoutParams(p);
        return view;
    }
}
