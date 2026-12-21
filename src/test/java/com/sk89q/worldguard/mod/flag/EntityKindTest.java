package com.sk89q.worldguard.mod.flag;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EntityKindTest {

    @Test
    void hostileTargetIsNotProtected() {
        assertNull(EntityKind.damageAction(EntityKind.HOSTILE));
        assertNull(EntityKind.damageAction(EntityKind.AMBIENT));
    }

    @Test
    void animalUsesDamageAnimals() {
        assertEquals(ProtectedAction.DAMAGE_ANIMAL, EntityKind.damageAction(EntityKind.ANIMAL));
    }
}
