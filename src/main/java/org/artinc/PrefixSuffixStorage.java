package org.artinc;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Хранение префиксов, суффиксов и купленных тегов игроков (БД в YAML).
 */
public class PrefixSuffixStorage {

    private final AchievementStatisticsPlugin plugin;
    private File file;
    private FileConfiguration config;

    public PrefixSuffixStorage(AchievementStatisticsPlugin plugin) {
        this.plugin = plugin;
        load();
    }

    private void load() {
        File dataFolder = plugin.getDataFolder();
        if (!dataFolder.exists()) dataFolder.mkdirs();
        file = new File(dataFolder, "prefix_suffix.yml");
        if (file.exists()) {
            config = YamlConfiguration.loadConfiguration(file);
        } else {
            config = new YamlConfiguration();
            config.createSection("players");
            save();
        }
    }

    private void reloadFromFile() {
        if (file != null && file.exists()) {
            config = YamlConfiguration.loadConfiguration(file);
        }
    }

    public String getPrefixId(UUID uuid) {
        reloadFromFile();
        return config.getString("players." + uuid.toString() + ".prefix");
    }

    public String getSuffixId(UUID uuid) {
        reloadFromFile();
        return config.getString("players." + uuid.toString() + ".suffix");
    }

    public void setPrefix(UUID uuid, String prefixId) {
        reloadFromFile();
        config.set("players." + uuid.toString() + ".prefix", prefixId);
        save();
    }

    public void setSuffix(UUID uuid, String suffixId) {
        reloadFromFile();
        if (suffixId == null || suffixId.isEmpty()) {
            config.set("players." + uuid.toString() + ".suffix", null);
        } else {
            config.set("players." + uuid.toString() + ".suffix", suffixId);
        }
        save();
    }

    public List<String> getBoughtSuffixIds(UUID uuid) {
        reloadFromFile();
        List<String> list = config.getStringList("players." + uuid.toString() + ".bought_suffixes");
        return list != null ? list : new ArrayList<>();
    }

    public void addBoughtSuffix(UUID uuid, String suffixId) {
        reloadFromFile();
        List<String> list = new ArrayList<>(getBoughtSuffixIds(uuid));
        if (!list.contains(suffixId)) {
            list.add(suffixId);
            config.set("players." + uuid.toString() + ".bought_suffixes", list);
            save();
        }
    }

    private void save() {
        try {
            if (config != null && file != null) config.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Не удалось сохранить prefix_suffix.yml: " + e.getMessage());
        }
    }

    public String getPrefixId(Player player) { return getPrefixId(player.getUniqueId()); }
    public String getSuffixId(Player player) { return getSuffixId(player.getUniqueId()); }
    public void setPrefix(Player player, String prefixId) { setPrefix(player.getUniqueId(), prefixId); }
    public void setSuffix(Player player, String suffixId) { setSuffix(player.getUniqueId(), suffixId); }
    public List<String> getBoughtSuffixIds(Player player) { return getBoughtSuffixIds(player.getUniqueId()); }
    public void addBoughtSuffix(Player player, String suffixId) { addBoughtSuffix(player.getUniqueId(), suffixId); }
}
