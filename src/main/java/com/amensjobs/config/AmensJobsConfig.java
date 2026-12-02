package com.amensjobs.config;

import java.io.File;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import com.amensjobs.AmensJobs;
import com.amensjobs.jobs.JobLevel;
import com.amensjobs.minigame.OreLocationsRegistry;
import com.amensjobs.minigame.TreeLocationsRegistry;
import com.amensjobs.shop.ShopItem;
import com.amensjobs.shop.ShopRegistry;

public class AmensJobsConfig {

    public static final String CAT_LUMBERJACK = "lumberjack";
    public static final String CAT_MINER = "miner";
    public static final String CAT_GENERAL = "general";
    public static final String CAT_SOUNDS = "sounds";
    public static final String CAT_SHOP = "shop";
    public static final String CAT_ORE_LOCATIONS = "ore_locations";
    public static final String CAT_TREE_LOCATIONS = "tree_locations";
    public static final String CAT_BOSS = "boss_objectives";

    public static String[] shopItemsRaw;
    public static String[] oreLocationsRaw;
    public static String[] treeLocationsRaw;

    private static Configuration config;
    private static File configFile;

    public static int lumberjackDurability0;
    public static int lumberjackDurability1;
    public static int lumberjackDurability2;

    public static int lumberjackReward0;
    public static int lumberjackReward1;
    public static int lumberjackReward2;

    public static int minerDurability0;
    public static int minerDurability1;
    public static int minerDurability2;

    public static int minerReward0;
    public static int minerReward1;
    public static int minerReward2;

    public static int minerUnlockThreshold;

    public static double bossChance;
    public static int lumberjackBossDurability;
    public static int lumberjackBossReward;
    public static int minerBossDurability;
    public static int minerBossReward;

    public static boolean soundsEnabled;

    public static void init(File suggestedFile) {
        configFile = suggestedFile;
        config = new Configuration(configFile);
        load();
    }

