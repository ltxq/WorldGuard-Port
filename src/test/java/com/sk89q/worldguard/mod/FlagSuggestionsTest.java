package com.sk89q.worldguard.mod;

import com.sk89q.worldguard.protection.flags.Flags;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FlagSuggestionsTest {

    @Test
    void weatherUsesWorldEditIds() {
        assertEquals(List.of("thunder_storm"), FlagSuggestions.values(Flags.WEATHER_LOCK, "th"));
    }

    @Test
    void timeLockSuggestsTicks() {
        assertEquals(List.of("0", "6000", "12000", "18000"), FlagSuggestions.values(Flags.TIME_LOCK, ""));
    }

    @Test
    void stateFlagPrefix() {
        assertEquals(List.of("deny"), FlagSuggestions.values(Flags.PVP, "d"));
    }

    @Test
    void stripsWorldOption() {
        assertArrayEquals(new String[]{"flag", "__global__", "pvp", ""},
                FlagSuggestions.positionalArgs(new String[]{"flag", "-w", "world", "__global__", "pvp", ""}));
    }

    @Test
    void keepsTrailingPartialWord() {
        assertArrayEquals(new String[]{"flag", "home", "p"},
                FlagSuggestions.positionalArgs(new String[]{"flag", "-e", "home", "p"}));
    }

    @Test
    void worldOptionValueIsFound() {
        assertEquals("world_nether", FlagSuggestions.optionValue(new String[]{"flag", "-w", "world_nether", "home", ""}, "-w"));
        assertNull(FlagSuggestions.optionValue(new String[]{"flag", "home", ""}, "-w"));
    }

    @Test
    void typingWorldOptionValueIsDetected() {
        assertEquals("-w", FlagSuggestions.optionBeingTyped(new String[]{"flag", "-w", "wor"}));
        assertEquals("-g", FlagSuggestions.optionBeingTyped(new String[]{"flag", "home", "-g", ""}));
        assertNull(FlagSuggestions.optionBeingTyped(new String[]{"flag", "-w", "world", ""}));
        assertNull(FlagSuggestions.optionBeingTyped(new String[]{"flag", "home", "p"}));
    }
}
