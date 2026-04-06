package org.artinc;

import org.bukkit.Bukkit;
import org.bukkit.Statistic;
import org.bukkit.advancement.Advancement;
import org.bukkit.block.Biome;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

public class ScoreboardManager {

    private final Set<Player> enabledPlayers = new HashSet<>();
    private final AchievementStatisticsPlugin plugin;

    public ScoreboardManager(AchievementStatisticsPlugin plugin) {
        this.plugin = plugin;
    }

    public void enableScoreboard(Player player) {
        if (enabledPlayers.contains(player)) {
            return;
        }

        enabledPlayers.add(player);
        updateScoreboard(player);
    }

    public void disableScoreboard(Player player) {
        if (!enabledPlayers.contains(player)) {
            return;
        }

        enabledPlayers.remove(player);
        Scoreboard scoreboard = player.getScoreboard();
        Objective objective = scoreboard.getObjective("achievement_stats");
        if (objective != null) {
            objective.unregister();
        }
    }

    public boolean isEnabled(Player player) {
        return enabledPlayers.contains(player);
    }

    public void updateScoreboard(Player player) {
        if (!enabledPlayers.contains(player)) {
            return;
        }

        org.bukkit.scoreboard.ScoreboardManager manager = Bukkit.getScoreboardManager();
        Scoreboard scoreboard = manager.getNewScoreboard();
        
        Objective objective = scoreboard.registerNewObjective("achievement_stats", Criteria.DUMMY, "§6§lСтатистика");
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);

        int unlocked = getUnlockedAchievementsCount(player);
        int total = getTotalAchievementsCount();
        int deaths = getPlayerDeaths(player);
        
        // Получаем время игры игрока
        String playTime = getPlayerPlayTime(player);
        
        // Получаем координаты игрока (целые числа)
        int x = player.getLocation().getBlockX();
        int y = player.getLocation().getBlockY();
        int z = player.getLocation().getBlockZ();
        
        // Получаем информацию о дне и времени мира
        long worldTime = player.getWorld().getTime();
        int day = (int) (player.getWorld().getFullTime() / 24000) + 1;
        String timeString = formatGameTime(worldTime);
        
        // Получаем биом игрока
        Biome biome = player.getLocation().getBlock().getBiome();
        String biomeName = formatBiomeName(biome);
        
        // Вычисляем процент выполнения достижений
        int percentage = total > 0 ? (unlocked * 100) / total : 0;
        
        // Форматируем строку достижений
        String achievementsText = String.format("§eДостижения: §a%d§7/§b%d §7(§6%d%%§7)", unlocked, total, percentage);
        
        // Форматируем строку координат
        String coordinatesText = String.format("§7X:§b %d §7Y:§a %d §7Z:§b %d", x, y, z);
        
        // Форматируем строку дня и времени
        String dayTimeText = String.format("§eДень: §b%d §7| §b%s", day, timeString);
        
        // Форматируем строку биома
        String biomeText = String.format("§eБиом: §b%s", biomeName);
        
        // Форматируем строку времени игры
        String playTimeText = String.format("§eВремя игры: §b%s", playTime);

        // Баланс магазина (если есть ShopManager)
        long balance = 0;
        if (plugin.getShopManager() != null) {
            balance = plugin.getShopManager().getBalance(player);
        }
        String balanceText = String.format("§eБаланс: §6%d", balance);

        // Создаем уникальные разделители с невидимыми символами для различия
        String separator0 = "§7───────────────" + "§r§r§r§r§r";
        String separator1 = "§7───────────────";
        String separator2 = "§7───────────────" + "§r";
        String separator3 = "§7───────────────" + "§r§r";
        String separator4 = "§7───────────────" + "§r§r§r";
        String separator5 = "§7───────────────" + "§r§r§r§r";

        // Добавляем строки на scoreboard и скрываем цифры справа через Team API
        addScoreLine(scoreboard, objective, separator0, 12);
        addScoreLine(scoreboard, objective, balanceText, 11);
        addScoreLine(scoreboard, objective, separator1, 10);
        addScoreLine(scoreboard, objective, achievementsText, 9);
        addScoreLine(scoreboard, objective, "§eСмерти: §c" + deaths, 8);
        addScoreLine(scoreboard, objective, playTimeText, 7);
        addScoreLine(scoreboard, objective, separator2, 6);
        addScoreLine(scoreboard, objective, coordinatesText, 5);
        addScoreLine(scoreboard, objective, separator3, 4);
        addScoreLine(scoreboard, objective, dayTimeText, 3);
        addScoreLine(scoreboard, objective, biomeText, 2);
        addScoreLine(scoreboard, objective, separator4, 1);
        addScoreLine(scoreboard, objective, separator5, 0);

