package com.amensjobs.commands;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

import com.amensjobs.config.AmensJobsConfig;
import com.amensjobs.entity.EntityLumberjack;
import com.amensjobs.entity.EntityMerchant;
import com.amensjobs.entity.EntityMiner;
import com.amensjobs.items.ItemLumberjackAxe;
import com.amensjobs.items.ItemMinerPickaxe;
import com.amensjobs.jobs.PlayerJobData;
import com.amensjobs.minigame.OreLocation;
import com.amensjobs.minigame.OreLocationsRegistry;
import com.amensjobs.minigame.SessionManager;
import com.amensjobs.minigame.TreeLocation;
import com.amensjobs.minigame.TreeLocationsRegistry;
import com.amensjobs.storage.PlayerStorage;
import com.amensjobs.work.WorkWorldManager;

public class CommandAmj extends CommandBase {

    /**
     * Уровень прав, необходимый для административных подкоманд (расстановка NPC, локаций
     * добычи, разблокировка профессий "для теста" и т.п.). 2 - стандартный уровень
     * "gamemaster" в ванильном Minecraft (тот же, что требуют /give, /gamemode).
     */
    private static final int ADMIN_PERMISSION_LEVEL = 2;

    /**
     * Подкоманды, доступные только игрокам с правами {@link #ADMIN_PERMISSION_LEVEL} и выше.
     * Всё, что не в этом списке, считается обычной игровой командой и доступно любому игроку.
     */
    private static final Set<String> ADMIN_SUBCOMMANDS = new HashSet<String>(
        Arrays.asList(
            "spawn",
            "remove",
            "unlockminer",
            "settree",
            "removetree",
            "cleartrees",
            "listtrees",
            "setore",
            "removeore",
            "clearores",
            "listores",
            "setjoin",
            "reload"));

