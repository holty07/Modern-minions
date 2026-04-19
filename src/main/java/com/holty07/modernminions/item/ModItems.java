package com.holty07.modernminions.item;

import com.holty07.modernminions.ModernMinions;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, ModernMinions.MODID);

    public static final DeferredHolder<Item, MinionStaffItem> MINION_STAFF =
            ITEMS.register("minion_staff", () -> new MinionStaffItem(
                    new Item.Properties().stacksTo(1)));
}
