package com.holty07.modernminions.entity.goal;

import com.holty07.modernminions.entity.MinionEntity;
import com.holty07.modernminions.entity.MinionMode;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;

import java.util.EnumSet;

public class MineBlockGoal extends Goal {

    private static final int SEARCH_RADIUS = 8;
    private static final double REACH_SQ = 9.0; // 3 blocks

    private final MinionEntity minion;
    private BlockPos targetBlock;
    private int breakTick;
    private int breakTime;
    private int navTimer;

    public MineBlockGoal(MinionEntity minion) {
        this.minion = minion;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (minion.getMode() != MinionMode.MINE) return false;
        targetBlock = findNearestOre();
        return targetBlock != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (minion.getMode() != MinionMode.MINE || targetBlock == null) return false;
        BlockState state = minion.level().getBlockState(targetBlock);
        return !state.isAir() && isOre(state);
    }

    @Override
    public void start() {
        breakTick = 0;
        navTimer = 0;
        recalcBreakTime();
    }

    @Override
    public void stop() {
        if (!minion.level().isClientSide() && targetBlock != null) {
            ((ServerLevel) minion.level()).destroyBlockProgress(minion.getId(), targetBlock, -1);
        }
        targetBlock = null;
        minion.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (targetBlock == null) return;

        if (--navTimer <= 0) {
            navTimer = 10;
            minion.getNavigation().moveTo(
                    targetBlock.getX() + 0.5, targetBlock.getY(), targetBlock.getZ() + 0.5, 1.0);
        }

        if (minion.blockPosition().distSqr(targetBlock) <= REACH_SQ) {
            breakTick++;
            int progress = Math.min(9, (int) ((breakTick / (float) breakTime) * 10));
            ((ServerLevel) minion.level()).destroyBlockProgress(minion.getId(), targetBlock, progress);

            if (breakTick >= breakTime) {
                BlockState state = minion.level().getBlockState(targetBlock);
                Block.dropResources(state, minion.level(), targetBlock, null, minion,
                        new ItemStack(Items.IRON_PICKAXE));
                minion.level().removeBlock(targetBlock, false);
                targetBlock = findNearestOre();
                breakTick = 0;
                recalcBreakTime();
            }
        }
    }

    private void recalcBreakTime() {
        if (targetBlock == null) { breakTime = 40; return; }
        float hardness = minion.level().getBlockState(targetBlock)
                .getDestroySpeed(minion.level(), targetBlock);
        breakTime = Math.max(20, (int) (hardness * 15));
    }

    private boolean isOre(BlockState state) {
        return state.is(Tags.Blocks.ORES);
    }

    private BlockPos findNearestOre() {
        BlockPos origin = minion.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int x = -SEARCH_RADIUS; x <= SEARCH_RADIUS; x++) {
            for (int y = -SEARCH_RADIUS; y <= SEARCH_RADIUS; y++) {
                for (int z = -SEARCH_RADIUS; z <= SEARCH_RADIUS; z++) {
                    BlockPos pos = origin.offset(x, y, z);
                    BlockState state = minion.level().getBlockState(pos);
                    if (isOre(state)) {
                        double d = origin.distSqr(pos);
                        if (d < bestDist) { bestDist = d; best = pos; }
                    }
                }
            }
        }
        return best;
    }
}
