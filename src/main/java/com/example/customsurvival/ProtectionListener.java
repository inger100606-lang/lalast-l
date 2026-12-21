package com.example.customsurvival;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;

/** 구매된 청크 안에서 소유자(와 허용된 행동)를 제외한 상호작용을 막습니다. 이동은 막지 않습니다. */
public final class ProtectionListener implements Listener {
    private static final String BYPASS = "customsurvival.bypass";

    private final ChunkManager manager;

    public ProtectionListener(ChunkManager manager) {
        this.manager = manager;
    }

    private boolean denied(Player player, Location loc, Flag flag) {
        ChunkData data = manager.get(loc);
        if (data == null || data.isOwner(player) || data.allows(flag) || player.hasPermission(BYPASS)) {
            return false;
        }
        player.sendActionBar(Component.text("다른 플레이어가 소유한 청크입니다.", NamedTextColor.RED));
        return true;
    }

    private boolean denied(Player player, Block block, Flag flag) {
        return denied(player, block.getLocation(), flag);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        if (denied(e.getPlayer(), e.getBlock(), Flag.BREAK)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        if (denied(e.getPlayer(), e.getBlockPlaced(), Flag.PLACE)) e.setCancelled(true);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        Block block = e.getClickedBlock();
        if (block == null) return;
        if (e.getAction() == Action.PHYSICAL) {
            // 농작물 밟기, 압력판 등
            if (denied(e.getPlayer(), block, Flag.USE_BLOCK)) e.setCancelled(true);
        } else if (e.getAction() == Action.RIGHT_CLICK_BLOCK) {
            // 블록 사용만 막고, 블록 설치는 BlockPlaceEvent(PLACE 설정)에서 따로 판단
            if (denied(e.getPlayer(), block, Flag.USE_BLOCK)) {
                e.setUseInteractedBlock(Event.Result.DENY);
            }
        }
    }

    @EventHandler
    public void onInteractEntity(PlayerInteractEntityEvent e) {
        if (denied(e.getPlayer(), e.getRightClicked().getLocation(), Flag.USE_ENTITY)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onArmorStand(PlayerArmorStandManipulateEvent e) {
        if (denied(e.getPlayer(), e.getRightClicked().getLocation(), Flag.USE_ENTITY)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent e) {
        Entity target = e.getEntity();

        Player attacker = null;
        if (e.getDamager() instanceof Player direct) {
            attacker = direct;
        } else if (e.getDamager() instanceof Projectile projectile
                && projectile.getShooter() instanceof Player shooter) {
            attacker = shooter;
        }
        if (attacker == null) return;

        if (target instanceof Player victim) {
            // PvP는 소유자가 없는 청크에서만 가능 (맞는 사람 또는 때리는 사람이 소유된 청크 안이면 차단)
            if (victim.equals(attacker)) return;
            if (manager.get(victim.getLocation()) != null || manager.get(attacker.getLocation()) != null) {
                attacker.sendActionBar(Component.text("소유된 청크에서는 PvP를 할 수 없습니다.", NamedTextColor.RED));
                e.setCancelled(true);
            }
            return;
        }

        if (denied(attacker, target.getLocation(), Flag.ATTACK)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onHangingBreak(HangingBreakByEntityEvent e) {
        Player remover = null;
        if (e.getRemover() instanceof Player direct) {
            remover = direct;
        } else if (e.getRemover() instanceof Projectile projectile
                && projectile.getShooter() instanceof Player shooter) {
            remover = shooter;
        }
        if (remover == null) return;
        if (denied(remover, e.getEntity().getLocation(), Flag.BREAK)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onHangingPlace(HangingPlaceEvent e) {
        Player player = e.getPlayer();
        if (player == null) return;
        if (denied(player, e.getEntity().getLocation(), Flag.PLACE)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent e) {
        if (denied(e.getPlayer(), e.getBlock(), Flag.PLACE)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent e) {
        if (denied(e.getPlayer(), e.getBlock(), Flag.BREAK)) e.setCancelled(true);
    }
}
