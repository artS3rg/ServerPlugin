package org.artinc;

import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public class ChatListener implements Listener {

    private final AchievementStatisticsPlugin plugin;

    public ChatListener(AchievementStatisticsPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();

        String pattern = "%achievementstatistics_prefix%&f%player%%achievementstatistics_suffix% &7: &f%message%";

        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            pattern = PlaceholderAPI.setPlaceholders(player, pattern);
        }

        pattern = ChatColor.translateAlternateColorCodes('&', pattern);
        pattern = pattern.replace("%player%", "%1$s").replace("%message%", "%2$s");

        event.setFormat(pattern);
    }
}

