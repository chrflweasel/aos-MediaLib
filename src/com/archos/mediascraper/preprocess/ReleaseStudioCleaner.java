// Copyright 2026 Nova Fork Contributors
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package com.archos.mediascraper.preprocess;

import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Strips known Russian/CIS dubbing studio names and voiceover tags from parsed media titles
 * without truncating downstream season/episode markers.
 */
public final class ReleaseStudioCleaner {

    /** Legacy comma-separated preference key kept for automatic one-time migration. */
    public static final String PREF_CUSTOM_STUDIOS = "scraper_custom_release_studios";

    /** Newline-separated list storing all active studios (built-in and user-added). */
    public static final String PREF_STUDIOS_LIST = "scraper_release_studios_list";

    private static final int REGEX_FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
    private static final String TOKEN_BOUNDARY_START = "(?<![\\p{L}\\p{N}])";
    private static final String TOKEN_BOUNDARY_END = "(?![\\p{L}\\p{N}])";
    private static final Pattern MULTI_SPACE = Pattern.compile("\\s+");
    private static final Pattern EDGE_SEPARATORS = Pattern.compile("^[\\s\\-_.,:;|]+|[\\s\\-_.,:;|]+$");

    // Conservative built-in list avoiding generic words that commonly occur in real titles.
    private static final List<String> DEFAULT_STUDIOS = Collections.unmodifiableList(Arrays.asList(
            "Red Head Sound",
            "Ред Хед Саунд",
            "RHS",
            "HDrezka Studio",
            "HDrezka",
            "ХДрезка",
            "LostFilm",
            "Lost Film",
            "Лостфильм",
            "ColdFilm",
            "Cold Film",
            "колдфильм",
            "AlexFilm",
            "Alex Film",
            "Алексфильм",
            "NewStudio",
            "Ньюстудио",
            "New Station",
            "BaibaKo TV",
            "BaibaKo",
            "Байбако",
            "Jaskier",
            "Яскир",
            "Кубик в Кубе",
            "Kubik v Kube",
            "Кураж-Бамбей",
            "Кураж Бамбей",
            "Сыендук",
            "Syenduk",
            "TVShows",
            "ТВШоус",
            "ТВ Шоус",
            "Flarrow Films",
            "FlarrowFilms",
            "RuDub",
            "LineFilm",
            "IdeaFilm",
            "Novamedia",
            "ViruseProject",
            "Ultradox",
            "Sunshine Studio",
            "Gears Media",
            "OmskBird",
            "Kerob",
            "AniDUB",
            "АниДаб",
            "AniLibria",
            "АниЛибрия",
            "AniStar",
            "AnimeVost",
            "SHIZA Project",
            "Студийная Банда",
            "StudioBand",
            "DreamCast",
            "Dream Cast",
            "Дримкаст",
            "Амедиатека",
            "Amediateka",
            "Амедиа",
            "AMEDIA",
            "Невафильм",
            "Мосфильм-Мастер",
            "Студия Пифагор",
            "Paramount Comedy",
            "Sony Sci-Fi",
            "Профессиональный дубляж",
            "Официальный дубляж",
            "Полный дубляж",
            "Русский дубляж",
            "Дубляж",
            "Профессиональный многоголосый",
            "Многоголосый закадровый",
            "Многоголосый",
            "Двухголосый",
            "Одноголосый",
            "Закадровый",
            "В озвучке",
            "Озвучка",
            "Озвучено"
    ));

    private static final Set<String> DEFAULT_STUDIOS_LOWER = buildLowerSet(DEFAULT_STUDIOS);

    private static volatile List<String> sActiveStudios = DEFAULT_STUDIOS;
    private static volatile List<Pattern> sActivePatterns = compilePatterns(DEFAULT_STUDIOS);

    private ReleaseStudioCleaner() {
        // utility class
    }

    public static List<String> getDefaultStudios() {
        return DEFAULT_STUDIOS;
    }

