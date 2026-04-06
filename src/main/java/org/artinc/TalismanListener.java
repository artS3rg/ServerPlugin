package org.artinc;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class TalismanListener implements Listener {

    private final AchievementStatisticsPlugin plugin;
    private final Map<UUID, Long> vampireLastHeal = new ConcurrentHashMap<>();
    private final Map<UUID, Long> shadowStealthOffUntil = new ConcurrentHashMap<>();
    private final Map<UUID, Long> sacrificeLastDamage = new ConcurrentHashMap<>();

    public TalismanListener(AchievementStatisticsPlugin plugin) {
        this.plugin = plugin;
        startTalismanTickTask();
    }

    private TalismanType getOffhandTalisman(Player player) {
        ItemStack off = player.getInventory().getItemInOffHand();
        return TalismanType.fromItem(off, plugin);
    }

    /** Игрок-атакующий: удар рукой/оружием или снарядом (лук, трезубец и т.д.). */
    private Player getAttackingPlayer(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player p) {
            return p;
        }
        if (event.getDamager() instanceof Projectile proj && proj.getShooter() instanceof Player p) {
            return p;
        }
        return null;
    }

    /**
     * Смертельный ли урон с учётом золотых сердец (поглощение). Старая проверка health - damage
     * давала ложное «смертельное» при наличии absorption — талисман-тотем сгорал от малого урона.
     */
    private boolean wouldDieFromDamage(Player player, EntityDamageEvent event) {
        double dmg = event.getFinalDamage();
        if (dmg <= 0) {
            return false;
        }
        double pool = player.getHealth() + player.getAbsorptionAmount();
        return pool - dmg <= 1e-6;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        // Талисманы в инвентаре при смерти не удаляем — они выпадают как обычные предметы.
        // Талисман в руке (оффхенд) срабатывает как тотем и обрабатывается в onEntityDamage.
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        Player attacker = getAttackingPlayer(event);
        if (attacker == null) return;
        TalismanType t = getOffhandTalisman(attacker);
        if (t == null) return;

        double damage = event.getDamage();
        switch (t) {
            case WARRIOR:
                event.setDamage(damage * 1.20);
                break;
            case MINER:
                event.setDamage(damage * 0.75);
                break;
            case BUILDER:
                event.setDamage(damage * 0.60);
                break;
            case SACRIFICE:
                event.setDamage(damage * 1.40);
                break;
            case SHADOW:
                setShadowStealthOff(attacker, 5);
                break;
            case VAMPIRE: {
                long now = System.currentTimeMillis();
                if (now - vampireLastHeal.getOrDefault(attacker.getUniqueId(), 0L) >= 2000) {
                    if (new Random().nextInt(100) < 10) {
                        double health = Math.min(attacker.getHealth() + 2.0, attacker.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue());
                        attacker.setHealth(health);
                        vampireLastHeal.put(attacker.getUniqueId(), now);
                    }
                }
                break;
            }
            default:
                break;
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        Player player = (Player) event.getEntity();
        TalismanType t = getOffhandTalisman(player);
        if (t == null) return;

        double damage = event.getDamage();

        switch (t) {
            case WARRIOR:
                event.setDamage(damage * 1.15);
                break;
            case DEFENDER:
                event.setDamage(damage * 0.80);
                break;
            case SPEEDSTER:
                event.setDamage(damage * 1.15);
                break;
            case ACROBAT:
                if (event.getCause() == EntityDamageEvent.DamageCause.FALL) {
                    event.setCancelled(true);
                }
                break;
            case SHADOW:
                event.setDamage(damage * 1.30); // броня ослаблена на 30%
                break;
            case SACRIFICE: {
                if (player.getHealth() - damage <= 0) {
                    ItemStack totem = findTotemOfUndying(player);
                    if (totem != null) {
                        event.setCancelled(true);
                        player.setHealth(1.0);
                        player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 900, 1));
                        player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 100, 1));
                        totem.setAmount(totem.getAmount() - 1);
                        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 0.8f);
                    }
                }
                break;
            }
            default:
                break;
        }
    }

    /**
     * Тотем-эффект оффхенда — после всех модификаторов урона (HIGHEST), иначе ложная смерть
     * из-за брони/поглощения и сгорание талисмана от малого урона.
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityDamageOffhandTotem(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        TalismanType t = getOffhandTalisman(player);
        if (t == null || t == TalismanType.SACRIFICE) return;
        if (!wouldDieFromDamage(player, event)) return;

        event.setCancelled(true);
        player.setHealth(1.0);
        player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 900, 1));
        player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 100, 1));
        ItemStack off = player.getInventory().getItemInOffHand();
        off.setAmount(off.getAmount() - 1);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 0.8f);
    }

    private ItemStack findTotemOfUndying(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == Material.TOTEM_OF_UNDYING && TalismanType.fromItem(item, plugin) == null) {
                return item;
            }
        }
        return null;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        TalismanType t = getOffhandTalisman(player);
        if (t != TalismanType.MINER) return;
        if (new Random().nextInt(100) >= 10) return;
        // 10% шанс двойной руды — дублируем дропы (с учётом инструмента в основной руке)
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (tool == null) {
            tool = new ItemStack(Material.AIR);
        }
        org.bukkit.block.Block block = event.getBlock();
        Collection<ItemStack> drops = block.getDrops(tool);
        if (drops == null || drops.isEmpty()) return;
        org.bukkit.Location loc = block.getLocation().add(0.5, 0.5, 0.5);
        for (ItemStack drop : drops) {
            if (drop != null && drop.getType() != Material.AIR && drop.getAmount() > 0) {
                ItemStack extra = drop.clone();
                player.getWorld().dropItemNaturally(loc, extra);
            }
        }
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        TalismanType t = getOffhandTalisman(event.getPlayer());
        if (t != TalismanType.MAGE) return;
        // Уменьшаем восстановление голода на 50% — делаем через задачу после съедения
        new BukkitRunnable() {
            @Override
            public void run() {
                Player p = event.getPlayer();
                int food = p.getFoodLevel();
                float sat = p.getSaturation();
                p.setFoodLevel(Math.max(0, food - 3));
                p.setSaturation(Math.max(0, sat - 2));
            }
        }.runTaskLater(plugin, 1L);
    }

    private void startTalismanTickTask() {
        new BukkitRunnable() {
            int tick5 = 0;

            @Override
            public void run() {
                tick5++;
                for (Player player : Bukkit.getOnlinePlayers()) {
                    TalismanType t = getOffhandTalisman(player);
                    if (t == null) {
                        continue;
                    }
                    switch (t) {
                        case DEFENDER: {
                            player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 0, true, false));
                            AttributeInstance atk = player.getAttribute(Attribute.GENERIC_ATTACK_SPEED);
                            if (atk != null && atk.getBaseValue() > 3.5) atk.setBaseValue(3.6); // -10%
                            break;
                        }
                        case MINER: {
                            // Спешка II + атрибут скорости копания блоков +30%
                            player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 50, 1, true, false, false));
                            try {
                                Attribute blockBreak = Attribute.valueOf("BLOCK_BREAK_SPEED");
                                AttributeInstance inst = player.getAttribute(blockBreak);
                                if (inst != null) {
                                    double def = inst.getDefaultValue();
                                    inst.setBaseValue(def * 1.30);
                                }
                            } catch (IllegalArgumentException ignored) {}
                            break;
                        }
                        case SPEEDSTER: {
                            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 40, 0, true, false));
                            AttributeInstance atk = player.getAttribute(Attribute.GENERIC_ATTACK_SPEED);
                            if (atk != null && atk.getBaseValue() < 4.5) atk.setBaseValue(4.6); // +15%
                            break;
                        }
                        case SHADOW: {
                            if (System.currentTimeMillis() > shadowStealthOffUntil.getOrDefault(player.getUniqueId(), 0L)) {
                                player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 300, 0, true, false));
                                // Мобы замечают только с 3 блоков: сбрасываем цель у мобов, если игрок дальше 3 блоков
                                for (org.bukkit.entity.Entity entity : player.getWorld().getNearbyEntities(player.getLocation(), 48, 48, 48)) {
                                    if (entity instanceof Mob mob && mob.getTarget() == player
                                            && mob.getLocation().distance(player.getLocation()) > 3.0) {
                                        mob.setTarget(null);
                                    }
                                }
                            }
                            break;
                        }
                        case VAMPIRE: {
                            AttributeInstance maxHp = player.getAttribute(Attribute.GENERIC_MAX_HEALTH);
                            if (maxHp != null && maxHp.getBaseValue() == 20.0) {
                                maxHp.setBaseValue(16.0); // -2 сердца
                            }
                            if (player.getWorld().getEnvironment() == World.Environment.NORMAL
                                    && player.getLocation().getBlock().getLightFromSky() == 15
                                    && (player.getInventory().getHelmet() == null || player.getInventory().getHelmet().getType() == Material.AIR)) {
                                if (tick5 % 300 == 0) { // каждые 15 сек
                                    player.setFireTicks(Math.max(player.getFireTicks(), 20));
                                }
                            }
                            break;
                        }
                        case SACRIFICE:
                            if (tick5 % 100 == 0) {
                                long now = System.currentTimeMillis();
                                if (now - sacrificeLastDamage.getOrDefault(player.getUniqueId(), 0L) >= 5000) {
                                    player.setHealth(Math.max(0.5, player.getHealth() - 1.0));
                                    sacrificeLastDamage.put(player.getUniqueId(), now);
                                }
                            }
                            break;
                        case BUILDER: {
                            try {
                                Attribute reachAttr = Attribute.valueOf("BLOCK_INTERACTION_RANGE");
                                AttributeInstance reach = player.getAttribute(reachAttr);
                                if (reach != null && reach.getBaseValue() < 6.0) {
                                    reach.setBaseValue(6.0);
                                }
                            } catch (Exception ignored) {}
                            break;
                        }
                        case ACROBAT: {
                            AttributeInstance jump = player.getAttribute(Attribute.GENERIC_JUMP_STRENGTH);
                            if (jump != null && jump.getBaseValue() > 0.4) {
                                jump.setBaseValue(0.42 * 0.8);
                            }
                            // Контроль падения: Shift — быстрее, в воздухе без Shift — медленнее (Slow Falling)
                            if (!player.isOnGround() && player.getVelocity().getY() < -0.1) {
                                if (player.isSneaking()) {
                                    player.setVelocity(player.getVelocity().add(new org.bukkit.util.Vector(0, -0.04, 0)));
                                } else {
                                    player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 25, 0, true, false));
                                }
                            }
                            break;
                        }
                        default:
                            break;
                    }
                }
                // Сброс VAMPIRE max health когда не держит
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (getOffhandTalisman(player) != TalismanType.VAMPIRE) {
                        AttributeInstance maxHp = player.getAttribute(Attribute.GENERIC_MAX_HEALTH);
                        if (maxHp != null && maxHp.getBaseValue() == 16.0) {
                            maxHp.setBaseValue(20.0);
                        }
                    }
                }
                // Сброс BUILDER reach
                try {
                    Attribute reachAttr = Attribute.valueOf("BLOCK_INTERACTION_RANGE");
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        if (getOffhandTalisman(player) != TalismanType.BUILDER) {
                            AttributeInstance reach = player.getAttribute(reachAttr);
                            if (reach != null && reach.getBaseValue() == 6.0) {
                                reach.setBaseValue(4.5);
                            }
                        }
                    }
                } catch (Exception ignored) {}
                // Сброс ACROBAT jump
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (getOffhandTalisman(player) != TalismanType.ACROBAT) {
                        AttributeInstance jump = player.getAttribute(Attribute.GENERIC_JUMP_STRENGTH);
                        if (jump != null && Math.abs(jump.getBaseValue() - 0.336) < 0.01) {
                            jump.setBaseValue(0.42);
                        }
                    }
                }
                // Сброс скорости атаки (Defender/Speedster)
                for (Player player : Bukkit.getOnlinePlayers()) {
                    TalismanType t = getOffhandTalisman(player);
                    AttributeInstance atk = player.getAttribute(Attribute.GENERIC_ATTACK_SPEED);
                    if (atk == null) continue;
                    if (t != TalismanType.DEFENDER && atk.getBaseValue() == 3.6) atk.setBaseValue(4.0);
                    if (t != TalismanType.SPEEDSTER && atk.getBaseValue() == 4.6) atk.setBaseValue(4.0);
                }
                // Сброс скорости копания блоков (Шахтёр)
                try {
                    Attribute blockBreak = Attribute.valueOf("BLOCK_BREAK_SPEED");
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        if (getOffhandTalisman(player) != TalismanType.MINER) {
                            AttributeInstance inst = player.getAttribute(blockBreak);
                            if (inst != null) {
                                double def = inst.getDefaultValue();
                                if (Math.abs(inst.getBaseValue() - def * 1.30) < 0.001) {
                                    inst.setBaseValue(def);
                                }
                            }
                        }
                    }
                } catch (IllegalArgumentException ignored) {}
            }
        }.runTaskTimer(plugin, 20L, 1L);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPotionEffect(EntityPotionEffectEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        if (event.getAction() != EntityPotionEffectEvent.Action.ADDED) return;
        if (event.getNewEffect() == null) return;
        TalismanType t = getOffhandTalisman((Player) event.getEntity());
        if (t != TalismanType.MAGE) return;
        PotionEffectType type = event.getNewEffect().getType();
        if (!isPositivePotion(type)) return;
        int dur = event.getNewEffect().getDuration();
        int amp = event.getNewEffect().getAmplifier();
        new BukkitRunnable() {
            @Override
            public void run() {
                Player p = (Player) event.getEntity();
                p.removePotionEffect(type);
                p.addPotionEffect(new PotionEffect(type, (int)(dur * 1.5), amp, true, true));
            }
        }.runTaskLater(plugin, 1L);
    }

    private boolean isPositivePotion(PotionEffectType type) {
        return type == PotionEffectType.STRENGTH || type == PotionEffectType.SPEED || type == PotionEffectType.REGENERATION
                || type == PotionEffectType.FIRE_RESISTANCE || type == PotionEffectType.WATER_BREATHING || type == PotionEffectType.INVISIBILITY
                || type == PotionEffectType.NIGHT_VISION || type == PotionEffectType.HEALTH_BOOST || type == PotionEffectType.ABSORPTION
                || type == PotionEffectType.SATURATION || type == PotionEffectType.LUCK || type == PotionEffectType.SLOW_FALLING
                || type == PotionEffectType.CONDUIT_POWER || type == PotionEffectType.DOLPHINS_GRACE || type == PotionEffectType.HERO_OF_THE_VILLAGE
                || type == PotionEffectType.HASTE || type == PotionEffectType.JUMP_BOOST || type == PotionEffectType.RESISTANCE;
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (getOffhandTalisman(player) != TalismanType.SHADOW) return;
        Material m = event.getBlock().getType();
        if (m == Material.TORCH || m == Material.WALL_TORCH || m == Material.LANTERN || m == Material.SOUL_LANTERN
                || m == Material.GLOWSTONE || m == Material.SEA_LANTERN || m == Material.REDSTONE_LAMP) {
            setShadowStealthOff(player, 5);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityTarget(EntityTargetEvent event) {
        if (!(event.getTarget() instanceof Player)) return;
        Player player = (Player) event.getTarget();
        if (getOffhandTalisman(player) != TalismanType.SHADOW) return;
        if (System.currentTimeMillis() <= shadowStealthOffUntil.getOrDefault(player.getUniqueId(), 0L)) return;
        if (event.getEntity() instanceof LivingEntity living
                && living.getLocation().distance(player.getLocation()) > 3.0) {
            event.setCancelled(true);
        }
    }

    public void setShadowStealthOff(Player player, int seconds) {
        shadowStealthOffUntil.put(player.getUniqueId(), System.currentTimeMillis() + seconds * 1000L);
    }
}
