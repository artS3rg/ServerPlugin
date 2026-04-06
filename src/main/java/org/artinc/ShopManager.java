package org.artinc;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ShopManager {

    public static final String TITLE_MAIN = "§6§lМагазин";
    public static final String TITLE_SELL = "§6Продать ресурсы";
    public static final String TITLE_TALISMAN = "§6Купить талисман";
    public static final String TITLE_BOOKS = "§6Зачарованные книги";
    public static final String TITLE_TAGS = TagManager.TITLE_TAGS;

    private final AchievementStatisticsPlugin plugin;
    private final BalanceStorage balanceStorage;
    private FileConfiguration shopConfig;
    private final Map<Material, Integer> sellPrices = new HashMap<>();
    private List<Material> sellableMaterials = new ArrayList<>();
    private final Map<Long, List<Material>> dayCache = new ConcurrentHashMap<>();
    private final List<EnchantBookOffer> enchantBooks = new ArrayList<>();

    /** Меню книг 54 слота: «Назад». */
    public static final int BOOK_MENU_BACK_SLOT = 49;
    /**
     * Слоты под книги: 3 ряда по 7 (под первой строкой ещё 2 ряда). Заполняются по порядку из конфига с первого слота (10).
     */
    private static final int[] BOOK_MENU_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    };

    public ShopManager(AchievementStatisticsPlugin plugin) {
        this.plugin = plugin;
        this.balanceStorage = new BalanceStorage(plugin);
        loadShopConfig();
    }

    public void loadShopConfig() {
        File file = new File(plugin.getDataFolder(), "shop.yml");
        if (!file.exists()) {
            plugin.saveResource("shop.yml", false);
        }
        shopConfig = YamlConfiguration.loadConfiguration(file);
        sellPrices.clear();
        sellableMaterials.clear();
        dayCache.clear();
        if (shopConfig.contains("sellable_resources")) {
            for (String key : shopConfig.getConfigurationSection("sellable_resources").getKeys(false)) {
                try {
                    Material mat = Material.valueOf(key);
                    int price = shopConfig.getInt("sellable_resources." + key);
                    sellPrices.put(mat, price);
                    sellableMaterials.add(mat);
                } catch (Exception ignored) {}
            }
        }
        enchantBooks.clear();
        ConfigurationSection booksSection = shopConfig.getConfigurationSection("enchanted_books");
        if (booksSection != null) {
            for (String id : booksSection.getKeys(false)) {
                try {
                    String enchName = shopConfig.getString("enchanted_books." + id + ".enchantment");
                    int level = shopConfig.getInt("enchanted_books." + id + ".level");
                    int price = shopConfig.getInt("enchanted_books." + id + ".price");
                    if (enchName == null) continue;
                    Enchantment ench = Enchantment.getByKey(org.bukkit.NamespacedKey.minecraft(enchName.toLowerCase()));
                    if (ench == null) {
                        continue;
                    }
                    enchantBooks.add(new EnchantBookOffer(id, ench, level, price));
                } catch (Exception ignored) {}
            }
        }
    }

    public List<EnchantBookOffer> getEnchantBooks() {
        return Collections.unmodifiableList(enchantBooks);
    }

    public EnchantBookOffer getEnchantBookAt(int index) {
        if (index < 0 || index >= enchantBooks.size()) return null;
        return enchantBooks.get(index);
    }

    public long getBalance(Player player) {
        return balanceStorage.getBalance(player);
    }

    public void addBalance(Player player, long amount) {
        balanceStorage.addBalance(player, amount);
    }

    public boolean withdrawBalance(Player player, long amount) {
        return balanceStorage.withdrawBalance(player, amount);
    }

    /** Возвращает 5 случайных ресурсов на продажу для текущего Minecraft-дня в мире игрока. */
    public List<Material> getDailySellOffers(World world) {
        long day = world.getFullTime() / 24000L;
        return dayCache.computeIfAbsent(day, d -> {
            if (sellableMaterials.size() <= 5) {
                return new ArrayList<>(sellableMaterials);
            }
            Random r = new Random(d);
            List<Material> copy = new ArrayList<>(sellableMaterials);
            Collections.shuffle(copy, r);
            return copy.subList(0, 5);
        });
    }

    public int getPricePerUnit(Material material) {
        return sellPrices.getOrDefault(material, 0);
    }

    public void openMainMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, TITLE_MAIN);
        ItemStack sell = createGuiItem(Material.GOLD_INGOT, "§e§lПродать ресурсы", "§7Продать ресурсы из инвентаря за валюту.");
        ItemStack tags = createGuiItem(Material.NAME_TAG, "§b§lТеги", "§7Купить и надеть теги (суффиксы после ника).");
        ItemStack talisman = createGuiItem(Material.TOTEM_OF_UNDYING, "§6§lКупить талисман", "§7Купить зачарованные тотемы с баффами и дебаффами.");
        ItemStack books = createGuiItem(Material.ENCHANTED_BOOK, "§d§lКниги", "§7Зачарованные книги");
        inv.setItem(11, sell);
        inv.setItem(13, tags);
        inv.setItem(15, talisman);
        inv.setItem(22, books);
        fillBorder(inv, Material.GRAY_STAINED_GLASS_PANE);
        player.openInventory(inv);
    }

    public void openBooksMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, TITLE_BOOKS);
        int max = Math.min(BOOK_MENU_SLOTS.length, enchantBooks.size());
        for (int i = 0; i < max; i++) {
            EnchantBookOffer offer = enchantBooks.get(i);
            ItemStack item = offer.createBook();
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                List<String> lore = new ArrayList<>(meta.getLore() != null ? meta.getLore() : new ArrayList<>());
                lore.add("");
                lore.add("§6Цена: §e" + offer.price + " §6монет");
                lore.add("§eКлик — купить");
                meta.setLore(lore);
                item.setItemMeta(meta);
            }
            inv.setItem(BOOK_MENU_SLOTS[i], item);
        }
        ItemStack back = createGuiItem(Material.ARROW, "§cНазад", "§7Вернуться в главное меню.");
        inv.setItem(BOOK_MENU_BACK_SLOT, back);
        fillBorder(inv, Material.GRAY_STAINED_GLASS_PANE);
        player.openInventory(inv);
    }

    public void openSellMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, TITLE_SELL);
        List<Material> offers = getDailySellOffers(player.getWorld());
        int[] slots = {11, 12, 13, 14, 15};
        for (int i = 0; i < Math.min(5, offers.size()); i++) {
            Material mat = offers.get(i);
            int price = getPricePerUnit(mat);
            ItemStack icon = new ItemStack(mat, 1);
            ItemMeta meta = icon.getItemMeta();
            if (meta != null) {
                meta.setDisplayName("§a" + formatMaterial(mat));
                meta.setLore(Arrays.asList(
                    "§7Цена: §6" + price + " §7за 1 шт.",
                    "§eКлик — продать весь стак из инвентаря."
                ));
                icon.setItemMeta(meta);
            }
            inv.setItem(slots[i], icon);
        }
        ItemStack back = createGuiItem(Material.ARROW, "§cНазад", "§7Вернуться в главное меню.");
        inv.setItem(26, back);
        fillBorder(inv, Material.GRAY_STAINED_GLASS_PANE);
        player.openInventory(inv);
    }

    public void openTalismanMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 36, TITLE_TALISMAN);
        TalismanType[] types = TalismanType.values();
        int[] slots = {11, 12, 13, 14, 15, 20, 21, 22, 23, 24};
        for (int i = 0; i < Math.min(10, types.length); i++) {
            TalismanType t = types[i];
            ItemStack item = t.createItem(plugin);
            ItemMeta meta = item.getItemMeta();
            if (meta != null && meta.getLore() != null) {
                List<String> lore = new ArrayList<>(meta.getLore());
                lore.add("");
                lore.add("§6Цена: §e" + t.getPrice() + " §6монет");
                meta.setLore(lore);
                item.setItemMeta(meta);
            }
            inv.setItem(slots[i], item);
        }
        ItemStack back = createGuiItem(Material.ARROW, "§cНазад", "§7Вернуться в главное меню.");
        inv.setItem(35, back);
        fillBorder(inv, Material.GRAY_STAINED_GLASS_PANE);
        player.openInventory(inv);
    }

    public boolean isSellSlot(int slot) {
        return slot == 10 || slot == 12 || slot == 14 || slot == 16 || slot == 28;
    }

    public boolean isTalismanSlot(int slot) {
        return slot == 10 || slot == 12 || slot == 14 || slot == 16 || slot == 28 || slot == 30 || slot == 32 || slot == 34 || slot == 37 || slot == 43;
    }

    public int getSellSlotIndex(int slot) {
        int[] slots = {11, 12, 13, 14, 15};
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == slot) return i;
        }
        return -1;
    }

    public int getTalismanSlotIndex(int slot) {
        int[] slots = {11, 12, 13, 14, 15, 20, 21, 22, 23, 24};
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == slot) return i;
        }
        return -1;
    }

    /** Индекс оффера книги в меню (см. BOOK_MENU_SLOTS). */
    public int getBookSlotIndex(int slot) {
        for (int i = 0; i < BOOK_MENU_SLOTS.length; i++) {
            if (BOOK_MENU_SLOTS[i] == slot) return i;
        }
        return -1;
    }

    private ItemStack createGuiItem(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(Arrays.asList(lore));
        }
        item.setItemMeta(meta);
        return item;
    }

    private void fillBorder(Inventory inv, Material filler) {
        ItemStack f = new ItemStack(filler);
        ItemMeta m = f.getItemMeta();
        if (m != null) m.setDisplayName(" ");
        f.setItemMeta(m);
        for (int i = 0; i < inv.getSize(); i++) {
            if (inv.getItem(i) == null || inv.getItem(i).getType() == Material.AIR) {
                inv.setItem(i, f);
            }
        }
    }

    private String formatMaterial(Material m) {
        String s = m.name().toLowerCase().replace("_", " ");
        StringBuilder b = new StringBuilder();
        for (String w : s.split(" ")) {
            if (w.length() > 0) b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)).append(" ");
        }
        return b.toString().trim();
    }

    public BalanceStorage getBalanceStorage() {
        return balanceStorage;
    }
}
