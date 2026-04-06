package org.artinc;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class LifeCommand implements CommandExecutor {

    private final LifeManager lifeManager;

    public LifeCommand(LifeManager lifeManager) {
        this.lifeManager = lifeManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cЭта команда доступна только игрокам!");
            return true;
        }

        Player player = (Player) sender;
        
        // Проверяем, не восстановил ли игрок уже жизни
        if (lifeManager.hasRestoredLife(player)) {
            player.sendMessage("§cВы уже восстановили жизни!");
            return true;
        }

        // Открываем GUI
        lifeManager.openLifeGUI(player);
        return true;
    }
}
