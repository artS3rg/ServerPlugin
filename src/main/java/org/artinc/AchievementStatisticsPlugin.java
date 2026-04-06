package org.artinc;

import org.bukkit.plugin.java.JavaPlugin;

public class AchievementStatisticsPlugin extends JavaPlugin {

    private ScoreboardManager scoreboardManager;
    private LifeManager lifeManager;
    private ShopManager shopManager;
    private TagManager tagManager;

    @Override
    public void onEnable() {
        scoreboardManager = new ScoreboardManager(this);
        lifeManager = new LifeManager();
        shopManager = new ShopManager(this);
        tagManager = new TagManager(this);
        
        // Регистрация команд
        getCommand("as").setExecutor(new AchievementCommand(scoreboardManager));
        getCommand("life").setExecutor(new LifeCommand(lifeManager));
        getCommand("shop").setExecutor(new ShopCommand(shopManager));
        getCommand("setprefix").setExecutor(new SetPrefixCommand(tagManager));
        PayCommand payCommand = new PayCommand(shopManager, this);
        getCommand("pay").setExecutor(payCommand);
        getCommand("pay").setTabCompleter(payCommand);
        
        // Регистрация слушателей событий
        getServer().getPluginManager().registerEvents(new AchievementListener(scoreboardManager, lifeManager, this), this);
        getServer().getPluginManager().registerEvents(lifeManager, this);
        getServer().getPluginManager().registerEvents(new ShopListener(shopManager, this), this);
        getServer().getPluginManager().registerEvents(new AnvilUnrestrictedEnchantListener(), this);
        getServer().getPluginManager().registerEvents(new TalismanListener(this), this);
        getServer().getPluginManager().registerEvents(new ChatListener(this), this);
        
        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new AchievementStatisticsExpansion(this).register();
        }
        
        // Запуск задачи для обновления координат каждую секунду (20 тиков)
        getServer().getScheduler().runTaskTimer(this, () -> {
            scoreboardManager.updateAllScoreboards();
        }, 20L, 20L); // Задержка 20 тиков, повтор каждые 20 тиков (1 секунда)
        
        getLogger().info("AchievementStatistics плагин включен!");
    }

    @Override
    public void onDisable() {
        // Отключаем все scoreboard при выключении плагина
        if (scoreboardManager != null) {
            scoreboardManager.disableAll();
        }
        getLogger().info("AchievementStatistics плагин выключен!");
    }

    public ScoreboardManager getScoreboardManager() {
        return scoreboardManager;
    }

    public LifeManager getLifeManager() {
        return lifeManager;
    }

    public ShopManager getShopManager() {
        return shopManager;
    }

    public TagManager getTagManager() {
        return tagManager;
    }
}
