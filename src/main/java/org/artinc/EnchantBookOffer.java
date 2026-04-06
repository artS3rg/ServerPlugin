package org.artinc;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;

public class EnchantBookOffer {

    public final String id;
    public final Enchantment enchantment;
    public final int level;
    public final int price;

    public EnchantBookOffer(String id, Enchantment enchantment, int level, int price) {
        this.id = id;
        this.enchantment = enchantment;
        this.level = level;
        this.price = price;
    }

    public ItemStack createBook() {
        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
        EnchantmentStorageMeta meta = (EnchantmentStorageMeta) book.getItemMeta();
        if (meta != null) {
            meta.addStoredEnchant(enchantment, level, true);
            meta.setDisplayName("§d§lЗачарованная книга");
            book.setItemMeta(meta);
        }
        return book;
    }
}
