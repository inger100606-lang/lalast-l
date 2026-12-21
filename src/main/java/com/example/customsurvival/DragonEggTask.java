package com.example.customsurvival;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** 인벤토리에 드래곤 알이 있는 플레이어에게만 성급함 I, 신속 I을 계속 부여합니다. */
public final class DragonEggTask implements Runnable {

    @Override
    public void run() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getInventory().contains(Material.DRAGON_EGG)) {
                // 1초마다 3초짜리를 갱신 → 알을 버리면 곧바로 사라짐
                player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 60, 0, true, false, true));
                player.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 60, 0, true, false, true));
            }
        }
    }
}
