package com.amensjobs.shop;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.registry.GameRegistry;

public class ShopItem {

    private final String rawId;
    private final String category;
    private final String modId;
    private final String itemName;
    private final int meta;
    private final int price;

    /** true - резолвить через {@link Item#getItemById(int)} (numericId), а не через GameRegistry. */
    private final boolean numeric;
    private final int numericId;

    private ItemStack cachedStack;
    private boolean resolved;

    public ShopItem(String rawId, String category, String modId, String itemName, int meta, int price) {
        this.rawId = rawId;
        this.category = category;
        this.modId = modId;
        this.itemName = itemName;
        this.meta = meta;
        this.price = price;
        this.numeric = false;
        this.numericId = 0;
    }

    /**
     * Запись формата "numericId:meta" (или просто "numericId") - старый числовой Item ID,
     * который в этой сборке 1.7.10/NEI отдаётся при "Copy Item ID" для многих GT-мета-предметов
     * вместо строкового modid:itemname.
     */
    public ShopItem(String rawId, String category, int numericId, int meta, int price) {
        this.rawId = rawId;
        this.category = category;
        this.modId = null;
        this.itemName = null;
        this.meta = meta;
        this.price = price;
        this.numeric = true;
        this.numericId = numericId;
    }

    public String getRawId() {
        return rawId;
    }

    public String getCategory() {
        return category;
    }

    public String getModId() {
        return modId;
    }

    public String getItemName() {
        return itemName;
    }

    public int getMeta() {
        return meta;
    }

    public int getPrice() {
        return price;
    }

    public ItemStack createStack(int amount) {
        ItemStack template = getStack();
        if (template == null) {
            return null;
        }

        ItemStack copy = template.copy();
        copy.stackSize = amount;
        return copy;
    }

    public ItemStack getStack() {
        if (resolved) {
            return cachedStack;
        }

        resolved = true;
        Item item = numeric ? Item.getItemById(numericId) : GameRegistry.findItem(modId, itemName);
        if (item == null) {
            cachedStack = null;
            return null;
        }

        cachedStack = new ItemStack(item, 1, meta);
        return cachedStack;
    }

    public boolean isValid() {
        return getStack() != null;
    }
}
