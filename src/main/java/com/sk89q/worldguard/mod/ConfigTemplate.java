package com.sk89q.worldguard.mod;

import com.sk89q.util.yaml.YAMLProcessor;

import java.util.ArrayList;
import java.util.List;

/** What a newly written config.yml has besides the defaults: explanations and the empty lists. */
public final class ConfigTemplate {
    /** List options have no default, so reading them does not write them. */
    private static final List<String> LISTS = List.of(
        "gameplay.block-potions",
        "physics.disable-water-damage-blocks",
        "fire.disable-fire-spread-blocks",
        "fire.lava-spread-blocks",
        "weather.prevent-lightning-strike-blocks",
        "dynamics.snow-fall-blocks",
        "mobs.block-creature-spawn");

    private ConfigTemplate() {}

    /** Comments can only be attached to top-level keys. */
    public static void addComments(YAMLProcessor config) {
        for (String key : LISTS) {
            if (config.getProperty(key) == null) {
                config.setProperty(key, new ArrayList<>()); // a shared list would be written as a YAML alias
            }
        }
        config.setComment("regions", "Regions: the wand, claim limits and what is protected without a flag.",
            "protect-against-liquid-flow: water and lava can not flow into a region from outside.",
            "nether-portal-protection: portals are not created inside regions the player can not build in.");
        config.setComment("build-permission-nodes", "Players need a permission such as worldguard.build.block.place.stone",
            "for everything they place, break or use, also outside of regions.");
        config.setComment("protection", "General protection.");
        config.setComment("event-handling", "Hoppers and other low-level behaviour.");
        config.setComment("gameplay", "Potions and conduits.");
        config.setComment("simulation", "Sponges that keep water away.");
        config.setComment("default", "Player abilities: pumpkins under water, natural healing.");
        config.setComment("physics", "Falling sand and gravel, ladders, portals and water damage.");
        config.setComment("ignition", "TNT and lighters.");
        config.setComment("fire", "Fire and lava spread. Lists take block ids, for example [minecraft:oak_planks].");
        config.setComment("mobs", "What mobs may destroy, which explosions happen and which mobs spawn.");
        config.setComment("player-damage", "Damage players do not take, in the whole world.");
        config.setComment("chest-protection", "Chests locked with a [Lock] sign.");
        config.setComment("crops", "Trampling farmland.");
        config.setComment("turtle-egg", "Trampling turtle eggs.");
        config.setComment("sniffer-egg", "No effect: sniffer eggs can not be trampled in Minecraft 1.20.1.");
        config.setComment("weather", "Weather and lightning. The disable options win over the always options.");
        config.setComment("dynamics", "Growth, melting, fading and spreading of blocks.");
        config.setComment("blacklist", "Settings for blacklist.txt.");
    }
}
