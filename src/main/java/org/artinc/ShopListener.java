package org.artinc;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.List;

public class ShopListener implements Listener {

    private final ShopManager shopManager;
    private final AchievementStatisticsPlugin plugin;

    public ShopListener(ShopManager shopManager, AchievementStatisticsPlugin plugin) {
        this.shopManager = shopManager;
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        Player player = (Player) event.getWhoClicked();
        String title = event.getView().getTitle();
        Inventory top = event.getView().getTopInventory();

        if (!title.equals(ShopManager.TITLE_MAIN) && !title.equals(ShopManager.TITLE_SELL)
                && !title.equals(ShopManager.TITLE_TALISMAN) && !title.equals(ShopManager.TITLE_BOOKS)
                && !title.equals(TagManager.TITLE_TAGS)) {
            return;
        }

        event.setCancelled(true);

        if (event.getClickedInventory() != top) return;

        int slot = event.getSlot();

        // Главное меню
        if (title.equals(ShopManager.TITLE_MAIN)) {
            if (slot == 11) {
                player.closeInventory();
                shopManager.openSellMenu(player);
            } else if (slot == 13) {
                player.closeInventory();
                plugin.getTagManager().openTagsMenu(player);
            } else if (slot == 15) {
                player.closeInventory();
                shopManager.openTalismanMenu(player);
            } else if (slot == 22) {
                player.closeInventory();
                shopManager.openBooksMenu(player);
            }
            return;
        }

        // Меню тегов
        if (title.equals(TagManager.TITLE_TAGS)) {
            if (plugin.getTagManager().isTagsBackSlot(slot)) {
                player.closeInventory();
                shopManager.openMainMenu(player);
                return;
            }
            String suffixId = plugin.getTagManager().getSuffixIdAtSlot(slot, player);
            if (suffixId != null) {
                TagManager.SuffixEntry e = plugin.getTagManager().getSuffixes().get(suffixId);
                if (e == null) return;
                java.util.List<String> bought = plugin.getTagManager().getStorage().getBoughtSuffixIds(player);
                if (bought.contains(suffixId)) {
                    plugin.getTagManager().setSuffix(player, suffixId);
                    player.sendMessage("§aТег надет: " + e.tag + "§r§a.");
                    player.closeInventory();
                    plugin.getTagManager().openTagsMenu(player);
                } else {
                    java.util.List<String> missing = plugin.getTagManager().getMissingRequirements(player, suffixId);
                    if (missing != null && !missing.isEmpty()) {
                        player.sendMessage("§cЭтот тег заблокирован. Сначала купите: §f" + String.join(", ", missing));
                        return;
                    }
                    if (shopManager.getBalance(player) < e.price) {
                        player.sendMessage("§cНедостаточно монет. Нужно: §6" + e.price);
                        return;
                    }
                    if (!shopManager.withdrawBalance(player, e.price)) return;
                    plugin.getTagManager().getStorage().addBoughtSuffix(player, suffixId);
                    plugin.getTagManager().setSuffix(player, suffixId);
                    player.sendMessage("§aТег куплен и надет: " + e.tag + "§r§a.");
                    if (plugin.getScoreboardManager() != null) plugin.getScoreboardManager().updateScoreboard(player);
                    player.closeInventory();
                    plugin.getTagManager().openTagsMenu(player);
                }
            }
            return;
        }

        // Кнопка "Назад" (разные слоты в разных меню)
        if (title.equals(ShopManager.TITLE_SELL) && slot == 26) {
            player.closeInventory();
            shopManager.openMainMenu(player);
            return;
        }
        if (title.equals(ShopManager.TITLE_TALISMAN) && slot == 35) {
            player.closeInventory();
            shopManager.openMainMenu(player);
            return;
        }
        if (title.equals(ShopManager.TITLE_BOOKS) && slot == ShopManager.BOOK_MENU_BACK_SLOT) {
            player.closeInventory();
            shopManager.openMainMenu(player);
            return;
        }
        if (slot == 49) {
            player.closeInventory();
            shopManager.openMainMenu(player);
            return;
        }

        // Меню продажи
        if (title.equals(ShopManager.TITLE_SELL)) {
            int idx = shopManager.getSellSlotIndex(slot);
            if (idx >= 0) {
                List<Material> offers = shopManager.getDailySellOffers(player.getWorld());
                if (idx < offers.size()) {
                    Material mat = offers.get(idx);
                    int pricePerUnit = shopManager.getPricePerUnit(mat);
                    int count = countInInventory(player, mat);
                    if (count <= 0) {
                        player.sendMessage("§cУ вас нет этого ресурса в инвентаре.");
                        return;
                    }
                    removeFromInventory(player, mat, count);
                    long total = (long) pricePerUnit * count;
                    shopManager.addBalance(player, total);
                    player.sendMessage("§aПродано §f" + count + " §aшт. за §6" + total + " §aмонет.");
                    if (plugin.getScoreboardManager() != null) {
                        plugin.getScoreboardManager().updateScoreboard(player);
                    }
                }
            }
            return;
        }

        // Меню книг
        if (title.equals(ShopManager.TITLE_BOOKS)) {
            int bookIdx = shopManager.getBookSlotIndex(slot);
            if (bookIdx >= 0) {
                EnchantBookOffer offer = shopManager.getEnchantBookAt(bookIdx);
                if (offer == null) return;
                long balance = shopManager.getBalance(player);
                if (balance < offer.price) {
                    player.sendMessage("§cНедостаточно монет. Нужно: §6" + offer.price);
                    return;
                }
                if (!shopManager.withdrawBalance(player, offer.price)) return;
                ItemStack book = offer.createBook();
                HashMap<Integer, ItemStack> overflow = player.getInventory().addItem(book);
                if (!overflow.isEmpty()) {
                    shopManager.addBalance(player, offer.price);
                    player.sendMessage("§cВ инвентаре нет места!");
                } else {
                    player.sendMessage("§aВы купили зачарованную книгу.");
                    if (plugin.getScoreboardManager() != null) {
                        plugin.getScoreboardManager().updateScoreboard(player);
                    }
                }
            }
            return;
        }

        // Меню талисманов
        if (title.equals(ShopManager.TITLE_TALISMAN)) {
            int idx = shopManager.getTalismanSlotIndex(slot);
            if (idx >= 0 && idx < TalismanType.values().length) {
                TalismanType t = TalismanType.values()[idx];
                long balance = shopManager.getBalance(player);
                if (balance < t.getPrice()) {
                    player.sendMessage("§cНедостаточно монет. Нужно: §6" + t.getPrice());
                    return;
                }
                if (!shopManager.withdrawBalance(player, t.getPrice())) {
                    player.sendMessage("§cОшибка списания.");
                    return;
                }
                ItemStack talisman = t.createItem(plugin);
                HashMap<Integer, ItemStack> overflow = player.getInventory().addItem(talisman);
                if (!overflow.isEmpty()) {
                    shopManager.addBalance(player, t.getPrice());
                    player.sendMessage("§cВ инвентаре нет места!");
                } else {
                    player.sendMessage("§aВы купили §6" + t.getDisplayName() + "§a.");
                    if (plugin.getScoreboardManager() != null) {
                        plugin.getScoreboardManager().updateScoreboard(player);
                    }
                }
            }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        String title = event.getView().getTitle();
        if (title.equals(ShopManager.TITLE_MAIN) || title.equals(ShopManager.TITLE_SELL) || title.equals(ShopManager.TITLE_TALISMAN)
                || title.equals(ShopManager.TITLE_BOOKS) || title.equals(TagManager.TITLE_TAGS)) {
            for (int slot : event.getRawSlots()) {
                if (slot < event.getView().getTopInventory().getSize()) {
                    event.setCancelled(true);
                    return;
                }
            }
        }
    }

    private int countInInventory(Player player, Material mat) {
        int c = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == mat) c += item.getAmount();
        }
        return c;
    }

    private void removeFromInventory(Player player, Material mat, int amount) {
        int left = amount;
        for (int i = 0; i < player.getInventory().getSize() && left > 0; i++) {
            ItemStack item = player.getInventory().getItem(i);
            if (item != null && item.getType() == mat) {
                int take = Math.min(item.getAmount(), left);
                item.setAmount(item.getAmount() - take);
                left -= take;
            }
        }
    }
}
