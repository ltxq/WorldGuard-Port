package com.sk89q.worldguard.mod.flag;

import javax.annotation.Nullable;

/** What kind of entity a player hit, as far as region protection cares. */
public enum EntityKind {
    HOSTILE, AMBIENT, ANIMAL, VEHICLE, PAINTING, ITEM_FRAME, OTHER;

    /** The action to check when a player damages this kind of entity, or null when it is never protected. */
    @Nullable
    public static ProtectedAction damageAction(EntityKind kind) {
        return switch (kind) {
            case HOSTILE, AMBIENT -> null;
            case ANIMAL -> ProtectedAction.DAMAGE_ANIMAL;
            case VEHICLE -> ProtectedAction.DESTROY_VEHICLE;
            case PAINTING -> ProtectedAction.DESTROY_PAINTING;
            case ITEM_FRAME -> ProtectedAction.DESTROY_ITEM_FRAME;
            case OTHER -> ProtectedAction.DAMAGE_OTHER_ENTITY;
        };
    }
}