    @Override
    public String getCommandName() {
        return "jobs";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/jobs <status|restore|clear|level|join|leave|...admin>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        // Реальная проверка прав выполняется внутри processCommand по каждой подкоманде,
        // так как часть подкоманд (status/restore/clear/level/join/leave) должна быть
        // доступна всем игрокам, а часть - только администраторам.
        return 0;
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return true;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (!(sender instanceof EntityPlayer)) {
            sender.addChatMessage(new ChatComponentText("This command is only for players."));
            return;
        }

        EntityPlayer player = (EntityPlayer) sender;

        if (args.length == 0) {
            showHelp(player);
            return;
        }

        String sub = args[0].toLowerCase();

        if (ADMIN_SUBCOMMANDS.contains(sub)
            && !player.canCommandSenderUseCommand(ADMIN_PERMISSION_LEVEL, "jobs " + sub)) {
            msg(player, EnumChatFormatting.RED + "У вас нет прав на использование этой команды!");
            return;
        }

        // ===== spawn =====
        if ("spawn".equals(sub)) {
            if (args.length < 2) {
                msg(player, EnumChatFormatting.RED + "Использование: /jobs spawn <lumberjack|miner|merchant>");
                return;
            }
            spawnNpc(player, args[1]);
            return;
        }

        // ===== remove =====
        if ("remove".equals(sub)) {
            if (args.length < 2) {
                msg(player, EnumChatFormatting.RED + "Использование: /jobs remove <lumberjack|miner|merchant>");
                return;
            }
            removeNpc(player, args[1]);
            return;
        }

        // ===== restore =====
        if ("restore".equals(sub)) {
            restore(player);
            return;
        }

        // ===== status =====
        if ("status".equals(sub)) {
            status(player);
            return;
        }

        // ===== clear =====
        if ("clear".equals(sub)) {
            clear(player);
            return;
        }

        // ===== unlockminer =====
        if ("unlockminer".equals(sub)) {
            unlockMiner(player);
            return;
        }

        // ===== level =====
        if ("level".equals(sub)) {
            if (args.length < 2) {
                msg(player, EnumChatFormatting.RED + "Использование: /jobs level <0|1|2>");
                return;
            }
            try {
                int level = Integer.parseInt(args[1]);
                if (level < 0 || level > 2) {
                    msg(player, EnumChatFormatting.RED + "Уровень должен быть 0, 1 или 2!");
                    return;
                }
                PlayerStorage storage = PlayerStorage.getOrCreate(player);
                PlayerJobData data = storage.getJobData(player);
                if (data.hasActiveQuest()) {
                    String jobType = data.getActiveQuest()
                        .getJobType()
                        .name();
                    if ("LUMBERJACK".equals(jobType)) {
                        EntityLumberjack.handleLevelChoice(player, level);
                    } else if ("MINER".equals(jobType)) {
                        EntityMiner.handleLevelChoice(player, level);
                    }
                } else {
                    msg(player, EnumChatFormatting.YELLOW + "Сначала ПКМ по NPC для открытия меню выбора уровня.");
                }
            } catch (NumberFormatException e) {
                msg(player, EnumChatFormatting.RED + "Неверный формат числа!");
            }
            return;
        }

        // ===== settree =====
        if ("settree".equals(sub)) {
            if (args.length < 2) {
                msg(player, EnumChatFormatting.RED + "Использование: /jobs settree <0|1|2>");
                return;
            }
            try {
                int lvl = Integer.parseInt(args[1]);
                if (lvl < 0 || lvl > 2) {
                    msg(player, EnumChatFormatting.RED + "Уровень должен быть 0, 1 или 2!");
                    return;
                }
                int bx = net.minecraft.util.MathHelper.floor_double(player.posX);
                int by = net.minecraft.util.MathHelper.floor_double(player.boundingBox.minY);
                int bz = net.minecraft.util.MathHelper.floor_double(player.posZ);
                TreeLocation loc = new TreeLocation(bx, by, bz, lvl);
                TreeLocationsRegistry.add(loc);
                AmensJobsConfig.saveTreeLocations();
                msg(
                    player,
                    EnumChatFormatting.GREEN + "Добавлено место для дерева уровня "
                        + lvl
                        + " на ["
                        + bx
                        + ","
                        + by
                        + ","
                        + bz
                        + "]. Всего мест: "
                        + TreeLocationsRegistry.size());
            } catch (NumberFormatException e) {
                msg(player, EnumChatFormatting.RED + "Неверный формат числа!");
            }
            return;
        }

        // ===== removetree =====
        if ("removetree".equals(sub)) {
            if (args.length < 2) {
                msg(player, EnumChatFormatting.RED + "Использование: /jobs removetree <index>");
                return;
            }
            try {
                int idx = Integer.parseInt(args[1]);
                boolean ok = TreeLocationsRegistry.removeByIndex(idx);
                if (ok) {
                    AmensJobsConfig.saveTreeLocations();
                    msg(player, EnumChatFormatting.GREEN + "Место " + idx + " удалено.");
                } else {
                    msg(player, EnumChatFormatting.RED + "Нет места с индексом " + idx);
                }
            } catch (NumberFormatException e) {
                msg(player, EnumChatFormatting.RED + "Неверный формат числа!");
            }
            return;
        }

        // ===== cleartrees =====
        if ("cleartrees".equals(sub)) {
            TreeLocationsRegistry.clear();
            AmensJobsConfig.saveTreeLocations();
            msg(player, EnumChatFormatting.YELLOW + "Все места для деревьев удалены.");
            return;
        }

        // ===== listtrees =====
        if ("listtrees".equals(sub)) {
            int n = TreeLocationsRegistry.size();
            if (n == 0) {
                msg(player, EnumChatFormatting.GRAY + "Мест для деревьев нет. Используй /jobs settree <0|1|2>.");
                return;
            }
            msg(player, EnumChatFormatting.GOLD + "=== Места для деревьев (" + n + ") ===");
            for (int i = 0; i < n; i++) {
                TreeLocation l = TreeLocationsRegistry.getByIndex(i);
                msg(
                    player,
                    EnumChatFormatting.YELLOW + "#"
                        + i
                        + EnumChatFormatting.WHITE
                        + " ур."
                        + l.getLevel()
                        + " ["
                        + l.getX()
                        + ","
                        + l.getY()
                        + ","
                        + l.getZ()
                        + "]");
            }
            return;
        }

        // ===== setore =====
        if ("setore".equals(sub)) {
            if (args.length < 2) {
                msg(player, EnumChatFormatting.RED + "Использование: /jobs setore <0|1|2>");
                return;
            }
            try {
                int lvl = Integer.parseInt(args[1]);
                if (lvl < 0 || lvl > 2) {
                    msg(player, EnumChatFormatting.RED + "Уровень должен быть 0, 1 или 2!");
                    return;
                }
                int bx = net.minecraft.util.MathHelper.floor_double(player.posX);
                int by = net.minecraft.util.MathHelper.floor_double(player.boundingBox.minY);
                int bz = net.minecraft.util.MathHelper.floor_double(player.posZ);
                OreLocation loc = new OreLocation(bx, by, bz, lvl);
                OreLocationsRegistry.add(loc);
                AmensJobsConfig.saveOreLocations();
                msg(
                    player,
                    EnumChatFormatting.GREEN + "Добавлен блок руды уровня "
                        + lvl
                        + " на ["
                        + bx
                        + ","
                        + by
                        + ","
                        + bz
                        + "]. Всего блоков: "
                        + OreLocationsRegistry.size());
            } catch (NumberFormatException e) {
                msg(player, EnumChatFormatting.RED + "Неверный формат числа!");
            }
            return;
        }

        // ===== removeore =====
        if ("removeore".equals(sub)) {
            if (args.length < 2) {
                msg(player, EnumChatFormatting.RED + "Использование: /jobs removeore <index>");
                return;
            }
            try {
                int idx = Integer.parseInt(args[1]);
                boolean ok = OreLocationsRegistry.removeByIndex(idx);
                if (ok) {
                    AmensJobsConfig.saveOreLocations();
                    msg(player, EnumChatFormatting.GREEN + "Блок " + idx + " удалён.");
                } else {
                    msg(player, EnumChatFormatting.RED + "Нет блока с индексом " + idx);
                }
            } catch (NumberFormatException e) {
                msg(player, EnumChatFormatting.RED + "Неверный формат числа!");
            }
            return;
        }

        // ===== clearores =====
        if ("clearores".equals(sub)) {
            OreLocationsRegistry.clear();
            AmensJobsConfig.saveOreLocations();
            msg(player, EnumChatFormatting.YELLOW + "Все блоки руды удалены.");
            return;
        }

        // ===== listores =====
        if ("listores".equals(sub)) {
            int n = OreLocationsRegistry.size();
            if (n == 0) {
                msg(player, EnumChatFormatting.GRAY + "Блоков руды нет. Используй /jobs setore <0|1|2>.");
                return;
            }
            msg(player, EnumChatFormatting.GOLD + "=== Блоки руды (" + n + ") ===");
            for (int i = 0; i < n; i++) {
                OreLocation l = OreLocationsRegistry.getByIndex(i);
                msg(
                    player,
                    EnumChatFormatting.YELLOW + "#"
                        + i
                        + EnumChatFormatting.WHITE
                        + " ур."
                        + l.getLevel()
                        + " ["
                        + l.getX()
                        + ","
                        + l.getY()
                        + ","
                        + l.getZ()
                        + "]");
            }
            return;
        }

        // ===== setjoin =====
        if ("setjoin".equals(sub)) {
            if (!(player instanceof EntityPlayerMP)) return;
            EntityPlayerMP mp = (EntityPlayerMP) player;
            WorkWorldManager.setJoinLocation(mp);
            msg(
                player,
                EnumChatFormatting.GREEN + "Точка входа установлена: " + WorkWorldManager.getJoinLocationDescription());
            return;
        }

        // ===== join =====
        if ("join".equals(sub)) {
            if (!(player instanceof EntityPlayerMP)) return;
            EntityPlayerMP mp = (EntityPlayerMP) player;
            if (mp.dimension == WorkWorldManager.getWorkDimension()) {
                msg(player, EnumChatFormatting.YELLOW + "Ты уже в рабочем мире!");
                return;
            }
            WorkWorldManager.teleportToWork(mp);
            msg(player, EnumChatFormatting.GREEN + "Добро пожаловать в рабочий мир!");
            return;
        }

        // ===== leave =====
        if ("leave".equals(sub)) {
            if (!(player instanceof EntityPlayerMP)) return;
            EntityPlayerMP mp = (EntityPlayerMP) player;
            if (mp.dimension != WorkWorldManager.getWorkDimension()) {
                msg(player, EnumChatFormatting.YELLOW + "Ты не в рабочем мире!");
                return;
            }
            WorkWorldManager.teleportHome(mp);
            msg(player, EnumChatFormatting.GREEN + "Возвращаемся домой!");
            return;
        }

        // ===== reload =====
        if ("reload".equals(sub)) {
            AmensJobsConfig.reload();
            msg(player, EnumChatFormatting.GREEN + "[AmensJobs] Конфиг перезагружен.");
            return;
        }

        showHelp(player);
    }