        player.setScoreboard(scoreboard);
    }

    public void updateAllScoreboards() {
        for (Player player : enabledPlayers) {
            updateScoreboard(player);
        }
    }

    public void disableAll() {
        for (Player player : new HashSet<>(enabledPlayers)) {
            disableScoreboard(player);
        }
    }

    private int getUnlockedAchievementsCount(Player player) {
        int count = 0;
        Iterator<Advancement> advancementIterator = Bukkit.getServer().advancementIterator();
        
        while (advancementIterator.hasNext()) {
            Advancement advancement = advancementIterator.next();
            if (advancement.getDisplay() != null && 
                player.getAdvancementProgress(advancement).isDone()) {
                count++;
            }
        }
        
        return count;
    }

    private int getTotalAchievementsCount() {
        int count = 0;
        Iterator<Advancement> advancementIterator = Bukkit.getServer().advancementIterator();
        
        while (advancementIterator.hasNext()) {
            Advancement advancement = advancementIterator.next();
            if (advancement.getDisplay() != null) {
                count++;
            }
        }
        
        return count;
    }

    private int getPlayerDeaths(Player player) {
        try {
            return player.getStatistic(Statistic.DEATHS);
        } catch (Exception e) {
            return 0;
        }
    }

    private String getPlayerPlayTime(Player player) {
        try {
            // Получаем время игры в тиках (Statistic.PLAY_ONE_MINUTE возвращает тики)
            int ticks = player.getStatistic(Statistic.PLAY_ONE_MINUTE);
            
            // Конвертируем тики в секунды (1 тик = 1/20 секунды)
            long totalSeconds = ticks / 20;
            
            // Вычисляем дни, часы, минуты
            long days = totalSeconds / 86400; // 86400 секунд в дне
            long hours = (totalSeconds % 86400) / 3600; // 3600 секунд в часе
            long minutes = (totalSeconds % 3600) / 60; // 60 секунд в минуте
            
            // Форматируем строку
            if (days > 0) {
                return String.format("%dд %dч %dм", days, hours, minutes);
            } else if (hours > 0) {
                return String.format("%dч %dм", hours, minutes);
            } else {
                return String.format("%dм", minutes);
            }
        } catch (Exception e) {
            return "0м";
        }
    }

    private String formatGameTime(long worldTime) {
        // В Minecraft: 0 тиков = 6:00 (рассвет), 24000 тиков = полный день
        // Конвертируем в часы и минуты (формат 00:00)
        // (worldTime + 6000) % 24000 - сдвигаем начало дня на 6:00
        long adjustedTime = (worldTime + 6000) % 24000;
        int hours = (int) (adjustedTime / 1000);
        int minutes = (int) ((adjustedTime % 1000) * 60 / 1000);
        
        return String.format("%02d:%02d", hours, minutes);
    }

    private String formatBiomeName(Biome biome) {
        // Преобразуем название биома из формата ENUM_NAME в читаемый формат
        String name = biome.name().toLowerCase();
        String[] words = name.split("_");
        StringBuilder formatted = new StringBuilder();
        
        for (int i = 0; i < words.length; i++) {
            if (i > 0) {
                formatted.append(" ");
            }
            // Делаем первую букву заглавной
            if (words[i].length() > 0) {
                formatted.append(Character.toUpperCase(words[i].charAt(0)));
                if (words[i].length() > 1) {
                    formatted.append(words[i].substring(1));
                }
            }
        }
        
        return formatted.toString();
    }

    private void addScoreLine(Scoreboard scoreboard, Objective objective, String text, int score) {
        // Создаем уникальный ключ для каждой строки
        String entry = getEntryForScore(score);
        
        // Добавляем score
        objective.getScore(entry).setScore(score);
        
        // Создаем или получаем Team для скрытия цифр справа
        Team team = scoreboard.getTeam("line" + score);
        if (team == null) {
            team = scoreboard.registerNewTeam("line" + score);
        }
        
        // Добавляем entry в team и устанавливаем префикс (текст)
        team.addEntry(entry);
        team.setPrefix(text);
        team.setSuffix(""); // Пустой суффикс для скрытия цифр
    }

    private String getEntryForScore(int score) {
        // Создаем уникальную строку для каждого score, используя невидимые символы
        // Используем цветовые коды как невидимые маркеры
        String[] colors = {"§0", "§1", "§2", "§3", "§4", "§5", "§6", "§7", "§8", "§9", "§a", "§b", "§c", "§d", "§e", "§f"};
        StringBuilder entry = new StringBuilder();
        entry.append("§r"); // Сброс цвета
        
        // Добавляем невидимые символы на основе score для уникальности
        int temp = score;
        for (int i = 0; i < 3; i++) {
            entry.append(colors[temp % colors.length]);
            temp /= colors.length;
        }
        
        return entry.toString();
    }
}
