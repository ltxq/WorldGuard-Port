package com.sk89q.worldguard.mod;

import com.sk89q.worldguard.protection.flags.BooleanFlag;
import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;

import java.util.ArrayList;
import java.util.List;

/** Tab-completion helpers for /rg flag that need no Minecraft classes. */
public final class FlagSuggestions {

    private FlagSuggestions() {
    }

    /** Fixed values a flag accepts that start with prefix; empty for free-form flags. */
    public static List<String> values(Flag<?> flag, String prefix) {
        String[] options;
        if (flag instanceof StateFlag) {
            options = new String[]{"allow", "deny", "none"};
        } else if (flag instanceof BooleanFlag) {
            options = new String[]{"true", "false"};
        } else if (flag == Flags.GAME_MODE) {
            options = new String[]{"survival", "creative", "adventure", "spectator"};
        } else if (flag == Flags.WEATHER_LOCK) {
            options = new String[]{"clear", "rain", "thunder_storm"};
        } else if (flag == Flags.TIME_LOCK) {
            options = new String[]{"0", "6000", "12000", "18000"};
        } else if (flag == Flags.TELE_LOC || flag == Flags.SPAWN_LOC) {
            options = new String[]{"#here"};
        } else {
            options = new String[0];
        }
        List<String> out = new ArrayList<>();
        for (String option : options) {
            if (option.startsWith(prefix)) {
                out.add(option);
            }
        }
        return out;
    }

    /**
     * The words without the -w/-g options (and their values) and the -e/-h switches, so the
     * region, flag and value keep fixed positions. The last word, being typed, is always kept.
     */
    public static String[] positionalArgs(String[] words) {
        List<String> out = new ArrayList<>();
        int last = words.length - 1;
        for (int i = 0; i < words.length; i++) {
            String word = words[i];
            if (i < last && (word.equals("-w") || word.equals("-g"))) {
                if (i + 1 < last) {
                    i++;
                }
                continue;
            }
            if (i < last && (word.equals("-e") || word.equals("-h"))) {
                continue;
            }
            out.add(word);
        }
        return out.toArray(new String[0]);
    }

    /** -w or -g when the last word is that option's value being typed, or null. */
    public static String optionBeingTyped(String[] words) {
        if (words.length < 2) {
            return null;
        }
        String previous = words[words.length - 2];
        return previous.equals("-w") || previous.equals("-g") ? previous : null;
    }

    /** Region groups accepted by -g that start with prefix. */
    public static List<String> groups(String prefix) {
        List<String> out = new ArrayList<>();
        for (String group : new String[]{"all", "members", "owners", "nonmembers", "nonowners"}) {
            if (group.startsWith(prefix)) {
                out.add(group);
            }
        }
        return out;
    }

    /** The value after option (such as -w) when it is complete, or null. */
    public static String optionValue(String[] words, String option) {
        for (int i = 0; i + 1 < words.length - 1; i++) {
            if (words[i].equals(option)) {
                return words[i + 1];
            }
        }
        return null;
    }
}