    public static void load() {
        try {
            config.load();

            lumberjackDurability0 = config
                .getInt("durability_level_0", CAT_LUMBERJACK, 20, 1, 10000, "Прочность дерева 0 уровня");
            lumberjackDurability1 = config
                .getInt("durability_level_1", CAT_LUMBERJACK, 35, 1, 10000, "Прочность дерева 1 уровня");
            lumberjackDurability2 = config
                .getInt("durability_level_2", CAT_LUMBERJACK, 45, 1, 10000, "Прочность дерева 2 уровня");

            lumberjackReward0 = config
                .getInt("reward_level_0", CAT_LUMBERJACK, 10, 0, 100000, "Награда за дерево 0 уровня");
            lumberjackReward1 = config
                .getInt("reward_level_1", CAT_LUMBERJACK, 18, 0, 100000, "Награда за дерево 1 уровня");
            lumberjackReward2 = config
                .getInt("reward_level_2", CAT_LUMBERJACK, 25, 0, 100000, "Награда за дерево 2 уровня");

            minerDurability0 = config
                .getInt("durability_level_0", CAT_MINER, 343, 1, 100000, "Прочность руды 0 уровня");
            minerDurability1 = config
                .getInt("durability_level_1", CAT_MINER, 729, 1, 100000, "Прочность руды 1 уровня");
            minerDurability2 = config
                .getInt("durability_level_2", CAT_MINER, 2197, 1, 100000, "Прочность руды 2 уровня");

            minerReward0 = config.getInt("reward_level_0", CAT_MINER, 30, 0, 100000, "Награда за руду 0 уровня");
            minerReward1 = config.getInt("reward_level_1", CAT_MINER, 60, 0, 100000, "Награда за руду 1 уровня");
            minerReward2 = config.getInt("reward_level_2", CAT_MINER, 100, 0, 100000, "Награда за руду 2 уровня");

            minerUnlockThreshold = config.getInt(
                "miner_unlock_threshold",
                CAT_GENERAL,
                100,
                0,
                1000000,
                "Сколько жетонов нужно заработать у лесоруба для разблокировки шахтёра");

            // У Configuration нет удобной 6-аргументной перегрузки для double (в отличие от
            // getInt/getFloat/getBoolean) - значение нужно получать через промежуточный
            // Property: сначала config.get(...) с default'ом и комментарием, затем задать
            // диапазон и прочитать значение через property.getDouble(default).
            Property bossChanceProp = config.get(
                CAT_BOSS,
                "chance",
                0.03D,
                "Шанс (0.0-1.0) того, что первая цель новой смены будет боссовой - усиленное дерево/жила с намного большей прочностью и наградой");
            bossChanceProp.setMinValue(0.0D);
            bossChanceProp.setMaxValue(1.0D);
            bossChance = bossChanceProp.getDouble(0.03D);
            lumberjackBossDurability = config
                .getInt("lumberjack_durability", CAT_BOSS, 150, 1, 1000000, "Прочность боссового дерева");
            lumberjackBossReward = config
                .getInt("lumberjack_reward", CAT_BOSS, 150, 0, 1000000, "Награда за боссовое дерево");
            minerBossDurability = config.getInt(
                "miner_durability",
                CAT_BOSS,
                4096,
                1,
                1000000,
                "Прочность боссовой жилы. Рекомендуется точный куб целого числа (напр. 8^3=512, 16^3=4096, 20^3=8000) - иначе несколько микроблоков в углах сетки останутся неразрушаемыми до её завершения");
            minerBossReward = config.getInt("miner_reward", CAT_BOSS, 600, 0, 1000000, "Награда за боссовую жилу");

            soundsEnabled = config.getBoolean("sounds_enabled", CAT_SOUNDS, true, "Включить звуки мода");

            String[] defaultShop = new String[] {
                // ===== Тир 1: новичкам, дёшево - QoL-мелочи, не влияют на баланс GT =====
                "Тир 1|minecraft:torch|30", "Тир 1|minecraft:bread|40", "Тир 1|minecraft:cooked_beef|60",
                "Тир 1|minecraft:cooked_chicken|50", "Тир 1|minecraft:cooked_porkchop|55",
                "Тир 1|minecraft:pumpkin_pie|45", "Тир 1|minecraft:golden_carrot|90", "Тир 1|minecraft:leather|60",
                "Тир 1|minecraft:string|50", "Тир 1|minecraft:wool|35", "Тир 1|minecraft:glowstone|80",
                "Тир 1|minecraft:ender_pearl|80", "Тир 1|minecraft:glass|40", "Тир 1|minecraft:sand|20",
                "Тир 1|minecraft:clay_ball|30", "Тир 1|minecraft:snowball|15", "Тир 1|minecraft:flint|35",
                "Тир 1|minecraft:arrow|20", "Тир 1|minecraft:gunpowder|60", "Тир 1|minecraft:slime_ball|70",
                "Тир 1|minecraft:paper|20", "Тир 1|minecraft:book|40", "Тир 1|minecraft:sapling|25",
                "Тир 1|minecraft:wheat|25", "Тир 1|minecraft:redstone|50", "Тир 1|minecraft:dye:4|60",

                // ===== Тир 2: руда (сырая, дешевле - ещё требует обработки) =====
                // Числовые ID (legacy Item ID:meta) - см. ShopRegistry.isDigits()/ShopItem
                "Руда|7498:5032|480", // Железная руда
                "Руда|7498:5057|520", // Оловянная руда
                "Руда|7498:5035|560", // Медная руда
                "Руда|7498:5089|600", // Свинцовая руда
                "Руда|7498:5054|680", // Серебряная руда
                "Руда|7498:5036|600", // Цинковая руда
                "Руда|7498:5034|640", // Никелевая руда
                "Руда|7498:5822|640", // Бокситовая руда
                "Руда|7498:5535|360", // Угольная руда
                "Руда|7498:5022|520", // Серная руда
                "Руда|7498:5836|520", // Селитряная руда

                // ===== Тир 2: пыль (уже обработанная - дороже, экономит шаг переработки) =====
                "Пыль|7495:2032|800", // Пыль железа
                "Пыль|7495:2057|900", // Пыль олова
                "Пыль|7495:2035|1000", // Пыль меди
                "Пыль|7495:2089|1000", // Пыль свинца
                "Пыль|7495:2054|1120", // Пыль серебра
                "Пыль|7495:2036|1000", // Пыль цинка
                "Пыль|7495:2034|1080", // Пыль никеля
                "Пыль|7495:2019|1120", // Пыль алюминия
                "Пыль|7495:2535|600", // Угольная пыль
                "Пыль|7495:2022|840", // Серная пыль
                "Пыль|7495:2300|960", // Бронзовая пыль

                // ===== Тир 2: резина - легендарное узкое место раннего GT, отдельно дороже =====
                "Пыль|7495:2896|1400", // Резина

                // ===== Тир 3: мид-тир - компоненты для первых машин, копить не одну смену =====
                "Компоненты|7495:32701|5000", // Интегральная схема
                "Компоненты|7495:32510|3000", // LV-аккумулятор
                "Компоненты|7495:32520|4400", // MV-аккумулятор
                "Компоненты|7495:32600|2800", // Электромотор LV
                "Компоненты|7495:32610|2800", // Электронасос LV
                "Компоненты|7495:32630|2600", // Конвейерный модуль LV
                "Компоненты|7495:32640|2800", // Электропоршень LV
                "Компоненты|7495:32650|3000", // Роборука LV
                "Компоненты|7495:2305|2000", // Стальная пыль
                "Компоненты|7495:17305|2200", // Стальная пластина
                "Компоненты|7495:23305|1800", // Стальной стержень
                "Компоненты|7495:17019|2600", // Алюминиевая пластина
                "Компоненты|7495:31300|2000", // Бронзовая шестерня
                "Компоненты|2693:1366|1800", // Изолированный медный кабель
                "Компоненты|5757:0|2000", // LV-проводка
                "Компоненты|2693:5590|2000", // Предметная труба LV
                "Компоненты|2693:5111|2200", // Жидкостная труба LV
                "Компоненты|2693:1|3200", // Корпус машины LV
                "Компоненты|4100:0|4000", // Купроникелевая катушка

                // ===== Тир 4: "боссовый" прайс - штучная ценная вещь, копить осознанно =====
                "Премиум|5582:0|11000", // HV-схема
                "Премиум|7495:32530|9000", // HV-аккумулятор
                "Премиум|7495:2028|10000", // Титановая пыль
                "Премиум|7495:2081|11000", // Вольфрамовая пыль
                "Премиум|8785:0|9600", // Энергокристалл
                "Премиум|6377:0|6000", // GT-алмаз
                "Премиум|2693:301|8400", // Готовый макератор
                "Премиум|2693:261|7600", // Готовая электропечь
                "Премиум|2693:221|8000" }; // Готовый волочильный стан

            shopItemsRaw = config.getStringList(
                "items",
                CAT_SHOP,
                defaultShop,
                "Список товаров в магазине. Формат: категория|modid:itemname|цена, категория|modid:itemname:meta|цена, "
                    + "или категория|numericId:meta|цена (числовой legacy Item ID из NEI \"Copy Item ID\", например 7498:5032). "
                    + "Категория задаёт вкладку в GUI магазина - произвольная строка, вкладки идут в порядке первого появления категории в этом списке.");

            oreLocationsRaw = config.getStringList(
                "locations",
                CAT_ORE_LOCATIONS,
                new String[0],
                "Координаты блоков руды. Формат: x,y,z,level (0/1/2). Заполняется командой /jobs setore");

            treeLocationsRaw = config.getStringList(
                "locations",
                CAT_TREE_LOCATIONS,
                new String[0],
                "Координаты для деревьев. Формат: x,y,z,level (0/1/2). Заполняется командой /jobs settree");

            joinX = config
                .getFloat("joinX", CAT_GENERAL, 0.5F, -30000000, 30000000, "X координата точки входа в рабочий мир");
            joinY = config.getFloat("joinY", CAT_GENERAL, 65.0F, -30000000, 30000000, "Y координата точки входа");
            joinZ = config.getFloat("joinZ", CAT_GENERAL, 0.5F, -30000000, 30000000, "Z координата точки входа");
            joinDimension = config.getInt("joinDimension", CAT_GENERAL, 1, -100, 100, "ID измерения для рабочего мира");

            applyShopItems();
            applyOreLocations();
            applyTreeLocations();

            applyToJobLevels();
        } catch (Exception e) {
            AmensJobs.LOG.error("[AmensJobs] Ошибка чтения конфига: " + e.getMessage());
        } finally {
            if (config.hasChanged()) {
                config.save();
            }
        }
    }

