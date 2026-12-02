package com.amensjobs.work;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.StatCollector;
import net.minecraft.world.WorldServer;

import com.amensjobs.config.AmensJobsConfig;
import com.amensjobs.storage.PlayerStorage;

import cpw.mods.fml.common.FMLCommonHandler;

public class WorkWorldManager {

    // Точка входа (устанавливается админом)
    private static double joinX = 0.5D;
    private static double joinY = 65.0D;
    private static double joinZ = 0.5D;
    private static int joinDimension = 1; // по умолчанию Энд

    // ===== Геттер для измерения =====
    public static int getWorkDimension() {
        return joinDimension;
    }

    // ===== Загрузка/сохранение точки входа =====
    public static void loadJoinLocation() {
        joinX = AmensJobsConfig.joinX;
        joinY = AmensJobsConfig.joinY;
        joinZ = AmensJobsConfig.joinZ;
        joinDimension = AmensJobsConfig.joinDimension;
    }

    public static void saveJoinLocation() {
        AmensJobsConfig.joinX = joinX;
        AmensJobsConfig.joinY = joinY;
        AmensJobsConfig.joinZ = joinZ;
        AmensJobsConfig.joinDimension = joinDimension;
        AmensJobsConfig.saveJoinLocation();
    }

    public static void setJoinLocation(EntityPlayerMP player) {
        joinX = player.posX;
        joinY = player.posY;
        joinZ = player.posZ;
        joinDimension = player.dimension;
        saveJoinLocation();
    }

    public static String getJoinLocationDescription() {
        return "X=" + String.format("%.1f", joinX)
            + " Y="
            + String.format("%.1f", joinY)
            + " Z="
            + String.format("%.1f", joinZ)
            + " Dim="
            + joinDimension;
    }

    // ===== Телепортация =====
    public static void teleportToWork(EntityPlayerMP player) {
        // Защита от повторного входа: раньше эта проверка жила только в вызывающем коде
        // (CommandAmj "join"), а сам метод безусловно перезаписывал сохранённый "дом" текущими
        // координатами игрока. Если игрок уже находится в рабочем измерении, его текущие
        // координаты - это координаты ВНУТРИ рабочего мира, и перезапись затёрла бы настоящий
        // дом, из-за чего игрок больше не смог бы вернуться туда, откуда пришёл изначально.
        // Проверка теперь живёт здесь, а не полагается на дисциплину каждого вызывающего места.
        if (player.dimension == joinDimension) {
            return;
        }

        // Сохраняем дом игрока в NBT игрока - переживает перезапуск сервера,
        // в отличие от прежней in-memory карты.
        HomeLocation home = new HomeLocation(
            player.dimension,
            player.posX,
            player.posY,
            player.posZ,
            player.rotationYaw,
            player.rotationPitch);
        PlayerStorage.getOrCreate(player)
            .setHomeLocation(home.writeToNBT());

        // Проверяем, существует ли мир
        WorldServer workWorld = FMLCommonHandler.instance()
            .getMinecraftServerInstance()
            .worldServerForDimension(joinDimension);
        if (workWorld == null) {
            player.addChatMessage(
                new ChatComponentText(
                    StatCollector
                        .translateToLocalFormatted("chat.amensjobs.workworld.missing_dimension", joinDimension)));
            return;
        }

        // Телепортируем
        player.mcServer.getConfigurationManager()
            .transferPlayerToDimension(player, joinDimension, new WorkTeleporter(workWorld));
        player.setPositionAndUpdate(joinX, joinY, joinZ);
        player.setSpawnChunk(null, false, -1);
    }

    public static void teleportHome(EntityPlayerMP player) {
        PlayerStorage storage = PlayerStorage.getOrCreate(player);
        NBTTagCompound homeTag = storage.getHomeLocation();
        if (homeTag == null) {
            // Если нет дома — в овермир на спавн
            WorldServer overworld = FMLCommonHandler.instance()
                .getMinecraftServerInstance()
                .worldServerForDimension(0);
            player.mcServer.getConfigurationManager()
                .transferPlayerToDimension(player, 0, new WorkTeleporter(overworld));
            player.setPositionAndUpdate(
                overworld.getSpawnPoint().posX,
                overworld.getSpawnPoint().posY,
                overworld.getSpawnPoint().posZ);
            return;
        }

        storage.clearHomeLocation();
        HomeLocation home = HomeLocation.readFromNBT(homeTag);

        WorldServer homeWorld = FMLCommonHandler.instance()
            .getMinecraftServerInstance()
            .worldServerForDimension(home.dimension);
        player.mcServer.getConfigurationManager()
            .transferPlayerToDimension(player, home.dimension, new WorkTeleporter(homeWorld));
        player.setPositionAndUpdate(home.x, home.y, home.z);
        player.rotationYaw = home.yaw;
        player.rotationPitch = home.pitch;
    }

    public static boolean isInWorkWorld(EntityPlayerMP player) {
        return player.dimension == joinDimension;
    }

    public static void restorePlayerOnLogin(EntityPlayerMP player) {
        if (player.dimension == joinDimension) {
            teleportHome(player);
        }
    }

    public static class HomeLocation {

        public final int dimension;
        public final double x, y, z;
        public final float yaw, pitch;

        public HomeLocation(int dim, double x, double y, double z, float yaw, float pitch) {
            this.dimension = dim;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
        }

        public NBTTagCompound writeToNBT() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("dimension", dimension);
            tag.setDouble("x", x);
            tag.setDouble("y", y);
            tag.setDouble("z", z);
            tag.setFloat("yaw", yaw);
            tag.setFloat("pitch", pitch);
            return tag;
        }

        public static HomeLocation readFromNBT(NBTTagCompound tag) {
            return new HomeLocation(
                tag.getInteger("dimension"),
                tag.getDouble("x"),
                tag.getDouble("y"),
                tag.getDouble("z"),
                tag.getFloat("yaw"),
                tag.getFloat("pitch"));
        }
    }
}
