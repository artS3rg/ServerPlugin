package org.artinc;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Позволяет в наковальне объединять несовместимые зачарования (например все защиты на одном предмете),
 * если ванильный результат пустой. Используется {@code addEnchant(..., true)} / stored enchants с ignoreRestrictions.
 */
public class AnvilUnrestrictedEnchantListener implements Listener {

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        AnvilInventory inv = event.getInventory();
        ItemStack first = inv.getItem(0);
        ItemStack second = inv.getItem(1);
        if (first == null || first.getType().isAir()) return;
        if (second == null || second.getType().isAir()) return;

        // Ваниль при слиянии двух одинаковых предметов оставляет только «совместимые» чары — теряются, напр., разные защиты.
        if (first.getType() == second.getType()
                && first.getType().getMaxStackSize() == 1
                && first.getType() != Material.ENCHANTED_BOOK) {
            ItemStack merged = mergeTwoSameItems(first, second);
            if (merged != null) {
                event.setResult(merged);
                inv.setRepairCost(estimateRepairCost(first, second, merged));
            }
            return;
        }

        // Две книги: несовместимые stored enchants ваниль тоже режет
        if (first.getType() == Material.ENCHANTED_BOOK && second.getType() == Material.ENCHANTED_BOOK) {
            ItemStack merged = mergeTwoBooks(first, second);
            if (merged != null) {
                event.setResult(merged);
                inv.setRepairCost(estimateRepairCost(first, second, merged));
            }
            return;
        }

        // Предмет + книга: ваниль ограничивает уровни (напр. книга Eff 7 + кирка Eff 5 → показывает 5)
        if (second.getType() == Material.ENCHANTED_BOOK && first.getType() != Material.ENCHANTED_BOOK) {
            ItemStack merged = applyBookToItem(first, second);
            if (merged != null) {
                event.setResult(merged);
                inv.setRepairCost(estimateRepairCost(first, second, merged));
            }
            return;
        }

        ItemStack vanilla = event.getResult();
        if (vanilla != null && !vanilla.getType().isAir()) {
            return;
        }
    }

    private ItemStack mergeTwoBooks(ItemStack a, ItemStack b) {
        EnchantmentStorageMeta ma = (EnchantmentStorageMeta) a.getItemMeta();
        EnchantmentStorageMeta mb = (EnchantmentStorageMeta) b.getItemMeta();
        if (ma == null || mb == null) return null;

        Map<Enchantment, Integer> combined = new LinkedHashMap<>(ma.getStoredEnchants());
        for (Map.Entry<Enchantment, Integer> e : mb.getStoredEnchants().entrySet()) {
            Enchantment ench = e.getKey();
            int lb = e.getValue();
            if (combined.containsKey(ench)) {
                combined.put(ench, mergeLevelAnvil(combined.get(ench), lb, ench));
            } else {
                combined.put(ench, lb);
            }
        }

        ItemStack out = new ItemStack(Material.ENCHANTED_BOOK);
        EnchantmentStorageMeta meta = (EnchantmentStorageMeta) out.getItemMeta();
        if (meta == null) return null;
        for (Map.Entry<Enchantment, Integer> e : combined.entrySet()) {
            meta.addStoredEnchant(e.getKey(), e.getValue(), true);
        }
        out.setItemMeta(meta);
        return out;
    }

    private ItemStack applyBookToItem(ItemStack item, ItemStack book) {
        EnchantmentStorageMeta bookMeta = (EnchantmentStorageMeta) book.getItemMeta();
        if (bookMeta == null) return null;

        ItemStack out = item.clone();
        ItemMeta meta = out.getItemMeta();
        if (meta == null) return null;

        for (Map.Entry<Enchantment, Integer> e : bookMeta.getStoredEnchants().entrySet()) {
            mergeIntoMeta(meta, e.getKey(), e.getValue());
        }
        out.setItemMeta(meta);
        return out;
    }

    private ItemStack mergeTwoSameItems(ItemStack first, ItemStack second) {
        ItemStack out = first.clone();
        ItemMeta meta = out.getItemMeta();
        ItemMeta m2 = second.getItemMeta();
        if (meta == null || m2 == null) return null;

        if (meta instanceof Damageable d1 && m2 instanceof Damageable d2) {
            int max = first.getType().getMaxDurability();
            if (max > 0) {
                int dmg1 = d1.getDamage();
                int dmg2 = d2.getDamage();
                int repair = max - dmg2 + 2;
                d1.setDamage(Math.max(0, dmg1 - Math.max(0, repair)));
            }
        }

        for (Map.Entry<Enchantment, Integer> e : m2.getEnchants().entrySet()) {
            mergeIntoMeta(meta, e.getKey(), e.getValue());
        }
        out.setItemMeta(meta);
        return out;
    }

    private void mergeIntoMeta(ItemMeta meta, Enchantment ench, int fromOther) {
        if (meta.hasEnchant(ench)) {
            int cur = meta.getEnchantLevel(ench);
            meta.addEnchant(ench, mergeLevelAnvil(cur, fromOther, ench), true);
        } else {
            meta.addEnchant(ench, fromOther, true);
        }
    }

    private int mergeLevelAnvil(int a, int b, Enchantment ench) {
        if (a == b) {
            return Math.min(a + 1, ench.getMaxLevel());
        }
        return Math.max(a, b);
    }

    private int estimateRepairCost(ItemStack first, ItemStack second, ItemStack result) {
        int levels = 0;
        ItemMeta rm = result.getItemMeta();
        if (rm != null) {
            if (rm instanceof EnchantmentStorageMeta eb) {
                for (int lv : eb.getStoredEnchants().values()) levels += lv;
            } else {
                for (int lv : rm.getEnchants().values()) levels += lv;
            }
        }
        int base = 2 + levels * 2;
        return Math.min(39, Math.max(1, base));
    }
}
