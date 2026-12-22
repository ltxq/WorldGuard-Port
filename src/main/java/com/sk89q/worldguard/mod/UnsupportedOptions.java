package com.sk89q.worldguard.mod;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;

/** Bukkit WorldGuard options that are read from config.yml but do nothing in this mod yet. */
public final class UnsupportedOptions {
    /** Only options that are off (or an empty list) by default; remove a key once it works. */
    private static final List<String> KEYS = List.of(
        "build-permission-nodes.enable",
        "event-handling.block-entity-spawns-with-untraceable-cause",
        "protection.remove-infinite-stacks",
        "gameplay.disable-conduit-effects",
        "simulation.sponge.enable",
        "default.pumpkin-scuba",
        "default.disable-health-regain",
        "physics.no-physics-gravel",
        "physics.no-physics-sand",
        "physics.vine-like-rope-ladders",
        "physics.allow-portal-anywhere",
        "physics.disable-water-damage-blocks",
        "fire.disable-fire-spread-blocks",
        "fire.lava-spread-blocks",
        "mobs.block-enderdragon-portal-creation",
        "mobs.anti-wolf-dumbness",
        "mobs.block-zombie-door-destruction",
        "mobs.block-vehicle-entry",
        "player-damage.teleport-on-suffocation",
        "player-damage.teleport-on-void-falling",
        "player-damage.reset-fall-on-void-teleport",
        "player-damage.disable-death-messages",
        "turtle-egg.disable-creature-trampling",
        "turtle-egg.disable-player-trampling",
        "sniffer-egg.disable-creature-trampling",
        "sniffer-egg.disable-player-trampling",
        "weather.prevent-lightning-strike-blocks",
        "weather.disable-lightning-strike-fire",
        "weather.disable-pig-zombification",
        "weather.disable-villager-witchification",
        "weather.disable-powered-creepers",
        "dynamics.disable-sculk-growth",
        "dynamics.disable-coral-block-fade",
        "dynamics.snow-fall-blocks",
        "regions.invincibility-removes-mobs",
        "regions.high-frequency-flags",
        "regions.protect-against-liquid-flow");

    private UnsupportedOptions() {}

    /** @param property looks up a key; null when it is not set */
    public static List<String> find(Function<String, Object> property) {
        return KEYS.stream().filter(key -> isOn(property.apply(key))).toList();
    }

    private static boolean isOn(Object value) {
        return Boolean.TRUE.equals(value) || (value instanceof Collection<?> list && !list.isEmpty());
    }
}
