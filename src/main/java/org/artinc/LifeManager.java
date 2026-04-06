package org.artinc;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashSet;
import java.util.Set;

public class LifeManager implements Listener {

    private final Set<Player> restoredPlayers = new HashSet<>();
    private final Set<Player> deadPlayers = new HashSet<>(); // Игроки, которые действительно умерли
    private static final String GUI_TITLE = "§6Восстановление жизней";
    private static final int DIAMONDS_NEEDED = 32;

    public void openLifeGUI(Player player) {
        Inventory gui = Bukkit.createInventory(null, 18, GUI_TITLE);

        // Первая строка: первый слот - 32 алмаза
        ItemStack diamonds = new ItemStack(Material.DIAMOND, DIAMONDS_NEEDED);
        ItemMeta diamondsMeta = diamonds.getItemMeta();
        diamondsMeta.setDisplayName("§b32 Алмаза");
        diamonds.setItemMeta(diamondsMeta);
        gui.setItem(0, diamonds);

        // Вторая строка: слева красное стекло (закрыть), справа зеленое стекло (подтвердить)
        // Красное стекло в слоте 9 (вторая строка, первый слот)
        ItemStack redGlass = new ItemStack(Material.RED_STAINED_GLASS_PANE);
        ItemMeta redMeta = redGlass.getItemMeta();
        redMeta.setDisplayName("§cЗакрыть");
        redGlass.setItemMeta(redMeta);
        gui.setItem(9, redGlass);

        // Зеленое стекло в слоте 17 (вторая строка, последний слот)
        ItemStack greenGlass = new ItemStack(Material.GREEN_STAINED_GLASS_PANE);
        ItemMeta greenMeta = greenGlass.getItemMeta();
        greenMeta.setDisplayName("§aПодтвердить");
        greenGlass.setItemMeta(greenMeta);
        gui.setItem(17, greenGlass);

        player.openInventory(gui);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        Player player = (Player) event.getWhoClicked();

        // Проверяем, что это наш GUI
        if (!event.getView().getTitle().equals(GUI_TITLE)) {
            return;
        }

        // Блокируем все действия с GUI (клики, перетаскивание и т.д.)
        // Разрешаем только клики на кнопки (красное и зеленое стекло)
        Inventory topInventory = event.getView().getTopInventory();
        
        // Если клик в верхнем инвентаре (GUI)
        if (event.getClickedInventory() == topInventory) {
            event.setCancelled(true);
            
            int slot = event.getSlot();

            // Красное стекло - закрыть
            if (slot == 9) {
                player.closeInventory();
                return;
            }

            // Зеленое стекло - подтвердить
            if (slot == 17) {
                // Проверяем, есть ли у игрока 32 алмаза
                if (!player.getInventory().containsAtLeast(new ItemStack(Material.DIAMOND), DIAMONDS_NEEDED)) {
                    player.sendMessage("§cУ вас недостаточно алмазов! Нужно 32 алмаза.");
                    player.closeInventory();
                    return;
                }

                // Проверяем, не восстановил ли игрок уже жизни
                if (restoredPlayers.contains(player)) {
                    player.sendMessage("§cВы уже восстановили жизни!");
                    player.closeInventory();
                    return;
                }

                // Забираем алмазы
                ItemStack diamondsToRemove = new ItemStack(Material.DIAMOND, DIAMONDS_NEEDED);
                player.getInventory().removeItem(diamondsToRemove);

                // Восстанавливаем максимальное здоровье и жизни (20 HP = 10 сердец)
                player.setMaxHealth(20.0); // Максимальное здоровье = 10 сердец (20 HP)
                player.setHealth(20.0); // Текущее здоровье = 10 сердец (20 HP)
                player.setFoodLevel(20);

                // Отмечаем игрока как восстановившего жизни
                restoredPlayers.add(player);

                player.sendMessage("§aВы успешно восстановили жизни!");
                player.closeInventory();
                return;
            }
            
            // Для всех остальных слотов в GUI - просто блокируем
            return;
        }
        
        // Блокируем любые попытки переместить предметы в GUI из инвентаря игрока
        // (например, через Shift+клик или перетаскивание)
        if (event.getAction().toString().contains("MOVE_TO_OTHER_INVENTORY")) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        // Проверяем, что это наш GUI
        if (!event.getView().getTitle().equals(GUI_TITLE)) {
            return;
        }

        // Блокируем перетаскивание в GUI
        Inventory topInventory = event.getView().getTopInventory();
        for (int slot : event.getRawSlots()) {
            if (slot < topInventory.getSize()) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player)) {
            return;
        }

        // Проверяем, что это наш GUI
        if (!event.getView().getTitle().equals(GUI_TITLE)) {
            return;
        }

        // При закрытии GUI ничего не делаем, просто закрываем
    }

    public boolean hasRestoredLife(Player player) {
        return restoredPlayers.contains(player);
    }

    public void resetPlayerLife(Player player) {
        restoredPlayers.remove(player);
    }

    public void markPlayerAsDead(Player player) {
        deadPlayers.add(player);
    }

    public boolean isPlayerDead(Player player) {
        return deadPlayers.contains(player);
    }

    public void clearDeadStatus(Player player) {
        deadPlayers.remove(player);
    }
}