    // ===== HELP =====
    private void showHelp(EntityPlayer player) {
        msg(player, EnumChatFormatting.GOLD + "=== AmensJobs ===");
        msg(
            player,
            EnumChatFormatting.YELLOW + "/jobs level <0-2>"
                + EnumChatFormatting.WHITE
                + " - выбрать уровень сложности");
        msg(player, EnumChatFormatting.YELLOW + "/jobs status" + EnumChatFormatting.WHITE + " - состояние игрока");
        msg(player, EnumChatFormatting.YELLOW + "/jobs restore" + EnumChatFormatting.WHITE + " - вернуть вещи");
        msg(player, EnumChatFormatting.YELLOW + "/jobs clear" + EnumChatFormatting.WHITE + " - сбросить смену");
        msg(player, EnumChatFormatting.YELLOW + "/jobs join" + EnumChatFormatting.WHITE + " - войти в рабочий мир");
        msg(player, EnumChatFormatting.YELLOW + "/jobs leave" + EnumChatFormatting.WHITE + " - выйти из рабочего мира");

        if (!player.canCommandSenderUseCommand(ADMIN_PERMISSION_LEVEL, "jobs")) {
            return;
        }

        msg(player, EnumChatFormatting.GOLD + "=== Администрирование ===");
        msg(player, EnumChatFormatting.YELLOW + "/jobs reload" + EnumChatFormatting.WHITE + " - перезагрузить конфиг");
        msg(
            player,
            EnumChatFormatting.YELLOW + "/jobs spawn <тип>"
                + EnumChatFormatting.WHITE
                + " - заспавнить NPC (lumberjack/miner/merchant)");
        msg(
            player,
            EnumChatFormatting.YELLOW + "/jobs remove <тип>"
                + EnumChatFormatting.WHITE
                + " - удалить NPC (lumberjack/miner/merchant)");
        msg(
            player,
            EnumChatFormatting.YELLOW + "/jobs unlockminer"
                + EnumChatFormatting.WHITE
                + " - открыть шахтёра для теста");
        msg(
            player,
            EnumChatFormatting.YELLOW + "/jobs settree <0|1|2>"
                + EnumChatFormatting.WHITE
                + " - добавить место для дерева");
        msg(
            player,
            EnumChatFormatting.YELLOW + "/jobs removetree <index>" + EnumChatFormatting.WHITE + " - удалить место");
        msg(player, EnumChatFormatting.YELLOW + "/jobs cleartrees" + EnumChatFormatting.WHITE + " - удалить все места");
        msg(player, EnumChatFormatting.YELLOW + "/jobs listtrees" + EnumChatFormatting.WHITE + " - список мест");
        msg(
            player,
            EnumChatFormatting.YELLOW + "/jobs setore <0|1|2>" + EnumChatFormatting.WHITE + " - добавить блок руды");
        msg(
            player,
            EnumChatFormatting.YELLOW + "/jobs removeore <index>" + EnumChatFormatting.WHITE + " - удалить блок руды");
        msg(
            player,
            EnumChatFormatting.YELLOW + "/jobs clearores" + EnumChatFormatting.WHITE + " - удалить все блоки руды");
        msg(player, EnumChatFormatting.YELLOW + "/jobs listores" + EnumChatFormatting.WHITE + " - список блоков руды");
        msg(
            player,
            EnumChatFormatting.YELLOW + "/jobs setjoin"
                + EnumChatFormatting.WHITE
                + " - установить точку входа в рабочий мир");
    }

