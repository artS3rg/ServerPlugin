package org.artinc;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

/**
 * Хранение баланса игроков в YAML-файле (база данных).
 */
public class BalanceStorage {

    private final AchievementStatisticsPlugin plugin;
    private File file;
    private FileConfiguration config;

    public BalanceStorage(AchievementStatisticsPlugin plugin) {
        this.plugin = plugin;
        load();
    }

    private void load() {
        File dataFolder = plugin.getDataFolder();
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
        file = new File(dataFolder, "balances.yml");
        if (file.exists()) {
            config = YamlConfiguration.loadConfiguration(file);
        } else {
            config = new YamlConfiguration();
            config.options().header(
                "Балансы игроков магазина.\n" +
                "Формат: под 'balances' укажите UUID игрока и сумму (число).\n" +
                "Пример для тестов:\n" +
                "balances:\n" +
                "  a1b2c3d4-e5f6-7890-abcd-ef1234567890: 5000"
            );
            config.createSection("balances");
            save();
        }
    }

    public long getBalance(Player player) {
        return getBalance(player.getUniqueId());
    }

    public long getBalance(UUID uuid) {
        if (config == null) load();
        reloadFromFile();
        return config.getLong("balances." + uuid.toString(), 0L);
    }

    public void setBalance(Player player, long amount) {
        setBalance(player.getUniqueId(), amount);
    }

    public void setBalance(UUID uuid, long amount) {
        if (config == null) load();
        reloadFromFile();
        config.set("balances." + uuid.toString(), amount);
        save();
    }

    /** Перезагружает данные из файла, чтобы подхватить ручные правки балансов. */
    private void reloadFromFile() {
        if (file != null && file.exists()) {
            config = YamlConfiguration.loadConfiguration(file);
        }
    }

    public void addBalance(Player player, long amount) {
        long current = getBalance(player);
        setBalance(player, current + amount);
    }

    public boolean withdrawBalance(Player player, long amount) {
        long current = getBalance(player);
        if (current < amount) return false;
        setBalance(player, current - amount);
        return true;
    }

    private void save() {
        try {
            if (config != null && file != null) {
                config.save(file);
            }
        } catch (IOException e) {
            plugin.getLogger().warning("Не удалось сохранить balances.yml: " + e.getMessage());
        }
    }
}
