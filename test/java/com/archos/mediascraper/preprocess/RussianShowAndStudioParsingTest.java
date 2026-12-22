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

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import com.archos.mediascraper.AutoScrapeService;
import com.archos.mediascraper.EpisodeTags;
import com.archos.mediascraper.ScrapeDetailResult;
import com.archos.mediascraper.ScrapeStatus;
import com.archos.mediascraper.ShowTags;

import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class RussianShowAndStudioParsingTest {

    @After
    public void tearDown() {
        ReleaseStudioCleaner.setCustomStudios("");
    }

    private static SearchInfo parse(String path) {
        return SearchPreprocessor.instance().parseFileBased(Uri.parse(path), null);
    }

    private static TvShowSearchInfo assertTvShow(String path, String expectedShow, int expectedSeason, int expectedEpisode) {
        SearchInfo info = parse(path);
        assertTrue("Expected TvShowSearchInfo for " + path + " but got " + info.getClass().getSimpleName()
                + " (" + info.getSearchSuggestion() + ")", info instanceof TvShowSearchInfo);
        TvShowSearchInfo tv = (TvShowSearchInfo) info;
        assertEquals("Show name mismatch for " + path, expectedShow, tv.getShowName());
        assertEquals("Season mismatch for " + path, expectedSeason, tv.getSeason());
        assertEquals("Episode mismatch for " + path, expectedEpisode, tv.getEpisode());
        return tv;
    }

    @Test
    public void parsesUserExampleWithStudioAndRussianSeasonEpisode() {
        assertTvShow(
                "file:///storage/Downloads/Третий лишний Red Head Sound Сезон 1 - Эпизод 1 1080p 2vkdx.mp4",
                "Третий лишний", 1, 1);
    }

    @Test
    public void parsesRealDeviceExamplesFromDownloadFolder() {
        assertTvShow(
                "file:///storage/emulated/0/Download/Убийства в одном здании колдфильм (Coldfilm) Сезон 6 - Эпизод 4 1080p h1zyb-1.mp4",
                "Убийства в одном здании", 6, 4);
        assertTvShow(
                "file:///storage/emulated/0/Download/Хрустальное озеро Амедиа (Amedia) Сезон 1 - Эпизод 7 1080p 2ckyb.mp4",
                "Хрустальное озеро", 1, 7);
        assertTvShow(
                "file:///storage/emulated/0/Download/Я встречаюсь с тёмным призывателем DreamCast Сезон 1 - Эпизод 12 1080p q1rz4.mp4",
                "Я встречаюсь с тёмным призывателем", 1, 12);
        assertTvShow(
                "file:///storage/emulated/0/Download/Братья Дубляж (18+) Сезон 1 - Эпизод 3 1080p feui9.mp4",
                "Братья", 1, 3);
    }

    @Test
    public void parsesVariousRussianEpisodeNumberingFormats() {
        assertTvShow("file:///Shows/Очень странные дела Сезон 01 Серия 01.mp4",
                "Очень странные дела", 1, 1);
        assertTvShow("file:///Shows/Очень странные дела HDrezka Studio 4 сезон 2 серия 1080p.mkv",
                "Очень странные дела", 4, 2);
        assertTvShow("file:///Shows/Пацаны LostFilm 1 сезон - эпизод 5.mp4",
                "Пацаны", 1, 5);
        assertTvShow("file:///Shows/Офис Кубик в Кубе Сезон 2 07 серия.mkv",
                "Офис", 2, 7);
        assertTvShow("file:///Shows/Во все тяжкие - 05 серия.mp4",
                "Во все тяжкие", 1, 5);
        assertTvShow("file:///Shows/Чернобыль Эпизод 03.mp4",
                "Чернобыль", 1, 3);
        assertTvShow("file:///Shows/Друзья Сез 2 Сер 9 ColdFilm.mp4",
                "Друзья", 2, 9);
    }

    @Test
    public void parsesRussianFolderPathStructure() {
        assertTvShow("file:///Shows/Третий лишний Red Head Sound/Сезон 1/Эпизод 3.mp4",
                "Третий лишний", 1, 3);
        assertTvShow("file:///Shows/Очень странные дела/Сезон 2/Серия 04.mkv",
                "Очень странные дела", 2, 4);
    }

    @Test
    public void stripsStudioWhilePreservingYear() {
        TvShowSearchInfo tv = assertTvShow(
                "file:///Shows/Третий лишний 2024 Red Head Sound Сезон 1 - Эпизод 1.mp4",
                "Третий лишний", 1, 1);
        assertEquals("2024", tv.getFirstAiredYear());
    }

    @Test
    public void stripsStudioFromMovieTitles() {
        SearchInfo info = parse("file:///Movies/Дюна Часть вторая Red Head Sound 2024 1080p.mkv");
        assertTrue("Expected MovieSearchInfo but got " + info.getClass().getSimpleName(), info instanceof MovieSearchInfo);
        MovieSearchInfo movie = (MovieSearchInfo) info;
        assertEquals("Дюна Часть вторая", movie.getName());
        assertEquals("2024", movie.getYear());
    }

    @Test
    public void stripsUserConfiguredCustomStudios() {
        ReleaseStudioCleaner.setCustomStudios("My Custom Dub, СуперСтудия; Another.Group\nTest Voice");
        assertTvShow(
                "file:///Shows/Третий лишний СуперСтудия Сезон 1 - Эпизод 2.mp4",
                "Третий лишний", 1, 2);
        assertTvShow(
                "file:///Shows/Some Show My Custom Dub S01E03.mkv",
                "Some Show", 1, 3);
        assertTvShow(
                "file:///Shows/Другой сериал Test Voice Сезон 2 - Эпизод 4.mp4",
                "Другой сериал", 2, 4);
    }

    @Test
    public void managesStudioListInSharedPreferencesWithMigrationAndCrud() {
        Context context = ApplicationProvider.getApplicationContext();
        SharedPreferences prefs = context.getSharedPreferences("studio_test_prefs", Context.MODE_PRIVATE);
        prefs.edit().clear().putString(ReleaseStudioCleaner.PREF_CUSTOM_STUDIOS, "МояСтудия, OldDub").commit();

        ReleaseStudioCleaner.loadFromPreferences(prefs);
        assertTrue(prefs.contains(ReleaseStudioCleaner.PREF_STUDIOS_LIST));
        assertTrue(ReleaseStudioCleaner.getActiveStudios().contains("МояСтудия"));
        assertTrue(ReleaseStudioCleaner.getActiveStudios().contains("OldDub"));
        assertTrue(ReleaseStudioCleaner.getActiveStudios().contains("Red Head Sound"));

        assertTrue(ReleaseStudioCleaner.addStudio(prefs, "НоваяСтудия"));
        assertFalse(ReleaseStudioCleaner.addStudio(prefs, "новаястудия"));
        assertEquals("НоваяСтудия", ReleaseStudioCleaner.getActiveStudios().get(0));
        assertTvShow("file:///Shows/Третий лишний НоваяСтудия Сезон 1 - Эпизод 5.mp4",
                "Третий лишний", 1, 5);

        assertTrue(ReleaseStudioCleaner.removeStudio(prefs, "НоваяСтудия"));
        assertFalse(ReleaseStudioCleaner.getActiveStudios().contains("НоваяСтудия"));

        // Removing a built-in studio also persists across reloads.
        assertTrue(ReleaseStudioCleaner.removeStudio(prefs, "RHS"));
        ReleaseStudioCleaner.loadFromPreferences(prefs);
        assertFalse(ReleaseStudioCleaner.getActiveStudios().contains("RHS"));

        // Reset restores all built-in entries and drops custom ones.
        ReleaseStudioCleaner.resetToDefaults(prefs);
        assertTrue(ReleaseStudioCleaner.getActiveStudios().contains("RHS"));
        assertFalse(ReleaseStudioCleaner.getActiveStudios().contains("МояСтудия"));
        assertEquals(ReleaseStudioCleaner.getDefaultStudios().size(), ReleaseStudioCleaner.getActiveStudios().size());
    }

    @Test
    public void groupsUnmatchedTvEpisodesUnderDeterministicLocalShow() {
        Uri uri2 = Uri.parse("file:///storage/emulated/0/Download/LEGO City Город Без Границ Дубляж Сезон 2 - Эпизод 2 1080p sxq2x.mp4");
        Uri uri3 = Uri.parse("file:///storage/emulated/0/Download/LEGO City Город Без Границ Дубляж Сезон 2 - Эпизод 3 1080p i5r0l.mp4");
        Uri uri4 = Uri.parse("file:///storage/emulated/0/Download/LEGO City Город Без Границ Дубляж Сезон 2 - Эпизод 4 1080p eib0x.mp4");

        TvShowSearchInfo info2 = assertTvShow(uri2.toString(), "LEGO City Город Без Границ", 2, 2);
        TvShowSearchInfo info3 = assertTvShow(uri3.toString(), "LEGO City Город Без Границ", 2, 3);
        TvShowSearchInfo info4 = assertTvShow(uri4.toString(), "LEGO City Город Без Границ", 2, 4);

        EpisodeTags ep2 = AutoScrapeService.buildLocalPlaceholderEpisodeTags(info2, uri2);
        EpisodeTags ep3 = AutoScrapeService.buildLocalPlaceholderEpisodeTags(info3, uri3);
        EpisodeTags ep4 = AutoScrapeService.buildLocalPlaceholderEpisodeTags(info4, uri4);

        assertNotNull(ep2);
        assertNotNull(ep3);
        assertNotNull(ep4);
        assertTrue(AutoScrapeService.isLocalPlaceholderOnlineId(ep2.getShowTags().getOnlineId()));
        assertEquals("LEGO City Город Без Границ", ep2.getShowTags().getTitle());
        assertEquals(ep2.getShowTags().getOnlineId(), ep3.getShowTags().getOnlineId());
        assertEquals(ep2.getShowTags().getOnlineId(), ep4.getShowTags().getOnlineId());
        assertEquals("S02E02", ep2.getTitle());
        assertEquals("S02E03", ep3.getTitle());
        assertEquals("S02E04", ep4.getTitle());
        assertEquals(AutoScrapeService.computeLocalShowOnlineId("LEGO City"),
                AutoScrapeService.computeLocalShowOnlineId("lego city"));
        assertNotEquals(ep2.getShowTags().getOnlineId(),
                AutoScrapeService.computeLocalShowOnlineId("Аватар Семь пристанищ"));
    }

    @Test
    public void preservesMatchedShowWhenTmdbSeasonLacksHighEpisodeNumber() {
        Uri uri = Uri.parse("file:///storage/emulated/0/Movies/Paddington/the adventures of paddington bear s1e41 360p fckaq.mp4");
        TvShowSearchInfo info = assertTvShow(uri.toString(), "the adventures of paddington bear", 1, 41);

        ShowTags showTags = new ShowTags();
        showTags.setOnlineId(11732L);
        showTags.setTitle("The Adventures of Paddington Bear");
        EpisodeTags unmatchedEp = new EpisodeTags();
        unmatchedEp.setShowTags(showTags);
        unmatchedEp.setSeason(1);
        unmatchedEp.setEpisode(41);
        unmatchedEp.setTitle(null);

        ScrapeDetailResult input = new ScrapeDetailResult(unmatchedEp, false, null, ScrapeStatus.OKAY, null);
        // Simulate AutoScrapeService fallback when TMDb returns the show but lacks episode 41.
        // Call via reflection because resolveUnmatchedTvEpisodeResult is package-private in mediascraper.
        ScrapeDetailResult resolved = invokeResolve(input, info, uri);
        assertNotNull(resolved);
        assertTrue(resolved.tag instanceof EpisodeTags);
        EpisodeTags out = (EpisodeTags) resolved.tag;
        assertEquals(11732L, out.getShowTags().getOnlineId());
        assertEquals("The Adventures of Paddington Bear", out.getShowTags().getTitle());
        assertEquals("S01E41", out.getTitle());

        // Network errors must not produce a local placeholder.
        ScrapeDetailResult netErr = new ScrapeDetailResult(null, false, null, ScrapeStatus.ERROR_NETWORK, null);
        ScrapeDetailResult netResolved = invokeResolve(netErr, info, uri);
        assertNull(netResolved.tag);
        assertEquals(ScrapeStatus.ERROR_NETWORK, netResolved.status);
    }

    private static ScrapeDetailResult invokeResolve(ScrapeDetailResult result, SearchInfo info, Uri fileUri) {
        try {
            java.lang.reflect.Method m = AutoScrapeService.class.getDeclaredMethod(
                    "resolveUnmatchedTvEpisodeResult", ScrapeDetailResult.class, SearchInfo.class, Uri.class);
            m.setAccessible(true);
            return (ScrapeDetailResult) m.invoke(null, result, info, fileUri);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    public void stripsStudioInSceneMovieMatcher() {
        SearchInfo info = parse("file:///Movies/The.Movie.HDrezka.Studio.2023.1080p.WEB-DL.mkv");
        assertTrue("Expected MovieSearchInfo but got " + info.getClass().getSimpleName(), info instanceof MovieSearchInfo);
        MovieSearchInfo movie = (MovieSearchInfo) info;
        assertEquals("The Movie", movie.getName());
        assertEquals("2023", movie.getYear());
    }

    @Test
    public void keepsNormalTitlesAndAvoidsFalsePositives() {
        assertTvShow("file:///Shows/The.Wire.S01E05.1080p.mkv", "The Wire", 1, 5);
        SearchInfo movie = parse("file:///Movies/Интерстеллар 2014 1080p.mkv");
        assertTrue(movie instanceof MovieSearchInfo);
        assertEquals("Интерстеллар", ((MovieSearchInfo) movie).getName());
        assertEquals("2014", ((MovieSearchInfo) movie).getYear());

        // Studio-only input must never collapse to an empty string.
        assertEquals("Red Head Sound", ReleaseStudioCleaner.stripReleaseStudios("Red Head Sound"));

        // Words containing a studio acronym as a substring must not be altered.
        assertEquals("Earthshade", ReleaseStudioCleaner.stripReleaseStudios("Earthshade"));
        assertNull(SearchPreprocessor.instance().parseFileBased(Uri.parse("file:///Movies/Earthshade.mkv"), null)
                .getClass().getAnnotation(Deprecated.class));
    }
}
