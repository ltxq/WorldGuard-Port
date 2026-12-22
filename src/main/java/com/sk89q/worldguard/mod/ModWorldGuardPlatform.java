package com.sk89q.worldguard.mod;

import com.sk89q.worldedit.world.gamemode.GameMode;
import com.sk89q.worldedit.world.gamemode.GameModes;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.config.ConfigurationManager;
import com.sk89q.worldguard.internal.platform.DebugHandler;
import com.sk89q.worldguard.internal.platform.StringMatcher;
import com.sk89q.worldguard.internal.platform.WorldGuardPlatform;
import com.sk89q.worldguard.protection.flags.FlagContext;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.session.SessionManager;
import com.sk89q.worldguard.util.profile.resolver.ProfileService;
import com.sk89q.worldguard.util.profile.cache.ProfileCache;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.ArrayList;

public class ModWorldGuardPlatform implements WorldGuardPlatform {
    private final ModRegionContainer regionContainer;
    private final ModConfigurationManager configurationManager;
    private final ModSessionManager sessionManager;
    private final ModStringMatcher stringMatcher;
    private final ModDebugHandler debugHandler;

    public ModWorldGuardPlatform() {
        this.regionContainer = new ModRegionContainer();
        this.configurationManager = new ModConfigurationManager();
        this.sessionManager = new ModSessionManager(this);
        this.stringMatcher = new ModStringMatcher();
        this.debugHandler = new ModDebugHandler();
    }

    @Override
    public String getPlatformName() {
        return "WorldGuard Mod";
    }

    @Override
    public String getPlatformVersion() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("worldguard")
            .map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("unknown");
    }

    @Override
    public void notifyFlagContextCreate(FlagContext.FlagContextBuilder builder) {
        // No-op
    }

    @Override
    public ConfigurationManager getGlobalStateManager() {
        return this.configurationManager;
    }

    @Override
    public StringMatcher getMatcher() {
        return this.stringMatcher;
    }

    @Override
    public SessionManager getSessionManager() {
        return this.sessionManager;
    }

    @Override
    public void broadcastNotification(String msg) {
        net.minecraft.server.MinecraftServer server = WorldGuardModCommon.getServer();
        if (server == null || WorldGuardModCommon.getAdapter() == null) {
            return;
        }
        // Same audience as Bukkit WorldGuard: players with worldguard.notify (OPs pass it
        // through op-permissions), plus the console log.
        net.minecraft.network.chat.Component text = net.minecraft.network.chat.Component.literal(msg);
        for (net.minecraft.server.level.ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (WorldGuardModCommon.getAdapter().adaptPlayer(player).hasPermission("worldguard.notify")) {
                player.sendSystemMessage(text);
            }
        }
        org.apache.logging.log4j.LogManager.getLogger("WorldGuard").info(msg);
    }

    @Override
    public void broadcastNotification(com.sk89q.worldedit.util.formatting.text.TextComponent msg) {
        // toString() printed the component object itself ("TextComponentImpl{...}").
        broadcastNotification(com.sk89q.worldedit.util.formatting.WorldEditText.reduceToText(msg, java.util.Locale.ROOT));
    }

    @Override
    public void load() {
        this.configurationManager.load();
        this.regionContainer.initialize();
    }

    @Override
    public void unload() {
        this.regionContainer.unload();
        this.configurationManager.unload();
        // After unload() has saved the regions, stop the region I/O timer thread.
        this.regionContainer.shutdown();
    }

    @Override
    public RegionContainer getRegionContainer() {
        return this.regionContainer;
    }

    @Override
    public DebugHandler getDebugHandler() {
        return this.debugHandler;
    }

    @Override
    public GameMode getDefaultGameMode() {
        // The game-mode flag falls back to this when leaving a region; use the server's
        // own default instead of assuming survival.
        net.minecraft.server.MinecraftServer server = WorldGuardModCommon.getServer();
        if (server != null) {
            GameMode mode = GameModes.get(server.getDefaultGameType().getName());
            if (mode != null) {
                return mode;
            }
        }
        return GameModes.SURVIVAL;
    }

    @Override
    public Path getConfigDir() {
        return Paths.get("config", "worldguard");
    }

    @Override
    public void stackPlayerInventory(LocalPlayer player) {
        // /stack: merge partial stacks of the same item (same tags) in the main inventory,
        // never above the item's own max stack size.
        if (!(player instanceof ModPlayer modPlayer)) {
            return;
        }
        net.minecraft.world.entity.player.Inventory inv = modPlayer.getMcPlayer().getInventory();
        java.util.List<net.minecraft.world.item.ItemStack> items = inv.items;
        for (int i = 0; i < items.size(); i++) {
            net.minecraft.world.item.ItemStack target = items.get(i);
            if (target.isEmpty() || !target.isStackable() || target.getCount() >= target.getMaxStackSize()) {
                continue;
            }
            for (int j = i + 1; j < items.size() && target.getCount() < target.getMaxStackSize(); j++) {
                net.minecraft.world.item.ItemStack other = items.get(j);
                if (other.isEmpty() || !net.minecraft.world.item.ItemStack.isSameItemSameTags(target, other)) {
                    continue;
                }
                int moved = Math.min(other.getCount(), target.getMaxStackSize() - target.getCount());
                target.grow(moved);
                other.shrink(moved);
                if (other.isEmpty()) {
                    items.set(j, net.minecraft.world.item.ItemStack.EMPTY);
                }
            }
        }
        inv.setChanged();
        modPlayer.getMcPlayer().containerMenu.broadcastChanges();
    }

    @Override
    public void addPlatformReports(com.sk89q.worldedit.util.report.ReportList reports) {
        // No-op
    }

    @Override
    public ProfileService createProfileService(ProfileCache cache) {
        List<ProfileService> services = new ArrayList<>();
        services.add(new MinecraftProfileService());
        return new com.sk89q.worldguard.util.profile.resolver.CacheForwardingService(
            new com.sk89q.worldguard.util.profile.resolver.CombinedProfileService(services), 
            cache
        );
    }
}
