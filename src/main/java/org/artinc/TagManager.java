package org.artinc;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.util.*;

public class TagManager {

    public static final String TITLE_TAGS = "§6Теги";

    private final AchievementStatisticsPlugin plugin;
    private final PrefixSuffixStorage storage;
    private FileConfiguration tagsConfig;
    private final Map<String, PrefixEntry> prefixes = new LinkedHashMap<>();
    private final Map<String, SuffixEntry> suffixes = new LinkedHashMap<>();

    public static class PrefixEntry {
        public final String id;
        public final String tag;
        public PrefixEntry(String id, String tag) { this.id = id; this.tag = tag; }
    }

    public static class SuffixEntry {
        public final String id;
        public final String tag;
        public final int price;
        /** Список id суффиксов, которые нужно купить заранее. */
        public final List<String> requires;
        /** Кадры анимации суффикса (опционально). Если задано, tag используется как fallback. */
        public final List<String> frames;
        /** Интервал между кадрами в секундах (по умолчанию 1). */
        public final int frameIntervalSeconds;
        public SuffixEntry(String id, String tag, int price, List<String> requires) {
            this.id = id;
            this.tag = tag;
            this.price = price;
            this.requires = requires != null ? requires : List.of();
            this.frames = List.of();
            this.frameIntervalSeconds = 1;
        }

        public SuffixEntry(String id, String tag, int price, List<String> requires, List<String> frames, int frameIntervalSeconds) {
            this.id = id;
            this.tag = tag;
            this.price = price;
            this.requires = requires != null ? requires : List.of();
            this.frames = frames != null ? frames : List.of();
            this.frameIntervalSeconds = Math.max(1, frameIntervalSeconds);
        }
    }

    public TagManager(AchievementStatisticsPlugin plugin) {
        this.plugin = plugin;
        this.storage = new PrefixSuffixStorage(plugin);
        loadTagsConfig();
        startAnimatedSuffixTask();
    }

    public void loadTagsConfig() {
        File file = new File(plugin.getDataFolder(), "tags.yml");
        if (!file.exists()) plugin.saveResource("tags.yml", false);
        tagsConfig = YamlConfiguration.loadConfiguration(file);
        prefixes.clear();
        suffixes.clear();
        ConfigurationSection pre = tagsConfig.getConfigurationSection("prefixes");
        if (pre != null) {
            for (String id : pre.getKeys(false)) {
                String tag = pre.getString(id + ".tag", "");
                prefixes.put(id, new PrefixEntry(id, tag));
            }
        }
        ConfigurationSection suf = tagsConfig.getConfigurationSection("suffixes");
        if (suf != null) {
            for (String id : suf.getKeys(false)) {
                String tag = suf.getString(id + ".tag", "");
                int price = suf.getInt(id + ".price", 0);
                List<String> requires = new ArrayList<>();
                Object reqObj = suf.get(id + ".requires");
                if (reqObj instanceof String s) {
                    if (!s.isEmpty()) requires.add(s);
                } else if (reqObj instanceof List<?> list) {
                    for (Object o : list) {
                        if (o != null) {
                            String r = String.valueOf(o);
                            if (!r.isEmpty()) requires.add(r);
                        }
                    }
                }
                List<String> frames = new ArrayList<>();
                Object framesObj = suf.get(id + ".frames");
                if (framesObj instanceof List<?> list) {
                    for (Object o : list) {
                        if (o == null) continue;
                        String f = String.valueOf(o);
                        if (!f.isEmpty()) frames.add(f);
                    }
                }
                int interval = suf.getInt(id + ".frame_interval_seconds", 1);
                suffixes.put(id, new SuffixEntry(id, tag, price, requires, frames, interval));
            }
        }
    }

    public PrefixSuffixStorage getStorage() { return storage; }

    public String getPrefix(Player player) {
        String id = storage.getPrefixId(player);
        if (id == null) return "";
        PrefixEntry e = prefixes.get(id);
        return e != null ? e.tag : "";
    }

    public String getSuffix(Player player) {
        String id = storage.getSuffixId(player);
        if (id == null) return "";
        return getSuffixAnimated(id);
    }

    public String getPrefix(UUID uuid) {
        String id = storage.getPrefixId(uuid);
        if (id == null) return "";
        PrefixEntry e = prefixes.get(id);
        return e != null ? e.tag : "";
    }

    public String getSuffix(UUID uuid) {
        String id = storage.getSuffixId(uuid);
        if (id == null) return "";
        return getSuffixAnimated(id);
    }

    private String getSuffixAnimated(String suffixId) {
        SuffixEntry e = suffixes.get(suffixId);
        if (e == null) return "";
        if (e.frames != null && !e.frames.isEmpty()) {
            long nowSec = System.currentTimeMillis() / 1000L;
            int interval = Math.max(1, e.frameIntervalSeconds);
            int idx = (int) ((nowSec / interval) % e.frames.size());
            String frame = e.frames.get(idx);
            return frame != null ? frame : "";
        }
        return e.tag != null ? e.tag : "";
    }

    public boolean setPrefix(Player player, String prefixId) {
        if (prefixId != null && !prefixId.isEmpty() && !prefixes.containsKey(prefixId)) return false;
        storage.setPrefix(player, prefixId == null || prefixId.isEmpty() ? null : prefixId);
        return true;
    }