    // ===== NPC =====
    private void spawnNpc(EntityPlayer player, String type) {
        double x = player.posX + 1.5D;
        double y = player.posY;
        double z = player.posZ + 1.5D;

        if ("lumberjack".equalsIgnoreCase(type)) {
            EntityLumberjack npc = new EntityLumberjack(player.worldObj);
            npc.setLocationAndAngles(x, y, z, player.rotationYaw, 0.0F);
            player.worldObj.spawnEntityInWorld(npc);
            msg(player, EnumChatFormatting.GREEN + "Кузьма заспавнен.");
            return;
        }

        if ("miner".equalsIgnoreCase(type)) {
            EntityMiner npc = new EntityMiner(player.worldObj);
            npc.setLocationAndAngles(x, y, z, player.rotationYaw, 0.0F);
            player.worldObj.spawnEntityInWorld(npc);
            msg(player, EnumChatFormatting.GREEN + "Дарья заспавнена.");
            return;
        }

        if ("merchant".equalsIgnoreCase(type)) {
            EntityMerchant npc = new EntityMerchant(player.worldObj);
            npc.setLocationAndAngles(x, y, z, player.rotationYaw, 0.0F);
            player.worldObj.spawnEntityInWorld(npc);
            msg(player, EnumChatFormatting.GREEN + "Прохор заспавнен.");
            return;
        }

        msg(player, EnumChatFormatting.RED + "Неизвестный NPC.");
    }

