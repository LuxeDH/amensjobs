package com.amensjobs.shop;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.amensjobs.AmensJobs;

public class ShopRegistry {

    /** Категория по умолчанию для записей без явного префикса категории (обратная совместимость). */
    private static final String DEFAULT_CATEGORY = "Разное";

    private static final List<ShopItem> ITEMS = new ArrayList<ShopItem>();

    public static void clear() {
        ITEMS.clear();
    }

    public static void register(ShopItem item) {
        ITEMS.add(item);
    }

    /** Полный список товаров, в порядке из конфига - используется для покупки по глобальному индексу. */
    public static List<ShopItem> getItems() {
        return ITEMS;
    }

    public static ShopItem getByIndex(int index) {
        if (index < 0 || index >= ITEMS.size()) {
            return null;
        }
        return ITEMS.get(index);
    }

    public static int size() {
        return ITEMS.size();
    }

    /**
     * Категории в порядке первого появления в конфиге - именно в этом порядке идут вкладки
     * в GUI магазина, порядок задаётся просто порядком строк в конфиге.
     */
    public static List<String> getCategories() {
        Set<String> seen = new LinkedHashSet<String>();
        for (ShopItem item : ITEMS) {
            seen.add(item.getCategory());
        }
        return new ArrayList<String>(seen);
    }

    /**
     * Товары одной категории - для отрисовки конкретной вкладки. Индекс товара внутри этого
     * списка - НЕ то же самое, что его глобальный индекс в {@link #getItems()}; для покупки
     * (см. BuyItemPacket) нужен именно глобальный индекс, его можно получить через
     * {@code getItems().indexOf(item)}.
     */
    public static List<ShopItem> getItemsByCategory(String category) {
        List<ShopItem> result = new ArrayList<ShopItem>();
        for (ShopItem item : ITEMS) {
            if (item.getCategory()
                .equals(category)) {
                result.add(item);
            }
        }
        return result;
    }

    /**
     * Глобальные индексы (в смысле {@link #getItems()}/{@link #getByIndex(int)}) товаров
     * одной категории, в порядке из конфига. GUI магазина показывает за раз только одну
     * вкладку, но кнопки покупки должны ссылаться на глобальный индекс - сервер ничего не
     * знает про категории и вкладки, только про плоский список.
     */
    public static List<Integer> getIndicesByCategory(String category) {
        List<Integer> result = new ArrayList<Integer>();
        for (int i = 0; i < ITEMS.size(); i++) {
            if (ITEMS.get(i)
                .getCategory()
                .equals(category)) {
                result.add(i);
            }
        }
        return result;
    }

    /**
     * Парсит строку формата:
     * "category|modid:itemname|price"
     * или
     * "category|modid:itemname:meta|price"
     * <p>
     * Категория - это всё до первого '|'. Если в строке всего один '|' (старый формат без
     * категории, для обратной совместимости) - используется {@link #DEFAULT_CATEGORY}.
     */
    public static ShopItem parse(String raw) {
        try {
            String trimmed = raw.trim();
            if (trimmed.isEmpty()) {
                return null;
            }

            int firstPipe = trimmed.indexOf('|');
            int lastPipe = trimmed.lastIndexOf('|');
            if (firstPipe < 0) {
                AmensJobs.LOG.warn("[AmensJobs] Магазин: нет цены в записи: " + raw);
                return null;
            }

            String category;
            String left;
            if (firstPipe == lastPipe) {
                // Старый формат без категории: "modid:itemname|price"
                category = DEFAULT_CATEGORY;
                left = trimmed.substring(0, firstPipe)
                    .trim();
            } else {
                category = trimmed.substring(0, firstPipe)
                    .trim();
                left = trimmed.substring(firstPipe + 1, lastPipe)
                    .trim();
            }

            String priceStr = trimmed.substring(lastPipe + 1)
                .trim();
            int price = Integer.parseInt(priceStr);

            String[] parts = left.split(":");
            if (parts.length == 0 || parts[0].isEmpty()) {
                AmensJobs.LOG.warn("[AmensJobs] Магазин: некорректный ID: " + raw);
                return null;
            }

            // Числовой legacy Item ID: "numericId" или "numericId:meta" - формат, который NEI
            // в этой сборке 1.7.10 отдаёт по "Copy Item ID" для многих GT-мета-предметов.
            // Отличаем по тому, что часть до ':' состоит только из цифр - modid никогда таким не бывает.
            if (isDigits(parts[0])) {
                int numericId = Integer.parseInt(parts[0]);
                int meta = 0;
                if (parts.length >= 2) {
                    meta = Integer.parseInt(parts[1]);
                }
                return new ShopItem(left, category, numericId, meta, price);
            }

            if (parts.length < 2) {
                AmensJobs.LOG.warn("[AmensJobs] Магазин: некорректный ID: " + raw);
                return null;
            }

            String modId = parts[0];
            String itemName = parts[1];
            int meta = 0;
            if (parts.length >= 3) {
                meta = Integer.parseInt(parts[2]);
            }

            return new ShopItem(left, category, modId, itemName, meta, price);
        } catch (NumberFormatException e) {
            AmensJobs.LOG.warn("[AmensJobs] Магазин: ошибка парсинга '" + raw + "': " + e.getMessage());
            return null;
        }
    }

    private static boolean isDigits(String s) {
        if (s.isEmpty()) {
            return false;
        }
        for (int i = 0; i < s.length(); i++) {
            if (!Character.isDigit(s.charAt(i))) {
                return false;
            }
        }
        return true;
    }
}
