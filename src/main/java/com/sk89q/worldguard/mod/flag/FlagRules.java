package com.sk89q.worldguard.mod.flag;

import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.association.RegionAssociable;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.flags.StateFlag.State;

import javax.annotation.Nullable;

/**
 * Flag decisions using only worldguard-core types, so they can be unit tested without Minecraft.
 */
public final class FlagRules {

    private FlagRules() {
    }

    public static FlagDecision decide(ApplicableRegionSet set, @Nullable RegionAssociable subject,
                                      ProtectedAction action, boolean bypass) {
        if (bypass) {
            return new FlagDecision(action, true, "bypass", null, null);
        }
        StateFlag[] flags = action.flags();
        if (action.check() == ProtectedAction.Check.STATE) {
            State flagState = set.queryState(subject, flags);
            boolean denied = flagState == State.DENY;
            return new FlagDecision(action, !denied, denied ? "flag-deny" : "default-allow", null, flagState);
        }

        State buildState = set.queryState(subject, Flags.BUILD);
        if (flags.length == 0) {
            boolean allowed = buildState == State.ALLOW;
            return new FlagDecision(action, allowed, allowed ? "build-allow" : "build-deny", buildState, null);
        }
        State flagState = set.queryState(subject, flags);
        boolean allowed = buildTest(buildState, flagState);
        String reason;
        if (flagState == State.DENY) {
            reason = "flag-deny";
        } else if (flagState == State.ALLOW) {
            reason = "flag-allow";
        } else {
            reason = buildState == State.ALLOW ? "build-allow" : "build-deny";
        }
        return new FlagDecision(action, allowed, reason, buildState, flagState);
    }

    /** Same result as RegionQuery#testBuild of worldguard-core 7.0.9, on an already queried set. */
    public static boolean testBuild(ApplicableRegionSet set, @Nullable RegionAssociable subject, StateFlag... flags) {
        State buildState = set.queryState(subject, Flags.BUILD);
        if (flags.length == 0) {
            return buildState == State.ALLOW;
        }
        return buildTest(buildState, set.queryState(subject, flags));
    }

    /**
     * Whether an explosion may break a block. A player cause goes through
     * {@link #testPlayerExplosion}; any other cause (creeper, TNT lit by redstone, fireball) acts
     * as a member of the regions at the explosion's centre, like Bukkit's RegionOverlapAssociation,
     * so an explosion outside a region cannot break blocks inside it unless the flag allows.
     */
    public static boolean testExplosion(ApplicableRegionSet set, @Nullable RegionAssociable cause, StateFlag flag, boolean playerCaused) {
        if (playerCaused) {
            return testPlayerExplosion(set, cause, flag);
        }
        return testBuild(set, cause, flag);
    }

    /**
     * Whether a wither may break a block by moving through it. It acts as a member of the regions
     * it is in, so one from outside can not break into a region; wither-damage deny always stops it.
     */
    public static boolean testWither(ApplicableRegionSet set, RegionAssociable wither) {
        return set.queryState(null, Flags.WITHER_DAMAGE) != State.DENY && testBuild(set, wither, Flags.BLOCK_BREAK);
    }

    /** Pistons: pistons deny stops every piston; otherwise the piston must be able to build. */
    public static FlagDecision decidePiston(ApplicableRegionSet set, RegionAssociable piston) {
        if (set.queryState(null, Flags.PISTONS) == State.DENY) {
            return new FlagDecision(ProtectedAction.PISTON_MOVE, false, "flag-deny", null, State.DENY);
        }
        return decide(set, piston, ProtectedAction.PISTON_MOVE, false);
    }

    /**
     * Whether an explosion caused by a player may break a block. Flags such as other-explosion
     * and creeper-explosion default to allow (they are meant for non-player causes), so for
     * them the player needs build permission and the flag must not be deny; flags without an
     * allow default (tnt) are combined with build like RegionQuery#testBuild.
     */
    public static boolean testPlayerExplosion(ApplicableRegionSet set, @Nullable RegionAssociable player, StateFlag flag) {
        if (flag.getDefault() == State.ALLOW) {
            return testBuild(set, player) && set.queryState(player, flag) != State.DENY;
        }
        return testBuild(set, player, flag);
    }

    private static boolean buildTest(@Nullable State buildState, @Nullable State flagState) {
        return StateFlag.test(StateFlag.combine(StateFlag.denyToNone(buildState), flagState));
    }
}
