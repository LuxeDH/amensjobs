package com.amensjobs.util;

import net.minecraft.entity.player.EntityPlayer;

import com.amensjobs.config.AmensJobsConfig;
import com.amensjobs.jobs.JobType;

public final class JobSounds {

    private JobSounds() {}

    public static void playHit(EntityPlayer player, JobType type, int level) {
        if (!enabled(player)) {
            return;
        }

        String sound = (type == JobType.LUMBERJACK) ? "dig.wood" : "dig.stone";
        float basePitch = 0.9F + player.worldObj.rand.nextFloat() * 0.4F;
        float pitch = basePitch * getLevelPitchModifier(level);
        player.worldObj.playSoundAtEntity(player, sound, 0.55F, pitch);
    }

    public static void playObjectiveComplete(EntityPlayer player, JobType type, int level) {
        if (!enabled(player)) {
            return;
        }

        float mod = getLevelPitchModifier(level);

        player.worldObj.playSoundAtEntity(player, "random.orb", 0.7F, 1.2F * mod);

        if (type == JobType.LUMBERJACK) {
            player.worldObj.playSoundAtEntity(player, "dig.wood", 1.0F, 0.7F * mod);
        } else {
            player.worldObj.playSoundAtEntity(player, "dig.stone", 1.0F, 0.7F * mod);
            player.worldObj.playSoundAtEntity(player, "note.pling", 0.6F, 1.6F * mod);
        }
    }

    public static void playShiftStart(EntityPlayer player) {
        if (!enabled(player)) {
            return;
        }

        player.worldObj.playSoundAtEntity(player, "random.pop", 0.7F, 1.0F);
        player.worldObj.playSoundAtEntity(player, "mob.villager.yes", 0.7F, 1.1F);
    }

    public static void playShiftEnd(EntityPlayer player, int earned) {
        if (!enabled(player)) {
            return;
        }

        if (earned <= 0) {
            player.worldObj.playSoundAtEntity(player, "mob.villager.haggle", 0.6F, 1.0F);
            return;
        }

        player.worldObj.playSoundAtEntity(player, "random.orb", 0.8F, 1.0F);

        if (earned >= 50) {
            player.worldObj.playSoundAtEntity(player, "random.levelup", 0.8F, 1.0F);
        } else {
            player.worldObj.playSoundAtEntity(player, "note.pling", 0.7F, 1.4F);
        }
    }

    public static void playMinerUnlocked(EntityPlayer player) {
        if (!enabled(player)) {
            return;
        }

        player.worldObj.playSoundAtEntity(player, "random.levelup", 1.0F, 1.0F);
        player.worldObj.playSoundAtEntity(player, "note.pling", 0.8F, 2.0F);
    }

    public static void playBossStart(EntityPlayer player) {
        if (!enabled(player)) {
            return;
        }

        player.worldObj.playSoundAtEntity(player, "mob.enderdragon.growl", 1.0F, 1.3F);
        player.worldObj.playSoundAtEntity(player, "random.explode", 0.5F, 1.4F);
    }

    public static void playBossComplete(EntityPlayer player) {
        if (!enabled(player)) {
            return;
        }

        player.worldObj.playSoundAtEntity(player, "random.levelup", 1.0F, 0.7F);
        player.worldObj.playSoundAtEntity(player, "random.orb", 1.0F, 1.5F);
        player.worldObj.playSoundAtEntity(player, "note.pling", 0.8F, 2.0F);
    }

    private static boolean enabled(EntityPlayer player) {
        if (player == null || player.worldObj == null) {
            return false;
        }
        return AmensJobsConfig.soundsEnabled;
    }

    private static float getLevelPitchModifier(int level) {
        switch (level) {
            case 1:
                return 0.85F;
            case 2:
                return 0.7F;
            default:
                return 1.0F;
        }
    }
}
