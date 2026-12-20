package ua.ft.ftmod;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Пошук безпечного місця на поверхні поруч із гравцем. */
public final class SafeSpot {
    private SafeSpot() {}

    public static Optional<BlockPos> find(ServerLevel level, BlockPos origin, int min, int max) {
        RandomSource r = level.getRandom();
        for (int i = 0; i < 40; i++) {
            double ang = r.nextDouble() * Math.PI * 2;
            int d = min + r.nextInt(Math.max(1, max - min + 1));
            int x = origin.getX() + (int) Math.round(Math.cos(ang) * d);
            int z = origin.getZ() + (int) Math.round(Math.sin(ang) * d);
            if (!level.hasChunkAt(new BlockPos(x, origin.getY(), z))) continue;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (isSafe(level, pos)) return Optional.of(pos);
        }
        return Optional.empty();
    }

    public static boolean isSafe(ServerLevel level, BlockPos pos) {
        if (pos.getY() < -60) return false;
        if (!level.getWorldBorder().isWithinBounds(pos)) return false;
        BlockPos below = pos.below();
        BlockState bs = level.getBlockState(below);
        if (!bs.isFaceSturdy(level, below, Direction.UP)) return false;
        if (bs.is(BlockTags.LEAVES) || bs.is(Blocks.MAGMA_BLOCK) || bs.is(Blocks.CACTUS)
                || bs.is(Blocks.CAMPFIRE) || bs.is(Blocks.SOUL_CAMPFIRE)) return false;
        if (!level.getFluidState(pos).isEmpty() || !level.getFluidState(below).isEmpty()) return false;
        if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir()) return false;
        return level.canSeeSky(pos);
    }
}
