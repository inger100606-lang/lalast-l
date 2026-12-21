package com.example.customsurvival;

import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;

/**
 * 바닐라는 갑옷 4부위의 보호 레벨 합이 20(보호 5 풀세트)이면 피해 감소가 상한(80%)에 닿아 더 올라가지 않는다.
 * 보호 6~7이 계속 의미 있도록, 합이 20을 넘는 레벨마다 받는 피해를 추가로 줄인다.
 * (보호 6 풀세트: 추가 12% 감소, 보호 7 풀세트: 추가 24% 감소)
 */
public final class ProtectionScaleListener implements Listener {
    private static final int VANILLA_CAP = 20;
    private static final double PER_LEVEL = 0.03; // 초과 레벨 1당 추가 감소율
    private static final double MIN_MULTIPLIER = 0.2;

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player player)) return;
        EntityDamageEvent.DamageCause cause = e.getCause();
        if (cause == EntityDamageEvent.DamageCause.VOID
                || cause == EntityDamageEvent.DamageCause.SUICIDE
                || cause == EntityDamageEvent.DamageCause.STARVATION
                || cause == EntityDamageEvent.DamageCause.CUSTOM) return;

        int total = 0;
        for (ItemStack piece : player.getInventory().getArmorContents()) {
            if (piece != null) {
                total += piece.getEnchantmentLevel(Enchantment.PROTECTION);
            }
        }
        if (total <= VANILLA_CAP) return;

        double multiplier = Math.max(MIN_MULTIPLIER, 1.0 - PER_LEVEL * (total - VANILLA_CAP));
        e.setDamage(e.getDamage() * multiplier);
    }
}
