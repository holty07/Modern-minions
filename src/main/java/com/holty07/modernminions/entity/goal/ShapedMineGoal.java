package com.holty07.modernminions.entity.goal;

import com.holty07.modernminions.entity.MinionEntity;
import com.holty07.modernminions.entity.MiningShape;
import com.holty07.modernminions.entity.MinionMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * Mines blocks in a deterministic shape pattern relative to the minion's
 * position and facing when the goal first starts.
 *
 * Pattern          | Width | Height | Depth progression
 * STRIP            |   1   |   3    | Flat, straight
 * DOWN             |   1   |   4    | -1 Y per step
 * ESCAPE           |   1   |   4    | +1 Y per step
 * SMART            |   1   |   3    | 64 steps forward then 3 steps right
 */
public class ShapedMineGoal extends Goal {

    private static final double REACH_SQ = 9.0;     // 3-block reach
    private static final int NAV_INTERVAL = 10;
    private static final int DEPOSIT_THRESHOLD = 36; // items before depositing
    private static final int STUCK_TIMEOUT = 120;    // ticks before skipping unreachable block
    private static final int MAX_STEPS = 512;

    private final MinionEntity minion;

    // Initialised in start()
    private BlockPos origin;
    private Direction facing;

    // Progress tracking
    private int step;      // which column we are on
    private int colIdx;    // which block within the column
    private int breakTick;
    private int navCooldown;
    private int stuckTimer;

    // SMART mode
    private boolean smartBranching;

    // Deposit state
    private boolean depositing;
    private @Nullable BlockPos returnAfterDeposit;

