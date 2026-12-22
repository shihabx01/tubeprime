package com.newtube.mobile.ui.common;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * TubePrime PrimeFlow: Flow-inspired 100% on-device recommendation & content filter engine.
 *
 * <p>Everything stays strictly inside local SharedPreferences (zero cloud sync, zero tracking):
 * <ul>
 *     <li>Blocked channels (by channel name or channelId)</li>
 *     <li>Blocked keywords &amp; topics (matched case-insensitively against video titles &amp; authors)</li>
 *     <li>Optional hide-live-streams filter on Home</li>
 *     <li>Lightweight on-device taste profile that learns channel &amp; topic weights from watched videos
 *     and gently boosts matching cards on the Home feed — inspectable and clearable at any time.</li>
 * </ul>
 */
public final class PrimeFlow {
    private static final String PREFS = "tubeprime_flow";
    private static final String KEY_TASTE_ON = "taste_enabled";
    private static final String KEY_HIDE_LIVE = "hide_live_home";
    private static final String KEY_BLOCKED_CHANNELS = "blocked_channels";
    private static final String KEY_BLOCKED_KEYWORDS = "blocked_keywords";
    private static final String KEY_CHANNEL_SCORES = "taste_channels_json";
    private static final String KEY_TOPIC_SCORES = "taste_topics_json";

    private static final int MAX_CHANNELS = 60;
    private static final int MAX_TOPICS = 80;

    private static final Set<String> STOP_WORDS = new HashSet<>();
    static {
        Collections.addAll(STOP_WORDS,
                "the", "and", "for", "with", "this", "that", "from", "your", "have", "what",
                "when", "where", "how", "why", "who", "will", "just", "into", "over", "more",
                "about", "best", "full", "new", "video", "official", "part", "live", "shorts",
                "2024", "2025", "2026", "2027", "feat", "ft", "vs", "hd", "4k");
    }

    private PrimeFlow() {
    }

    private static SharedPreferences prefs(@NonNull Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean isTasteEnabled(@NonNull Context context) {
        return prefs(context).getBoolean(KEY_TASTE_ON, true);
    }

    public static void setTasteEnabled(@NonNull Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_TASTE_ON, enabled).apply();
    }

    public static boolean isHideLiveOnHome(@NonNull Context context) {
        return prefs(context).getBoolean(KEY_HIDE_LIVE, false);
    }

    public static void setHideLiveOnHome(@NonNull Context context, boolean hide) {
        prefs(context).edit().putBoolean(KEY_HIDE_LIVE, hide).apply();
    }

    @NonNull
    public static List<String> getBlockedChannels(@NonNull Context context) {
        return readList(prefs(context), KEY_BLOCKED_CHANNELS);
    }

    public static void addBlockedChannel(@NonNull Context context, @Nullable String channel) {
        addItems(prefs(context), KEY_BLOCKED_CHANNELS, channel);
    }

    public static void removeBlockedChannel(@NonNull Context context, @Nullable String channel) {
        removeItem(prefs(context), KEY_BLOCKED_CHANNELS, channel);
    }

    @NonNull
    public static List<String> getBlockedKeywords(@NonNull Context context) {
        return readList(prefs(context), KEY_BLOCKED_KEYWORDS);
    }

    public static void addBlockedKeywords(@NonNull Context context, @Nullable String commaSeparated) {
        addItems(prefs(context), KEY_BLOCKED_KEYWORDS, commaSeparated);
    }

    public static void removeBlockedKeyword(@NonNull Context context, @Nullable String keyword) {
        removeItem(prefs(context), KEY_BLOCKED_KEYWORDS, keyword);
    }

    public static void clearBlocklists(@NonNull Context context) {
        prefs(context).edit()
                .remove(KEY_BLOCKED_CHANNELS)
                .remove(KEY_BLOCKED_KEYWORDS)
                .apply();
    }

    /** Returns true if {@code video} should be hidden by PrimeFlow's local blocklists. */
    public static boolean isBlocked(@NonNull Context context, @Nullable Video video) {
        return isBlocked(context, video, false);
    }

