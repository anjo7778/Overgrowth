package dev.overgrowth.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class Terrain {
    private Terrain() {}

    static boolean open(PathfinderMob mob, BlockPos feet) {
        var level = mob.level();
        Vec3 center = Vec3.atBottomCenterOf(feet);
        var box = mob.getBoundingBox().move(center.subtract(mob.position()));
        if (!level.getWorldBorder().isWithinBounds(feet)
                || !level.hasChunksAt(BlockPos.containing(box.minX, box.minY - 1, box.minZ),
                                      BlockPos.containing(box.maxX, box.maxY, box.maxZ))) return false;
        return level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)
                && level.getFluidState(feet).isEmpty() && level.noCollision(mob, box);
    }

    static boolean screened(PathfinderMob mob, BlockPos feet, Vec3 threat) {
        Vec3 eye = Vec3.atBottomCenterOf(feet).add(0, mob.getEyeHeight(), 0);
        Vec3 delta = threat.subtract(eye);
        if (delta.lengthSqr() < 1) return false;
        Vec3 end = eye.add(delta.normalize().scale(Math.min(3, delta.length())));
        var level = mob.level();
        var bounds = new net.minecraft.world.phys.AABB(eye, end).inflate(.01);
        if (!level.hasChunksAt(BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ),
                               BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ))) return false;
        return level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, mob)).getType() == HitResult.Type.BLOCK;
    }
}