    public ShapedMineGoal(MinionEntity minion) {
        this.minion = minion;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    // ---- Goal lifecycle ----

    @Override
    public boolean canUse() {
        return minion.getMode() == MinionMode.MINE;
    }

    @Override
    public boolean canContinueToUse() {
        return minion.getMode() == MinionMode.MINE;
    }

    @Override
    public void start() {
        origin = minion.blockPosition();
        facing = horizontalFacing(minion);
        step = 0;
        colIdx = 0;
        breakTick = 0;
        navCooldown = 0;
        stuckTimer = 0;
        smartBranching = false;
        depositing = false;
        returnAfterDeposit = null;
    }

    @Override
    public void stop() {
        minion.getNavigation().stop();
        clearProgress(null);
    }

    @Override
    public void tick() {
        if (depositing) { tickDeposit(); return; }

        BlockPos target = currentTarget();
        if (target == null) return; // Pattern complete or past max

        BlockState state = minion.level().getBlockState(target);

        // Skip air / unbreakable / liquid
        if (state.isAir() || state.liquid() || state.getDestroySpeed(minion.level(), target) < 0) {
            advance();
            return;
        }

        double distSq = minion.blockPosition().distSqr(target);

        if (distSq > REACH_SQ) {
            // Navigate toward the target
            stuckTimer++;
            if (stuckTimer >= STUCK_TIMEOUT) { stuckTimer = 0; advance(); return; }
            if (--navCooldown <= 0) {
                navCooldown = NAV_INTERVAL;
                minion.getNavigation().moveTo(
                        target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.1);
            }
            return;
        }

        // In range — break the block
        stuckTimer = 0;
        int breakTime = Math.max(10, (int) (state.getDestroySpeed(minion.level(), target) * 12));
        breakTick++;
        ((ServerLevel) minion.level()).destroyBlockProgress(
                minion.getId(), target, Math.min(9, breakTick * 10 / breakTime));

        if (breakTick >= breakTime) {
            clearProgress(target);
            doMine(target, state);
            breakTick = 0;
            advance();

            // Trigger deposit if inventory is full and storage is set
            if (minion.getMiningInventorySize() >= DEPOSIT_THRESHOLD
                    && minion.getStoragePos() != null) {
                returnAfterDeposit = minion.blockPosition();
                depositing = true;
            }
        }
    }

    // ---- Deposit logic ----

    private void tickDeposit() {
        BlockPos storage = minion.getStoragePos();
        if (storage == null) { depositing = false; return; }

        if (minion.blockPosition().distSqr(storage) > 16.0) {
            if (--navCooldown <= 0) {
                navCooldown = NAV_INTERVAL;
                minion.getNavigation().moveTo(
                        storage.getX() + 0.5, storage.getY(), storage.getZ() + 0.5, 1.2);
            }
            return;
        }

        minion.depositToStorage();
        depositing = false;

        if (returnAfterDeposit != null) {
            minion.getNavigation().moveTo(
                    returnAfterDeposit.getX() + 0.5, returnAfterDeposit.getY(),
                    returnAfterDeposit.getZ() + 0.5, 1.1);
            returnAfterDeposit = null;
        }
    }

    // ---- Pattern helpers ----

    @Nullable
    private BlockPos currentTarget() {
        List<BlockPos> col = columnForStep(step);
        if (col.isEmpty() || colIdx >= col.size()) return null;
        return col.get(colIdx);
    }

    private void advance() {
        List<BlockPos> col = columnForStep(step);
        colIdx++;
        if (colIdx >= col.size()) {
            colIdx = 0;
            step++;

            // SMART: transition from strip to branch
            if (minion.getMiningShape() == MiningShape.SMART
                    && !smartBranching && step >= 64) {
                smartBranching = true;
                step = 0;
            }
        }
        navCooldown = 0;
    }

    private List<BlockPos> columnForStep(int s) {
        if (s >= MAX_STEPS) return List.of();
        return switch (minion.getMiningShape()) {
            case STRIP -> column(origin.relative(facing, s + 1), origin.getY(), 3);
            case DOWN -> column(origin.relative(facing, s + 1), origin.getY() - s, 4);
            case ESCAPE -> column(origin.relative(facing, s + 1), origin.getY() + s, 4);
            case SMART -> {
                if (!smartBranching) {
                    // Main strip
                    yield column(origin.relative(facing, s + 1), origin.getY(), 3);
                } else if (s < 3) {
                    // 3-block branch to the right of the strip endpoint
                    BlockPos branchBase = origin.relative(facing, 64)
                            .relative(turnRight(facing), s + 1);
                    yield column(branchBase, origin.getY(), 3);
                } else {
                    yield List.of(); // Branch done
                }
            }
        };
    }

    /** Build a list of blocks from baseY upward, all at the XZ of anchor. */
    private static List<BlockPos> column(BlockPos anchor, int baseY, int height) {
        List<BlockPos> list = new ArrayList<>(height);
        for (int i = 0; i < height; i++) {
            list.add(new BlockPos(anchor.getX(), baseY + i, anchor.getZ()));
        }
        return list;
    }

    // ---- Mining ----

    private void doMine(BlockPos pos, BlockState state) {
        ServerLevel level = (ServerLevel) minion.level();
        ItemStack tool = new ItemStack(Items.IRON_PICKAXE);
        List<ItemStack> drops = Block.getDrops(state, level, pos, level.getBlockEntity(pos), minion, tool);
        for (ItemStack drop : drops) minion.addToMiningInventory(drop);
        level.removeBlock(pos, false);
    }

    private void clearProgress(@Nullable BlockPos pos) {
        if (!minion.level().isClientSide() && pos != null) {
            ((ServerLevel) minion.level()).destroyBlockProgress(minion.getId(), pos, -1);
        }
    }

    // ---- Utilities ----

    private static Direction turnRight(Direction d) {
        return switch (d) {
            case NORTH -> Direction.EAST;
            case EAST  -> Direction.SOUTH;
            case SOUTH -> Direction.WEST;
            case WEST  -> Direction.NORTH;
            default    -> Direction.EAST;
        };
    }

    private static Direction horizontalFacing(MinionEntity entity) {
        Direction d = entity.getDirection();
        return (d == Direction.UP || d == Direction.DOWN) ? Direction.NORTH : d;
    }
}
