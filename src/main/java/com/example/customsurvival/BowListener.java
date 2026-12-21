package com.example.customsurvival;

import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/** 활/쇠뇌 화살이 엔티티에 맞으면 쏜 사람에게만 "띵" 소리를 들려줍니다. */
public final class BowListener implements Listener {

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onArrowHit(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof AbstractArrow arrow) || arrow instanceof Trident) return;
        if (!(arrow.getShooter() instanceof Player shooter)) return;
        if (!(e.getEntity() instanceof LivingEntity)) return;
        // 플레이어를 맞힌 경우엔 바닐라가 이미 같은 소리를 쏜 사람에게 재생하므로 중복 방지
        if (e.getEntity() instanceof Player) return;

        shooter.playSound(shooter.getLocation(), Sound.ENTITY_ARROW_HIT_PLAYER, SoundCategory.PLAYERS, 1.0f, 1.0f);
    }
}
