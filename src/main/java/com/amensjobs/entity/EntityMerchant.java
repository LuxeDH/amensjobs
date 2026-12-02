package com.amensjobs.entity;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

import com.amensjobs.network.NetworkHandler;
import com.amensjobs.network.OpenShopPacket;

public class EntityMerchant extends EntityCreature {

    private int talkCooldown = 0;
    private float spawnYaw = 0.0F;

    public EntityMerchant(World world) {
        super(world);
        setSize(0.6F, 1.95F);
        setCustomNameTag("§eПрохор §f(Торговец)");
        setAlwaysRenderNameTag(true);

        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new EntityAIWatchClosest(this, EntityPlayer.class, 8.0F));
        this.tasks.addTask(2, new EntityAILookIdle(this));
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

        if (player instanceof EntityPlayerMP) {
            NetworkHandler.INSTANCE.sendTo(new OpenShopPacket(), (EntityPlayerMP) player);
        }
        return true;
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
