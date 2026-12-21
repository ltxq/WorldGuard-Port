package com.sk89q.worldguard.mod;

import net.minecraft.server.level.ServerPlayer;

/**
 * Chat messages sent by the mod itself, in the language this jar was built for.
 */
public final class WorldGuardLang {
    private static final LangBundle BUNDLE = LangBundle.load(LangBundle.buildLocale());

    private WorldGuardLang() {
    }

    /**
     * The message for key in the build language, formatted with args. The player is kept in the
     * signature for callers but no longer changes the language.
     */
    public static String get(ServerPlayer player, String key, Object... args) {
        return BUNDLE.get(key, args);
    }
}