    /** Установить суффикс (null = снять). */
    public boolean setSuffix(Player player, String suffixId) {
        if (suffixId != null && !suffixes.containsKey(suffixId)) return false;
        storage.setSuffix(player, suffixId);
        return true;
    }

    public Map<String, PrefixEntry> getPrefixes() { return prefixes; }
    public Map<String, SuffixEntry> getSuffixes() { return suffixes; }

    /** Возвращает список недостающих требований для покупки суффикса. Пусто = можно купить. */
    public List<String> getMissingRequirements(Player player, String suffixId) {
        SuffixEntry e = suffixes.get(suffixId);
        if (e == null) return List.of();
        if (e.requires == null || e.requires.isEmpty()) return List.of();
        List<String> bought = storage.getBoughtSuffixIds(player);
        List<String> missing = new ArrayList<>();
        for (String req : e.requires) {
            if (req == null || req.isEmpty()) continue;
            if (!bought.contains(req)) missing.add(req);
        }
        return missing;
    }

    public void openTagsMenu(Player player) {
        List<SuffixEntry> list = new ArrayList<>(suffixes.values());
        int size = Math.min(45, list.size());
        int invSize = size <= 21 ? 27 : (size <= 36 ? 45 : 54);
        Inventory inv = Bukkit.createInventory(null, invSize, TITLE_TAGS);
        String currentSuffixId = storage.getSuffixId(player);
        List<String> bought = storage.getBoughtSuffixIds(player);
        int backSlot = invSize - 5;
        for (int i = 0; i < size; i++) {
            SuffixEntry e = list.get(i);
            boolean owned = bought.contains(e.id);
            boolean equipped = e.id.equals(currentSuffixId);
            List<String> missing = owned ? List.of() : getMissingRequirements(player, e.id);
            boolean locked = !owned && !missing.isEmpty();
            ItemStack item = new ItemStack(owned ? Material.NAME_TAG : (locked ? Material.BARRIER : Material.PAPER));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(e.tag + "§r §7(§f" + e.id + "§7)");
                List<String> lore = new ArrayList<>();
                if (owned) {
                    lore.add(equipped ? "§a✔ Надет" : "§eКлик — надеть");
                } else {
                    if (locked) {
                        lore.add("§cТег заблокирован");
                        lore.add("§7Нужно купить сначала:");
                        for (String req : missing) {
                            SuffixEntry reqEntry = suffixes.get(req);
                            String label = reqEntry != null ? (reqEntry.tag + "§r §7(§f" + req + "§7)") : ("§f" + req);
                            lore.add("§c • " + label);
                        }
                    } else {
                        lore.add("§7Цена: §6" + e.price + " §7монет");
                        lore.add("§eКлик — купить");
                    }
                }
                lore.add("");
                lore.add("§7Тег отображается после ника.");
                meta.setLore(lore);
                item.setItemMeta(meta);
            }
            inv.setItem(i, item);
        }
        ItemStack back = new ItemStack(Material.ARROW);
        ItemMeta backMeta = back.getItemMeta();
        if (backMeta != null) {
            backMeta.setDisplayName("§cНазад");
            backMeta.setLore(List.of("§7Вернуться в главное меню."));
            back.setItemMeta(backMeta);
        }
        inv.setItem(backSlot, back);
        fillEmpty(inv, Material.GRAY_STAINED_GLASS_PANE);
        player.openInventory(inv);
    }

    public int getTagsMenuSize() {
        int n = suffixes.size();
        if (n <= 21) return 27;
        if (n <= 36) return 45;
        return 54;
    }

    public int getTagsBackSlot() {
        int n = getTagsMenuSize();
        return n - 5;
    }

    /** Слот 0..(N-1) — теги, слот getTagsBackSlot() — назад. Возвращает id суффикса или null. */
    public String getSuffixIdAtSlot(int slot, Player player) {
        List<SuffixEntry> list = new ArrayList<>(suffixes.values());
        int backSlot = getTagsBackSlot();
        if (slot == backSlot || slot < 0 || slot >= list.size()) return null;
        return list.get(slot).id;
    }

    public boolean isTagsBackSlot(int slot) {
        return slot == getTagsBackSlot();
    }

    private void fillEmpty(Inventory inv, Material filler) {
        ItemStack f = new ItemStack(filler);
        ItemMeta m = f.getItemMeta();
        if (m != null) m.setDisplayName(" ");
        f.setItemMeta(m);
        for (int i = 0; i < inv.getSize(); i++) {
            if (inv.getItem(i) == null || inv.getItem(i).getType() == Material.AIR)
                inv.setItem(i, f);
        }
    }

    private void startAnimatedSuffixTask() {
        // Каждую секунду обновляем только TAB (playerListName). Префикс/суффикс в displayName не кладём:
        // чат через PlaceholderAPI уже даёт %achievementstatistics_prefix% … %achievementstatistics_suffix%,
        // а %player% часто подставляет displayName — получалось удвоение.
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                String prefix = getPrefix(p);
                String suffix = getSuffix(p);
                p.setDisplayName(p.getName());
                p.setPlayerListName(prefix + p.getName() + suffix);
            }
        }, 20L, 20L);
    }
}
