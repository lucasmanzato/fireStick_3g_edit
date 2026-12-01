package app.nowplaying;

import android.accessibilityservice.AccessibilityService;
import android.content.ComponentName;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** "Tocando agora" card drawn over the Amazon home screen (the home itself can't be modified).
 *  Shown only while the Amazon home is in front AND something is playing; never focusable or
 *  touchable, so the remote keeps driving the launcher underneath. Play/pause/next: remote keys. */
public class Overlay extends AccessibilityService {

    static final String AMAZON = "com.amazon.tv.launcher";
    static final int TEXT = 0xFFF5F5F5, DIM = 0xB3FFFFFF, ACCENT = 0xFF1ED760;

    static Overlay instance;

    final Handler main = new Handler(Looper.getMainLooper());
    WindowManager wm;
    LinearLayout card;
    ImageView art;
    TextView label, title, artist;
    View progress, track;
    boolean onHome, shown;
    float dp;

    final Runnable tick = new Runnable() {
        public void run() { updateProgress(); main.postDelayed(this, 1000); }
    };

    static void refreshNow() {
        if (instance != null) instance.main.post(instance::refresh);
    }

    @Override
    protected void onServiceConnected() {
        instance = this;
        dp = getResources().getDisplayMetrics().density;
        wm = getSystemService(WindowManager.class);
        build();
        refresh();
    }

    @Override
    public void onDestroy() {
        main.removeCallbacksAndMessages(null);
        if (card != null) try { wm.removeView(card); } catch (Exception ignored) { }
        instance = null;
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        CharSequence pkg = e.getPackageName(), cls = e.getClassName();
        if (pkg == null || cls == null || !isActivity(pkg.toString(), cls.toString())) return; // keyboard, toasts, dialogs
        onHome = AMAZON.contentEquals(pkg) && cls.toString().contains("HomeActivity");
        refresh();
    }

    @Override
    public void onInterrupt() { }

    boolean isActivity(String pkg, String cls) {
        try {
            getPackageManager().getActivityInfo(new ComponentName(pkg, cls), 0);
            return true;
        } catch (PackageManager.NameNotFoundException ex) { return false; }
    }

    // ---- card ----

    void build() {
        card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(px(12), px(12), px(18), px(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xE0101216);
        bg.setCornerRadius(px(16));
        bg.setStroke(Math.max(1, px(1)), 0x24FFFFFF);
        card.setBackground(bg);
        card.setElevation(px(8));
        card.setAlpha(0f);
        card.setVisibility(View.GONE);

        art = new ImageView(this);
        art.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable artBg = new GradientDrawable();
        artBg.setColor(0xFF24272E);
        artBg.setCornerRadius(px(10));
        art.setBackground(artBg);
        art.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        art.setClipToOutline(true);
        card.addView(art, new LinearLayout.LayoutParams(px(68), px(68)));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(px(240), -2);
        colLp.leftMargin = px(14);
        card.addView(col, colLp);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        View dot = new View(this);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(ACCENT);
        dot.setBackground(d);
        head.addView(dot, new LinearLayout.LayoutParams(px(6), px(6)));
        label = text(10, ACCENT, Typeface.DEFAULT_BOLD);
        label.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(-2, -2);
        lLp.leftMargin = px(6);
        head.addView(label, lLp);
        col.addView(head);

        title = text(15, TEXT, Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(-1, -2);
        tLp.topMargin = px(3);
        col.addView(title, tLp);
        artist = text(12, DIM, Typeface.DEFAULT);
        col.addView(artist, new LinearLayout.LayoutParams(-1, -2));

        track = new FrameLayout(this);
        track.setBackground(round(0x33FFFFFF));
        progress = new View(this);
        progress.setBackground(round(TEXT));
        ((FrameLayout) track).addView(progress, new FrameLayout.LayoutParams(0, -1));
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(-1, px(3));
        pLp.topMargin = px(9);
        col.addView(track, pLp);

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(-2, -2,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.END; // over the hero banner, away from the menu and app row
        lp.x = px(48);
        lp.y = px(36);
        wm.addView(card, lp);
    }

    void refresh() {
        if (card == null) return;
        MediaController c = Listener.playing;
        boolean show = onHome && c != null;
        if (show) bind(c);
        if (show == shown) return;
        shown = show;
        card.animate().cancel();
        if (show) {
            card.setVisibility(View.VISIBLE);
            card.setTranslationY(-px(8));
            card.animate().alpha(1f).translationY(0).setDuration(250).start();
            main.removeCallbacks(tick);
            main.post(tick);
        } else {
            main.removeCallbacks(tick);
            card.animate().alpha(0f).setDuration(200).withEndAction(() -> { if (!shown) card.setVisibility(View.GONE); }).start();
        }
    }

    void bind(MediaController c) {
        MediaMetadata m = c.getMetadata();
        if (m == null) return;
        title.setText(first(m.getString(MediaMetadata.METADATA_KEY_TITLE), m.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)));
        artist.setText(first(m.getString(MediaMetadata.METADATA_KEY_ARTIST), m.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE),
                m.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST), m.getString(MediaMetadata.METADATA_KEY_ALBUM)));
        Bitmap b = m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        if (b == null) b = m.getBitmap(MediaMetadata.METADATA_KEY_ART);
        if (b == null) b = m.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
        if (b != null) art.setImageBitmap(b);
        else try { art.setImageDrawable(getPackageManager().getApplicationIcon(c.getPackageName())); } catch (Exception ex) { art.setImageDrawable(null); }
        String app = c.getPackageName();
        try { app = getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(app, 0)).toString(); } catch (Exception ignored) { }
        label.setText(("Tocando agora · " + app).toUpperCase());
        updateProgress();
    }

    void updateProgress() {
        MediaController c = Listener.playing;
        if (c == null || c.getMetadata() == null || c.getPlaybackState() == null) return;
        long dur = c.getMetadata().getLong(MediaMetadata.METADATA_KEY_DURATION);
        PlaybackState s = c.getPlaybackState();
        long pos = s.getPosition();
        if (s.getState() == PlaybackState.STATE_PLAYING && s.getLastPositionUpdateTime() > 0)
            pos += (long) ((SystemClock.elapsedRealtime() - s.getLastPositionUpdateTime()) * s.getPlaybackSpeed());
        track.setVisibility(dur > 0 ? View.VISIBLE : View.GONE);
        if (dur <= 0 || track.getWidth() == 0) return;
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) progress.getLayoutParams();
        lp.width = (int) (track.getWidth() * Math.max(0, Math.min(1, pos / (double) dur)));
        progress.setLayoutParams(lp);
    }

    static String first(String... s) {
        for (String x : s) if (!TextUtils.isEmpty(x)) return x;
        return "";
    }

    TextView text(float sp, int color, Typeface tf) {
        TextView t = new TextView(this);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(tf);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setIncludeFontPadding(false);
        return t;
    }

    GradientDrawable round(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(px(100));
        return g;
    }

    int px(float v) { return Math.round(v * dp); }
}
