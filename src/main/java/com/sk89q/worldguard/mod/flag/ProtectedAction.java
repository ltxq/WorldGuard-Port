package com.sk89q.worldguard.mod.flag;

import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;

import javax.annotation.Nullable;

/**
 * Something a player (or a piston) does that a region can allow or deny, with the flags it is
 * checked against. BUILD actions follow RegionProtectionListener of WorldGuard 7.0.9 on Bukkit:
 * members are allowed and non-members denied unless one of the flags says otherwise. STATE
 * actions are allowed unless one of the flags is explicitly set to deny.
 */
public enum ProtectedAction {
    BLOCK_BREAK(Check.BUILD, "break", Flags.BLOCK_BREAK),
    BLOCK_PLACE(Check.BUILD, "build", Flags.BLOCK_PLACE),
    USE_CONTAINER(Check.BUILD, "open", Flags.INTERACT, Flags.CHEST_ACCESS),
    USE_BED(Check.BUILD, "sleep", Flags.INTERACT, Flags.SLEEP),
    USE_RESPAWN_ANCHOR(Check.BUILD, "anchor", Flags.INTERACT, Flags.RESPAWN_ANCHORS),
    USE_TNT(Check.BUILD, "tnt", Flags.INTERACT, Flags.TNT),
    USE_ANVIL(Check.BUILD, "interact", Flags.INTERACT, Flags.USE_ANVIL),
    USE_BLOCK(Check.BUILD, "interact", Flags.INTERACT, Flags.USE),
    INTERACT_BLOCK(Check.BUILD, "interact", Flags.INTERACT),
    USE_DRIPLEAF(Check.BUILD, null, Flags.USE_DRIPLEAF),
    LIGHTER(Check.BUILD, "lighter", Flags.BLOCK_PLACE, Flags.LIGHTER),
    PLACE_VEHICLE(Check.BUILD, "vehicle_place", Flags.PLACE_VEHICLE),
    PLACE_ENTITY(Check.BUILD, "entity_place"),
    RIDE(Check.BUILD, "ride", Flags.RIDE, Flags.INTERACT),
    ROTATE_ITEM_FRAME(Check.BUILD, "interact", Flags.INTERACT, Flags.ITEM_FRAME_ROTATE),
    INTERACT_ENTITY(Check.BUILD, "interact", Flags.INTERACT),
    DESTROY_VEHICLE(Check.BUILD, "vehicle_destroy", Flags.DESTROY_VEHICLE),
    // entity-painting-destroy, entity-item-frame-destroy and pistons default to allow and are
    // about non-player causes, so for players (and cross-border pistons) only BUILD counts.
    DESTROY_PAINTING(Check.BUILD, "painting_destroy"),
    DESTROY_ITEM_FRAME(Check.BUILD, "itemframe_destroy"),
    DAMAGE_ANIMAL(Check.BUILD, "damage_animals", Flags.DAMAGE_ANIMALS),
    DAMAGE_OTHER_ENTITY(Check.BUILD, "interact", Flags.INTERACT),
    PISTON_MOVE(Check.BUILD, null),
    // Pressure plates, tripwire and buttons hit by an arrow: like USE_BLOCK without a message.
    STEP_ON_BLOCK(Check.BUILD, null, Flags.INTERACT, Flags.USE),
    // Farmland: members only by default, like Bukkit (no message, it fires while walking).
    TRAMPLE_BLOCKS(Check.BUILD, null, Flags.TRAMPLE_BLOCKS),
    // Membership-aware like Bukkit, which checks each affected entity; here at the impact spot.
    POTION_SPLASH(Check.BUILD, "potion_splash", Flags.POTION_SPLASH),
    ITEM_DROP(Check.STATE, "item_drop", Flags.ITEM_DROP),
    ITEM_PICKUP(Check.STATE, null, Flags.ITEM_PICKUP),

    ENDERPEARL(Check.STATE, "enderpearl", Flags.ENDERPEARL),
    CHORUS_TELEPORT(Check.STATE, "chorus", Flags.CHORUS_TELEPORT),
    SEND_CHAT(Check.STATE, "chat", Flags.SEND_CHAT);

    public enum Check { BUILD, STATE }

    private final Check check;
    @Nullable private final String whatKey;
    private final StateFlag[] flags;

    ProtectedAction(Check check, @Nullable String whatKey, StateFlag... flags) {
        this.check = check;
        this.whatKey = whatKey;
        this.flags = flags;
    }

    public Check check() {
        return check;
    }

    /** Suffix of the "what.*" language key for the deny message, or null to stay silent. */
    @Nullable
    public String whatKey() {
        return whatKey;
    }

    public StateFlag[] flags() {
        return flags.clone();
    }
}
