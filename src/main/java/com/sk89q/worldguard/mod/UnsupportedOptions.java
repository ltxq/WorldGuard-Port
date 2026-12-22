package com.sk89q.worldguard.mod;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;

/** Bukkit WorldGuard options that are read from config.yml but have nothing to act on in Fabric 1.20.1. */
public final class UnsupportedOptions {
    /** Only options that are off (or an empty list) by default; remove a key once it works. */
    private static final List<String> KEYS = List.of(
        "event-handling.block-entity-spawns-with-untraceable-cause",
        "protection.remove-infinite-stacks",
        "sniffer-egg.disable-creature-trampling",
        "sniffer-egg.disable-player-trampling");

    private UnsupportedOptions() {}

    /** @param property looks up a key; null when it is not set */
    public static List<String> find(Function<String, Object> property) {
        return KEYS.stream().filter(key -> isOn(property.apply(key))).toList();
    }

    private static boolean isOn(Object value) {
        return Boolean.TRUE.equals(value) || (value instanceof Collection<?> list && !list.isEmpty());
    }
}
