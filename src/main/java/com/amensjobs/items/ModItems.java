package com.amensjobs.items;

import net.minecraft.item.Item;

import com.amensjobs.AmensJobs;

import cpw.mods.fml.common.registry.GameRegistry;

public class ModItems {

    public static Item lumberjackAxe;
    public static Item minerPickaxe;

    public static void init() {
        lumberjackAxe = new ItemLumberjackAxe();
        minerPickaxe = new ItemMinerPickaxe();

        GameRegistry.registerItem(lumberjackAxe, "lumberjack_axe");
        GameRegistry.registerItem(minerPickaxe, "miner_pickaxe");

        AmensJobs.LOG.info("[AmensJobs] Предметы зарегистрированы.");
    }
}
