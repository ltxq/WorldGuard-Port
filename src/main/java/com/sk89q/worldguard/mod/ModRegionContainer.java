package com.sk89q.worldguard.mod;

import com.sk89q.worldedit.world.World;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.protection.managers.storage.RegionDriver;

import java.util.Collections;
import java.util.List;
import java.util.Set;

public class ModRegionContainer extends RegionContainer {

    /** Same interval as Bukkit WorldGuard (BukkitRegionContainer.CACHE_INVALIDATION_INTERVAL). */
    private static final int CACHE_INVALIDATION_INTERVAL = 2;
    private int ticksSinceInvalidation = 0;

    /**
     * Called once per server tick. The query cache keeps the region set it found for every
     * location it is asked about; without clearing it, flag and member changes (and region
     * reloads) are ignored at places that were checked before, and the cache grows forever.
     */
    public void tick() {
        if (++ticksSinceInvalidation >= CACHE_INVALIDATION_INTERVAL) {
            ticksSinceInvalidation = 0;
            cache.invalidateAll();
        }
    }

    @Override
    protected RegionManager load(World world) {
        if (this.container == null) {
            return null;
        }
        return this.container.load(world.getName());
    }

    /** Loads the regions of a world that appeared after startup (dimensions added by mods). */
    public void loadWorld(World world) {
        if (this.container != null) {
            load(world);
        }
    }

    @Override
    public RegionManager get(World world) {
        if (this.container == null) {
            return null;
        }
        return super.get(world);
    }

    @Override
    public List<RegionManager> getLoaded() {
        if (this.container == null) {
            return Collections.emptyList();
        }
        return super.getLoaded();
    }

    @Override
    public Set<RegionManager> getSaveFailures() {
        if (this.container == null) {
            return Collections.emptySet();
        }
        return super.getSaveFailures();
    }

    @Override
    public RegionDriver getDriver() {
        if (this.container == null) {
            return null;
        }
        return super.getDriver();
    }

    @Override
    public void unload(World world) {
        if (this.container == null) {
            return;
        }
        super.unload(world);
    }

    @Override
    public void unload() {
        if (this.container == null) {
            return;
        }
        super.unload();
    }

    /**
     * Stops the "WorldGuard Region I/O" timer thread (same as BukkitRegionContainer#shutdown).
     * It is not a daemon thread, so without this the server process never exits after /stop.
     */
    public void shutdown() {
        if (this.container == null) {
            return;
        }
        this.container.shutdown();
    }
}
