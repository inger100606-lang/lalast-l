package com.example.customsurvival;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

/** 드래곤 알을 좌클릭하면 순간이동하지 않고 바로 인벤토리로 들어옵니다. */
public final class DragonEggListener implements Listener {

    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(PlayerInteractEvent e) {
        if (e.getAction() != Action.LEFT_CLICK_BLOCK || e.getHand() != EquipmentSlot.HAND) return;
        Block block = e.getClickedBlock();
        if (block == null || block.getType() != Material.DRAGON_EGG) return;

        e.setCancelled(true); // 알이 순간이동하는 것을 막는다
        Player player = e.getPlayer();

        // 청크 보호 등 다른 규칙을 지키도록 블록 파괴 이벤트를 직접 발생시킨다
        BlockBreakEvent breakEvent = new BlockBreakEvent(block, player);
        Bukkit.getPluginManager().callEvent(breakEvent);
        if (breakEvent.isCancelled()) return;

        block.setType(Material.AIR);
        Map<Integer, ItemStack> leftover = player.getInventory().addItem(new ItemStack(Material.DRAGON_EGG));
        for (ItemStack rest : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), rest);
        }
    }
}
