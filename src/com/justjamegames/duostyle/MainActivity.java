package com.justjamegames.duostyle;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Retro Lens: switches RetroArch's per-system shader presets.
 * Classic and Crisp come from the SD card's _styles folders; the other styles are
 * written by the app itself. Custom mixes a style per system.
 */
public class MainActivity extends Activity {

    // ---- styles -------------------------------------------------------------------------
    static final String[] STYLES = {"Classic", "Composite", "S-Video", "SCART RGB", "Portable TV", "Crisp", "PVM", "Scanlines", "Pixels", "Smooth", "LCD", "Mega Bezel", "Royale", "Lottes"};
    static final String[] BLURB = {
        "Childhood TV through the aerial lead (RF)",
        "TV on the yellow plug: soft colour bleed",
        "Cleaner edges, slightly soft colour",
        "Sharp, vivid UK SCART on a curved CRT",
        "Small curvy bedroom telly, a bit noisy",
        "Best RGB CRT, sharp and clean",
        "Pro broadcast monitor, tight scanlines",
        "Light scanlines, no curve or glow",
        "Sharp square pixels, no effects",
        "Smoothed edges, modern painted look",
        "Handheld LCD grid (GB, GBA, GG)",
        "Community: TV with a bezel",
        "Community: detailed CRT",
        "Community: bright, simple CRT"};
    // 0 = low, 1 = mid, 2 = high: the weakest tier that should run the style at full speed
    static final int[] NEEDS = {0, 0, 0, 0, 0, 1, 1, 0, 0, 1, 0, 2, 2, 1};
    static final String[] GENERATED = {"Composite", "S-Video", "SCART RGB", "Portable TV", "PVM", "Scanlines", "Pixels", "Smooth", "LCD", "Mega Bezel", "Royale", "Lottes"};
    static final String[] TIER_NAME = {"entry-level", "mid-range", "high-end"};

    // ---- systems: label, kind (crt / 3d / hand), preset files (core/file) ---------------
    static final String[][] SYS = {
        {"NES", "crt", "Mesen/Mesen"},
        {"SNES", "crt", "Snes9x/Snes9x", "Snes9x/snes", "Snes9x/Top Games",
                        "Snes9x 2010/Snes9x 2010", "Snes9x 2010/snes", "Snes9x 2010/Top Games"},
        {"Mega Drive / Mega CD", "crt", "Genesis Plus GX/Genesis Plus GX"},
        {"Master System", "crt", "Genesis Plus GX/mastersystem"},
        {"Game Gear", "hand", "Genesis Plus GX/gamegear"},
        {"N64", "3d", "Mupen64Plus-Next/Mupen64Plus-Next"},
        {"Saturn", "3d", "Beetle Saturn/Beetle Saturn"},
        {"Dreamcast", "3d", "Flycast/Flycast", "Flycast/dreamcast"},
        {"Arcade", "crt", "FinalBurn Neo/FinalBurn Neo", "FinalBurn Neo/arcade", "MAME 2003-Plus/MAME 2003-Plus"},
        {"Game Boy", "hand", "Gambatte/gb", "Gambatte/Top Games", "Gambatte/zzz_Top Games"},
        {"Game Boy Color", "hand", "Gambatte/Gambatte", "Gambatte/gbc"},
        {"Game Boy Advance", "hand", "mGBA/mGBA"}};

    static final String SHARP = "pixel-art-scaling/sharp-bilinear-simple.slangp";
    /** Crisp: crt-guest-advanced tuned like a sharp consumer RGB set (same values as the original hand-made Crisp). */
    static final String CRISP_PARAMS =
        "shadowMask = \"6.000000\"\nmaskstr = \"0.500000\"\nslotmask = \"0.000000\"\nslotmask1 = \"0.000000\"\n" +
        "warpX = \"0.000000\"\nwarpY = \"0.000000\"\ncsize = \"0.000000\"\nh_sharp = \"6.500000\"\n" +
        "s_sharp = \"1.000000\"\nglow = \"0.050000\"\nbrightboost = \"1.500000\"\nbrightboost1 = \"1.350000\"\n";
    static final String PVM_PARAMS =
        "shadowMask = \"6.000000\"\nmaskstr = \"0.500000\"\nslotmask = \"0.000000\"\nslotmask1 = \"0.000000\"\n" +
        "warpX = \"0.000000\"\nwarpY = \"0.000000\"\ncsize = \"0.000000\"\nh_sharp = \"8.000000\"\n" +
        "s_sharp = \"1.500000\"\nglow = \"0.000000\"\nbloom = \"0.000000\"\ngsl = \"1.000000\"\n" +
        "beam_min = \"1.600000\"\nbeam_max = \"1.000000\"\n" +
        // a real PVM-20M2: bright, saturated, and the lines get fatter where the picture is bright
        "brightboost = \"2.000000\"\nbrightboost1 = \"1.550000\"\nbeam_size = \"0.750000\"\ngamma_c = \"1.100000\"\n";
    /** Lottes as an arcade monitor (e.g. a Nanao MS9): bright, sharp pixels, strong lines, a slot mask. */
    static final String LOTTES_PARAMS =
        "hardScan = \"-10.000000\"\nhardPix = \"-4.000000\"\nshadowMask = \"1.000000\"\nmaskDark = \"0.450000\"\n" +
        "maskLight = \"1.500000\"\nbrightBoost = \"1.350000\"\nbloomAmount = \"0.120000\"\n";

    static final String KOKO = "bezel/koko-aio/Presets-ng/Monitor-Balanced.slangp";
    static final String TV_BASE =
        "ASPECT_X = \"0.000000\"\nASPECT_Y = \"3.000000\"\nDO_AMBILIGHT = \"1.000000\"\nAMBI_FALLOFF = \"0.100000\"\n" +
        "AMBI_GAMMA = \"6.000000\"\nAMBI_POWER = \"1.000000\"\nAMBI_INT_OFFSET = \"0.320000\"\nDO_CURVATURE = \"1.000000\"\n" +
        "DO_VIGNETTE = \"1.000000\"\nIN_GLOW_POWER = \"1.750000\"\n";
    /** koko-aio settings for each Classic-family TV look (Classic itself lives on the SD card). */
    static String tvParams(String style) {
        switch (style) {
            case "Classic": return TV_BASE + "GEOM_WARP_X = \"0.600000\"\nGEOM_WARP_Y = \"0.700000\"\n"
                + ""
                + "DO_SHIFT_RGB = \"1.000000\"\nDO_RF_NOISE = \"1.000000\"\nRF_NOISE_STRENGTH = \"0.040000\"\nRF_NOISE_SPARK = \"0.020000\"\nDO_PIXELGRID_H = \"1.100000\"\n";
            case "Composite": return TV_BASE + "GEOM_WARP_X = \"0.600000\"\nGEOM_WARP_Y = \"0.700000\"\n"
                + ""
                + "DO_SHIFT_RGB = \"1.000000\"\nDO_RF_NOISE = \"0.000000\"\nDO_PIXELGRID_H = \"1.050000\"\n";
            case "S-Video": return TV_BASE + "GEOM_WARP_X = \"0.600000\"\nGEOM_WARP_Y = \"0.700000\"\n"
                + "DO_SHIFT_RGB = \"0.000000\"\nDO_RF_NOISE = \"0.000000\"\nDO_PIXELGRID_H = \"1.050000\"\n";
            case "SCART RGB": return TV_BASE + "GEOM_WARP_X = \"0.500000\"\nGEOM_WARP_Y = \"0.600000\"\n"
                + "DO_SHIFT_RGB = \"0.000000\"\nDO_RF_NOISE = \"0.000000\"\n"
                + "DO_PIXELGRID_H = \"1.100000\"\n";
            default: /* Portable TV */ return TV_BASE.replace("DO_AMBILIGHT = \"1.000000\"", "DO_AMBILIGHT = \"0.000000\"")
                + "GEOM_WARP_X = \"1.200000\"\nGEOM_WARP_Y = \"1.400000\"\n"
                + ""
                + "DO_SHIFT_RGB = \"1.000000\"\nDO_RF_NOISE = \"1.000000\"\nRF_NOISE_STRENGTH = \"0.060000\"\nRF_NOISE_SPARK = \"0.030000\"\nDO_PIXELGRID_H = \"0.700000\"\n"
                + "PIXELGRID_DO_SHADOWMASK = \"1.000000\"\nPIXELGRID_MUL_X = \"2.000000\"\nPIXELGRID_Y_MASK = \"0.700000\"\n";
        }
    }
    /** TV signal: PAL (UK / Europe) or NTSC (USA / Japan). How it shows depends on how the TV was plugged in:
     *  RF / Composite / Portable TV carry colour and brightness on one wire, so colour smears (PAL) or smears
     *  and makes rainbow fringes and dot crawl (NTSC); S-Video keeps them apart, so only a little smear;
     *  SCART RGB is not encoded at all, so it looks the same either way. */
    static volatile String signalPref = "pal";
    static String signalName(String sig) { return sig.equals("ntsc") ? "NTSC (USA / Japan)" : sig.equals("off") ? "Off (clean)" : "PAL (UK / Europe)"; }
    static String nextSignal(String sig) { return sig.equals("pal") ? "ntsc" : sig.equals("ntsc") ? "off" : "pal"; }
    /** How sharp each TV is side to side (koko-aio "Sharp X": 7 = untouched, lower = softer, negative = sharpened).
     *  A poorer connection only smears sideways, so the scanlines stay crisp top to bottom on all of them.
     *  Real sets get clearly sharper from RF to composite to S-Video to RGB. */
    static String sharpness(String style, boolean signalOn) {
        String x, y;
        if (style.equals("SCART RGB") || !signalOn) { x = "-0.600000"; y = "7.000000"; }   // RGB: pin sharp (also "signal off")
        else switch (style) {
            case "S-Video":     x = "3.500000"; y = "7.000000"; break;   // nearly RGB, a touch soft
            case "Composite":   x = "1.900000"; y = "5.000000"; break;
            case "Portable TV": x = "1.200000"; y = "3.000000"; break;   // tiny, low-res tube
            default:            x = "0.900000"; y = "4.500000"; break;   // RF (Classic): the softest
        }
        return "DO_IN_GLOW = \"1.000000\"\nIN_GLOW_W = \"" + x + "\"\nIN_GLOW_H = \"" + y + "\"\n";
    }
    static String signalParams(String style, String system) {
        if (signalPref.equals("off")) // no signal effects: the TV itself, fed a clean picture
            return "DO_CVBS_BLEED = \"0.000000\"\nDO_NTSC_ARTIFACTS = \"0.000000\"\nDOT_C = \"0.000000\"\n" + sharpness(style, false);
        if (style.equals("SCART RGB")) return "DO_CVBS_BLEED = \"0.000000\"\nDO_NTSC_ARTIFACTS = \"0.000000\"\nDOT_C = \"0.000000\"\n" + sharpness(style, true);
        boolean ntsc = signalPref.equals("ntsc"), sv = style.equals("S-Video");
        // lower bandwidth = more colour smear; RF and the small portable set are the fuzziest
        String band = style.equals("Classic") ? "0.220000" : style.equals("Portable TV") ? "0.250000" : sv ? "1.200000" : "0.400000";
        String p = "DO_CVBS_BLEED = \"1.000000\"\nCVBS_BLEED_PAL = \"" + (ntsc ? "0.000000" : "1.000000") + "\"\n"
            + "CVBS_BLEED_ADJUST = \"" + band + "\"\nCVBS_BLEED_SAMPLES = \"6.000000\"\nCVBS_BLEED_COARSE = \"0.500000\"\n"
            + sharpness(style, true);
        if (ntsc && !sv) {
            String mix = style.equals("Classic") ? "0.800000" : style.equals("Portable TV") ? "0.900000" : "0.600000";
            // straight rainbows on Mega Drive-style output, slanted on the NES
            String phase = system.equals("NES") ? "1.000000" : "0.000000";
            p += "DO_NTSC_ARTIFACTS = \"1.000000\"\nNTSC_MIX = \"" + mix + "\"\nNTSC_PHASE_SHIFT = \"" + phase + "\"\nDOT_C = \"1.000000\"\n";
        } else p += "DO_NTSC_ARTIFACTS = \"0.000000\"\nDOT_C = \"0.000000\"\n";
        return p;
    }

