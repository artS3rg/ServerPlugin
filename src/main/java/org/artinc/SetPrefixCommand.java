package org.artinc;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SetPrefixCommand implements CommandExecutor {

    private final TagManager tagManager;

    public SetPrefixCommand(TagManager tagManager) {
        this.tagManager = tagManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("achievementstatistics.setprefix")) {
            sender.sendMessage("§cНет прав.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage("§cИспользование: /setprefix <ник> <id префикса>");
            return true;
        }
        String targetName = args[0];
        String prefixId = args[1].toLowerCase();
        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null) {
            sender.sendMessage("§cИгрок не найден или не в сети.");
            return true;
        }
        if (prefixId.equals("none") || prefixId.equals("null") || prefixId.isEmpty()) {
            tagManager.setPrefix(target, null);
            sender.sendMessage("§aПрефикс снят с игрока §f" + target.getName() + "§a.");
            target.sendMessage("§aС вас снят префикс.");
            return true;
        }
        if (!tagManager.getPrefixes().containsKey(prefixId)) {
            sender.sendMessage("§cПрефикс с id §f" + prefixId + "§c не найден в конфиге tags.yml.");
            return true;
        }
        tagManager.setPrefix(target, prefixId);
        sender.sendMessage("§aПрефикс §f" + prefixId + "§a выдан игроку §f" + target.getName() + "§a.");
        target.sendMessage("§aВам выдан префикс: " + tagManager.getPrefix(target) + "§r§a.");
        return true;
    }
}
