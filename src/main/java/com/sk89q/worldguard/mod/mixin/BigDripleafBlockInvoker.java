package com.sk89q.worldguard.mod.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.BigDripleafBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(BigDripleafBlock.class)
public interface BigDripleafBlockInvoker {

    @Invoker("canEntityTilt")
    static boolean worldguard$canEntityTilt(BlockPos pos, Entity entity) {
        throw new AssertionError();
    }
}
