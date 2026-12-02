package com.amensjobs.storage;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraftforge.common.IExtendedEntityProperties;

import com.amensjobs.AmensJobs;
import com.amensjobs.jobs.PlayerJobData;

public class PlayerStorage implements IExtendedEntityProperties {

    public static final String EXT_PROP_NAME = "AmensJobsData";

    private PlayerJobData jobData;
    private NBTTagList storedInventory;
    private NBTTagCompound homeLocation;

    private UUID ownerUuid;
    private String ownerName;

    public PlayerStorage() {
        this.storedInventory = null;
    }

    public static void register(EntityPlayer player) {
        if (player.getExtendedProperties(EXT_PROP_NAME) == null) {
            player.registerExtendedProperties(EXT_PROP_NAME, new PlayerStorage());
        }
    }

    public static PlayerStorage get(EntityPlayer player) {
        return (PlayerStorage) player.getExtendedProperties(EXT_PROP_NAME);
    }

    public static PlayerStorage getOrCreate(EntityPlayer player) {
        register(player);
        return get(player);
    }

    private void updateOwner(EntityPlayer player) {
        if (player == null) {
            return;
        }

        if (player.getGameProfile() != null) {
            this.ownerUuid = player.getGameProfile()
                .getId();
            this.ownerName = player.getGameProfile()
                .getName();
        }

        if (jobData != null && jobData.getPlayerUUID() == null && ownerUuid != null) {
            jobData = PlayerJobData.readFromNBT(jobData.writeToNBT(), ownerUuid, ownerName);
        } else if (jobData != null && ownerName != null) {
            jobData.setPlayerName(ownerName);
        }
    }

    public PlayerJobData getJobData(EntityPlayer player) {
        updateOwner(player);

        if (jobData == null) {
            jobData = new PlayerJobData(ownerUuid, ownerName);
        }

        return jobData;
    }

    public void storeAllItems(EntityPlayer player) {
        updateOwner(player);
        this.storedInventory = new NBTTagList();

        for (int i = 0; i < player.inventory.mainInventory.length; i++) {
            ItemStack stack = player.inventory.mainInventory[i];
            if (stack != null) {
                NBTTagCompound itemTag = new NBTTagCompound();
                itemTag.setInteger("Slot", i);
                stack.writeToNBT(itemTag);
                storedInventory.appendTag(itemTag);
            }
        }

        for (int i = 0; i < player.inventory.armorInventory.length; i++) {
            ItemStack armor = player.inventory.armorInventory[i];
            if (armor != null) {
                NBTTagCompound itemTag = new NBTTagCompound();
                itemTag.setInteger("Slot", 100 + i);
                armor.writeToNBT(itemTag);
                storedInventory.appendTag(itemTag);
            }
        }

        player.inventory.clearInventory(null, -1);
        player.inventory.markDirty();

        AmensJobs.LOG.info("[AmensJobs] Вещи " + player.getCommandSenderName() + " сохранены.");
    }

    public void restoreAllItems(EntityPlayer player) {
        updateOwner(player);

        if (storedInventory == null) {
            return;
        }

        // Всё, что успело оказаться в mainInventory к этому моменту (обычно это только
        // рабочий инструмент, который вызывающий код снимет отдельным шагом сразу после этого
        // вызова, но теоретически туда может попасть и что-то ещё, подобранное за смену) -
        // не должно молча стираться перезаписью старого снимка. Сохраняем и возвращаем это
        // поверх восстановленных вещей, а не выбрасываем.
        java.util.List<ItemStack> leftovers = new java.util.ArrayList<ItemStack>();
        for (int i = 0; i < player.inventory.mainInventory.length; i++) {
            ItemStack stack = player.inventory.mainInventory[i];
            if (stack != null) {
                leftovers.add(stack);
            }
        }

        player.inventory.clearInventory(null, -1);

        for (int i = 0; i < storedInventory.tagCount(); i++) {
            NBTTagCompound itemTag = storedInventory.getCompoundTagAt(i);
            ItemStack stack = ItemStack.loadItemStackFromNBT(itemTag);
            if (stack != null) {
                int slot = itemTag.getInteger("Slot");
                if (slot >= 100) {
                    int armorSlot = slot - 100;
                    if (armorSlot >= 0 && armorSlot < player.inventory.armorInventory.length) {
                        player.inventory.armorInventory[armorSlot] = stack;
                    }
                } else {
                    if (slot >= 0 && slot < player.inventory.mainInventory.length) {
                        player.inventory.mainInventory[slot] = stack;
                    }
                }
            }
        }

        storedInventory = null;

        // Досыпаем "лишние" вещи (см. leftovers выше) в оставшееся свободное место;
        // то, что физически не влезло - роняем под ноги игроку, а не удаляем.
        for (ItemStack extra : leftovers) {
            if (!player.inventory.addItemStackToInventory(extra)) {
                player.dropPlayerItemWithRandomChoice(extra, false);
            }
        }

        player.inventory.markDirty();

        AmensJobs.LOG.info("[AmensJobs] Вещи " + player.getCommandSenderName() + " возвращены.");
    }

    public boolean hasStoredItems() {
        return storedInventory != null && storedInventory.tagCount() > 0;
    }

    public void setHomeLocation(NBTTagCompound tag) {
        this.homeLocation = tag;
    }

    public NBTTagCompound getHomeLocation() {
        return homeLocation;
    }

    public void clearHomeLocation() {
        this.homeLocation = null;
    }

    public void copyFrom(PlayerStorage other, EntityPlayer player) {
        if (other == null) {
            return;
        }

        updateOwner(player);

        if (other.jobData != null) {
            this.jobData = PlayerJobData.readFromNBT(other.jobData.writeToNBT(), ownerUuid, ownerName);
        } else {
            this.jobData = null;
        }

        if (other.storedInventory != null) {
            this.storedInventory = (NBTTagList) other.storedInventory.copy();
        } else {
            this.storedInventory = null;
        }

        if (other.homeLocation != null) {
            this.homeLocation = (NBTTagCompound) other.homeLocation.copy();
        } else {
            this.homeLocation = null;
        }
    }

    @Override
    public void init(Entity entity, World world) {
        // Ничего не делаем здесь.
        // EntityConstructing вызывается слишком рано: игрок ещё не полностью создан.
    }

    @Override
    public void saveNBTData(NBTTagCompound compound) {
        NBTTagCompound data = new NBTTagCompound();

        if (jobData != null) {
            data.setTag("jobData", jobData.writeToNBT());
        }

        if (storedInventory != null) {
            data.setTag("storedInventory", storedInventory.copy());
        }

        if (homeLocation != null) {
            data.setTag("homeLocation", homeLocation.copy());
        }

        compound.setTag(EXT_PROP_NAME, data);
    }

    @Override
    public void loadNBTData(NBTTagCompound compound) {
        if (!compound.hasKey(EXT_PROP_NAME)) {
            return;
        }

        NBTTagCompound data = compound.getCompoundTag(EXT_PROP_NAME);

        if (data.hasKey("jobData")) {
            jobData = PlayerJobData.readFromNBT(data.getCompoundTag("jobData"), ownerUuid, ownerName);
        } else {
            jobData = null;
        }

        if (data.hasKey("storedInventory")) {
            storedInventory = (NBTTagList) data.getTagList("storedInventory", 10)
                .copy();
        } else {
            storedInventory = null;
        }

        if (data.hasKey("homeLocation")) {
            homeLocation = (NBTTagCompound) data.getCompoundTag("homeLocation")
                .copy();
        } else {
            homeLocation = null;
        }
    }
}
