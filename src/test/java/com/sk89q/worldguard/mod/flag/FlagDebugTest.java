package com.sk89q.worldguard.mod.flag;

import com.sk89q.worldguard.protection.flags.StateFlag.State;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FlagDebugTest {

    @Test
    void formatsDenyLine() {
        FlagDecision d = new FlagDecision(ProtectedAction.USE_CONTAINER, false, "build-deny", State.DENY, null);
        assertEquals("[FlagDebug] Steve USE_CONTAINER @ world 1,64,-2 regions=[home,__global__] build=DENY flag=none -> DENY (build-deny)",
                FlagDebug.format("Steve", "world", 1, 64, -2, List.of("home", "__global__"), d));
    }

    @Test
    void disabledByDefault() {
        assertFalse(FlagDebug.isEnabled());
    }
}
