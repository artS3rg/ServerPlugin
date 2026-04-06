package org.artinc;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PayCommand implements CommandExecutor, TabCompleter {

    private final ShopManager shopManager;
    private final AchievementStatisticsPlugin plugin;

    public PayCommand(ShopManager shopManager, AchievementStatisticsPlugin plugin) {
        this.shopManager = shopManager;
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cТолько для игроков.");
            return true;
        }
        if (args.length < 2) {
            player.sendMessage("§eИспользование: §f/pay <ник> <сумма>");
            return true;
        }
        String targetName = args[0];
        long amount;
        try {
            amount = Long.parseLong(args[1]);
        } catch (NumberFormatException e) {
            player.sendMessage("§cУкажите число — сумму перевода.");
            return true;
        }
        if (amount <= 0) {
            player.sendMessage("§cСумма должна быть больше нуля.");
            return true;
        }
        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null || !target.isOnline()) {
            player.sendMessage("§cИгрок не в сети или не найден.");
            return true;
        }
        if (target.getUniqueId().equals(player.getUniqueId())) {
            player.sendMessage("§cНельзя перевести деньги самому себе.");
            return true;
        }
        long balance = shopManager.getBalance(player);
        if (balance < amount) {
            player.sendMessage("§cНедостаточно монет. У вас: §6" + balance);
            return true;
        }
        if (!shopManager.withdrawBalance(player, amount)) {
            player.sendMessage("§cНе удалось списать баланс.");
            return true;
        }
        shopManager.addBalance(target, amount);
        player.sendMessage("§aВы перевели §6" + amount + " §aмонет игроку §f" + target.getName() + "§a.");
        target.sendMessage("§aВы получили §6" + amount + " §aмонет от §f" + player.getName() + "§a.");
        if (plugin.getScoreboardManager() != null) {
            plugin.getScoreboardManager().updateScoreboard(player);
            plugin.getScoreboardManager().updateScoreboard(target);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase();
            List<String> out = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(prefix)) {
                    out.add(p.getName());
                }
            }
            return out;
        }
        return Collections.emptyList();
    }
}