    private static void applyShopItems() {
        ShopRegistry.clear();
        if (shopItemsRaw == null) {
            return;
        }

        for (String raw : shopItemsRaw) {
            ShopItem item = ShopRegistry.parse(raw);
            if (item != null) {
                ShopRegistry.register(item);
            }
        }
    }

    private static void applyOreLocations() {
        OreLocationsRegistry.loadFromConfigArray(oreLocationsRaw);
    }

    private static void applyTreeLocations() {
        TreeLocationsRegistry.loadFromConfigArray(treeLocationsRaw);
    }

    public static void saveOreLocations() {
        if (config == null) return;
        oreLocationsRaw = OreLocationsRegistry.toConfigArray();
        config.get(CAT_ORE_LOCATIONS, "locations", new String[0])
            .set(oreLocationsRaw);
        config.save();
    }

    public static void saveTreeLocations() {
        if (config == null) return;
        treeLocationsRaw = TreeLocationsRegistry.toConfigArray();
        config.get(CAT_TREE_LOCATIONS, "locations", new String[0])
            .set(treeLocationsRaw);
        config.save();
    }

    public static void reload() {
        load();
    }

    private static void applyToJobLevels() {
        JobLevel.LUMBERJACK_LEVEL_0.setDurability(lumberjackDurability0);
        JobLevel.LUMBERJACK_LEVEL_1.setDurability(lumberjackDurability1);
        JobLevel.LUMBERJACK_LEVEL_2.setDurability(lumberjackDurability2);

        JobLevel.LUMBERJACK_LEVEL_0.setCubicsReward(lumberjackReward0);
        JobLevel.LUMBERJACK_LEVEL_1.setCubicsReward(lumberjackReward1);
        JobLevel.LUMBERJACK_LEVEL_2.setCubicsReward(lumberjackReward2);

        JobLevel.MINER_LEVEL_0.setDurability(minerDurability0);
        JobLevel.MINER_LEVEL_1.setDurability(minerDurability1);
        JobLevel.MINER_LEVEL_2.setDurability(minerDurability2);

        JobLevel.MINER_LEVEL_0.setCubicsReward(minerReward0);
        JobLevel.MINER_LEVEL_1.setCubicsReward(minerReward1);
        JobLevel.MINER_LEVEL_2.setCubicsReward(minerReward2);
    }

    // ===== НОВЫЕ ПОЛЯ ДЛЯ ТОЧКИ ВХОДА =====
    public static double joinX = 0.5D;
    public static double joinY = 65.0D;
    public static double joinZ = 0.5D;
    public static int joinDimension = 1;

    // Метод сохранения (добавь в конец класса)
    public static void saveJoinLocation() {
        if (config == null) return;
        config.get(CAT_GENERAL, "joinX", 0.5)
            .set(joinX);
        config.get(CAT_GENERAL, "joinY", 65.0)
            .set(joinY);
        config.get(CAT_GENERAL, "joinZ", 0.5)
            .set(joinZ);
        config.get(CAT_GENERAL, "joinDimension", 1)
            .set(joinDimension);
        config.save();
    }
}
