package com.holty07.modernminions.item;

import com.holty07.modernminions.entity.MinionEntity;
import com.holty07.modernminions.entity.MinionMode;
import com.holty07.modernminions.entity.MiningShape;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;

import java.util.List;
import java.util.UUID;

public class MinionStaffItem extends Item {

    public MinionStaffItem(Properties properties) {
        super(properties);
    }

    /**
     * Right-click on a block that has an IItemHandler (chest, barrel, hopper…)
     * → sets that block as the storage target for all owned minions.
     */
    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;

        if (!level.isClientSide()) {
            var be = level.getBlockEntity(pos);
            if (be != null && be.getCapability(Capabilities.ItemHandler.BLOCK, null) != null) {
                List<MinionEntity> minions = getOwnedMinions(player, (ServerLevel) level);
                if (minions.isEmpty()) {
                    player.displayClientMessage(
                            Component.translatable("message.modernminions.no_minions"), true);
                    return InteractionResult.FAIL;
                }
                for (MinionEntity m : minions) m.setStoragePos(pos);
                player.displayClientMessage(
                        Component.translatable("message.modernminions.storage_set"), true);
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    /**
     * Right-click in air → cycle mode.
     * Shift+right-click in air → cycle mining shape (only meaningful in MINE mode).
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            List<MinionEntity> minions = getOwnedMinions(player, (ServerLevel) level);
            if (minions.isEmpty()) {
                player.displayClientMessage(
                        Component.translatable("message.modernminions.no_minions"), true);
                return InteractionResultHolder.fail(stack);
            }

            if (player.isShiftKeyDown()) {
                cycleMiningShape(player, minions);
            } else {
                cycleMode(player, minions);
            }
        }
        return InteractionResultHolder.success(stack);
    }

    private void cycleMode(Player player, List<MinionEntity> minions) {
        MinionMode[] modes = MinionMode.values();
        MinionMode next = modes[(minions.get(0).getMode().ordinal() + 1) % modes.length];
        for (MinionEntity m : minions) m.setMode(next);
        player.displayClientMessage(
                Component.translatable("message.modernminions.mode_changed",
                        Component.translatable(next.getTranslationKey())), true);
    }

    private void cycleMiningShape(Player player, List<MinionEntity> minions) {
        MiningShape[] shapes = MiningShape.values();
        MiningShape next = shapes[(minions.get(0).getMiningShape().ordinal() + 1) % shapes.length];
        for (MinionEntity m : minions) m.setMiningShape(next);
        player.displayClientMessage(
                Component.translatable("message.modernminions.shape_changed",
                        Component.translatable(next.getTranslationKey())), true);
    }

    private static List<MinionEntity> getOwnedMinions(Player player, ServerLevel level) {
        UUID uuid = player.getUUID();
        return level.getEntitiesOfClass(
                MinionEntity.class,
                player.getBoundingBox().inflate(256, 64, 256),
                e -> e.getOwnerUUID().map(uuid::equals).orElse(false));
    }
}