    private void removeNpc(EntityPlayer player, String type) {
        Class<?> entityClass = null;
        String name = "";

        if ("lumberjack".equalsIgnoreCase(type)) {
            entityClass = EntityLumberjack.class;
            name = "Кузьма";
        } else if ("miner".equalsIgnoreCase(type)) {
            entityClass = EntityMiner.class;
            name = "Дарья";
        } else if ("merchant".equalsIgnoreCase(type)) {
            entityClass = EntityMerchant.class;
            name = "Прохор";
        } else {
            msg(player, EnumChatFormatting.RED + "Неизвестный NPC. Используйте lumberjack, miner или merchant.");
            return;
        }

        int removed = 0;
        for (Object obj : player.worldObj.loadedEntityList) {
            if (entityClass.isInstance(obj)) {
                net.minecraft.entity.Entity entity = (net.minecraft.entity.Entity) obj;
                double dist = player.getDistanceToEntity(entity);
                if (dist <= 64.0D) {
                    entity.setDead();
                    removed++;
                }
            }
        }

        if (removed == 0) {
            msg(player, EnumChatFormatting.YELLOW + "NPC " + name + " не найден в радиусе 64 блоков.");
        } else {
            msg(player, EnumChatFormatting.GREEN + "Удалён(ы) NPC " + name + " (" + removed + " шт.)");
        }
    }

    // ===== Игрок =====
    private void restore(EntityPlayer player) {
        PlayerStorage storage = PlayerStorage.get(player);
        if (storage == null) {
            msg(player, EnumChatFormatting.RED + "Хранилище игрока не найдено.");
            return;
        }

        if (storage.hasStoredItems()) {
            storage.restoreAllItems(player);
        }

        removeJobTools(player);
        SessionManager.endSession(player);
        msg(player, EnumChatFormatting.GREEN + "Вещи восстановлены.");
    }

    private void clear(EntityPlayer player) {
        PlayerStorage storage = PlayerStorage.getOrCreate(player);
        PlayerJobData data = storage.getJobData(player);

        if (storage.hasStoredItems()) {
            storage.restoreAllItems(player);
        }

        removeJobTools(player);
        data.cancelQuest();
        SessionManager.endSession(player);

        msg(player, EnumChatFormatting.YELLOW + "Текущая смена сброшена.");
        com.amensjobs.util.CubicsSync.sync(player);
    }

