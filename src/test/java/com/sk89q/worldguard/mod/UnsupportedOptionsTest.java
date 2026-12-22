package com.sk89q.worldguard.mod;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class UnsupportedOptionsTest {

    @Test
    void reportsOptionsThatAreSwitchedOn() {
        Map<String, Object> config = Map.of(
            "build-permission-nodes.enable", true,
            "dynamics.snow-fall-blocks", List.of("minecraft:stone"));
        assertEquals(List.of("build-permission-nodes.enable", "dynamics.snow-fall-blocks"),
            UnsupportedOptions.find(config::get));
    }

    @Test
    void ignoresOptionsThatAreOffEmptyOrSupported() {
        Map<String, Object> config = Map.of(
            "build-permission-nodes.enable", false,
            "dynamics.snow-fall-blocks", List.of(),
            "player-damage.disable-fall-damage", true);
        assertEquals(List.of(), UnsupportedOptions.find(config::get));
    }
}
