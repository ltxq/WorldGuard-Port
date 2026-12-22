package com.sk89q.worldguard.mod;

import com.sk89q.minecraft.util.commands.CommandException;
import com.sk89q.worldedit.extension.platform.Actor;
import com.sk89q.worldedit.util.formatting.text.TextComponent;
import com.sk89q.worldedit.util.formatting.text.format.TextColor;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.internal.platform.DebugHandler;
import com.sk89q.worldguard.mod.flag.BlockActions;
import com.sk89q.worldguard.mod.flag.EntityKind;
import com.sk89q.worldguard.mod.flag.FlagGate;
import com.sk89q.worldguard.mod.flag.ProtectedAction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;

import java.util.UUID;

/**
 * /wg debug testbreak, testplace, testinteract and testdamage: which rule would allow or deny the
 * target player at the block or entity the sender (with -t: the target) is looking at. Bukkit
 * fires a fake event to find the plugin that cancels it; here the region decision is shown and
 * nothing in the world changes. With -s the result also goes to the console.
 */
public class ModDebugHandler implements DebugHandler {
    private static final double MAX_DISTANCE = 20;

    @Override
    public void testBreak(Actor sender, LocalPlayer target, boolean fromTarget, boolean toConsole) throws CommandException {
        BlockHitResult hit = lookedAtBlock(source(sender, target, fromTarget));
        report(sender, target, hit.getBlockPos(), ProtectedAction.BLOCK_BREAK, "BLOCK BREAK", toConsole);
    }

    @Override
    public void testPlace(Actor sender, LocalPlayer target, boolean fromTarget, boolean toConsole) throws CommandException {
        BlockHitResult hit = lookedAtBlock(source(sender, target, fromTarget));
        report(sender, target, hit.getBlockPos().relative(hit.getDirection()), ProtectedAction.BLOCK_PLACE, "BLOCK PLACE", toConsole);
    }

    @Override
    public void testInteract(Actor sender, LocalPlayer target, boolean fromTarget, boolean toConsole) throws CommandException {
        ServerPlayer source = source(sender, target, fromTarget);
        BlockHitResult hit = lookedAtBlock(source);
        ProtectedAction action = BlockActions.useAction(source.level(), hit.getBlockPos());
        if (action == null) {
            sender.print(TextComponent.of("Using that block does nothing, so it is not checked.", TextColor.GRAY));
            return;
        }
        report(sender, target, hit.getBlockPos(), action, "BLOCK INTERACT", toConsole);
    }

    @Override
    public void testDamage(Actor sender, LocalPlayer target, boolean fromTarget, boolean toConsole) throws CommandException {
        ServerPlayer source = source(sender, target, fromTarget);
        Entity entity = lookedAtEntity(source, target.getUniqueId());
        if (entity instanceof ServerPlayer) {
            sender.print(TextComponent.of("Players are protected by the pvp flag; see /rg flags.", TextColor.GRAY));
            return;
        }
        ProtectedAction action = EntityKind.damageAction(CommonWorldGuardEvents.entityKind(entity));
        if (action == null) {
            sender.print(TextComponent.of("Hostile mobs are never protected.", TextColor.GRAY));
            return;
        }
        report(sender, target, entity.blockPosition(), action, "ENTITY DAMAGE", toConsole);
    }

    private static void report(Actor sender, LocalPlayer target, BlockPos pos, ProtectedAction action, String name,
                               boolean toConsole) throws CommandException {
        ServerPlayer player = online(target.getUniqueId());
        String result = FlagGate.explain(player, player.level(), pos, action);
        sender.print(TextComponent.of("Testing " + name + " at " + pos.toShortString(), TextColor.AQUA));
        sender.print(TextComponent.of(result, TextColor.DARK_AQUA));
        if (toConsole) {
            LogManager.getLogger("WorldGuard").info("{} tested {}: {}", sender.getName(), name, result);
        }
    }

    private static ServerPlayer source(Actor sender, LocalPlayer target, boolean fromTarget) throws CommandException {
        if (!fromTarget && !sender.isPlayer()) {
            throw new CommandException("Use -t to test from the viewpoint of the given player when not in the game.");
        }
        ServerPlayer source = online(fromTarget ? target.getUniqueId() : sender.getUniqueId());
        if (source.level() != online(target.getUniqueId()).level()) {
            throw new CommandException("That player is in another world; use -t.");
        }
        return source;
    }

    private static ServerPlayer online(UUID id) throws CommandException {
        MinecraftServer server = WorldGuardModCommon.getServer();
        ServerPlayer player = server == null ? null : server.getPlayerList().getPlayer(id);
        if (player == null) {
            throw new CommandException("That player is not online.");
        }
        return player;
    }

    private static BlockHitResult lookedAtBlock(ServerPlayer source) throws CommandException {
        if (source.pick(MAX_DISTANCE, 1.0F, false) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            return hit;
        }
        throw new CommandException("Not currently looking at a block that is close enough.");
    }

    private static Entity lookedAtEntity(ServerPlayer source, UUID target) throws CommandException {
        Vec3 from = source.getEyePosition();
        Vec3 reach = source.getLookAngle().scale(MAX_DISTANCE);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(source, from, from.add(reach),
            source.getBoundingBox().expandTowards(reach).inflate(1.0),
            entity -> !entity.isSpectator() && !entity.getUUID().equals(target), MAX_DISTANCE * MAX_DISTANCE);
        if (hit == null) {
            throw new CommandException("Not currently looking at an entity that is close enough.");
        }
        return hit.getEntity();
    }
}