    /** The five Classic TV looks: full koko-aio version, or a light version for slower devices. */
    static boolean isTvLook(String style) { return style.equals("Classic") || isTv(style); }
    static String lightFor(String style) {
        switch (style) {
            case "S-Video":   return "crt/zfast-crt-geo-svideo.slangp";
            case "SCART RGB": return "crt/zfast-crt-geo.slangp";
            default:          return "crt/zfast-crt-composite.slangp"; // RF, Composite, Portable TV
        }
    }
    static final String LIGHT = " (light)";

    static boolean isTv(String style) {
        return style.equals("Composite") || style.equals("S-Video") || style.equals("SCART RGB") || style.equals("Portable TV");
    }

    /** Shader (and extra parameters) a generated style uses for one kind of system. */
    static String[] shaderFor(String style, String kind, boolean duo) {
        boolean hand = kind.equals("hand"), d3 = kind.equals("3d");
        if (isTv(style)) return hand ? new String[]{SHARP, ""} : new String[]{KOKO, tvParams(style)};
        switch (style) {
            case "PVM":       return hand ? new String[]{SHARP, ""} : new String[]{"crt/crt-guest-advanced.slangp", PVM_PARAMS};
            case "Crisp":     return hand ? new String[]{SHARP, ""} : new String[]{"crt/crt-guest-advanced.slangp", CRISP_PARAMS};
            case "Scanlines": return hand ? new String[]{SHARP, ""} : new String[]{"scanlines/scanline.slangp", ""};
            case "Smooth":    return d3 ? new String[]{SHARP, ""} : new String[]{"edge-smoothing/xbrz/xbrz-freescale.slangp", ""};
            case "LCD":       return hand ? new String[]{"handheld/lcd-grid-v2.slangp", ""} : new String[]{SHARP, ""};
            case "Mega Bezel":
                String preset = mbzPreset(qualityPref);
                return hand ? new String[]{SHARP, ""} : new String[]{"bezel/Mega_Bezel/Presets/" + preset, ""};
            case "Royale":    return hand ? new String[]{SHARP, ""} : new String[]{"crt/crt-royale.slangp", ""};
            case "Lottes":    return hand ? new String[]{SHARP, ""} : new String[]{"crt/crt-lottes.slangp", LOTTES_PARAMS};
            default:          return new String[]{SHARP, ""}; // Pixels
        }
    }

    /** Closest OpenGL (GLSL) shader for a style, for when RetroArch's video driver is plain "gl". */
    static String glFor(String style, String kind) {
        boolean hand = kind.equals("hand"), d3 = kind.equals("3d");
        String sharp = "interpolation/sharp-bilinear-simple.glslp", lcd = "handheld/lcd-grid-v2.glslp";
        if (isTv(style)) return hand ? lcd : "crt/crt-geom.glslp";
        switch (style) {
            case "Classic":   return hand ? lcd : "crt/crt-geom.glslp";
            case "Crisp":     return hand ? sharp : "crt/crt-aperture.glslp";
            case "PVM":       return hand ? sharp : "crt/crt-hyllian.glslp";
            case "Scanlines": return hand ? sharp : "scanlines/scanline.glslp";
            case "Smooth":    return d3 ? sharp : "xbrz/xbrz-freescale.glslp";
            case "LCD":       return hand ? lcd : sharp;
            case "Mega Bezel": return hand ? sharp : "crt/crt-geom.glslp";
            case "Royale":    return hand ? sharp : "crt/crt-royale.glslp";
            case "Lottes":    return hand ? sharp : "crt/crt-lottes-fast.glslp";
            default:          return sharp;
        }
    }

    private TextView status, device, previewLabel;
    private ImageView preview;
    private android.view.TextureView clip;
    private android.view.Surface clipSurface;
    private android.media.MediaPlayer player;
    private String previewStyle;
    private String tapped;          // last style tapped once by touch
    private boolean byKey;          // the current click came from the controller
    private Button allow, custom, showAll;
    private final List<Button> groupButtons = new ArrayList<>();
    private boolean showEverything = false, onMain = true;
    /** File writing runs here, one job at a time, so the screen never freezes on a slow SD card. */
    private static final java.util.concurrent.ExecutorService WORK = java.util.concurrent.Executors.newSingleThreadExecutor();
    private static volatile String generatedFor = null;
    private void say(String text) { runOnUiThread(() -> { if (status != null) status.setText(text); }); }
    private int tier;
    private boolean duo;
    private File cfg;

    /** The main screen's groups: name, one-line description, then the styles inside it. */
    static final String[][] GROUPS = {
        {"Classic TV", "The family telly: pick how it was plugged in", "Classic", "Composite", "S-Video", "SCART RGB", "Portable TV"},
        {"CRT monitors", "Sharp, high-end CRT screens", "Crisp", "PVM", "Royale", "Lottes", "Mega Bezel"},
        {"Clean and handheld", "Modern, no-TV looks and real handheld screens", "Pixels", "Smooth", "Scanlines", "LCD"}};
    static final String[] SHORT = {"Aerial lead", "Yellow plug", "Cleaner colour", "Sharp, vivid", "Small set",
        "Best RGB", "Broadcast", "Detailed", "Bright", "Framed TV",
        "Square pixels", "Smoothed", "Light lines", "Handheld"};
    static String shortFor(String style) {
        String[] order = {"Classic", "Composite", "S-Video", "SCART RGB", "Portable TV", "Crisp", "PVM", "Royale", "Lottes", "Mega Bezel", "Pixels", "Smooth", "Scanlines", "LCD"};
        for (int i = 0; i < order.length; i++) if (order[i].equals(style)) return SHORT[i];
        return "";
    }
    static int styleIndex(String style) { for (int i = 0; i < STYLES.length; i++) if (STYLES[i].equals(style)) return i; return -1; }

    /** Picture quality for the TV looks: auto (by device), full or light. */
    private String quality() { return getSharedPreferences("lens", MODE_PRIVATE).getString("quality", "auto"); }
    private boolean useLight() { String q = quality(); return q.equals("light") || (q.equals("auto") && tier < 2); }
    private String folderFor(String style) { return isTvLook(style) && useLight() ? style + LIGHT : style; }
    // Game Boy screen picker: label, gambatte_gb_colorization, gambatte_gb_internal_palette
    static final String[][] GB_SCREENS = {
        {"Original green (DMG)", "internal", "GB - DMG"},
        {"Game Boy Pocket", "internal", "GB - Pocket"},
        {"Game Boy Light", "internal", "GB - Light"},
        {"Game Boy Color", "auto", "GB - DMG"}};
    private int gbScreen() {
        int i = getSharedPreferences("lens", MODE_PRIVATE).getInt("gbscreen", 0);
        return i >= 0 && i < GB_SCREENS.length ? i : 0;
    }
    private String gbScreenLabel() { return "Game Boy screen:\n" + GB_SCREENS[gbScreen()][0]; }

    private String qualityLabel() {
        String q = quality();
        String now = useLight() ? "quick" : "full";
        return "Picture quality: " + qualityName(q) + "\nMega Bezel " + mbzName(q) + " · TV " + now;
    }

