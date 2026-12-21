package com.sk89q.worldguard.mod;

import com.sk89q.worldguard.util.command.CommandFilter;

import javax.annotation.Nullable;
import java.util.Collection;

/** allowed-cmds / blocked-cmds for a command as Minecraft hands it over (without the leading "/"). */
public final class CommandFlags {

    private CommandFlags() {
    }

    public static boolean allowed(@Nullable Collection<String> allowedCommands, @Nullable Collection<String> blockedCommands, String command) {
        if (allowedCommands == null && blockedCommands == null) {
            return true;
        }
        // The flags store entries with a slash ("/tp"); CommandFilter compares the first word.
        String withSlash = command.startsWith("/") ? command : "/" + command;
        return new CommandFilter(allowedCommands, blockedCommands).apply(withSlash);
    }
}
