package com.example.customsurvival;

import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;

public final class XpListener implements Listener {
    /** 엔더드래곤이 처치될 때마다 항상 떨어뜨리는 경험치: 0레벨에서 60레벨이 되는 양 (= 8670). */
    private static final int DRAGON_XP = totalXpForLevel(60);

    @EventHandler
    public void onDragonDeath(EntityDeathEvent e) {
        if (e.getEntityType() == EntityType.ENDER_DRAGON) {
            // 첫 처치(12000)든, 부활 후 재처치(500)든 항상 같은 양
            e.setDroppedExp(DRAGON_XP);
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent e) {
        Player player = e.getEntity();
        int total = totalXpForLevel(player.getLevel())
                + Math.round(player.getExp() * xpToNextLevel(player.getLevel()));

        e.setKeepLevel(false);   // keepInventory가 켜져 있어도 경험치는 떨어지게
        e.setNewLevel(0);
        e.setNewExp(0);
        e.setDroppedExp(total);  // 가지고 있던 경험치 전부 드롭
    }

    /** 0레벨에서 해당 레벨까지 필요한 총 경험치. */
    static int totalXpForLevel(int level) {
        if (level <= 16) return level * level + 6 * level;
        if (level <= 31) return (int) (2.5 * level * level - 40.5 * level + 360);
        return (int) (4.5 * level * level - 162.5 * level + 2220);
    }

    /** 해당 레벨에서 다음 레벨로 가는 데 필요한 경험치. */
    static int xpToNextLevel(int level) {
        if (level <= 15) return 2 * level + 7;
        if (level <= 30) return 5 * level - 38;
        return 9 * level - 158;
    }
}
