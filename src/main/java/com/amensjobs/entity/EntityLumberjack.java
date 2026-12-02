package com.amensjobs.entity;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.amensjobs.items.ItemLumberjackAxe;
import com.amensjobs.jobs.JobLevel;
import com.amensjobs.jobs.JobType;
import com.amensjobs.jobs.PlayerJobData;
import com.amensjobs.minigame.JobSession;
import com.amensjobs.minigame.SessionManager;
import com.amensjobs.network.NetworkHandler;
import com.amensjobs.network.OpenDialogPacket;
import com.amensjobs.storage.PlayerStorage;

public class EntityLumberjack extends EntityCreature {

    private int talkCooldown = 0;
    private float spawnYaw = 0.0F;

    public EntityLumberjack(World world) {
        super(world);
        setSize(0.6F, 1.95F);
        setCustomNameTag("§6Кузьма §f(Лесоруб)");
        setAlwaysRenderNameTag(true);

        // Убираем AI, чтобы не двигался
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        this.tasks.addTask(2, new EntityAILookIdle(this));
        setCurrentItemOrArmor(0, new ItemStack(com.amensjobs.items.ModItems.lumberjackAxe));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(20.0D);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.0D);
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    public void applyEntityCollision(net.minecraft.entity.Entity entity) {
        // Полностью отключаем толкание
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return false;
    }

    @Override
    public void setLocationAndAngles(double x, double y, double z, float yaw, float pitch) {
        super.setLocationAndAngles(x, y, z, yaw, pitch);
        this.spawnYaw = yaw;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();

        // Принудительно стоим на месте
        this.motionX = 0;
        this.motionY = 0;
        this.motionZ = 0;
        this.moveForward = 0;
        this.moveStrafing = 0;

        // Фиксируем взгляд
        this.rotationPitch = 0;
        this.rotationYaw = spawnYaw;
        this.renderYawOffset = spawnYaw;
        this.prevRenderYawOffset = spawnYaw;

        if (talkCooldown > 0) {
            talkCooldown--;
        }
    }

    @Override
    public boolean interact(EntityPlayer player) {
        if (worldObj.isRemote) {
            return true;
        }

        if (talkCooldown > 0) {
            return true;
        }

        talkCooldown = 10;

        PlayerStorage storage = PlayerStorage.getOrCreate(player);
        PlayerJobData data = storage.getJobData(player);

        if (data.hasActiveQuest()) {
            if (data.getActiveQuest()
                .getJobType() == JobType.LUMBERJACK) {
                finishShift(player, storage, data);
            } else {
                player.addChatMessage(
                    new ChatComponentText(
                        StatCollector.translateToLocal("chat.amensjobs.lumberjack.other_job_active")));
            }
            return true;
        }

        showLevelMenu(player, data);
        return true;
    }

    private void showLevelMenu(EntityPlayer player, PlayerJobData data) {
        if (player instanceof EntityPlayerMP) {
            NetworkHandler.INSTANCE
                .sendTo(new OpenDialogPacket(OpenDialogPacket.JOB_LUMBERJACK), (EntityPlayerMP) player);
        }
    }

    public static void handleLevelChoice(EntityPlayer player, int level) {
        PlayerStorage storage = PlayerStorage.getOrCreate(player);
        PlayerJobData data = storage.getJobData(player);

        if (data.hasActiveQuest()) {
            player.addChatMessage(
                new ChatComponentText(StatCollector.translateToLocal("chat.amensjobs.quest.already_active")));
            return;
        }

        if (level < 0 || level > 2) {
            level = (int) (Math.random() * 3);
        }

        acceptShiftLogic(player, storage, data, level);
    }

    private static void acceptShiftLogic(EntityPlayer player, PlayerStorage storage, PlayerJobData data, int level) {
        if (level < 0 || level > 2) {
            level = (int) (Math.random() * 3);
        }

        JobLevel jobLevel = JobLevel.getLumberjackLevel(level);

        storage.storeAllItems(player);
        data.startShift(JobType.LUMBERJACK);

        ItemStack axe = new ItemStack(com.amensjobs.items.ModItems.lumberjackAxe);
        player.inventory.addItemStackToInventory(axe);

        JobSession session = SessionManager.startSession(player, JobType.LUMBERJACK, jobLevel.getDurability());

        if (session != null && session.isBossObjective()) {
            com.amensjobs.util.Broadcast.bossObjectiveStarted(player, "chat.amensjobs.boss.announce.lumberjack");
            com.amensjobs.util.JobSounds.playBossStart(player);
        }

        com.amensjobs.util.JobSounds.playShiftStart(player);

        player.addChatMessage(
            new ChatComponentText(
                StatCollector.translateToLocalFormatted(
                    "chat.amensjobs.lumberjack.shift_started",
                    jobLevel.getDisplayName(),
                    jobLevel.getDurability(),
                    jobLevel.getCubicsReward())));
    }

    private void finishShift(EntityPlayer player, PlayerStorage storage, PlayerJobData data) {
        JobSession session = SessionManager.getSession(player);

        int earned = 0;
        int completed = 0;

        if (session != null) {
            earned = session.getCubicsEarned();
            completed = session.getTreesCompleted();
        }

        boolean minerUnlocked = false;
        if (earned > 0) {
            minerUnlocked = data.addCubics(JobType.LUMBERJACK, earned);
        }

        data.cancelQuest();

        if (storage.hasStoredItems()) {
            storage.restoreAllItems(player);
        }

        removeToolFromInventory(player);
        SessionManager.endSession(player);

        player.addChatMessage(
            new ChatComponentText(StatCollector.translateToLocal("chat.amensjobs.lumberjack.shift_complete")));
        player.addChatMessage(
            new ChatComponentText(
                StatCollector.translateToLocalFormatted("chat.amensjobs.lumberjack.trees_cut", completed)));
        player.addChatMessage(
            new ChatComponentText(StatCollector.translateToLocalFormatted("chat.amensjobs.shift.earned", earned)));

        com.amensjobs.util.JobSounds.playShiftEnd(player, earned);

        if (minerUnlocked) {
            player
                .addChatMessage(new ChatComponentText(StatCollector.translateToLocal("chat.amensjobs.miner_unlocked")));
            com.amensjobs.util.JobSounds.playMinerUnlocked(player);
        }

        com.amensjobs.util.CubicsSync.sync(player);
    }

    private void removeToolFromInventory(EntityPlayer player) {
        for (int i = 0; i < player.inventory.mainInventory.length; i++) {
            ItemStack stack = player.inventory.mainInventory[i];
            if (stack != null && stack.getItem() instanceof ItemLumberjackAxe) {
                player.inventory.mainInventory[i] = null;
                break;
            }
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setFloat("spawnYaw", spawnYaw);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        spawnYaw = nbt.getFloat("spawnYaw");
    }
}
