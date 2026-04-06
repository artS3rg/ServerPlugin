package org.artinc;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class AchievementListener implements Listener {

    private final ScoreboardManager scoreboardManager;
    private final LifeManager lifeManager;
    private final JavaPlugin plugin;

    public AchievementListener(ScoreboardManager scoreboardManager, LifeManager lifeManager, JavaPlugin plugin) {
        this.scoreboardManager = scoreboardManager;
        this.lifeManager = lifeManager;
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerAdvancementDone(PlayerAdvancementDoneEvent event) {
        // Обновляем scoreboard игрока, если он включен
        scoreboardManager.updateScoreboard(event.getPlayer());
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        
        // Отмечаем игрока как умершего
        lifeManager.markPlayerAsDead(player);
        
        // Обновляем scoreboard при смерти игрока
        scoreboardManager.updateScoreboard(player);
        
        // Отправляем сообщение игроку о команде /life
        // Используем задачу с задержкой, чтобы сообщение отобразилось после смерти
        org.bukkit.Bukkit.getScheduler().runTaskLater(
            plugin,
            () -> {
                player.sendMessage("§c§l[!] §7Чтобы вернуть сердца пропиши команду §e/life");
            },
            20L // 1 секунда задержки (20 тиков)
        );
    }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        
        // Проверяем, действительно ли игрок умер (а не просто телепортировался)
        if (!lifeManager.isPlayerDead(player)) {
            return; // Если игрок не умер, ничего не делаем
        }
        
        // Устанавливаем максимальное здоровье на 3 сердца (6 HP) после респавна
        // Используем задачу с задержкой, чтобы убедиться, что игрок полностью заспавнился
        org.bukkit.Bukkit.getScheduler().runTaskLater(
            plugin,
            () -> {
                player.setMaxHealth(6.0); // Максимальное здоровье = 3 сердца (6 HP)
                player.setHealth(6.0); // Текущее здоровье = 3 сердца (6 HP)
                // Сбрасываем статус восстановления жизней при смерти
                lifeManager.resetPlayerLife(player);
                // Убираем отметку о смерти после применения ограничения
                lifeManager.clearDeadStatus(player);
            },
            1L // 1 тик задержки
        );
    }
}
