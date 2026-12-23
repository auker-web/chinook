package com.novatool.flipweather.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Opt-in update check (pure logic, unit-tested). The network call itself lives in the UI
 * layer and only runs when the user picks "Check for updates" in Menu.
 * <p>
 * Reads {@code tag_name} from GitHub's {@code /releases/latest} JSON with a small regex
 * (no JSON library, keeps the APK lean) and compares versions numerically per component,
 * so 1.0.9 &lt; 1.0.10 and v1.0.41 == 1.0.41.
 */
public final class UpdateCheck {
    public static final String LATEST_API =
            "https://api.github.com/repos/auker-web/chinook/releases/latest";
    /** "chinook.apk", or "chinook-lg-classic.apk" in the LG Classic Flip build. */
    public static final String DOWNLOAD_URL =
            "https://github.com/auker-web/chinook/releases/latest/download/"
                    + com.novatool.flipweather.BuildConfig.APK_ASSET_NAME;

    public static final String CHECKING = "Checking\u2026";
    public static final String ERROR = "Couldn't check. Try again later.";

    private static final Pattern TAG = Pattern.compile("\"tag_name\"\\s*:\\s*\"([^\"]*)\"");
    private static final Pattern VERSION = Pattern.compile("^[vV]?(\\d+(?:\\.\\d+)*)");

    private UpdateCheck() {}

    /** {@code tag_name} value from a GitHub release JSON body, or null if missing. */
    public static String tagName(String json) {
        if (json == null) return null;
        Matcher m = TAG.matcher(json);
        if (!m.find()) return null;
        String t = m.group(1).trim();
        return t.length() == 0 ? null : t;
    }

    /** Numeric components of a version such as "v1.0.41" or "1.0.41-beta"; null if none. */
    static int[] parts(String v) {
        if (v == null) return null;
        Matcher m = VERSION.matcher(v.trim());
        if (!m.find()) return null;
        String[] s = m.group(1).split("\\.");
        int[] out = new int[s.length];
        for (int i = 0; i < s.length; i++) {
            try {
                out[i] = Integer.parseInt(s[i]);
            } catch (NumberFormatException e) {
                return null;   // absurdly long number
            }
        }
        return out;
    }

    /** Display form without a leading "v": "v1.0.41" -> "1.0.41". */
    public static String display(String v) {
        if (v == null) return "";
        String s = v.trim();
        if (s.length() > 0 && (s.charAt(0) == 'v' || s.charAt(0) == 'V')) s = s.substring(1);
        return s;
    }

    /**
     * Numeric comparison: negative if a &lt; b, 0 if equal, positive if a &gt; b.
     * Missing trailing components count as 0 (1.0 == 1.0.0). Returns null if either
     * string has no numeric version.
     */
    public static Integer compare(String a, String b) {
        int[] pa = parts(a);
        int[] pb = parts(b);
        if (pa == null || pb == null) return null;
        int n = Math.max(pa.length, pb.length);
        for (int i = 0; i < n; i++) {
            int x = i < pa.length ? pa[i] : 0;
            int y = i < pb.length ? pb[i] : 0;
            if (x != y) return x < y ? -1 : 1;
        }
        return 0;
    }

    /**
     * Message for the dialog after a successful fetch.
     *
     * @param json      body of the GitHub latest-release response
     * @param installed installed versionName
     * @return {@link #ERROR} if the response has no usable tag
     */
    public static String resultMessage(String json, String installed) {
        String tag = tagName(json);
        Integer cmp = compare(tag, installed);
        if (cmp == null) return ERROR;
        String mine = display(installed);
        if (cmp > 0) {
            return "Version " + display(tag) + " is available (you have " + mine + ")"
                    + "\n\nDownload:\n" + DOWNLOAD_URL;
        }
        return "You're up to date (" + mine + ")";
    }

    /** True when the message offers a download (newer version found). */
    public static boolean isUpdateAvailable(String message) {
        return message != null && message.contains(DOWNLOAD_URL);
    }
}
