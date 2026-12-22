package com.sk89q.worldguard.mod;

/** The weather.* switches of config.yml. The always-* options win over the disable-* ones. */
public final class WeatherRules {
    private WeatherRules() {}

    public static boolean raining(boolean raining, boolean alwaysRaining, boolean alwaysThundering, boolean disableWeather) {
        return alwaysRaining || alwaysThundering || (raining && !disableWeather);
    }

    public static boolean thundering(boolean thundering, boolean alwaysThundering, boolean disableWeather, boolean disableThunder) {
        return alwaysThundering || (thundering && !disableWeather && !disableThunder);
    }
}