    public static boolean isDefaultStudio(String studio) {
        if (studio == null) return false;
        return DEFAULT_STUDIOS_LOWER.contains(normalizeEntry(studio).toLowerCase(Locale.ROOT));
    }

    public static List<String> getActiveStudios() {
        return sActiveStudios;
    }

    /**
     * Replaces the active studio list with the supplied entries (deduplicated case-insensitively
     * while preserving order) and recompiles matching patterns.
     */
    public static synchronized void setActiveStudios(List<String> studios) {
        List<String> normalized = deduplicatePreservingOrder(studios);
        sActiveStudios = Collections.unmodifiableList(normalized);
        sActivePatterns = compilePatterns(normalized);
    }

    /**
     * Merges user-configured studio names (separated by comma, semicolon, or newline)
     * with the built-in default list and recompiles matching patterns.
     */
    public static synchronized void setCustomStudios(String rawList) {
        List<String> merged = new ArrayList<>();
        if (rawList != null && !rawList.trim().isEmpty()) {
            merged.addAll(parseLegacyList(rawList));
        }
        merged.addAll(DEFAULT_STUDIOS);
        setActiveStudios(merged);
    }

    /**
     * Loads the active studio list from SharedPreferences. If {@link #PREF_STUDIOS_LIST} has not
     * been created yet, initializes it with {@link #DEFAULT_STUDIOS} plus any entries migrated
     * from the legacy {@link #PREF_CUSTOM_STUDIOS} preference.
     */
    public static synchronized void loadFromPreferences(SharedPreferences prefs) {
        if (prefs == null) {
            setActiveStudios(DEFAULT_STUDIOS);
            return;
        }
        if (prefs.contains(PREF_STUDIOS_LIST)) {
            String stored = prefs.getString(PREF_STUDIOS_LIST, "");
            setActiveStudios(parseNewlineList(stored));
            return;
        }
        List<String> migrated = new ArrayList<>();
        String legacy = prefs.getString(PREF_CUSTOM_STUDIOS, "");
        if (legacy != null && !legacy.trim().isEmpty()) {
            migrated.addAll(parseLegacyList(legacy));
        }
        migrated.addAll(DEFAULT_STUDIOS);
        List<String> deduplicated = deduplicatePreservingOrder(migrated);
        persistList(prefs, deduplicated);
        setActiveStudios(deduplicated);
    }

    /**
     * Adds a single studio name to the top of the active list and persists it immediately.
     * Returns {@code false} if the entry is blank or already present (case-insensitive).
     */
    public static synchronized boolean addStudio(SharedPreferences prefs, String studio) {
        String normalized = normalizeEntry(studio);
        if (normalized.isEmpty()) {
            return false;
        }
        String key = normalized.toLowerCase(Locale.ROOT);
        List<String> updated = new ArrayList<>(sActiveStudios);
        for (String existing : updated) {
            if (existing.toLowerCase(Locale.ROOT).equals(key)) {
                return false;
            }
        }
        updated.add(0, normalized);
        persistList(prefs, updated);
        setActiveStudios(updated);
        return true;
    }

    /**
     * Removes a studio name (case-insensitive) from the active list and persists immediately.
     */
    public static synchronized boolean removeStudio(SharedPreferences prefs, String studio) {
        String normalized = normalizeEntry(studio);
        if (normalized.isEmpty()) {
            return false;
        }
        String key = normalized.toLowerCase(Locale.ROOT);
        List<String> updated = new ArrayList<>(sActiveStudios.size());
        boolean removed = false;
        for (String existing : sActiveStudios) {
            if (!removed && existing.toLowerCase(Locale.ROOT).equals(key)) {
                removed = true;
                continue;
            }
            updated.add(existing);
        }
        if (!removed) {
            return false;
        }
        persistList(prefs, updated);
        setActiveStudios(updated);
        return true;
    }

    /**
     * Restores the built-in default studio list and persists immediately.
     */
    public static synchronized void resetToDefaults(SharedPreferences prefs) {
        persistList(prefs, DEFAULT_STUDIOS);
        setActiveStudios(DEFAULT_STUDIOS);
    }

