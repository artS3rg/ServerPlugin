package org.artinc;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class AchievementCommand implements CommandExecutor {

    private final ScoreboardManager scoreboardManager;

    public AchievementCommand(ScoreboardManager scoreboardManager) {
        this.scoreboardManager = scoreboardManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Эта команда доступна только игрокам!");
            return true;
        }

        Player player = (Player) sender;

        if (args.length == 0) {
            // Переключаем состояние
            if (scoreboardManager.isEnabled(player)) {
                scoreboardManager.disableScoreboard(player);
                player.sendMessage("§aСтатистика достижений отключена!");
            } else {
                scoreboardManager.enableScoreboard(player);
                player.sendMessage("§aСтатистика достижений включена!");
            }
            return true;
        }

        String arg = args[0].toLowerCase();
        switch (arg) {
            case "on":
                scoreboardManager.enableScoreboard(player);
                player.sendMessage("§aСтатистика достижений включена!");
                break;
            case "off":
                scoreboardManager.disableScoreboard(player);
                player.sendMessage("§aСтатистика достижений отключена!");
                break;
            default:
                player.sendMessage("§cИспользование: /as [on|off]");
                break;
        }

        return true;
    }
}
