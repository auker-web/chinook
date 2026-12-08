package com.novatool.flipweather.util;

import static org.junit.Assert.*;

import org.junit.Test;

public class UpdateCheckTest {
    private static String release(String tag) {
        return "{\"url\":\"https://api.github.com/repos/auker-web/chinook/releases/1\","
                + "\"html_url\":\"https://github.com/auker-web/chinook/releases/tag/" + tag + "\","
                + "\"tag_name\": \"" + tag + "\",\"name\":\"Chinook " + tag + "\"}";
    }

    @Test public void readsTagName() {
        assertEquals("v1.0.41", UpdateCheck.tagName(release("v1.0.41")));
        assertNull(UpdateCheck.tagName("{}"));
        assertNull(UpdateCheck.tagName(null));
    }

    @Test public void numericNotStringCompare() {
        assertTrue(UpdateCheck.compare("v1.0.9", "1.0.10") < 0);
        assertTrue(UpdateCheck.compare("1.0.10", "v1.0.9") > 0);
        assertEquals(0, (int) UpdateCheck.compare("v1.0.41", "1.0.41"));
        assertEquals(0, (int) UpdateCheck.compare("1.0", "1.0.0"));
        assertTrue(UpdateCheck.compare("1.1", "1.0.99") > 0);
        assertTrue(UpdateCheck.compare("2.0.0", "1.9.9") > 0);
        assertNull(UpdateCheck.compare("latest", "1.0.41"));
    }

    @Test public void upToDate() {
        String m = UpdateCheck.resultMessage(release("v1.0.41"), "1.0.41");
        assertEquals("You're up to date (1.0.41)", m);
        assertFalse(UpdateCheck.isUpdateAvailable(m));
    }

    @Test public void installedNewerThanGitHubIsUpToDate() {
        assertEquals("You're up to date (1.0.42)",
                UpdateCheck.resultMessage(release("v1.0.41"), "1.0.42"));
    }

    @Test public void updateAvailableShowsLink() {
        String m = UpdateCheck.resultMessage(release("v1.0.42"), "1.0.41");
        assertEquals("Version 1.0.42 is available (you have 1.0.41)\n\nDownload:\n"
                + "https://github.com/auker-web/chinook/releases/latest/download/chinook.apk", m);
        assertTrue(UpdateCheck.isUpdateAvailable(m));
    }

    @Test public void badResponseIsError() {
        assertEquals(UpdateCheck.ERROR, UpdateCheck.resultMessage("{\"message\":\"Not Found\"}", "1.0.41"));
        assertEquals(UpdateCheck.ERROR, UpdateCheck.resultMessage(release("nightly"), "1.0.41"));
    }
}
