package com.amensjobs.network;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.StatCollector;

import com.amensjobs.jobs.PlayerJobData;
import com.amensjobs.shop.ShopItem;
import com.amensjobs.shop.ShopRegistry;
import com.amensjobs.storage.PlayerStorage;
import com.amensjobs.util.ServerThreadExecutor;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public class BuyItemPacket implements IMessage {

    private int itemIndex;
    private int amount;

    public BuyItemPacket() {}

    public BuyItemPacket(int itemIndex, int amount) {
        this.itemIndex = itemIndex;
        this.amount = amount;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        itemIndex = buf.readInt();
        amount = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(itemIndex);
        buf.writeInt(amount);
    }

    public static class Handler implements IMessageHandler<BuyItemPacket, IMessage> {

        @Override
        public IMessage onMessage(final BuyItemPacket message, MessageContext ctx) {
            final EntityPlayer player = ctx.getServerHandler().playerEntity;
            if (player == null) {
                return null;
            }

            ServerThreadExecutor.schedule(new Runnable() {

                @Override
                public void run() {
                    handleBuy(player, message);
                }
            });
            return null;
        }

        private void handleBuy(EntityPlayer player, BuyItemPacket message) {
            ShopItem item = ShopRegistry.getByIndex(message.itemIndex);
            if (item == null) {
                return;
            }

            int amount = message.amount;
            if (amount != 1 && amount != 16 && amount != 64) {
                return;
            }

            ItemStack stack = item.createStack(amount);
            if (stack == null) {
                send(player, StatCollector.translateToLocal("chat.amensjobs.shop.item_unavailable"));
                return;
            }

            int totalPrice = item.getPrice() * amount;

            PlayerStorage storage = PlayerStorage.getOrCreate(player);
            PlayerJobData data = storage.getJobData(player);

            if (data.getTotalCubics() < totalPrice) {
                send(
                    player,
                    StatCollector.translateToLocalFormatted("chat.amensjobs.shop.not_enough_cubics", totalPrice));
                return;
            }

            if (!hasFreeSpaceFor(player, stack)) {
                send(player, StatCollector.translateToLocal("chat.amensjobs.shop.inventory_full"));
                return;
            }

            if (!data.spendCubics(totalPrice)) {
                send(player, StatCollector.translateToLocal("chat.amensjobs.shop.spend_error"));
                return;
            }

            player.inventory.addItemStackToInventory(stack);
            player.inventory.markDirty();

            send(
                player,
                StatCollector.translateToLocalFormatted(
                    "chat.amensjobs.shop.purchased",
                    stack.getDisplayName(),
                    amount,
                    totalPrice));

            player.worldObj.playSoundAtEntity(player, "random.orb", 0.6F, 1.2F);

            com.amensjobs.util.CubicsSync.sync(player);
        }

        private boolean hasFreeSpaceFor(EntityPlayer player, ItemStack stack) {
            ItemStack copy = stack.copy();

            for (int i = 0; i < player.inventory.mainInventory.length; i++) {
                ItemStack slot = player.inventory.mainInventory[i];
                if (slot == null) {
                    return true;
                }
                if (slot.isItemEqual(copy) && ItemStack.areItemStackTagsEqual(slot, copy)) {
                    int maxAdd = slot.getMaxStackSize() - slot.stackSize;
                    if (maxAdd >= copy.stackSize) {
                        return true;
                    }
                    copy.stackSize -= maxAdd;
                }
            }
            return false;
        }

        private void send(EntityPlayer player, String text) {
            player.addChatMessage(new ChatComponentText(text));
        }
    }
}
