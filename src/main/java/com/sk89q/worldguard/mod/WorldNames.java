package com.sk89q.worldguard.mod;

/**
 * One name per dimension. WorldEdit's Fabric world returns the save's level name for every
 * dimension, and worldguard-core keys regions, config, permissions and -w on that name, so the
 * Overworld, Nether and End shared one set of regions.
 */
public final class WorldNames {
    private WorldNames() {}

    /**
     * The Overworld keeps the plain level name (existing data stays valid), the Nether and End
     * use the Bukkit names. The name is also a folder name: '@' and '+' can not occur in a
     * dimension id, so two dimensions never get the same name.
     */
    public static String of(String levelName, String dimensionId) {
        return switch (dimensionId) {
            case "minecraft:overworld" -> levelName;
            case "minecraft:the_nether" -> levelName + "_nether";
            case "minecraft:the_end" -> levelName + "_the_end";
            default -> levelName + "_" + dimensionId.replace(':', '@').replace('/', '+');
        };
    }
}
