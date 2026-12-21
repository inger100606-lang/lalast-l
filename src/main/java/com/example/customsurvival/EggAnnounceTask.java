package com.example.customsurvival;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** 5분마다 드래곤 알을 가진 플레이어의 좌표를 전체 채팅으로 알립니다. */
public final class EggAnnounceTask implements Runnable {

    @Override
    public void run() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.getInventory().contains(Material.DRAGON_EGG)) continue;
            Location loc = player.getLocation();
            String dimension = switch (loc.getWorld().getEnvironment()) {
                case NORMAL -> "오버월드";
                case NETHER -> "네더";
                case THE_END -> "디 엔드";
                default -> "알 수 없는 월드";
            };
            Bukkit.broadcast(Component.text(
                    "[드래곤 알] " + player.getName() + " 님의 위치 - " + dimension
                            + " (" + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + ")",
                    NamedTextColor.LIGHT_PURPLE));
        }
    }
}
