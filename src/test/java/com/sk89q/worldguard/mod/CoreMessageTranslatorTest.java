package com.sk89q.worldguard.mod;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.sk89q.worldedit.util.formatting.text.Component;
import com.sk89q.worldedit.util.formatting.text.TextComponent;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CoreMessageTranslatorTest {
    private final CoreMessageTranslator th = CoreMessageTranslator.load("th_th");

    private static int placeholders(String s) {
        int n = 0;
        for (int i = s.indexOf("%s"); i >= 0; i = s.indexOf("%s", i + 2)) n++;
        return n;
    }

    @Test
    void translatesExact() {
        assertEquals("ข้อมูลพื้นที่", th.translate("Region Info"));
    }

    @Test
    void translatesWithArg() {
        assertEquals("เพิ่มสมาชิกในพื้นที่ 'spawn' แล้ว", th.translate("Region 'spawn' updated with new members."));
    }

    @Test
    void regionNameWithRegexCharsIsKeptLiterally() {
        assertEquals("สร้างพื้นที่ใหม่ชื่อ 'a.b$1\\x' แล้ว", th.translate("A new region has been made named 'a.b$1\\x'."));
    }

    @Test
    void unknownTextUnchanged() {
        assertEquals("Something else", th.translate("Something else"));
    }

    @Test
    void englishBuildIsIdentity() {
        assertEquals("Region Info", CoreMessageTranslator.load("en_us").translate("Region Info"));
    }

    @Test
    void translatesComponentTreeKeepingChildren() {
        Component c = TextComponent.of("Members:").append(TextComponent.of(" Bob"));
        TextComponent out = (TextComponent) th.translate(c);
        assertEquals("สมาชิก:", out.content());
        assertEquals(" Bob", ((TextComponent) out.children().get(0)).content());
    }

    @Test
    void everyTableEntryHasSamePlaceholderCount() throws Exception {
        try (var in = CoreMessageTranslator.class.getResourceAsStream("/lang/core_th_th.json")) {
            Map<String, String> table = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8),
                    new TypeToken<Map<String, String>>() {}.getType());
            assertFalse(table.isEmpty());
            table.forEach((en, thai) -> assertEquals(placeholders(en), placeholders(thai), en));
        }
    }
}