    private void unlockMiner(EntityPlayer player) {
        PlayerStorage storage = PlayerStorage.getOrCreate(player);
        PlayerJobData data = storage.getJobData(player);

        if (data.getLumberjackEarnings() < 100) {
            data.setLumberjackEarnings(100);
        }

        msg(player, EnumChatFormatting.GREEN + "Шахтёр разблокирован для теста.");
        com.amensjobs.util.CubicsSync.sync(player);
    }

    private void status(EntityPlayer player) {
        PlayerStorage storage = PlayerStorage.getOrCreate(player);
        PlayerJobData data = storage.getJobData(player);

        msg(player, EnumChatFormatting.GOLD + "=== Статус AmensJobs ===");
        msg(player, EnumChatFormatting.WHITE + "Всего жетонов: " + EnumChatFormatting.YELLOW + data.getTotalCubics());
        msg(
            player,
            EnumChatFormatting.WHITE + "Заработано у лесоруба: "
                + EnumChatFormatting.YELLOW
                + data.getLumberjackEarnings());
        msg(
            player,
            EnumChatFormatting.WHITE + "Заработано у шахтёра: " + EnumChatFormatting.YELLOW + data.getMinerEarnings());
        msg(
            player,
            EnumChatFormatting.WHITE + "Шахтёр открыт: "
                + (data.canUnlockMiner() ? EnumChatFormatting.GREEN + "да" : EnumChatFormatting.RED + "нет"));
        msg(
            player,
            EnumChatFormatting.WHITE + "Вещи в хранилище: "
                + (storage.hasStoredItems() ? EnumChatFormatting.GREEN + "да" : EnumChatFormatting.RED + "нет"));

        if (data.hasActiveQuest()) {
            msg(
                player,
                EnumChatFormatting.WHITE + "Активная работа: "
                    + EnumChatFormatting.YELLOW
                    + data.getActiveQuest()
                        .getJobType()
                        .name());
        } else {
            msg(player, EnumChatFormatting.GRAY + "Активной смены нет.");
        }
    }

    private void removeJobTools(EntityPlayer player) {
        for (int i = 0; i < player.inventory.mainInventory.length; i++) {
            ItemStack stack = player.inventory.mainInventory[i];
            if (stack == null) continue;
            if (stack.getItem() instanceof ItemLumberjackAxe || stack.getItem() instanceof ItemMinerPickaxe) {
                player.inventory.mainInventory[i] = null;
            }
        }
    }

    private void msg(EntityPlayer player, String text) {
        player.addChatMessage(new ChatComponentText(text));
    }

    @Override
    @SuppressWarnings("rawtypes")
    public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            List<String> options = new java.util.ArrayList<String>(
                Arrays.asList("restore", "status", "clear", "level", "join", "leave"));

            if (sender.canCommandSenderUseCommand(ADMIN_PERMISSION_LEVEL, "jobs")) {
                options.addAll(ADMIN_SUBCOMMANDS);
            }

            return getListOfStringsMatchingLastWord(args, options.toArray(new String[0]));
        }

        if (args.length == 2 && ("spawn".equalsIgnoreCase(args[0]) || "remove".equalsIgnoreCase(args[0]))) {
            return getListOfStringsMatchingLastWord(args, "lumberjack", "miner", "merchant");
        }

        if (args.length == 2 && "setore".equalsIgnoreCase(args[0])) {
            return getListOfStringsMatchingLastWord(args, "0", "1", "2");
        }

        if (args.length == 2 && "settree".equalsIgnoreCase(args[0])) {
            return getListOfStringsMatchingLastWord(args, "0", "1", "2");
        }

        if (args.length == 2 && "level".equalsIgnoreCase(args[0])) {
            return getListOfStringsMatchingLastWord(args, "0", "1", "2");
        }

        return null;
    }
}
