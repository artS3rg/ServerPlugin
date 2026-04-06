package org.artinc;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public enum TalismanType {
    WARRIOR("warrior", "Талисман Воина", 2500,
            new String[]{"Наносимый урон +20% (ближний и дальний бой)"},
            new String[]{"Получаемый урон +15%"},
            "§7Чистая агрессия. Идеален для быстрого уничтожения врагов.",
            0xFF6600, 0xFF0000),
    DEFENDER("defender", "Талисман Защитника", 2200,
            new String[]{"Получаемый урон -20%"},
            new String[]{"Скорость передвижения -10%", "Скорость атаки -10%"},
            "§7Танкование. Крепче, но медленнее.",
            0x4488FF, 0x2266CC),
    SPEEDSTER("speedster", "Талисман Скорохода", 2300,
            new String[]{"Скорость передвижения +25%", "Скорость атаки +15%"},
            new String[]{"Получаемый урон +15%"},
            "§7Максимальная мобильность в бою и вне его.",
            0x00FF88, 0x00CC66),
    MINER("miner", "Талисман Шахтёра", 2000,
            new String[]{"Скорость добычи +30%", "10% шанс двойной руды"},
            new String[]{"Наносимый урон -25%"},
            "§7Незаменим при фарме ресурсов.",
            0xCCAA44, 0x996633),
    ACROBAT("acrobat", "Талисман Акробата", 2400,
            new String[]{"Нет урона от падения", "Плавание +50%", "Контроль падения (Shift — быстрее, Пробел — медленнее)"},
            new String[]{"Высота прыжка -20%", "Отбрасывание +30%"},
            "§7Для пещер, строительства в воздухе и плавания.",
            0x88DDFF, 0x44AAFF),
    MAGE("mage", "Талисман Мага", 2600,
            new String[]{"Длительность зелий +50%", "Эффективность чар +10%"},
            new String[]{"Обычная еда восстанавливает на 50% меньше голода"},
            "§7Идеален для зачарователей и зельеваров.",
            0xAA44FF, 0x6622CC),
    SHADOW("shadow", "Талисман Тени", 2800,
            new String[]{"Мобы замечают с 3 блоков", "Ночное зрение"},
            new String[]{"После атаки/факела скрытность пропадает на 5 сек", "Защита брони -30%"},
            "§7Скрытное проникновение, в открытом бою уязвимы.",
            0x333333, 0x666699),
    VAMPIRE("vampire", "Талисман Вампира", 2700,
            new String[]{"10% шанс исцеления на 2 HP при атаке (раз в 2 сек)"},
            new String[]{"На солнце без шлема — горение 1 сек каждые 15 сек", "Макс. здоровье -2 сердца"},
            "§7Самолечение в бою, уязвимость к солнцу.",
            0xCC0000, 0x660000),
    BUILDER("builder", "Талисман Строителя", 2100,
            new String[]{"Радиус взаимодействия +4 блока", "Быстрее ставить блоки"},
            new String[]{"Наносимый урон -40%"},
            "§7Строительство издалека, слаб в бою.",
            0x88AA88, 0x557755),
    SACRIFICE("sacrifice", "Талисман Жертвы", 3500,
            new String[]{"Урон +40%", "Скорость +25%"},
            new String[]{"-1 HP каждые 5 сек", "При 0 HP — тотем бессмертия или смерть"},
            "§7Экстремальный режим, постоянный риск.",
            0xFF2200, 0x880000);

    private final String id;
    private final String displayNamePlain;
    private final int price;
    private final String[] buffPoints;
    private final String[] debuffPoints;
    private final String descriptionLore;
    private final int gradientStart;
    private final int gradientEnd;

    TalismanType(String id, String displayNamePlain, int price,
                 String[] buffPoints, String[] debuffPoints, String descriptionLore,
                 int gradientStart, int gradientEnd) {
        this.id = id;
        this.displayNamePlain = displayNamePlain;
        this.price = price;
        this.buffPoints = buffPoints;
        this.debuffPoints = debuffPoints;
        this.descriptionLore = descriptionLore;
        this.gradientStart = gradientStart;
        this.gradientEnd = gradientEnd;
    }

    public String getId() { return id; }
    public String getDisplayName() { return gradient(displayNamePlain, gradientStart, gradientEnd); }
    public int getPrice() { return price; }

    /** Градиент текста (цвет от startHex к endHex). Формат 1.16+ §x§R§R§G§G§B§B. */
    private static String gradient(String text, int startHex, int endHex) {
        if (text == null || text.isEmpty()) return text;
        int len = text.length();
        StringBuilder sb = new StringBuilder();
        int r1 = (startHex >> 16) & 0xFF, g1 = (startHex >> 8) & 0xFF, b1 = startHex & 0xFF;
        int r2 = (endHex >> 16) & 0xFF, g2 = (endHex >> 8) & 0xFF, b2 = endHex & 0xFF;
        for (int i = 0; i < len; i++) {
            double t = len <= 1 ? 1 : (double) i / (len - 1);
            int r = (int) (r1 + t * (r2 - r1));
            int g = (int) (g1 + t * (g2 - g1));
            int b = (int) (b1 + t * (b2 - b1));
            sb.append("§x§").append(h(r>>4)).append("§").append(h(r&15))
              .append("§").append(h(g>>4)).append("§").append(h(g&15))
              .append("§").append(h(b>>4)).append("§").append(h(b&15));
            sb.append(text.charAt(i));
        }
        return sb.toString();
    }
    private static String h(int n) {
        return n <= 9 ? String.valueOf((char)('0' + n)) : String.valueOf((char)('a' + n - 10));
    }

    public ItemStack createItem(JavaPlugin plugin) {
        ItemStack item = new ItemStack(Material.TOTEM_OF_UNDYING, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        meta.setDisplayName(getDisplayName());
        List<String> lore = new ArrayList<>();
        lore.add("§8Талисман");
        lore.add("");
        lore.add("§a§lБаф:");
        for (String line : buffPoints) {
            lore.add("§a • §f" + line);
        }
        lore.add("");
        lore.add("§c§lДебаф:");
        for (String line : debuffPoints) {
            lore.add("§c • §f" + line);
        }
        lore.add("");
        lore.add(descriptionLore);
        lore.add("");
        lore.add("§7Держите в левой руке для эффекта.");
        meta.setLore(lore);
        meta.addEnchant(Enchantment.UNBREAKING, 1, true);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_UNBREAKABLE);
        NamespacedKey key = new NamespacedKey(plugin, "talisman_type");
        meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }

    public static TalismanType fromId(String id) {
        for (TalismanType t : values()) {
            if (t.id.equals(id)) return t;
        }
        return null;
    }

    public static TalismanType fromItem(ItemStack item, JavaPlugin plugin) {
        if (item == null || item.getType() != Material.TOTEM_OF_UNDYING) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;
        NamespacedKey key = new NamespacedKey(plugin, "talisman_type");
        String id = meta.getPersistentDataContainer().get(key, PersistentDataType.STRING);
        return id != null ? fromId(id) : null;
    }
}
