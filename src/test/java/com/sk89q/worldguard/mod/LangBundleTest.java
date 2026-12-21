package com.sk89q.worldguard.mod;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LangBundleTest {

    @AfterEach
    void clearProperty() {
        System.clearProperty("worldguard.lang");
    }

    private static int placeholders(String s) {
        int n = 0;
        for (int i = s.indexOf("%s"); i >= 0; i = s.indexOf("%s", i + 2)) n++;
        return n;
    }

    @Test
    void thaiAndEnglishHaveSameKeys() {
        assertEquals(LangBundle.load("en_us").keys(), LangBundle.load("th_th").keys());
    }

    @Test
    void placeholderCountsMatch() {
        LangBundle en = LangBundle.load("en_us");
        LangBundle th = LangBundle.load("th_th");
        for (String key : en.keys()) {
            assertEquals(placeholders(en.get(key)), placeholders(th.get(key)), key);
        }
    }

    @Test
    void formatsArgs() {
        assertEquals("§cYou don't have permission to build here.", LangBundle.load("en_us").get("deny.default", "build here"));
    }

    @Test
    void missingKeyReturnsKey() {
        assertEquals("no.such.key", LangBundle.load("en_us").get("no.such.key"));
    }

    @Test
    void bundleIgnoresClientLocale() {
        System.setProperty("worldguard.lang", "th_th");
        assertEquals("ทุบบล็อกที่นี่", LangBundle.load(LangBundle.buildLocale()).get("what.break"));
    }

    @Test
    void onlyThaiAndEnglishShipped() {
        assertNull(LangBundle.class.getResource("/lang/es_es.json"));
        assertNull(LangBundle.class.getResource("/lang/pt_br.json"));
    }
}
