package com.amensjobs.items;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;

import com.amensjobs.AmensJobs;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class ItemLumberjackAxe extends Item {

    public ItemLumberjackAxe() {
        setMaxStackSize(1);
        setMaxDamage(0);
        setCreativeTab(CreativeTabs.tabTools);
        setUnlocalizedName("lumberjack_axe");
        setTextureName(AmensJobs.MODID + ":lumberjack_axe");
    }

    @Override
    public boolean isDamageable() {
        return false;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerIcons(IIconRegister register) {
        itemIcon = register.registerIcon(AmensJobs.MODID + ":lumberjack_axe");
    }

    @Override
    public boolean isFull3D() {
        return true;
    }
}
