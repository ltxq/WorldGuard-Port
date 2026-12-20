package com.sk89q.worldguard.mod;

/**
 * Implemented on ServerPlayer by a mixin so the client's language can be read on 1.20.1.
 */
public interface LanguageHolder {

    /** The language the client last sent, such as {@code th_th}, or null if not received yet. */
    String worldguard$getLanguage();

}
