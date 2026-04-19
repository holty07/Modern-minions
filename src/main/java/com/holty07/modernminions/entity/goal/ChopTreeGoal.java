package com.holty07.modernminions.entity.goal;

import com.holty07.modernminions.entity.MinionEntity;
import com.holty07.modernminions.entity.MinionMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

public class ChopTreeGoal extends Goal {

    private static final int SEARCH_RADIUS = 12;
    private static final double REACH_SQ = 9.0; // 3 blocks
    private static final int BREAK_TICKS = 30;

    private final MinionEntity minion;
    private BlockPos targetLog;
    private int breakTick;
    private int navTimer;

    public ChopTreeGoal(MinionEntity minion) {
        this.minion = minion;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (minion.getMode() != MinionMode.CHOP) return false;
        targetLog = findNearestLog();
        return targetLog != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (minion.getMode() != MinionMode.CHOP || targetLog == null) return false;
        return minion.level().getBlockState(targetLog).is(BlockTags.LOGS);
    }

    @Override
    public void start() {
        breakTick = 0;
        navTimer = 0;
    }

    @Override
    public void stop() {
        if (!minion.level().isClientSide() && targetLog != null) {
            ((ServerLevel) minion.level()).destroyBlockProgress(minion.getId(), targetLog, -1);
        }
        targetLog = null;
        minion.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (targetLog == null) return;

        if (--navTimer <= 0) {
            navTimer = 10;
            minion.getNavigation().moveTo(
                    targetLog.getX() + 0.5, targetLog.getY(), targetLog.getZ() + 0.5, 1.1);
        }

        if (minion.blockPosition().distSqr(targetLog) <= REACH_SQ) {
            breakTick++;
            int progress = (int) ((breakTick / (float) BREAK_TICKS) * 10);
            ((ServerLevel) minion.level()).destroyBlockProgress(minion.getId(), targetLog, progress);

            if (breakTick >= BREAK_TICKS) {
                chopWholeTree(targetLog);
                targetLog = findNearestLog();
                breakTick = 0;
            }
        }
    }

    private void chopWholeTree(BlockPos start) {
        ServerLevel level = (ServerLevel) minion.level();
        Set<BlockPos> logs = floodFillLogs(start, level);
        for (BlockPos pos : logs) {
            BlockState state = level.getBlockState(pos);
            if (!state.is(BlockTags.LOGS)) continue;
            Block.dropResources(state, level, pos, null, minion, new ItemStack(Items.IRON_AXE));
            level.removeBlock(pos, false);
        }
    }

    /** BFS from a root log up through all connected logs (caps at 200 to avoid griefing). */
    private static Set<BlockPos> floodFillLogs(BlockPos start, ServerLevel level) {
        Set<BlockPos> visited = new LinkedHashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        while (!queue.isEmpty() && visited.size() < 200) {
            BlockPos pos = queue.poll();
            if (visited.contains(pos)) continue;
            if (!level.getBlockState(pos).is(BlockTags.LOGS)) continue;
            visited.add(pos);
            for (Direction dir : Direction.values()) {
                BlockPos next = pos.relative(dir);
                if (!visited.contains(next)) queue.add(next);
            }
        }
        return visited;
    }

    private BlockPos findNearestLog() {
        BlockPos origin = minion.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int x = -SEARCH_RADIUS; x <= SEARCH_RADIUS; x++) {
            for (int y = -2; y <= SEARCH_RADIUS; y++) {
                for (int z = -SEARCH_RADIUS; z <= SEARCH_RADIUS; z++) {
                    BlockPos pos = origin.offset(x, y, z);
                    if (minion.level().getBlockState(pos).is(BlockTags.LOGS)) {
                        double d = origin.distSqr(pos);
                        if (d < bestDist) { bestDist = d; best = pos; }
                    }
                }
            }
        }
        return best;
    }
}
