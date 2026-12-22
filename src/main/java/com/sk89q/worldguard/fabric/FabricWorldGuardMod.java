package com.sk89q.worldguard.fabric;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.ResourceLocation;
import com.sk89q.worldedit.extension.platform.Actor;
import com.sk89q.worldedit.fabric.FabricAdapter;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.mod.ModPlayer;
import com.sk89q.worldguard.mod.WorldGuardModCommon;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.CommandSourceStack;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class FabricWorldGuardMod implements ModInitializer {
    private static final ResourceLocation AFTER_WORLDEDIT = new ResourceLocation("worldguard", "after_worldedit");
    private static final ResourceLocation BEFORE_WORLDEDIT = new ResourceLocation("worldguard", "before_worldedit");

    private static final Logger LOGGER = LogManager.getLogger("WorldGuard-Fabric");

    @Override
    public void onInitialize() {
        LOGGER.info("Starting WorldGuard for Fabric...");

        // Configurar el adaptador de plataforma usando WorldEdit Fabric
        WorldGuardModCommon.setAdapter(new WorldGuardModCommon.PlatformAdapter() {
            @Override
            public com.sk89q.worldedit.world.World adaptWorld(net.minecraft.world.level.Level level) {
                return FabricAdapter.adapt(level);
            }

            @Override
            public LocalPlayer adaptPlayer(net.minecraft.server.level.ServerPlayer player) {
                return new ModPlayer(player, FabricAdapter.adaptPlayer(player));
            }

            @Override
            public Actor adaptCommandSource(CommandSourceStack source) {
                return FabricAdapter.adaptCommandSource(source);
            }

            @Override
            public net.minecraft.world.level.Level adaptLevel(com.sk89q.worldedit.world.World world) {
                return FabricAdapter.adapt(world);
            }
        });

        // Inicializar el core de WorldGuard
        WorldGuardModCommon.init();

        // Enlazar eventos de ciclo de vida del servidor
        ServerLifecycleEvents.SERVER_STARTING.register(WorldGuardModCommon::setServer);

        // On 1.20.1 the WorldEdit mod only exposes its world list once the server has started
        // (its server lifecycle becomes valid on SERVER_STARTED), so region data can't be loaded
        // any earlier than this.
        // Listener order inside one event phase follows mod load order, so with some mod sets
        // WorldGuard ran before WorldEdit and crashed the server with "Currently invalid".
        // Separate phases make WorldGuard start after, and stop before, everything else.
        ServerLifecycleEvents.SERVER_STARTED.addPhaseOrdering(Event.DEFAULT_PHASE, AFTER_WORLDEDIT);
        ServerLifecycleEvents.SERVER_STARTED.register(AFTER_WORLDEDIT, server -> {
            WorldGuard.getInstance().setup();
            WorldGuardModCommon.setReady(true);
        });

        // Dev check: -Dworldguard.mixinAudit=true loads every mixin target now so a broken
        // injection shows up at startup instead of the first time that class is used.
        if (Boolean.getBoolean("worldguard.mixinAudit")) {
            ServerLifecycleEvents.SERVER_STARTED.register(server -> org.spongepowered.asm.mixin.MixinEnvironment.getCurrentEnvironment().audit());
        }

        ServerLifecycleEvents.SERVER_STOPPING.addPhaseOrdering(BEFORE_WORLDEDIT, Event.DEFAULT_PHASE);
        ServerLifecycleEvents.SERVER_STOPPING.register(BEFORE_WORLDEDIT, server -> {
            WorldGuardModCommon.setReady(false);
            WorldGuard.getInstance().disable();
            WorldGuardModCommon.setServer(null);
        });

        // Worlds that load after startup (dimension mods): WorldGuard only loads the worlds that
        // exist when it starts, and every other world would deny building to everyone.
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents.LOAD.register((server, level) -> {
            if (WorldGuardModCommon.getAdapter() != null
                && WorldGuard.getInstance().getPlatform() != null
                && WorldGuard.getInstance().getPlatform().getRegionContainer() instanceof com.sk89q.worldguard.mod.ModRegionContainer container) {
                container.loadWorld(WorldGuardModCommon.getAdapter().adaptWorld(level));
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (WorldGuard.getInstance().getPlatform() != null
                && WorldGuard.getInstance().getPlatform().getRegionContainer() instanceof com.sk89q.worldguard.mod.ModRegionContainer container) {
                container.tick();
            }
        });

        // WorldEdit 7.2.15 keeps a static, non-daemon java.util.Timer in FutureProgressListener
        // that starts the first time an async command (for example /rg addmember) shows a
        // progress message, and nothing ever cancels it: a dedicated server then hangs after
        // /stop. Cancel it once the dedicated server has fully stopped (the JVM is about to
        // exit anyway). Not on the client, where the same JVM can open another world later.
        if (net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.SERVER) {
            ServerLifecycleEvents.SERVER_STOPPED.register(server -> cancelWorldEditProgressTimer());
        }

        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
            com.sk89q.worldguard.mod.CommonWorldGuardEvents.forgetPlayer(handler.getPlayer().getUUID()));

        // Registrar comandos en Brigadier (el árbol de comandos es común a Fabric/NeoForge)
        // send-chat: a player standing where the flag is deny cannot chat.
        net.fabricmc.fabric.api.message.v1.ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) ->
            com.sk89q.worldguard.mod.flag.FlagGate.check(sender, sender.level(), sender.blockPosition(),
                com.sk89q.worldguard.mod.flag.ProtectedAction.SEND_CHAT));

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            WorldGuardModCommon.registerAllCommands(dispatcher));

        LOGGER.info("WorldGuard for Fabric initialized.");
    }

    private static void cancelWorldEditProgressTimer() {
        try {
            java.lang.reflect.Field field = Class.forName("com.sk89q.worldedit.command.util.FutureProgressListener")
                .getDeclaredField("timer");
            field.setAccessible(true);
            if (field.get(null) instanceof java.util.Timer timer) {
                timer.cancel();
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            // Warn: if this breaks (WorldEdit changed that class), a dedicated server hangs after /stop again.
            LOGGER.warn("Could not stop WorldEdit's progress timer (WorldEdit version changed?); the server may not exit after /stop", e);
        }
    }
}