    /** Returns true if {@code video} should be hidden (also applying Home-only rules when {@code isHome}). */
    public static boolean isBlocked(@NonNull Context context, @Nullable Video video, boolean isHome) {
        if (video == null || video.shortsShelf != null) {
            return false;
        }
        SharedPreferences p = prefs(context);
        if (isHome && p.getBoolean(KEY_HIDE_LIVE, false) && video.isLive) {
            return true;
        }
        List<String> blockedChannels = readList(p, KEY_BLOCKED_CHANNELS);
        if (!blockedChannels.isEmpty()) {
            String author = lower(video.getAuthor());
            String cid = lower(video.channelId);
            for (String blocked : blockedChannels) {
                String b = blocked.toLowerCase(Locale.ROOT);
                if ((!author.isEmpty() && author.contains(b)) || (!cid.isEmpty() && cid.equals(b))) {
                    return true;
                }
            }
        }
        List<String> blockedKeywords = readList(p, KEY_BLOCKED_KEYWORDS);
        if (!blockedKeywords.isEmpty()) {
            String title = lower(video.getTitle());
            String fullTitle = lower(video.getTitleFull());
            String author = lower(video.getAuthor());
            for (String kw : blockedKeywords) {
                String k = kw.toLowerCase(Locale.ROOT);
                if (title.contains(k) || fullTitle.contains(k) || author.contains(k)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Records a watched video into the on-device local taste profile (no network, no telemetry). */
    public static void recordWatch(@NonNull Context context, @Nullable Video video) {
        if (video == null || !video.hasVideo() || !isTasteEnabled(context)) {
            return;
        }
        SharedPreferences p = prefs(context);
        Map<String, Integer> channels = readScores(p, KEY_CHANNEL_SCORES);
        Map<String, Integer> topics = readScores(p, KEY_TOPIC_SCORES);

        String author = safeTrim(video.getAuthor());
        if (!author.isEmpty()) {
            String key = author.toLowerCase(Locale.ROOT);
            channels.put(key, Math.min(100, channels.getOrDefault(key, 0) + 3));
        }
        for (String token : extractTokens(video.getTitle())) {
            topics.put(token, Math.min(100, topics.getOrDefault(token, 0) + 1));
        }

        trimScores(channels, MAX_CHANNELS);
        trimScores(topics, MAX_TOPICS);

        p.edit()
                .putString(KEY_CHANNEL_SCORES, writeScores(channels))
                .putString(KEY_TOPIC_SCORES, writeScores(topics))
                .apply();
    }

    /**
     * Applies gentle local taste ranking on Home feeds: videos matching your locally watched
     * channels &amp; topics bubble closer to the top while Shorts shelves stay pinned in place.
     */
    @NonNull
    public static List<Video> rankHomeFeed(@NonNull Context context, @NonNull List<Video> videos) {
        if (videos.size() < 4 || !isTasteEnabled(context)) {
            return videos;
        }
        SharedPreferences p = prefs(context);
        Map<String, Integer> channels = readScores(p, KEY_CHANNEL_SCORES);
        Map<String, Integer> topics = readScores(p, KEY_TOPIC_SCORES);
        if (channels.isEmpty() && topics.isEmpty()) {
            return videos;
        }

        List<Video> ranked = new ArrayList<>(videos);
        List<Integer> movableIndices = new ArrayList<>();
        List<ScoredVideo> movable = new ArrayList<>();
        for (int i = 0; i < ranked.size(); i++) {
            Video v = ranked.get(i);
            if (v != null && v.shortsShelf == null && v.hasVideo()) {
                int score = scoreVideo(v, channels, topics);
                movableIndices.add(i);
                movable.add(new ScoredVideo(v, score, i));
            }
        }
        if (movable.size() < 3) {
            return videos;
        }
        // Gentle boost: preserve relative freshness by adding a mild original-position tiebreaker
        Collections.sort(movable, (a, b) -> {
            int sa = a.score * 3 - a.originalIndex;
            int sb = b.score * 3 - b.originalIndex;
            int cmp = Integer.compare(sb, sa);
            return cmp != 0 ? cmp : Integer.compare(a.originalIndex, b.originalIndex);
        });
        for (int i = 0; i < movableIndices.size(); i++) {
            ranked.set(movableIndices.get(i), movable.get(i).video);
        }
        return ranked;
    }

    private static int scoreVideo(Video video, Map<String, Integer> channels, Map<String, Integer> topics) {
        int score = 0;
        String author = lower(video.getAuthor());
        if (!author.isEmpty()) {
            Integer cw = channels.get(author);
            if (cw != null) {
                score += Math.min(20, cw * 2);
            }
        }
        int topicHits = 0;
        for (String token : extractTokens(video.getTitle())) {
            Integer tw = topics.get(token);
            if (tw != null && topicHits < 4) {
                score += Math.min(6, tw);
                topicHits++;
            }
        }
        return score;
    }

    /** Human-readable summary of top learned local channels &amp; topics (Flow transparency style). */
    @NonNull
    public static String describeTasteProfile(@NonNull Context context) {
        SharedPreferences p = prefs(context);
        Map<String, Integer> channels = readScores(p, KEY_CHANNEL_SCORES);
        Map<String, Integer> topics = readScores(p, KEY_TOPIC_SCORES);
        if (channels.isEmpty() && topics.isEmpty()) {
            return "No local taste signals recorded yet. Watch a few videos to train your private on-device feed.";
        }
        StringBuilder sb = new StringBuilder();
        if (!channels.isEmpty()) {
            sb.append("Top channels:\n");
            for (Map.Entry<String, Integer> e : topEntries(channels, 8)) {
                sb.append("• ").append(e.getKey()).append(" (").append(e.getValue()).append(")\n");
            }
        }
        if (!topics.isEmpty()) {
            if (sb.length() > 0) sb.append("\n");
            sb.append("Top topics:\n");
            List<Map.Entry<String, Integer>> top = topEntries(topics, 12);
            for (int i = 0; i < top.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(top.get(i).getKey());
            }
        }
        return sb.toString().trim();
    }

    public static void clearTasteProfile(@NonNull Context context) {
        prefs(context).edit()
                .remove(KEY_CHANNEL_SCORES)
                .remove(KEY_TOPIC_SCORES)
                .apply();
    }

    @NonNull
    public static String statusSummary(@NonNull Context context) {
        int ch = getBlockedChannels(context).size();
        int kw = getBlockedKeywords(context).size();
        String taste = isTasteEnabled(context) ? "Local AI on" : "Local AI off";
        return taste + " · " + ch + " channels, " + kw + " keywords blocked";
    }

    private static List<String> extractTokens(@Nullable String title) {
        List<String> tokens = new ArrayList<>();
        if (title == null || title.isEmpty()) return tokens;
        String[] parts = title.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+");
        for (String part : parts) {
            if (part.length() >= 3 && part.length() <= 24 && !STOP_WORDS.contains(part)) {
                tokens.add(part);
            }
        }
        return tokens;
    }

    private static List<String> readList(SharedPreferences p, String key) {
        String raw = p.getString(key, null);
        List<String> out = new ArrayList<>();
        if (raw == null || raw.isEmpty()) return out;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                String v = safeTrim(arr.optString(i, ""));
                if (!v.isEmpty()) out.add(v);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static void addItems(SharedPreferences p, String key, @Nullable String csv) {
        if (csv == null || csv.trim().isEmpty()) return;
        Set<String> existing = new LinkedHashSet<>(readList(p, key));
        Set<String> lowerSeen = new HashSet<>();
        for (String s : existing) lowerSeen.add(s.toLowerCase(Locale.ROOT));
        for (String part : csv.split("[,\\n]+")) {
            String trimmed = safeTrim(part);
            if (!trimmed.isEmpty() && lowerSeen.add(trimmed.toLowerCase(Locale.ROOT))) {
                existing.add(trimmed);
            }
        }
        JSONArray arr = new JSONArray();
        for (String s : existing) arr.put(s);
        p.edit().putString(key, arr.toString()).apply();
    }

    private static void removeItem(SharedPreferences p, String key, @Nullable String target) {
        if (target == null) return;
        String t = target.trim().toLowerCase(Locale.ROOT);
        JSONArray arr = new JSONArray();
        for (String s : readList(p, key)) {
            if (!s.toLowerCase(Locale.ROOT).equals(t)) {
                arr.put(s);
            }
        }
        p.edit().putString(key, arr.toString()).apply();
    }

    private static Map<String, Integer> readScores(SharedPreferences p, String key) {
        Map<String, Integer> map = new HashMap<>();
        String raw = p.getString(key, null);
        if (raw == null || raw.isEmpty()) return map;
        try {
            JSONObject obj = new JSONObject(raw);
            Iterator<String> it = obj.keys();
            while (it.hasNext()) {
                String k = it.next();
                int v = obj.optInt(k, 0);
                if (v > 0) map.put(k, v);
            }
        } catch (Exception ignored) {
        }
        return map;
    }

    private static String writeScores(Map<String, Integer> map) {
        JSONObject obj = new JSONObject();
        try {
            for (Map.Entry<String, Integer> e : map.entrySet()) {
                obj.put(e.getKey(), e.getValue());
            }
        } catch (Exception ignored) {
        }
        return obj.toString();
    }

    private static void trimScores(Map<String, Integer> map, int max) {
        if (map.size() <= max) return;
        List<Map.Entry<String, Integer>> sorted = topEntries(map, max);
        map.clear();
        for (Map.Entry<String, Integer> e : sorted) {
            map.put(e.getKey(), e.getValue());
        }
    }

    private static List<Map.Entry<String, Integer>> topEntries(Map<String, Integer> map, int limit) {
        List<Map.Entry<String, Integer>> list = new ArrayList<>(map.entrySet());
        Collections.sort(list, (a, b) -> Integer.compare(b.getValue(), a.getValue()));
        return list.size() > limit ? list.subList(0, limit) : list;
    }

    private static String safeTrim(@Nullable String s) {
        return s == null ? "" : s.trim();
    }

    private static String lower(@Nullable String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }

    private static final class ScoredVideo {
        final Video video;
        final int score;
        final int originalIndex;

        ScoredVideo(Video video, int score, int originalIndex) {
            this.video = video;
            this.score = score;
            this.originalIndex = originalIndex;
        }
    }
}
