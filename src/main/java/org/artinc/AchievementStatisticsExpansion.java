package org.artinc;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class AchievementStatisticsExpansion extends PlaceholderExpansion {

    private final AchievementStatisticsPlugin plugin;

    public AchievementStatisticsExpansion(AchievementStatisticsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "achievementstatistics";
    }

    @Override
    public @NotNull String getAuthor() {
        return plugin.getDescription().getAuthors().isEmpty() ? "ArtInc" : plugin.getDescription().getAuthors().get(0);
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer offline, @NotNull String params) {
        if (offline == null) return "";
        TagManager tagManager = plugin.getTagManager();
        if (tagManager == null) return "";
        if (offline.isOnline() && offline.getPlayer() != null) {
            Player player = offline.getPlayer();
            switch (params.toLowerCase()) {
                case "prefix": return tagManager.getPrefix(player);
                case "suffix": return tagManager.getSuffix(player);
                default: return null;
            }
        }
        java.util.UUID uuid = offline.getUniqueId();
        if (uuid == null) return "";
        switch (params.toLowerCase()) {
            case "prefix": return tagManager.getPrefix(uuid);
            case "suffix": return tagManager.getSuffix(uuid);
            default: return null;
        }
    }
}
