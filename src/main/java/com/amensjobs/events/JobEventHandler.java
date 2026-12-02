package com.amensjobs.events;

import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.StatCollector;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.player.PlayerDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;

import com.amensjobs.items.ItemLumberjackAxe;
import com.amensjobs.items.ItemMinerPickaxe;
import com.amensjobs.jobs.JobType;
import com.amensjobs.jobs.PlayerJobData;
import com.amensjobs.minigame.JobSession;
import com.amensjobs.minigame.OreStructure;
import com.amensjobs.minigame.SessionManager;
import com.amensjobs.minigame.TreeStructure;
import com.amensjobs.network.NetworkHandler;
import com.amensjobs.network.SyncTargetPacket;
import com.amensjobs.storage.PlayerStorage;
import com.amensjobs.util.JobSounds;
import com.amensjobs.util.ServerThreadExecutor;
import com.amensjobs.work.WorkWorldManager;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public class JobEventHandler {

    /**
     * UUID игроков, у которых на прошлой рассылке была активная сессия - нужно, чтобы
     * отправить им ровно один финальный пакет "сессия закончена" при её завершении, откуда
     * бы оно ни произошло (обычное завершение смены, логаут, смерть, /jobs clear), не
     * дублируя эту проверку в каждом из мест, где сессия может закончиться.
     */
    private static final Set<UUID> playersWithActiveSync = new HashSet<UUID>();

    @SubscribeEvent
    public void onEntityConstruct(EntityEvent.EntityConstructing event) {
        if (event.entity instanceof EntityPlayer) {
            PlayerStorage.register((EntityPlayer) event.entity);
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        if (event.entityPlayer == null || event.original == null) {
            return;
        }

        if (event.entityPlayer.worldObj.isRemote) {
            return;
        }

        EntityPlayer newPlayer = event.entityPlayer;
        EntityPlayer oldPlayer = event.original;

        PlayerStorage oldStorage = PlayerStorage.get(oldPlayer);
        PlayerStorage newStorage = PlayerStorage.getOrCreate(newPlayer);

        if (oldStorage != null) {
            newStorage.copyFrom(oldStorage, newPlayer);
        }

        if (event.wasDeath) {
            recoverInterruptedShift(newPlayer);
            SessionManager.endSession(oldPlayer);
            SessionManager.endSession(newPlayer);
        }
    }

    @SubscribeEvent
    public void onPlayerDrops(PlayerDropsEvent event) {
        if (event.entityPlayer == null) {
            return;
        }

        Iterator<EntityItem> iterator = event.drops.iterator();
        while (iterator.hasNext()) {
            EntityItem entityItem = iterator.next();
            if (entityItem == null) {
                continue;
            }

            ItemStack stack = entityItem.getEntityItem();
            if (isJobTool(stack)) {
                iterator.remove();
            }
        }
    }

    // ========== ЗАПРЕТ ЛОМКИ БЛОКОВ ==========
    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        EntityPlayer player = event.getPlayer();
        if (player == null) return;
        if (isWorking(player)) {
            event.setCanceled(true);
        }
    }

    // ========== ЗАПРЕТ УСТАНОВКИ БЛОКОВ ==========
    @SubscribeEvent
    public void onBlockPlace(BlockEvent.PlaceEvent event) {
        EntityPlayer player = event.player;
        if (player == null) return;
        if (isWorking(player)) {
            event.setCanceled(true);
        }
    }

    // ========== ЗАПРЕТ ИСПОЛЬЗОВАНИЯ БЛОКОВ (ПКМ) ==========
    @SubscribeEvent
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.action == PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) {
            EntityPlayer player = event.entityPlayer;
            if (player == null) return;
            if (isWorking(player)) {
                event.setCanceled(true);
            }
        }
    }

    // ========================================

    @SubscribeEvent
    public void onPlayerLogin(PlayerLoggedInEvent event) {
        if (event.player == null || event.player.worldObj.isRemote) {
            return;
        }

        boolean recovered = recoverInterruptedShift(event.player);

        if (recovered) {
            SessionManager.endSession(event.player);
            event.player.addChatMessage(
                new ChatComponentText(StatCollector.translateToLocal("chat.amensjobs.shift.recovered")));
        }

        if (event.player instanceof EntityPlayerMP) {
            WorkWorldManager.restorePlayerOnLogin((EntityPlayerMP) event.player);
        }

        event.player
            .addChatMessage(new ChatComponentText(StatCollector.translateToLocal("chat.amensjobs.login.welcome")));

        com.amensjobs.util.CubicsSync.sync(event.player);
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerLoggedOutEvent event) {
        if (event.player == null || event.player.worldObj.isRemote) {
            return;
        }

        recoverInterruptedShift(event.player);
        SessionManager.endSession(event.player);
    }

    private static int tickCounter = 0;

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            // Пакеты (HitPacket, BuyItemPacket, AcceptShiftPacket) обрабатываются FML на netty-потоке,
            // а не на серверном треде - вся их логика отложена сюда через ServerThreadExecutor.
            ServerThreadExecutor.runScheduledTasks();
        }

        if (event.phase == TickEvent.Phase.END) {
            for (JobSession session : SessionManager.getAllSessions()) {
                session.updateAnimation();
            }

            // Раз в 4 тика (~5 раз в секунду) - достаточно плавно для прогресс-бара и
            // подсветки цели, но не спамит сеть на каждый тик.
            tickCounter++;
            if (tickCounter >= 4) {
                tickCounter = 0;
                syncActiveSessions();
            }
        }
    }

    /**
     * Рассылает актуальное состояние сессии каждому онлайн-игроку с активной сменой, и
     * ровно один финальный "сессия закончена" пакет тем, у кого сессия только что
     * пропала - независимо от того, где именно она закончилась (обычное завершение,
     * логаут, смерть, админ-команда). Игроки, никогда не начинавшие смену, не получают
     * вообще никаких пакетов от этого метода.
     */
    private static void syncActiveSessions() {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || server.getConfigurationManager() == null) {
            return;
        }

        List playerList = server.getConfigurationManager().playerEntityList;
        for (Object obj : playerList) {
            if (!(obj instanceof EntityPlayerMP)) {
                continue;
            }
            EntityPlayerMP player = (EntityPlayerMP) obj;
            UUID uuid = player.getUniqueID();
            JobSession session = SessionManager.getSession(player);

            if (session != null && session.isActive()) {
                playersWithActiveSync.add(uuid);
                NetworkHandler.INSTANCE.sendTo(buildSyncPacket(session), player);
            } else if (playersWithActiveSync.remove(uuid)) {
                NetworkHandler.INSTANCE.sendTo(SyncTargetPacket.inactive(), player);
            }
        }
    }

    private static SyncTargetPacket buildSyncPacket(JobSession session) {
        int jobTypeOrdinal = session.getJobType() == JobType.LUMBERJACK ? 0 : 1;
        double originX = session.getStructureOriginX();
        double originY = session.getStructureOriginY();
        double originZ = session.getStructureOriginZ();
        int durability = session.getTotalDurability();
        int hitCount = session.getTotalHits();

        int targetIndex = -1;
        int oreGridSize = 0;
        byte[] oreBrokenPacked = new byte[0];

        if (session.getJobType() == JobType.LUMBERJACK) {
            TreeStructure tree = session.getCurrentTree();
            targetIndex = tree != null ? tree.getCurrentTargetIndex() : -1;
        } else {
            OreStructure ore = session.getCurrentOre();
            if (ore != null) {
                oreGridSize = ore.getGridSize();
                oreBrokenPacked = packOreBits(ore);
            }
        }

        return new SyncTargetPacket(
            jobTypeOrdinal,
            session.isBossObjective(),
            session.getCurrentLevelNumber(),
            session.getTreesCompleted(),
            session.getCubicsEarned(),
            session.getLastReward(),
            session.isAnimationActive(),
            session.getAnimationStartTime(),
            originX,
            originY,
            originZ,
            durability,
            hitCount,
            targetIndex,
            oreGridSize,
            oreBrokenPacked);
    }

    private static byte[] packOreBits(OreStructure ore) {
        int n = ore.getGridSize();
        int total = n * n * n;
        byte[] packed = new byte[(total + 7) / 8];
        int idx = 0;
        for (int x = 0; x < n; x++) {
            for (int y = 0; y < n; y++) {
                for (int z = 0; z < n; z++) {
                    if (ore.isBroken(x, y, z)) {
                        packed[idx / 8] |= (1 << (idx % 8));
                    }
                    idx++;
                }
            }
        }
        return packed;
    }

    /**
     * @param clickX, clickY, clickZ приблизительная точка клика с клиента - используется только как
     *                намёк для будущих улучшений визуализации/логики, но НИКОГДА
     *                для анти-чит проверок дистанции. Вся проверка дистанции/измерения/
     *                частоты ударов выполняется в {@link JobSession#onTargetHit} на
     *                основе реальной server-side позиции игрока.
     */
    public static void handleTreeHitOnServer(EntityPlayer player, double clickX, double clickY, double clickZ) {
        if (player == null || player.worldObj.isRemote) {
            return;
        }

        ItemStack held = player.getHeldItem();
        if (held == null) {
            return;
        }

        if (!isJobTool(held)) {
            return;
        }

        JobSession session = SessionManager.getSession(player);
        if (session == null || !session.isActive()) {
            return;
        }

        if (session.isAnimationActive()) {
            return;
        }

        if (session.getCurrentTree() == null) {
            return;
        }

        int levelBeforeHit = session.getCurrentLevelNumber();
        JobSession.HitResult result = session.onTargetHit(player.dimension, player.posX, player.posY, player.posZ);

        applyHitResult(player, session, result, levelBeforeHit, "job.amensjobs.name.tree");
    }

    public static void handleOreHitOnServer(EntityPlayer player, int gridX, int gridY, int gridZ) {
        if (player == null || player.worldObj.isRemote) {
            return;
        }

        ItemStack held = player.getHeldItem();
        if (held == null) {
            return;
        }

        if (!isJobTool(held)) {
            return;
        }

        JobSession session = SessionManager.getSession(player);
        if (session == null || !session.isActive()) {
            return;
        }

        if (session.getCurrentOre() == null) {
            return;
        }

        int levelBeforeHit = session.getCurrentLevelNumber();
        JobSession.HitResult result = session
            .onOreMicroHit(gridX, gridY, gridZ, player.dimension, player.posX, player.posY, player.posZ);

        applyHitResult(player, session, result, levelBeforeHit, "job.amensjobs.name.ore");
    }

    private static void applyHitResult(EntityPlayer player, JobSession session, JobSession.HitResult result,
        int levelBeforeHit, String jobNameKey) {
        if (result == JobSession.HitResult.MICROBLOCK_HIT) {
            JobSounds.playHit(player, session.getJobType(), levelBeforeHit);
        }

        if (result == JobSession.HitResult.OBJECTIVE_COMPLETE) {
            String jobName = StatCollector.translateToLocal(jobNameKey);
            player.addChatMessage(
                new ChatComponentText(
                    StatCollector.translateToLocalFormatted(
                        "chat.amensjobs.objective_complete",
                        jobName,
                        session.getLastReward())));

            if (session.isLastCompletionBoss()) {
                JobSounds.playBossComplete(player);
                com.amensjobs.util.JobParticles.spawnBossCelebration(player);
            } else {
                JobSounds.playObjectiveComplete(player, session.getJobType(), levelBeforeHit);
            }
        }
    }

    /**
     * Восстанавливает состояние игрока после прерванной смены: вещи, отменённый квест,
     * снятые рабочие инструменты - и, что важно, начисляет кубиксы, заработанные в текущей
     * (ещё не сданной у NPC) сессии, ПЕРЕД тем как вызывающий код уничтожит эту сессию через
     * {@link SessionManager#endSession}. Раньше при обрыве связи или смерти вещи возвращались,
     * а заработок за прерванную смену терялся молча - теперь оба случая обрабатываются
     * одинаково.
     *
     * <p>
     * Единая точка для логина (восстановление после сбоя прошлой сессии), логаута и смерти -
     * раньше у логина была отдельная копия этой логики, из-за чего фикс использования сессии
     * пришлось бы дублировать в двух местах.
     * </p>
     *
     * @return true, если было что восстанавливать (сессия, вещи, квест или инструменты)
     */
    private boolean recoverInterruptedShift(EntityPlayer player) {
        PlayerStorage storage = PlayerStorage.getOrCreate(player);
        PlayerJobData jobData = storage.getJobData(player);

        boolean recovered = false;

        JobSession session = SessionManager.getSession(player);
        if (session != null) {
            int earned = session.getCubicsEarned();
            if (earned > 0) {
                jobData.addCubics(session.getJobType(), earned);
                player.addChatMessage(
                    new ChatComponentText(
                        StatCollector.translateToLocalFormatted("chat.amensjobs.shift.earned", earned)));
            }
            recovered = true;
        }

        if (removeJobTools(player)) {
            recovered = true;
        }

        if (storage.hasStoredItems()) {
            storage.restoreAllItems(player);
            recovered = true;
        }

        if (jobData.hasActiveQuest()) {
            jobData.cancelQuest();
            recovered = true;
        }

        player.inventory.markDirty();
        return recovered;
    }

    private static boolean isJobTool(ItemStack stack) {
        return stack != null
            && (stack.getItem() instanceof ItemLumberjackAxe || stack.getItem() instanceof ItemMinerPickaxe);
    }

    private boolean removeJobTools(EntityPlayer player) {
        boolean removed = false;

        for (int i = 0; i < player.inventory.mainInventory.length; i++) {
            ItemStack stack = player.inventory.mainInventory[i];
            if (isJobTool(stack)) {
                player.inventory.mainInventory[i] = null;
                removed = true;
            }
        }

        return removed;
    }

    // ========== УТИЛИТА ==========
    private boolean isWorking(EntityPlayer player) {
        JobSession session = SessionManager.getSession(player);
        return session != null && session.isActive();
    }
}
