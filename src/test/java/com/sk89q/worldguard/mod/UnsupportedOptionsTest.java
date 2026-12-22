package com.sk89q.worldguard.mod;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class UnsupportedOptionsTest {

    @Test
    void reportsOnlyOptionsWithoutAnEffect() {
        Map<String, Object> config = Map.of(
            "protection.remove-infinite-stacks", true,
            "dynamics.snow-fall-blocks", List.of("minecraft:stone"));
        assertEquals(List.of("protection.remove-infinite-stacks"),
            UnsupportedOptions.find(config::get));
    }

    @Test
    void ignoresOptionsThatAreOffEmptyOrSupported() {
        Map<String, Object> config = Map.of(
            "protection.remove-infinite-stacks", false,
            "sniffer-egg.disable-player-trampling", List.of(),
            "player-damage.disable-fall-damage", true);
        assertEquals(List.of(), UnsupportedOptions.find(config::get));
    }
}
