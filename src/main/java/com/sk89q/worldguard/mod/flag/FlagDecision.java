package com.sk89q.worldguard.mod.flag;

import com.sk89q.worldguard.protection.flags.StateFlag;

import javax.annotation.Nullable;

/** The outcome of one flag check and why: used for the deny decision and for /wg flagdebug. */
public record FlagDecision(ProtectedAction action, boolean allowed, String reason,
                           @Nullable StateFlag.State buildState, @Nullable StateFlag.State flagState) {
}