    /** Full screen: hide the status bar and navigation bar (swipe from an edge to see them briefly). */
    private void goFullScreen() {
        View decor = getWindow().getDecorView(); // make sure the window exists first
        getWindow().setDecorFitsSystemWindows(false);
        android.view.WindowInsetsController c = decor.getWindowInsetsController();
        if (c != null) {
            c.hide(android.view.WindowInsets.Type.systemBars());
            c.setSystemBarsBehavior(android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        }
    }
    @Override public void onWindowFocusChanged(boolean hasFocus) { super.onWindowFocusChanged(hasFocus); if (hasFocus) goFullScreen(); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        goFullScreen();
        tier = detectTier();
        qualityPref = quality();
        signalPref = getSharedPreferences("lens", MODE_PRIVATE).getString("signal", "pal");
        duo = Build.MODEL != null && Build.MODEL.toLowerCase(Locale.ROOT).contains("duo");
        // first run on a new device: a welcome that explains the app and the one permission it needs
        if (!Environment.isExternalStorageManager() && !getSharedPreferences("lens", MODE_PRIVATE).getBoolean("welcomed", false)) showWelcome();
        else showMain();
    }

    /** A quick side-to-side shake to draw the eye to a button. */
    private void nudge(View v) {
        android.animation.ObjectAnimator a = android.animation.ObjectAnimator.ofFloat(v, "translationX", 0, -14, 14, -10, 10, -5, 5, 0);
        a.setDuration(600); a.start();
    }
    private View nudgeTarget;
    private final android.os.Handler ui = new android.os.Handler(android.os.Looper.getMainLooper());
    /** Shakes the button every few seconds until file access is allowed or the screen changes. */
    private void keepNudging(View v) {
        nudgeTarget = v;
        ui.postDelayed(new Runnable() { @Override public void run() {
            if (nudgeTarget != v || !v.isAttachedToWindow() || v.getVisibility() != View.VISIBLE || Environment.isExternalStorageManager()) return;
            nudge(v); ui.postDelayed(this, 3500);
        }}, 1200);
    }

    private boolean onWelcome;
    private long lastBack;
    private void showWelcome() {
        onMain = false; onWelcome = true;
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER); row.setBackgroundColor(Color.rgb(18, 18, 22)); row.setPadding(80, 40, 80, 40);
        android.widget.ImageView logo = new android.widget.ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        LinearLayout left = new LinearLayout(this); left.setOrientation(LinearLayout.VERTICAL); left.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT); ll.rightMargin = 80;
        left.setLayoutParams(ll);
        logo.setLayoutParams(new LinearLayout.LayoutParams(300, 300)); left.addView(logo);
        Button kofi = button("Support Retro Lens", 360, 90, 15);
        kofi.setOnClickListener(v -> { try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(KOFI))); } catch (Exception e) { } });
        left.addView(kofi);
        row.addView(left);
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutParams(new LinearLayout.LayoutParams(1100, LinearLayout.LayoutParams.WRAP_CONTENT));
        TextView title = text("Welcome to Retro Lens", 32, Color.WHITE); title.setGravity(Gravity.START);
        col.addView(title);
        TextView what = text("Old games were drawn for old screens, and on a modern display they look too sharp and flat. "
            + "Retro Lens brings back the picture you remember, the way they were meant to be seen.\n\n"
            + "Give your RetroArch games the look of the screens they were made for: "
            + "a fuzzy RF telly, a crisp SCART set, a pro broadcast monitor and more. "
            + "Pick a look and every game uses it the next time it starts.", 18, Color.rgb(220, 220, 225));
        what.setGravity(Gravity.START); what.setPadding(0, 24, 0, 0); col.addView(what);
        TextView why = text("To switch looks, Retro Lens swaps RetroArch's shader files on your storage, "
            + "so Android will ask you to allow file access once. It only changes RetroArch's shaders and the Game Boy screen colours, nothing else.", 16, Color.GRAY);
        why.setGravity(Gravity.START); why.setPadding(0, 20, 0, 24); col.addView(why);
        LinearLayout btns = new LinearLayout(this);
        Button ok = button("Allow file access", 440, 110, 18);
        Button later = button("Look around first", 440, 110, 18);
        ok.setOnClickListener(v -> {
            getSharedPreferences("lens", MODE_PRIVATE).edit().putBoolean("welcomed", true).apply();
            showMain();
            startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + getPackageName())));
        });
        later.setOnClickListener(v -> {
            getSharedPreferences("lens", MODE_PRIVATE).edit().putBoolean("welcomed", true).apply();
            showMain();
        });
        btns.addView(ok); btns.addView(later); col.addView(btns);
        row.addView(col);
        // controller guide in the bottom-left corner, like the main screen
        LinearLayout page = new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Color.rgb(18, 18, 22)); page.setPadding(40, 0, 40, 24);
        row.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        page.addView(row);
        TextView legend = text("D-pad  Move     A  Select\nTouch: tap a button", 14, Color.GRAY);
        legend.setGravity(Gravity.START);
        page.addView(legend);
        setContentView(page);
        ok.setTextColor(Color.rgb(255, 180, 90));
        // the D-pad moves between the three buttons and A presses the highlighted one; B does nothing here
        ok.requestFocus(); ok.post(ok::requestFocus);
        keepNudging(ok);
    }

    // ---- main screen: one style browser (category tabs, style list, big preview) ------------
    static final String[] TAB_NAME = {"Classic TV", "CRT monitors", "Clean & handheld"};
    private int tab = 0;
    private boolean firstTab;
    private String focused, active = "";
    private LinearLayout styleList;
    private final List<Button> tabButtons = new ArrayList<>();
    private TextView activeLabel, variantLabel;
    private static final java.util.concurrent.ExecutorService PREV = java.util.concurrent.Executors.newSingleThreadExecutor();

    private void showMain() {
        onWelcome = false;
        onMain = true;
        android.content.SharedPreferences sp = getSharedPreferences("lens", MODE_PRIVATE);
        tab = Math.max(0, Math.min(GROUPS.length - 1, sp.getInt("tab", -1)));
        firstTab = !sp.contains("tab");
        focused = sp.getString("focus", null);
        LinearLayout root = column();
        root.setPadding(40, 24, 40, 10);

        LinearLayout top = new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout brand = new LinearLayout(this); brand.setGravity(Gravity.CENTER_VERTICAL);
        brand.setLayoutParams(new LinearLayout.LayoutParams(380, LinearLayout.LayoutParams.WRAP_CONTENT)); brand.setTranslationY(48);
        android.widget.ImageView logo = new android.widget.ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(64, 64); lp.rightMargin = 14;
        logo.setLayoutParams(lp); brand.addView(logo);
        TextView title = text("Retro Lens", 26, Color.WHITE); title.setGravity(Gravity.START);
        brand.addView(title);
        top.addView(brand); top.setClipChildren(false); root.setClipChildren(false);
        LinearLayout tabs = new LinearLayout(this); tabs.setGravity(Gravity.CENTER);
        tabs.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        tabButtons.clear();
        for (int g = 0; g < GROUPS.length; g++) {
            final int gi = g;
            Button t = button(TAB_NAME[g], 340, 96, 15);
            t.setOnClickListener(v -> selectTab(gi, true));
            tabs.addView(t); tabButtons.add(t);
        }
        top.addView(tabs);
        activeLabel = text("", 17, Color.rgb(140, 220, 140)); activeLabel.setGravity(Gravity.END);
        activeLabel.setLayoutParams(new LinearLayout.LayoutParams(360, LinearLayout.LayoutParams.WRAP_CONTENT));
        top.addView(activeLabel);
        root.addView(top);

        status = text("", 14, Color.LTGRAY); status.setPadding(0, 2, 0, 6);
        { LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
          sl.leftMargin = 400; status.setLayoutParams(sl); } // keeps messages clear of the logo and name
        root.addView(status);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.HORIZONTAL); body.setGravity(Gravity.TOP);
        styleList = new LinearLayout(this);
        styleList.setOrientation(LinearLayout.VERTICAL);
        styleList.setLayoutParams(new LinearLayout.LayoutParams(640, LinearLayout.LayoutParams.WRAP_CONTENT));
        body.addView(styleList);
        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL); right.setGravity(Gravity.CENTER_HORIZONTAL);
        right.setPadding(30, 0, 0, 0);
        // the still picture sits underneath; a short silent gameplay loop plays on top once it is ready
        android.widget.FrameLayout stage = new android.widget.FrameLayout(this);
        stage.setLayoutParams(new LinearLayout.LayoutParams(1160, 652));
        stage.setBackgroundColor(Color.BLACK);
        preview = new ImageView(this);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setOnClickListener(v -> zoom());
        stage.addView(preview, new android.widget.FrameLayout.LayoutParams(-1, -1));
        clip = new android.view.TextureView(this);
        clip.setAlpha(0f);
        clip.setOnClickListener(v -> zoom());
        clip.setSurfaceTextureListener(new android.view.TextureView.SurfaceTextureListener() {
            public void onSurfaceTextureAvailable(android.graphics.SurfaceTexture t, int w, int h) { clipSurface = new android.view.Surface(t); playClip(previewStyle); }
            public void onSurfaceTextureSizeChanged(android.graphics.SurfaceTexture t, int w, int h) {}
            public boolean onSurfaceTextureDestroyed(android.graphics.SurfaceTexture t) { stopClip(); if (clipSurface != null) clipSurface.release(); clipSurface = null; return true; }
            public void onSurfaceTextureUpdated(android.graphics.SurfaceTexture t) {}
        });
        stage.addView(clip, new android.widget.FrameLayout.LayoutParams(-1, -1));
        right.addView(stage);
        variantLabel = text("", 16, Color.WHITE); variantLabel.setPadding(0, 4, 0, 0); right.addView(variantLabel);
        previewLabel = text("", 14, Color.GRAY); right.addView(previewLabel);
        body.addView(right);
        root.addView(body);

        LinearLayout bottom = new LinearLayout(this); bottom.setGravity(Gravity.CENTER_VERTICAL); bottom.setPadding(0, 4, 0, 0);
        TextView legend = text("A  Apply     B  Back     X  Zoom     L1 / R1  Category\nTouch: tap a style to preview it, tap it again to use it", 14, Color.GRAY);
        legend.setGravity(Gravity.START);
        legend.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        bottom.addView(legend);
        allow = button("Allow file access", 380, 96, 16);
        allow.setOnClickListener(v -> startActivity(new Intent(
            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + getPackageName()))));
        custom = button("Custom", 300, 96, 16);
        custom.setOnClickListener(v -> showCustom());
        Button settings = button("Settings", 300, 96, 16);
        settings.setOnClickListener(v -> showSettings());
        bottom.addView(allow); bottom.addView(custom); bottom.addView(settings);
        root.addView(bottom);
        setContentView(root);
        refresh();
    }

    /** Switches category; keeps the preview showing while you move between styles. */
    private void selectTab(int g, boolean focusList) { tapped = null;
        tab = (g + GROUPS.length) % GROUPS.length;
        getSharedPreferences("lens", MODE_PRIVATE).edit().putInt("tab", tab).apply();
        for (int i = 0; i < tabButtons.size(); i++) {
            Button t = tabButtons.get(i);
            t.setTextColor(i == tab ? Color.WHITE : Color.GRAY);
            t.setAlpha(i == tab ? 1f : 0.6f);
        }
        styleList.removeAllViews();
        String[] gr = GROUPS[tab];
        Button pick = null, first = null;
        // before file access is allowed the styles can still be browsed and previewed (previews ship in the app)
        final boolean access = Environment.isExternalStorageManager();
        for (int i = 2; i < gr.length; i++) {
            final String s = gr[i];
            int idx = styleIndex(s);
            boolean present = !access || shaderPresent(s);
            boolean has = !access || (cfg != null && new File(cfg, "_styles/" + folderFor(s)).isDirectory() && present);
            boolean fits = showEverything || NEEDS[idx] <= tier;
            String name = s.equals("Classic") ? "RF" : s;
            String tag = !present ? "get in Library" : !fits ? "too heavy here" : shortFor(s);
            Button bt = button((s.equals(active) ? "\u2713  " : "     ") + name + "  \u00b7  " + tag, 620, 96, 15);
            bt.setGravity(Gravity.CENTER_VERTICAL | Gravity.START); bt.setPadding(30, 0, 20, 0);
            bt.setAlpha(has && fits ? 1f : 0.45f);
            bt.setTag(s);
            // touch: the first tap only previews, tapping the same style again applies it.
            // (with the controller, moving already previews, so A applies straight away)
            bt.setOnClickListener(v -> {
                // a touch applies only a style the user already tapped once (not one that is merely highlighted)
                if (!byKey && !s.equals(tapped)) {
                    tapped = s; focused = s; showPreview(s);
                    status.setText("Tap " + name + " again to use it.");
                    return;
                }
                if (!access) { status.setText("To use " + name + ", tap \"Allow file access\" first."); if (allow != null) nudge(allow); return; }
                if (!present) { showLibrary(); return; }
                if (!has) { status.setText(name + " isn't set up yet. Give it a moment and try again."); return; }
                if (!fits) { status.setText(name + " can't run at full speed on this device. Turn on \"Show all styles\" in Settings to use it anyway."); return; }
                apply(s);
            });
            bt.setOnFocusChangeListener((v, hasF) -> {
                if (!hasF) return;
                focused = s;
                getSharedPreferences("lens", MODE_PRIVATE).edit().putString("focus", s).apply();
                showPreview(s);
            });
            styleList.addView(bt);
            if (first == null) first = bt;
            if (s.equals(focused) || (pick == null && s.equals(active))) pick = bt;
        }
        if (GROUPS[tab][2].equals("Classic")) {
            // PAL / NTSC only changes how these TV styles look, so the switch lives with them
            Button sig = button(signalLine(), 620, 96, 15);
            sig.setGravity(Gravity.CENTER_VERTICAL | Gravity.START); sig.setPadding(30, 0, 20, 0);
            sig.setTextColor(Color.rgb(150, 200, 255));
            sig.setOnClickListener(v -> {
                setSignal(nextSignal(signalPref));
                sig.setText(signalLine());
                if (previewStyle != null) showPreview(previewStyle); // the preview switches to that signal's recording
            });
            styleList.addView(sig);
        }
        Button f = pick != null ? pick : first;
        if (f != null) {
            if (focusList) { Button ff = f; ff.post(ff::requestFocus); }
            showPreview((String) f.getTag());
        }
    }

    /** Updates the check marks after a style really has been applied. */
    private void markActive(String style) {
        active = style;
        activeLabel.setText("Active: " + (style.equals("Classic") ? "RF" : style));
        for (int i = 0; i < styleList.getChildCount(); i++) {
            View v = styleList.getChildAt(i);
            if (!(v instanceof Button) || !(v.getTag() instanceof String)) continue;
            Button bt = (Button) v; String s = (String) v.getTag();
            String txt = bt.getText().toString().replaceFirst("^(\u2713  |     )", "");
            bt.setText((s.equals(style) ? "\u2713  " : "     ") + txt);
        }
    }

    /** The exact version a style will use on this device, shown under the preview. */
    private String variantFor(String style) {
        String name = style.equals("Classic") ? "RF" : style;
        String q = quality(), dev = Build.MODEL == null ? "this device" : "this " + Build.MODEL.replace("Retroid Pocket ", "");
        if (style.equals("Mega Bezel")) return name + "  \u00b7  " + mbzName(q) + "  \u00b7  " + qualityName(q) + " on " + dev;
        if (isTvLook(style)) return name + "  \u00b7  " + (useLight() ? "quick version" : "full version")
            + (style.equals("SCART RGB") || useLight() ? "" : "  \u00b7  " + (signalPref.equals("ntsc") ? "NTSC" : signalPref.equals("off") ? "signal off" : "PAL")) + "  \u00b7  " + qualityName(q) + " on " + dev;
        return name;
    }

    @Override public boolean dispatchTouchEvent(android.view.MotionEvent e) { byKey = false; return super.dispatchTouchEvent(e); }

    @Override public boolean dispatchKeyEvent(android.view.KeyEvent e) {
        byKey = true; tapped = null;
        if (onMain && styleList != null && e.getAction() == android.view.KeyEvent.ACTION_DOWN) {
            switch (e.getKeyCode()) {
                case android.view.KeyEvent.KEYCODE_BUTTON_L1: selectTab(tab - 1, true); return true;
                case android.view.KeyEvent.KEYCODE_BUTTON_R1: selectTab(tab + 1, true); return true;
                case android.view.KeyEvent.KEYCODE_BUTTON_X: zoom(); return true;
            }
        }
        return super.dispatchKeyEvent(e);
    }

    // ---- settings: picture quality, Game Boy screen, library, heavy styles ------------------
    private void showSettings() {
        onMain = false;
        styleList = null;
        LinearLayout root = column();
        root.addView(text("Settings", 30, Color.WHITE));
        status = text("", 15, Color.LTGRAY); status.setPadding(0, 6, 0, 6); root.addView(status);
        String drv = videoDriver();
        String drvNote = drv == null ? "RetroArch video driver: couldn't read it (assuming Vulkan)"
            : drv.equals("gl") ? "RetroArch video driver: OpenGL - you'll get simpler versions of each look. For the full looks, set RetroArch's video driver to vulkan."
            : "RetroArch video driver: " + drv + " - full-quality looks";
        TextView dev = text("This device: " + deviceName() + " (" + TIER_NAME[tier] + ")" +
            (tier >= 2 ? " - every style runs well here" : "") + "\n" + drvNote, 14, Color.GRAY);
        dev.setPadding(0, 0, 0, 18); root.addView(dev);

        Button qual = button(qualityLabel(), 760, 120, 17);
        qual.setOnClickListener(v -> {
            String q = quality(), next = q.equals("auto") ? "full" : q.equals("full") ? "light" : "auto";
            if (next.equals("full") && (tier < 2 || gpuLevel() < 2)) {
                new android.app.AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("Use High picture quality?")
                    .setMessage("On this " + deviceName() + (tier < 2 ? " the full TV looks take longer to load and may run slowly, and" : "")
                        + " Mega Bezel switches to its " + mbzName("full") + " version, which can run at about half speed here. "
                        + "Auto picks the versions that run smoothly on this device.")
                    .setPositiveButton("Use High", (d, w) -> { setQuality("full"); qual.setText(qualityLabel()); })
                    .setNegativeButton("Cancel", null).show();
                return;
            }
            setQuality(next); qual.setText(qualityLabel());
        });
        root.addView(qual);

        Button gb = button(gbScreenLabel(), 760, 120, 17);
        gb.setOnClickListener(v -> {
            getSharedPreferences("lens", MODE_PRIVATE).edit().putInt("gbscreen", (gbScreen() + 1) % GB_SCREENS.length).apply();
            gb.setText(gbScreenLabel());
            String name = GB_SCREENS[gbScreen()][0];
            WORK.execute(() -> {
                try {
                    Map<File, byte[]> ch = new LinkedHashMap<>();
                    addGambattePalette(ch);
                    applyChanges(ch);
                    say("Game Boy games will now look like: " + name + ". Start a game to see it.");
                } catch (IOException e) { say(switchError("Couldn't change the Game Boy screen: ", e)); }
            });
        });
        root.addView(gb);


        Button library = button("Shader library and credits", 760, 120, 17);
        library.setOnClickListener(v -> showLibrary());
        root.addView(library);

        if (tier < 2) {
            Button heavy = button(showEverything ? "Hide heavy styles - keep it smooth" : "Show all styles - even heavy ones", 760, 120, 17);
            heavy.setOnClickListener(v -> {
                if (showEverything) { showEverything = false; heavy.setText("Show all styles - even heavy ones"); return; }
                new android.app.AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("Show heavier styles?")
                    .setMessage("This " + deviceName() + " looks like a " + TIER_NAME[tier] + " device. "
                        + "The heavier styles may run slowly here: games can stutter, slow down or drop sound, "
                        + "and the battery will drain faster.\n\nIf a game runs badly, come back and pick a lighter style.")
                    .setPositiveButton("Show them anyway", (d, w) -> { showEverything = true; heavy.setText("Hide heavy styles - keep it smooth"); })
                    .setNegativeButton("Cancel", null).show();
            });
            root.addView(heavy);
        }
        Button support = button("Support Retro Lens", 760, 120, 17);
        support.setOnClickListener(v -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(KOFI))); }
            catch (Exception e) { status.setText("Open " + KOFI + " in a web browser to support Retro Lens. Thank you!"); }
        });
        root.addView(support);

        Button back = button("Back", 760, 110, 17);
        back.setOnClickListener(v -> showMain());
        root.addView(back);
        setContentView(scroll(root));
        qual.requestFocus();
    }

    private String signalLine() { return "TV signal  \u00b7  " + signalName(signalPref) + (useLight() ? "  (full versions)" : ""); }

    private void setSignal(String sig) {
        getSharedPreferences("lens", MODE_PRIVATE).edit().putString("signal", sig).apply();
        signalPref = sig;
        if (cfg == null) return;
        generatedFor = quality() + "|" + sig + "|" + cfg.getPath();
        WORK.execute(() -> {
            try { writeGeneratedStyles(); }
            catch (IOException e) { generatedFor = null; say("Couldn't write the style files: " + e.getMessage()); }
        });
        String cur = read(new File(cfg, "_styles/current.txt"));
        if (isTvLook(cur)) apply(cur); // queued after the rewrite on the same worker
        else say(sig.equals("off") ? "TV signal effects off: the TV styles will look clean." : "TV styles will use " + signalName(sig) + ".");
    }

    private void setQuality(String q) {
        getSharedPreferences("lens", MODE_PRIVATE).edit().putString("quality", q).apply();
        qualityPref = q;
        if (cfg == null) return;
        // rebuild the generated styles for the new quality, then switch the live preset straight away
        generatedFor = q + "|" + signalPref + "|" + cfg.getPath();
        WORK.execute(() -> {
            try { writeGeneratedStyles(); }
            catch (IOException e) { generatedFor = null; say("Couldn't write the style files: " + e.getMessage()); }
        });
        String cur = read(new File(cfg, "_styles/current.txt"));
        if (isTvLook(cur) || cur.equals("Mega Bezel")) apply(cur);
    }

    @Override protected void onResume() { super.onResume(); if (onMain && status != null) refresh(); if (previewStyle != null && clipSurface != null) playClip(previewStyle); }

    private void refresh() {
        boolean ok = Environment.isExternalStorageManager();
        allow.setVisibility(ok ? View.GONE : View.VISIBLE);
        if (!ok) {
            status.setText("Look around freely. To use a style, tap \"Allow file access\" once.");
            allow.setTextColor(Color.rgb(255, 180, 90));
            keepNudging(allow);
            custom.setEnabled(false);
            activeLabel.setText("");
            firstTab = false;
            selectTab(tab, true);
            return;
        }
        if (!new File(shaderRoot(), "crt").isDirectory() && !getSharedPreferences("lens", MODE_PRIVATE).getBoolean("shaderStep", false)) {
            showShaderStep(); return;
        }
        cfg = findConfig();
        if (cfg == null) { status.setText("Couldn't find RetroArch's config folder (Emulation/storage/retroarch/config)."); return; }
        // build the app's own style files once per session (or after the quality setting changes), off the screen thread
        String genKey = quality() + "|" + signalPref + "|" + cfg.getPath();
        if (!genKey.equals(generatedFor)) {
            generatedFor = genKey;
            WORK.execute(() -> {
                try { writeGeneratedStyles(); runOnUiThread(() -> { if (onMain && styleList != null) selectTab(tab, false); }); }
                catch (IOException e) { generatedFor = null; say("Couldn't write the style files: " + e.getMessage()); }
            });
        }
        active = read(new File(cfg, "_styles/current.txt"));
        activeLabel.setText("Active: " + (active.isEmpty() ? "unknown" : active.equals("Classic") ? "RF" : active));
        status.setText("Close any running game before switching.");
        custom.setEnabled(true);
        if (firstTab) for (int g = 0; g < GROUPS.length; g++) for (int i = 2; i < GROUPS[g].length; i++) if (GROUPS[g][i].equals(active)) tab = g;
        firstTab = false;
        selectTab(tab, true);
    }

    // ---- previews: _styles/<style>/preview.png, tap to zoom in -------------------------------
    private void showPreview(String style) {
        if (preview == null) return;
        previewStyle = style;
        if (variantLabel != null) variantLabel.setText(variantFor(style));
        final ImageView target = preview;
        playClip(style);
        PREV.execute(() -> {
            if (!style.equals(previewStyle)) return; // already moved on
            BitmapFactory.Options o = new BitmapFactory.Options(); o.inSampleSize = 2;
            Bitmap bm = still(style, o);
            runOnUiThread(() -> {
                if (!style.equals(previewStyle) || target != preview) return;
                preview.setImageBitmap(bm);
                previewLabel.setText(bm == null ? "No preview picture yet" : "Press X or tap the picture to zoom in");
            });
        });
    }

    // stills and clips ship inside the app (assets/previews/<style>.webp / .mp4);
    // a picture saved at _styles/<style>/preview.png is used when the app has none (e.g. Custom)
    /** TV styles have a PAL and an NTSC recording (style-pal / style-ntsc); the plain one is the signal-off look. */
    private String clipName(String style, String ext) {
        boolean signal = !signalPref.equals("off") && !useLight()
            && (style.equals("Classic") || style.equals("Composite") || style.equals("S-Video") || style.equals("Portable TV"));
        if (signal) {
            String n = "previews/" + style + "-" + signalPref + ext;
            try { getAssets().open(n).close(); return n; } catch (Exception e) { /* fall back */ }
        }
        return "previews/" + style + ext;
    }

    private Bitmap still(String style, BitmapFactory.Options o) {
        try (java.io.InputStream in = getAssets().open(clipName(style, ".webp"))) {
            return BitmapFactory.decodeStream(in, null, o);
        } catch (Exception e) { /* not bundled */ }
        File f = cfg == null ? null : new File(cfg, "_styles/" + style + "/preview.png");
        return f != null && f.isFile() ? BitmapFactory.decodeFile(f.getPath(), o) : null;
    }

    private void stopClip() {
        if (clip != null) clip.setAlpha(0f);
        if (player != null) { try { player.release(); } catch (Exception e) {} player = null; }
    }

    private void playClip(String style) {
        stopClip();
        if (style == null || clipSurface == null) return;
        android.content.res.AssetFileDescriptor fd;
        try { fd = getAssets().openFd(clipName(style, ".mp4")); } catch (Exception e) { return; } // no clip: the still stays
        try {
            android.media.MediaPlayer mp = new android.media.MediaPlayer();
            player = mp;
            mp.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
            fd.close();
            mp.setSurface(clipSurface);
            mp.setLooping(true);
            mp.setVolume(0f, 0f);
            mp.setOnPreparedListener(m -> {
                if (m != player || !style.equals(previewStyle)) return;
                // keep the clip's own shape, centred in the preview box (no stretching)
                int vw = m.getVideoWidth(), vh = m.getVideoHeight();
                if (vw > 0 && vh > 0) {
                    int bw = 1160, bh = 652, w = bw, h = Math.round(bw * vh / (float) vw);
                    if (h > bh) { h = bh; w = Math.round(bh * vw / (float) vh); }
                    clip.setLayoutParams(new android.widget.FrameLayout.LayoutParams(w, h, Gravity.CENTER));
                }
                m.start();
            });
            mp.setOnInfoListener((m, what, extra) -> {
                if (what == android.media.MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START && m == player) clip.animate().alpha(1f).setDuration(150);
                return false;
            });
            mp.setOnErrorListener((m, a, b) -> { android.util.Log.e("RetroLens", "clip error " + style + " " + a + "/" + b); if (m == player) stopClip(); return true; });
            mp.prepareAsync();
        } catch (Exception e) { stopClip(); }
    }

    @Override protected void onPause() { super.onPause(); stopClip(); }

    private void zoom() {
        if (previewStyle == null) return;
        Bitmap bm = still(previewStyle, null);
        if (bm == null) return;
        // whole picture at 3x with no smoothing (so scanlines and masks are visible); drag, D-pad or stick to look around
        Dialog d = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        ImageView iv = new ImageView(this);
        android.graphics.drawable.BitmapDrawable bd = new android.graphics.drawable.BitmapDrawable(getResources(), bm);
        bd.setFilterBitmap(false); bd.setAntiAlias(false);
        iv.setImageDrawable(bd); iv.setScaleType(ImageView.ScaleType.MATRIX);
        iv.setBackgroundColor(Color.BLACK); iv.setFocusable(true); iv.setFocusableInTouchMode(true);
        final float[] st = new float[3]; // scale, x offset, y offset
        Runnable place = () -> {
            int vw = iv.getWidth(), vh = iv.getHeight();
            float iw = bm.getWidth() * st[0], ih = bm.getHeight() * st[0];
            st[1] = iw <= vw ? (vw - iw) / 2 : Math.max(vw - iw, Math.min(0, st[1]));
            st[2] = ih <= vh ? (vh - ih) / 2 : Math.max(vh - ih, Math.min(0, st[2]));
            android.graphics.Matrix m = new android.graphics.Matrix();
            m.setScale(st[0], st[0]); m.postTranslate(st[1], st[2]);
            iv.setImageMatrix(m);
        };
        final float[] fit = new float[1]; // scale that shows the whole picture
        iv.post(() -> {
            fit[0] = Math.min(iv.getWidth() / (float) bm.getWidth(), iv.getHeight() / (float) bm.getHeight());
            st[0] = 3f * fit[0];
            st[1] = (iv.getWidth() - bm.getWidth() * st[0]) / 2; st[2] = (iv.getHeight() - bm.getHeight() * st[0]) / 2;
            place.run();
        });
        final float[] touch = new float[5]; // last x, last y, down x, down y, moved (0/1)
        // pinch to zoom between the whole picture and 10x, keeping the spot between the fingers in place
        android.view.ScaleGestureDetector pinch = new android.view.ScaleGestureDetector(this,
            new android.view.ScaleGestureDetector.SimpleOnScaleGestureListener() {
                @Override public boolean onScale(android.view.ScaleGestureDetector g) {
                    if (fit[0] <= 0) return true;
                    float ns = Math.max(fit[0], Math.min(fit[0] * 10f, st[0] * g.getScaleFactor()));
                    float f = ns / st[0], fx = g.getFocusX(), fy = g.getFocusY();
                    st[1] = fx - (fx - st[1]) * f; st[2] = fy - (fy - st[2]) * f; st[0] = ns;
                    touch[4] = 1; place.run(); return true;
                }
            });
        iv.setOnTouchListener((v, e) -> {
            pinch.onTouchEvent(e);
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    touch[0] = touch[2] = e.getX(); touch[1] = touch[3] = e.getY(); touch[4] = 0; return true;
                case android.view.MotionEvent.ACTION_POINTER_DOWN:
                    touch[4] = 1; return true;
                case android.view.MotionEvent.ACTION_POINTER_UP: {
                    int keep = e.getActionIndex() == 0 ? 1 : 0;
                    touch[0] = e.getX(keep); touch[1] = e.getY(keep); return true;
                }
                case android.view.MotionEvent.ACTION_MOVE:
                    if (e.getPointerCount() > 1 || pinch.isInProgress()) return true;
                    st[1] += e.getX() - touch[0]; st[2] += e.getY() - touch[1];
                    touch[0] = e.getX(); touch[1] = e.getY();
                    if (Math.abs(e.getX() - touch[2]) + Math.abs(e.getY() - touch[3]) > 30) touch[4] = 1;
                    place.run(); return true;
                case android.view.MotionEvent.ACTION_UP:
                    if (touch[4] == 0) d.dismiss(); return true;
            }
            return false;
        });
        iv.setOnKeyListener((v, code, e) -> {
            if (e.getAction() != android.view.KeyEvent.ACTION_DOWN) return false;
            float step = 160;
            switch (code) {
                case android.view.KeyEvent.KEYCODE_DPAD_LEFT:  st[1] += step; break;
                case android.view.KeyEvent.KEYCODE_DPAD_RIGHT: st[1] -= step; break;
                case android.view.KeyEvent.KEYCODE_DPAD_UP:    st[2] += step; break;
                case android.view.KeyEvent.KEYCODE_DPAD_DOWN:  st[2] -= step; break;
                case android.view.KeyEvent.KEYCODE_BUTTON_A: case android.view.KeyEvent.KEYCODE_BUTTON_B:
                case android.view.KeyEvent.KEYCODE_DPAD_CENTER: d.dismiss(); return true;
                default: return false;
            }
            place.run(); return true;
        });
        iv.setOnGenericMotionListener((v, e) -> {
            float x = e.getAxisValue(android.view.MotionEvent.AXIS_X), y = e.getAxisValue(android.view.MotionEvent.AXIS_Y);
            if (Math.abs(x) < 0.15f) x = 0; if (Math.abs(y) < 0.15f) y = 0;
            if (x == 0 && y == 0) return false;
            st[1] -= x * 60; st[2] -= y * 60; place.run(); return true;
        });
        d.setContentView(iv); d.show(); iv.requestFocus();
        if (d.getWindow() != null) { // full screen like the main view
            d.getWindow().setDecorFitsSystemWindows(false);
            android.view.WindowInsetsController wc = d.getWindow().getDecorView().getWindowInsetsController();
            if (wc != null) { wc.hide(android.view.WindowInsets.Type.systemBars()); wc.setSystemBarsBehavior(android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE); }
        }
        android.widget.Toast.makeText(this, "Drag, D-pad or stick to look around. Pinch to zoom. Tap or press B to close.", android.widget.Toast.LENGTH_LONG).show();
    }

    // ---- shader library and credits ---------------------------------------------------------
    static final String KOFI = "https://ko-fi.com/justjamegames";
    static final String COLLECTION_URL = "https://github.com/libretro/slang-shaders/archive/refs/heads/master.zip";
    static final String[][] CREDITS = {
        {"libretro shader collection", "the libretro team and contributors - github.com/libretro/slang-shaders"},
        {"CRT Guest Advanced (Crisp, PVM)", "guest.r"},
        {"koko-aio (Classic)", "kokoko3k"},
        {"Mega Bezel", "HyperspaceMadness"},
        {"CRT Royale", "TroggleMonkey"},
        {"CRT Lottes", "Timothy Lottes"},
        {"CRT Geom, LCD Grid", "cgwg"},
        {"CRT Hyllian, xBRZ freescale port", "Hyllian"},
        {"xBRZ (Smooth)", "Zenju"},
        {"Sharp Bilinear (Pixels), Scanline", "libretro contributors"}};

    /** True when the shader a style needs for consoles is installed on this device. */
    private boolean shaderPresent(String style) {
        if (isTvLook(style) && useLight()) return new File(shaderRoot(), lightFor(style)).isFile();
        if (style.equals("Classic") || style.equals("Crisp")) return true;
        return new File(shaderRoot(), shaderFor(style, "crt", duo)[0]).isFile();
    }

    /** Second first-run step: Retro Lens needs a shader collection it can reach in shared storage. */
    private void showShaderStep() {
        onMain = false;
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER); row.setPadding(80, 40, 80, 40);
        android.widget.ImageView logo = new android.widget.ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(300, 300); lp.rightMargin = 80;
        logo.setLayoutParams(lp); row.addView(logo);
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutParams(new LinearLayout.LayoutParams(1100, LinearLayout.LayoutParams.WRAP_CONTENT));
        TextView title = text("One more step: get the shaders", 30, Color.WHITE); title.setGravity(Gravity.START); col.addView(title);
        TextView what = text("Retro Lens's looks are built on the free libretro shader collection. "
            + "It couldn't find a copy it can reach on this device: some RetroArch installs keep their shaders "
            + "in a private folder that no other app can open.\n\n"
            + "Download the collection once and it goes into the shared RetroArch folder, where both RetroArch and Retro Lens can use it.",
            18, Color.rgb(220, 220, 225));
        what.setGravity(Gravity.START); what.setPadding(0, 24, 0, 0); col.addView(what);
        TextView size = text("It's about 55 MB, so Wi-Fi is best. Files you already have are never replaced.", 16, Color.GRAY);
        size.setGravity(Gravity.START); size.setPadding(0, 20, 0, 12); col.addView(size);
        TextView progress = text("", 16, Color.rgb(255, 170, 90)); progress.setGravity(Gravity.START); col.addView(progress);
        android.widget.ProgressBar pb = bar(); pb.setVisibility(View.INVISIBLE); col.addView(pb);
        LinearLayout btns = new LinearLayout(this);
        Button get = button("Download shaders", 440, 110, 18);
        Button later = button("Later", 440, 110, 18);
        get.setTextColor(Color.rgb(255, 180, 90));
        get.setOnClickListener(v -> {
            get.setEnabled(false); later.setEnabled(false); progress.setText("Downloading...  0%");
            dlBar = pb; pb.setProgress(0); pb.setVisibility(View.VISIBLE);
            downloadCollection(progress, get, () -> {
                getSharedPreferences("lens", MODE_PRIVATE).edit().putBoolean("shaderStep", true).apply();
                later.setEnabled(true); later.setText("Continue"); later.requestFocus();
                get.setText("Download again");
            });
        });
        later.setOnClickListener(v -> {
            getSharedPreferences("lens", MODE_PRIVATE).edit().putBoolean("shaderStep", true).apply();
            showMain();
        });
        btns.addView(get); btns.addView(later); col.addView(btns);
        row.addView(col);
        LinearLayout page = new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Color.rgb(18, 18, 22)); page.setPadding(40, 0, 40, 24);
        row.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        page.addView(row);
        TextView legend = text("D-pad  Move     A  Select\nTouch: tap a button", 14, Color.GRAY);
        legend.setGravity(Gravity.START); page.addView(legend);
        setContentView(page);
        get.requestFocus(); get.post(get::requestFocus);
    }

    private void showLibrary() {
        onMain = false;
        LinearLayout root = column();
        root.addView(text("Shader library", 28, Color.WHITE));
        TextView info = text("Download the official libretro shader collection. Only shaders this device is missing are added; "
            + "files you already have are never replaced. It's about 55 MB, so Wi-Fi is best.", 16, Color.LTGRAY);
        info.setPadding(0, 8, 0, 12); root.addView(info);
        TextView progress = text("", 16, Color.rgb(255, 170, 90)); root.addView(progress);
        android.widget.ProgressBar pb = bar(); pb.setVisibility(View.INVISIBLE); root.addView(pb);
        Button get = button("Download / update shaders", 700, 110, 18);
        get.setOnClickListener(v -> { get.setEnabled(false); dlBar = pb; pb.setProgress(0); pb.setVisibility(View.VISIBLE); downloadCollection(progress, get); });
        root.addView(get);
        root.addView(text("Credits", 22, Color.WHITE));
        StringBuilder c = new StringBuilder();
        for (String[] cr : CREDITS) c.append(cr[0]).append("  -  ").append(cr[1]).append('\n');
        c.append("\nEach shader keeps its own licence, stated at the top of its files. Retro Lens only picks and sets them up.");
        TextView credits = text(c.toString(), 15, Color.LTGRAY); credits.setPadding(0, 6, 0, 16); root.addView(credits);
        Button back = button("Back", 440, 110, 18);
        back.setOnClickListener(v -> showMain());
        root.addView(back);
        setContentView(scroll(root));
        get.requestFocus();
    }

    private android.widget.ProgressBar dlBar; // the bar on whichever screen started the download
    private android.widget.ProgressBar bar() {
        android.widget.ProgressBar b = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        b.setMax(100); b.setProgress(0);
        b.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.rgb(255, 170, 90)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(900, 24); lp.setMargins(0, 8, 0, 8);
        b.setLayoutParams(lp); return b;
    }
    private void downloadCollection(TextView progress, Button get) { downloadCollection(progress, get, null); }
    private void downloadCollection(TextView progress, Button get, Runnable done) {
        File dest = new File(shaderRoot());
        new Thread(() -> {
            int added = 0, kept = 0;
            String msg;
            try {
                java.net.HttpURLConnection con = (java.net.HttpURLConnection) new java.net.URL(COLLECTION_URL).openConnection();
                con.setInstanceFollowRedirects(true);
                // GitHub doesn't send the size, so the bar counts against the collection's usual size (about 55 MB)
                final long total = con.getContentLengthLong() > 0 ? con.getContentLengthLong() : 55L * 1024 * 1024;
                final long[] read = {0};
                final int[] shown = {-1};
                java.io.InputStream counted = new java.io.FilterInputStream(con.getInputStream()) {
                    @Override public int read() throws IOException { int b = super.read(); if (b >= 0) tick(1); return b; }
                    @Override public int read(byte[] b, int o, int l) throws IOException { int n = super.read(b, o, l); if (n > 0) tick(n); return n; }
                    private void tick(int n) {
                        read[0] += n;
                        int pc = (int) Math.min(99, read[0] * 100 / total);
                        if (pc != shown[0]) { shown[0] = pc; runOnUiThread(() -> { if (dlBar != null) dlBar.setProgress(pc); progress.setText("Downloading...  " + pc + "%"); }); }
                    }
                };
                try (java.util.zip.ZipInputStream zin = new java.util.zip.ZipInputStream(new BufferedInputStream(counted))) {
                    java.util.zip.ZipEntry e;
                    while ((e = zin.getNextEntry()) != null) {
                        String name = e.getName();
                        int slash = name.indexOf('/');
                        if (slash < 0 || e.isDirectory()) continue;
                        String rel = name.substring(slash + 1);
                        if (rel.isEmpty() || rel.contains("..")) continue;
                        File out = new File(dest, rel);
                        if (out.exists()) { kept++; continue; }
                        writeAtomically(out, zin);
                        added++;
                    }
                }
                msg = "Done: added " + added + " missing files, left " + kept + " existing files untouched.";
            } catch (Exception ex) {
                msg = "Download stopped: " + ex.getMessage() + " (added " + added + " files before it stopped).";
            }
            final String m = msg;
            runOnUiThread(() -> { if (dlBar != null) dlBar.setProgress(100); progress.setText(m); get.setEnabled(true); if (done != null) done.run(); });
        }).start();
    }

    // ---- custom screen --------------------------------------------------------------------
    private void showCustom() {
        if (cfg == null) return;
        onMain = false;
        Map<String, String> pick = loadCustom();
        LinearLayout root = column();
        root.addView(text("Custom style", 28, Color.WHITE));
        root.addView(text("Press a system to cycle through the styles, then Save and use.", 16, Color.LTGRAY));
        List<String> usable = new ArrayList<>();
        for (int i = 0; i < STYLES.length; i++)
            if (new File(cfg, "_styles/" + STYLES[i]).isDirectory() && shaderPresent(STYLES[i]) && (showEverything || NEEDS[i] <= tier)) usable.add(STYLES[i]);
        if (usable.isEmpty()) usable.add("Pixels");
        Button first = null;
        for (String[] sys : SYS) {
            final String name = sys[0];
            if (!usable.contains(pick.get(name))) pick.put(name, usable.get(0));
            Button bt = button("", 900, 90, 17);
            bt.setText(name + ":   " + pick.get(name));
            bt.setOnClickListener(v -> {
                int k = (usable.indexOf(pick.get(name)) + 1) % usable.size();
                pick.put(name, usable.get(k));
                bt.setText(name + ":   " + pick.get(name));
            });
            root.addView(bt);
            if (first == null) first = bt;
        }
        LinearLayout row = new LinearLayout(this); row.setGravity(Gravity.CENTER);
        Button save = button("Save and use", 440, 110, 18);
        Button back = button("Back", 440, 110, 18);
        save.setOnClickListener(v -> {
            showMain();
            status.setText("Saving Custom...");
            Map<String, String> chosen = new LinkedHashMap<>(pick);
            WORK.execute(() -> say(applyCustom(chosen)));
        });
        back.setOnClickListener(v -> showMain());
        row.addView(save); row.addView(back);
        root.addView(row);
        setContentView(scroll(root));
        if (first != null) first.requestFocus();
    }

    @Override public void onBackPressed() {
        if (onWelcome) return; // the welcome waits for "Allow file access" or "Look around first"
        if (!onMain) { showMain(); return; }
        // leaving takes two presses of B, so nobody gets thrown out by accident
        long now = android.os.SystemClock.uptimeMillis();
        if (now - lastBack < 2500) { super.onBackPressed(); return; }
        lastBack = now;
        android.widget.Toast.makeText(this, "Press B again to close Retro Lens", android.widget.Toast.LENGTH_SHORT).show();
    }

    private Map<String, String> loadCustom() {
        Map<String, String> m = new LinkedHashMap<>();
        try (BufferedReader r = new BufferedReader(new FileReader(new File(cfg, "_styles/custom.txt")))) {
            String l; while ((l = r.readLine()) != null) { int i = l.indexOf('='); if (i > 0) m.put(l.substring(0, i), l.substring(i + 1).trim()); }
        } catch (IOException ignored) { }
        return m;
    }

    private String applyCustom(Map<String, String> pick) {
        StringBuilder save = new StringBuilder();
        Map<File, byte[]> changes = new LinkedHashMap<>();
        int n = 0;
        try {
            for (String[] sys : SYS) {
                String style = pick.get(sys[0]);
                save.append(sys[0]).append('=').append(style).append('\n');
                for (int i = 2; i < sys.length; i++) {
                    String rel = sys[i] + ".slangp";
                    File source = new File(cfg, "_styles/" + folderFor(style) + "/" + rel);
                    if (!source.isFile()) continue;
                    changes.put(new File(cfg, rel), Files.readAllBytes(source.toPath()));
                    n++;
                }
                addGlPresets(changes, style, sys);
            }
            addGambattePalette(changes);
            changes.put(new File(cfg, "_styles/custom.txt"), save.toString().getBytes(StandardCharsets.UTF_8));
            changes.put(new File(cfg, "_styles/current.txt"), "Custom\n".getBytes(StandardCharsets.UTF_8));
            applyChanges(changes);
            return "Current style: Custom   -   switched " + n + " files. Start a game to see it.";
        } catch (IOException e) {
            return switchError("Couldn't save Custom: ", e);
        }
    }

    // ---- applying a whole style -----------------------------------------------------------
    private void apply(String style) {
        if (cfg == null) return;
        if (status != null) status.setText("Applying " + (style.equals("Classic") ? "RF" : style) + "...");
        final String folder = folderFor(style);
        final String note = isTvLook(style) && useLight() ? " (quick version)" : "";
        WORK.execute(() -> {
            try {
                File src = new File(cfg, "_styles/" + folder);
                Map<File, byte[]> changes = new LinkedHashMap<>();
                int n = 0;
                File[] cores = src.listFiles(File::isDirectory);
                if (cores == null) throw new IOException("Couldn't read the preset folder for " + style);
                for (File core : cores) {
                    File[] files = core.listFiles((d, name) -> name.endsWith(".slangp"));
                    if (files == null) throw new IOException("Couldn't read presets for " + core.getName());
                    File dest = new File(cfg, core.getName());
                    for (File f : files) {
                        changes.put(new File(dest, f.getName()), Files.readAllBytes(f.toPath()));
                        n++;
                    }
                }
                for (String[] sys : SYS) addGlPresets(changes, style, sys);
                addGambattePalette(changes);
                changes.put(new File(cfg, "_styles/current.txt"), (style + "\n").getBytes(StandardCharsets.UTF_8));
                applyChanges(changes);
                say("Now using " + style + note + "  -  switched " + n + " files. Start a game to see it.");
                runOnUiThread(() -> { if (styleList != null) markActive(style); else active = style; });
            } catch (IOException e) {
                say(switchError("Couldn't switch: ", e));
            }
        });
    }

    /** Writes the app's own styles into _styles so every style is a full set of per-system presets. */
    static void copyTree(File from, File to) throws IOException {
        if (!from.exists()) return;
        if (from.isDirectory()) { to.mkdirs(); File[] l = from.listFiles(); if (l != null) for (File f : l) copyTree(f, new File(to, f.getName())); }
        else Files.copy(from.toPath(), to.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    private void writeGeneratedStyles() throws IOException {
        String root = shaderRoot();
        File orig = new File(cfg, "_styles/Classic (original)");
        if (!orig.exists()) copyTree(new File(cfg, "_styles/Classic"), orig); // keep the hand-made RF files once
        // Crisp is built only on devices that don't already have a hand-made Crisp set
        boolean makeCrisp = !new File(cfg, "_styles/Crisp").isDirectory();
        String[] all = new String[GENERATED.length + (makeCrisp ? 2 : 1)]; all[0] = "Classic"; System.arraycopy(GENERATED, 0, all, 1, GENERATED.length);
        if (makeCrisp) all[all.length - 1] = "Crisp";
        for (String style : all) {
            for (String[] sys : SYS) {
                if (style.equals("Classic") && !sys[1].equals("crt")) continue; // RF keeps its own handheld / 3D files
                String[] sh = style.equals("Classic") ? new String[]{KOKO, tvParams("Classic")} : shaderFor(style, sys[1], duo);
                String body = "#reference \"" + root + "/" + sh[0] + "\"\n" + sh[1];
                if (isTvLook(style) && sh[0].equals(KOKO)) body += signalParams(style, sys[0]);
                for (int i = 2; i < sys.length; i++) {
                    File f = new File(cfg, "_styles/" + style + "/" + sys[i] + ".slangp");
                    f.getParentFile().mkdirs();
                    String b = body;
                    if (isTv(style) && sys[1].equals("hand")) {
                        String classic = readAll(new File(cfg, "_styles/Classic/" + sys[i] + ".slangp"));
                        if (classic != null) b = classic;
                    }
                    if (!b.equals(readAll(f))) write(f, b);
                }
            }
        }
        for (String style : new String[]{"Classic", "Composite", "S-Video", "SCART RGB", "Portable TV"}) {
            for (String[] sys : SYS) {
                for (int i = 2; i < sys.length; i++) {
                    File f = new File(cfg, "_styles/" + style + LIGHT + "/" + sys[i] + ".slangp");
                    f.getParentFile().mkdirs();
                    String b;
                    if (sys[1].equals("hand")) {
                        b = readAll(new File(cfg, "_styles/Classic/" + sys[i] + ".slangp"));
                        if (b == null) b = "#reference \"" + root + "/" + SHARP + "\"\n";
                    } else b = "#reference \"" + root + "/" + lightFor(style) + "\"\n";
                    if (!b.equals(readAll(f))) write(f, b);
                }
            }
        }
    }

    private void addGambattePalette(Map<File, byte[]> changes) throws IOException {
        File options = new File(cfg, "Gambatte/Gambatte.opt");
        String original = options.exists() ? new String(Files.readAllBytes(options.toPath()), StandardCharsets.UTF_8) : "";
        String[] pick = GB_SCREENS[gbScreen()];
        String updated = setOption(original, "gambatte_gb_colorization", pick[1]);
        updated = setOption(updated, "gambatte_gb_internal_palette", pick[2]);
        if (!updated.equals(original)) changes.put(options, updated.getBytes(StandardCharsets.UTF_8));
    }

    static String setOption(String options, String key, String value) {
        Pattern line = Pattern.compile("(?m)^([\\t ]*" + Pattern.quote(key) + "[\\t ]*=[\\t ]*)[^\\r\\n]*");
        String quoted = "\"" + value + "\"";
        if (line.matcher(options).find()) {
            return line.matcher(options).replaceAll("$1" + java.util.regex.Matcher.quoteReplacement(quoted));
        }
        String newline = options.contains("\r\n") ? "\r\n" : "\n";
        String separator = options.isEmpty() || options.endsWith("\n") || options.endsWith("\r") ? "" : newline;
        return options + separator + key + " = " + quoted + newline;
    }

    /** Writes the OpenGL (.glslp) version of a style for one system, next to its .slangp presets. */
    private void addGlPresets(Map<File, byte[]> changes, String style, String[] sys) {
        String root = shaderRoot().replace("shaders_slang", "shaders_glsl");
        String body = "#reference \"" + root + "/" + glFor(style, sys[1]) + "\"\n";
        for (int i = 2; i < sys.length; i++) {
            changes.put(new File(cfg, sys[i] + ".glslp"), body.getBytes(StandardCharsets.UTF_8));
        }
    }

    /** RetroArch's video driver (vulkan, glcore, gl...) from the first retroarch.cfg the app can read. */
    private String videoDriver() {
        String ext = Environment.getExternalStorageDirectory().getPath();
        String[] c = {ext + "/Android/data/com.retroarch.aarch64/files/retroarch.cfg",
                      ext + "/Android/data/com.retroarch/files/retroarch.cfg",
                      ext + "/RetroArch/retroarch.cfg",
                      cfg == null ? "" : cfg.getParent() + "/retroarch.cfg"};
        for (String path : c) {
            try (BufferedReader r = new BufferedReader(new FileReader(path))) {
                String l;
                while ((l = r.readLine()) != null) {
                    l = l.trim();
                    if (l.startsWith("video_driver ") || l.startsWith("video_driver=")) {
                        String v = l.substring(l.indexOf('=') + 1).trim().replace("\"", "");
                        if (!v.isEmpty()) return v;
                    }
                }
            } catch (IOException ignored) { }
        }
        return null;
    }

    private String shaderRoot() {
        String[] c = {
            Environment.getExternalStorageDirectory() + "/RetroArch/shaders/shaders_slang",
            Environment.getExternalStorageDirectory() + "/Android/data/com.retroarch.aarch64/files/shaders/shaders_slang",
            Environment.getExternalStorageDirectory() + "/Android/data/com.retroarch/files/shaders/shaders_slang"};
        for (String s : c) if (new File(s, "crt").isDirectory()) return s;
        return c[0];
    }

    private File findConfig() {
        File[] vols = new File("/storage").listFiles();
        if (vols != null) for (File v : vols) {
            File c = new File(v, "Emulation/storage/retroarch/config");
            if (c.isDirectory()) return c;
        }
        File c = new File(Environment.getExternalStorageDirectory(), "Emulation/storage/retroarch/config");
        return c.isDirectory() ? c : null;
    }

    // ---- device tier ----------------------------------------------------------------------
    /** Best guess from the chip: Snapdragon 8xx / 7xx and G-series = high, Dimensity = mid, Unisoc = entry. */
    /** Picture quality also picks the Mega Bezel level, by chip.
     *  Chip level 0 = everything up to 8 Gen 1 (Duo, Flip 2...), 1 = 8 Gen 2, 2 = 8 Gen 3 / 8 Elite and newer.
     *  Low = Potato on every chip. Auto = Potato / Standard / Advanced by chip level. High = one step above Auto. */
    static volatile String qualityPref = "auto";
    static final String[] MBZ = {"MBZ__5__POTATO.slangp", "MBZ__3__STD.slangp", "MBZ__1__ADV.slangp"};
    static final String[] MBZ_NAME = {"Potato", "Standard", "Advanced"};
    static int mbzLevel(String q) {
        int g = gpuLevel();
        if (q.equals("light")) return 0;
        if (q.equals("full")) return Math.min(2, g + 1);
        return g;
    }
    static String mbzPreset(String q) { return MBZ[mbzLevel(q)]; }
    static String mbzName(String q) { return MBZ_NAME[mbzLevel(q)]; }
    static String qualityName(String q) { return q.equals("light") ? "Low" : q.equals("full") ? "High" : "Auto"; }

    static int gpuLevel() {
        String s = ((Build.VERSION.SDK_INT >= 31 ? Build.SOC_MODEL : "") + " " + Build.HARDWARE + " " + Build.BOARD).toUpperCase(Locale.ROOT);
        if (s.matches(".*\\bSM8(65|75|85)\\d.*") || s.contains("PINEAPPLE")) return 2;
        if (s.matches(".*\\bSM855\\d.*") || s.contains("KALAMA")) return 1;
        return 0;
    }

    static int detectTier() {
        String soc = (Build.VERSION.SDK_INT >= 31 ? Build.SOC_MODEL : "") + " " + Build.HARDWARE + " " + Build.BOARD;
        String model = Build.MODEL == null ? "" : Build.MODEL.toLowerCase(Locale.ROOT);
        String s = soc.toUpperCase(Locale.ROOT);
        if (model.contains("pocket 5") || model.contains("pocket mini") || model.contains("duo") || model.contains("flip 2")) return 2;
        if (s.matches(".*\\bSM[78]\\d{3}.*") || s.contains("KONA") || s.contains("KALAMA") || s.contains("TARO")) return 2;
        if (s.matches(".*MT68[789]\\d.*") || s.contains("MT6983") || s.contains("MT6985")) return 1;
        if (s.contains("UMS") || s.matches(".*\\bT[67]\\d{2}\\b.*") || s.contains("UNISOC") || s.matches(".*SM6\\d{3}.*")) return 0;
        return 1;
    }

    static String deviceName() {
        String soc = Build.VERSION.SDK_INT >= 31 ? Build.SOC_MODEL : Build.HARDWARE;
        return Build.MODEL + (soc == null || soc.isEmpty() || soc.equals("unknown") ? "" : ", chip " + soc);
    }

    // ---- small UI helpers -----------------------------------------------------------------
    private LinearLayout column() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(Color.rgb(18, 18, 22));
        root.setPadding(40, 30, 40, 30);
        return root;
    }
    private ScrollView scroll(View v) {
        ScrollView sv = new ScrollView(this); sv.setFillViewport(true);
        sv.setBackgroundColor(Color.rgb(18, 18, 22)); sv.addView(v);
        return sv;
    }
    private TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setGravity(Gravity.CENTER);
        return t;
    }
    private Button button(String label, int w, int h, int size) {
        Button bt = new Button(this);
        bt.setText(label); bt.setTextSize(size); bt.setAllCaps(false);
        // h is the minimum height: the button grows when its text needs more room, so nothing gets cut off
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, LinearLayout.LayoutParams.WRAP_CONTENT);
        bt.setMinHeight(h); bt.setMinimumHeight(h);
        bt.setPadding(24, 14, 24, 14);
        lp.setMargins(14, 8, 14, 8);
        bt.setLayoutParams(lp);
        bt.setTextColor(Color.WHITE);
        StateListDrawable bg = new StateListDrawable();
        bg.addState(new int[]{android.R.attr.state_pressed}, box(Color.rgb(255, 140, 50), Color.WHITE));
        bg.addState(new int[]{android.R.attr.state_focused}, box(Color.rgb(230, 110, 30), Color.WHITE));
        bg.addState(new int[]{}, box(Color.rgb(55, 55, 65), Color.rgb(90, 90, 100)));
        bt.setBackground(bg);
        bt.setFocusable(true);
        return bt;
    }
    private static GradientDrawable box(int fill, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill); d.setCornerRadius(24); d.setStroke(6, stroke);
        return d;
    }

    // ---- file helpers ---------------------------------------------------------------------
    static void applyChanges(Map<File, byte[]> changes) throws IOException {
        Map<File, byte[]> originals = new LinkedHashMap<>();
        for (File file : changes.keySet()) {
            originals.put(file, file.exists() ? Files.readAllBytes(file.toPath()) : null);
        }
        List<File> replaced = new ArrayList<>();
        try {
            for (Map.Entry<File, byte[]> change : changes.entrySet()) {
                writeAtomically(change.getKey(), new ByteArrayInputStream(change.getValue()));
                replaced.add(change.getKey());
            }
        } catch (IOException failure) {
            Collections.reverse(replaced);
            for (File file : replaced) {
                try {
                    byte[] original = originals.get(file);
                    if (original == null) Files.deleteIfExists(file.toPath());
                    else writeAtomically(file, new ByteArrayInputStream(original));
                } catch (IOException restoreFailure) {
                    failure.addSuppressed(restoreFailure);
                }
            }
            throw failure;
        }
    }

    private static String switchError(String prefix, IOException failure) {
        return prefix + failure.getMessage()
            + (failure.getSuppressed().length == 0 ? "" : " Some previous files could not be restored.");
    }

    static void writeAtomically(File file, InputStream input) throws IOException {
        Path target = file.toPath();
        Files.createDirectories(target.getParent());
        Path temporary = Files.createTempFile(target.getParent(), ".retro-lens-", ".tmp");
        try {
            try (OutputStream output = Files.newOutputStream(temporary)) {
                byte[] buffer = new byte[65536];
                int count;
                while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            }
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException failure) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException cleanupFailure) {
                failure.addSuppressed(cleanupFailure);
            }
            throw failure;
        }
    }
    private static String read(File f) {
        try (BufferedReader r = new BufferedReader(new FileReader(f))) { String l = r.readLine(); return l == null ? "" : l.trim(); }
        catch (IOException e) { return ""; }
    }
    private static String readAll(File f) {
        if (!f.isFile()) return null;
        StringBuilder sb = new StringBuilder();
        try (Reader r = new FileReader(f)) { char[] c = new char[4096]; int n; while ((n = r.read(c)) > 0) sb.append(c, 0, n); }
        catch (IOException e) { return null; }
        return sb.toString();
    }
    private static void write(File f, String s) throws IOException {
        writeAtomically(f, new ByteArrayInputStream(s.getBytes(StandardCharsets.UTF_8)));
    }
}
