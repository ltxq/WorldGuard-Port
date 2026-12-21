package com.sk89q.worldguard.mod.flag;

import com.sk89q.worldguard.protection.flags.StateFlag;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Optional log of every flag decision, for finding out on a live server why something was
 * allowed or denied. Off unless -Dworldguard.flagDebug=true or /wg flagdebug on.
 */
public final class FlagDebug {
    private static final Logger LOGGER = LogManager.getLogger("WorldGuard");
    private static volatile boolean enabled = Boolean.getBoolean("worldguard.flagDebug");

    private FlagDebug() {
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static String format(String actor, String world, int x, int y, int z, List<String> regionIds, FlagDecision d) {
        return "[FlagDebug] " + actor + " " + d.action().name() + " @ " + world + " " + x + "," + y + "," + z
                + " regions=[" + String.join(",", regionIds) + "]"
                + " build=" + stateName(d.buildState()) + " flag=" + stateName(d.flagState())
                + " -> " + (d.allowed() ? "ALLOW" : "DENY") + " (" + d.reason() + ")";
    }

    public static void log(String actor, String world, int x, int y, int z, List<String> regionIds, FlagDecision d) {
        if (enabled) {
            LOGGER.info(format(actor, world, x, y, z, regionIds, d));
        }
    }

    private static String stateName(@Nullable StateFlag.State state) {
        return state == null ? "none" : state.name();
    }
}
