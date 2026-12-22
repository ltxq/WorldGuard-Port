package com.sk89q.worldguard.mod;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WeatherRulesTest {

    @Test
    void weatherIsUnchangedWithoutOptions() {
        assertTrue(WeatherRules.raining(true, false, false, false));
        assertFalse(WeatherRules.raining(false, false, false, false));
        assertTrue(WeatherRules.thundering(true, false, false, false));
    }

    @Test
    void disableWeatherStopsRainAndThunder() {
        assertFalse(WeatherRules.raining(true, false, false, true));
        assertFalse(WeatherRules.thundering(true, false, true, false));
    }

    @Test
    void disableThunderstormStopsOnlyThunder() {
        assertFalse(WeatherRules.thundering(true, false, false, true));
    }

    @Test
    void alwaysOptionsStartTheWeather() {
        assertTrue(WeatherRules.raining(false, true, false, false));
        assertTrue(WeatherRules.raining(false, false, true, false), "thunder needs rain");
        assertTrue(WeatherRules.thundering(false, true, false, false));
    }

    @Test
    void disableOptionsWinLikeOnBukkit() {
        assertFalse(WeatherRules.raining(true, true, true, true));
        assertFalse(WeatherRules.thundering(true, true, true, false));
        assertFalse(WeatherRules.thundering(true, true, false, true));
    }
}
