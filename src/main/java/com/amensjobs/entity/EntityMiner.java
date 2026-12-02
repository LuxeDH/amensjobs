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

import com.amensjobs.items.ItemMinerPickaxe;
import com.amensjobs.jobs.JobLevel;
import com.amensjobs.jobs.JobType;
import com.amensjobs.jobs.PlayerJobData;
import com.amensjobs.minigame.JobSession;
import com.amensjobs.minigame.SessionManager;
import com.amensjobs.network.NetworkHandler;
import com.amensjobs.network.OpenDialogPacket;
import com.amensjobs.storage.PlayerStorage;

public class EntityMiner extends EntityCreature {

    private int talkCooldown = 0;
    private float spawnYaw = 0.0F;

    public EntityMiner(World world) {
        super(world);
        setSize(0.6F, 1.95F);
        setCustomNameTag("§5Дарья §f(Шахтёр)");
        setAlwaysRenderNameTag(true);

        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        this.tasks.addTask(2, new EntityAILookIdle(this));
        setCurrentItemOrArmor(0, new ItemStack(com.amensjobs.items.ModItems.minerPickaxe));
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
        // отключаем толкание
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

        this.motionX = 0;
        this.motionY = 0;
        this.motionZ = 0;
        this.moveForward = 0;
        this.moveStrafing = 0;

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

        if (!data.canUnlockMiner()) {
            int remaining = com.amensjobs.config.AmensJobsConfig.minerUnlockThreshold - data.getLumberjackEarnings();
            player.addChatMessage(
                new ChatComponentText(
                    StatCollector.translateToLocalFormatted("chat.amensjobs.miner.not_enough_earnings", remaining)));
            return true;
        }

        if (data.hasActiveQuest()) {
            if (data.getActiveQuest()
                .getJobType() == JobType.MINER) {
                finishShift(player, storage, data);
            } else {
                player.addChatMessage(
                    new ChatComponentText(StatCollector.translateToLocal("chat.amensjobs.miner.other_job_active")));
            }
            return true;
        }

        showLevelMenu(player, data);
        return true;
    }

    private void showLevelMenu(EntityPlayer player, PlayerJobData data) {
        if (player instanceof EntityPlayerMP) {
            NetworkHandler.INSTANCE.sendTo(new OpenDialogPacket(OpenDialogPacket.JOB_MINER), (EntityPlayerMP) player);
        }
    }

    public static void handleLevelChoice(EntityPlayer player, int level) {
        PlayerStorage storage = PlayerStorage.getOrCreate(player);
        PlayerJobData data = storage.getJobData(player);

        // ВАЖНО: эта проверка дублирует ту, что в interact() (открытие GUI), а не заменяет её.
        // interact() - это просто UX-подсказка на клиенте; реальная авторизация должна жить
        // здесь, в точке, где смена фактически выдаётся, иначе игрок может обойти её, прислав
        // AcceptShiftPacket напрямую, без единого клика по NPC.
        if (!data.canUnlockMiner()) {
            int remaining = com.amensjobs.config.AmensJobsConfig.minerUnlockThreshold - data.getLumberjackEarnings();
            player.addChatMessage(
                new ChatComponentText(
                    StatCollector.translateToLocalFormatted("chat.amensjobs.miner.not_enough_earnings", remaining)));
            return;
        }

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

        JobLevel jobLevel = JobLevel.getMinerLevel(level);

        java.util.List<com.amensjobs.minigame.OreLocation> available = com.amensjobs.minigame.OreLocationsRegistry
            .getByLevel(level);
        if (available.isEmpty()) {
            player.addChatMessage(
                new ChatComponentText(
                    StatCollector.translateToLocalFormatted("chat.amensjobs.miner.no_ore_configured", level, level)));
            return;
        }

        storage.storeAllItems(player);
        data.startShift(JobType.MINER);

        ItemStack pickaxe = new ItemStack(com.amensjobs.items.ModItems.minerPickaxe);
        player.inventory.addItemStackToInventory(pickaxe);

        JobSession session = SessionManager.startSession(player, JobType.MINER, jobLevel.getDurability());

        if (session != null && session.isBossObjective()) {
            com.amensjobs.util.Broadcast.bossObjectiveStarted(player, "chat.amensjobs.boss.announce.miner");
            com.amensjobs.util.JobSounds.playBossStart(player);
        }

        com.amensjobs.util.JobSounds.playShiftStart(player);

        player.addChatMessage(
            new ChatComponentText(
                StatCollector.translateToLocalFormatted(
                    "chat.amensjobs.miner.shift_started",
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

        if (earned > 0) {
            data.addCubics(JobType.MINER, earned);
        }

        data.cancelQuest();

        if (storage.hasStoredItems()) {
            storage.restoreAllItems(player);
        }

        removeToolFromInventory(player);
        SessionManager.endSession(player);

        player.addChatMessage(
            new ChatComponentText(StatCollector.translateToLocal("chat.amensjobs.miner.shift_complete")));
        player.addChatMessage(
            new ChatComponentText(
                StatCollector.translateToLocalFormatted("chat.amensjobs.miner.ore_mined", completed)));
        player.addChatMessage(
            new ChatComponentText(StatCollector.translateToLocalFormatted("chat.amensjobs.shift.earned", earned)));

        com.amensjobs.util.JobSounds.playShiftEnd(player, earned);

        com.amensjobs.util.CubicsSync.sync(player);
    }

    private void removeToolFromInventory(EntityPlayer player) {
        for (int i = 0; i < player.inventory.mainInventory.length; i++) {
            ItemStack stack = player.inventory.mainInventory[i];
            if (stack != null && stack.getItem() instanceof ItemMinerPickaxe) {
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
