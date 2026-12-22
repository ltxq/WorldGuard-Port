package com.sk89q.worldguard.mod;

/** The weather.* switches of config.yml. Like on Bukkit, disable-* wins over always-*. */
public final class WeatherRules {
    private WeatherRules() {}

    public static boolean raining(boolean raining, boolean alwaysRaining, boolean alwaysThundering, boolean disableWeather) {
        return !disableWeather && (raining || alwaysRaining || alwaysThundering);
    }

    public static boolean thundering(boolean thundering, boolean alwaysThundering, boolean disableWeather, boolean disableThunder) {
        return !disableWeather && !disableThunder && (thundering || alwaysThundering);
    }
}