    /**
     * Removes known release/dubbing studio tags from a title string.
     * Returns the trimmed original input if stripping would leave an empty string.
     */
    public static String stripReleaseStudios(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        String originalTrimmed = input.trim();
        if (originalTrimmed.isEmpty()) {
            return originalTrimmed;
        }

        String cleaned = input;
        for (Pattern pattern : sActivePatterns) {
            cleaned = pattern.matcher(cleaned).replaceAll(" ");
        }
        cleaned = MULTI_SPACE.matcher(cleaned).replaceAll(" ");
        cleaned = EDGE_SEPARATORS.matcher(cleaned).replaceAll("").trim();
        return cleaned.isEmpty() ? originalTrimmed : cleaned;
    }

    private static void persistList(SharedPreferences prefs, List<String> studios) {
        if (prefs == null) return;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < studios.size(); i++) {
            if (i > 0) sb.append('\n');
            sb.append(studios.get(i));
        }
        prefs.edit().putString(PREF_STUDIOS_LIST, sb.toString()).apply();
    }

    private static List<String> parseLegacyList(String rawList) {
        List<String> result = new ArrayList<>();
        if (rawList == null) return result;
        String[] parts = rawList.split("[,;\\r\\n]+");
        for (String part : parts) {
            String normalized = normalizeEntry(part);
            if (!normalized.isEmpty()) {
                result.add(normalized);
            }
        }
        return result;
    }

    private static List<String> parseNewlineList(String stored) {
        List<String> result = new ArrayList<>();
        if (stored == null || stored.isEmpty()) return result;
        String[] parts = stored.split("[\\r\\n]+");
        for (String part : parts) {
            String normalized = normalizeEntry(part);
            if (!normalized.isEmpty()) {
                result.add(normalized);
            }
        }
        return result;
    }

    private static String normalizeEntry(String entry) {
        if (entry == null) return "";
        return MULTI_SPACE.matcher(entry.trim()).replaceAll(" ");
    }

    private static Set<String> buildLowerSet(List<String> entries) {
        Set<String> set = new HashSet<>(entries.size());
        for (String entry : entries) {
            set.add(normalizeEntry(entry).toLowerCase(Locale.ROOT));
        }
        return Collections.unmodifiableSet(set);
    }

    private static List<String> deduplicatePreservingOrder(List<String> entries) {
        if (entries == null || entries.isEmpty()) {
            return new ArrayList<>();
        }
        Set<String> seen = new LinkedHashSet<>();
        List<String> unique = new ArrayList<>(entries.size());
        for (String entry : entries) {
            String normalized = normalizeEntry(entry);
            if (normalized.isEmpty()) continue;
            if (seen.add(normalized.toLowerCase(Locale.ROOT))) {
                unique.add(normalized);
            }
        }
        return unique;
    }

    private static List<Pattern> compilePatterns(List<String> entries) {
        // Match longer phrases before shorter prefixes to avoid leaving partial tokens behind.
        List<String> sorted = new ArrayList<>(deduplicatePreservingOrder(entries));
        sorted.sort((a, b) -> Integer.compare(b.length(), a.length()));

        List<Pattern> patterns = new ArrayList<>(sorted.size());
        for (String entry : sorted) {
            String[] tokens = entry.split("[\\s._-]+");
            StringBuilder regex = new StringBuilder(TOKEN_BOUNDARY_START);
            boolean first = true;
            for (String token : tokens) {
                if (token.isEmpty()) continue;
                if (!first) {
                    regex.append("[\\s._-]+");
                }
                regex.append(Pattern.quote(token));
                first = false;
            }
            if (first) continue;
            regex.append(TOKEN_BOUNDARY_END);
            patterns.add(Pattern.compile(regex.toString(), REGEX_FLAGS));
        }
        return Collections.unmodifiableList(patterns);
    }
}
