package com.example.customsurvival;

import org.bukkit.Chunk;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;

/** /월드에딧으로 채워진 블록은 플레이어가 캐도 아이템과 경험치가 나오지 않습니다. */
public final class NoDropListener implements Listener {
    private final NoDropStore store;

    public NoDropListener(NoDropStore store) {
        this.store = store;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        if (clearIfMarked(e.getBlock())) {
            e.setDropItems(false);
            e.setExpToDrop(0);
        }
    }

    /** 플레이어가 새로 설치한 블록은 일반 블록이므로 표시를 지운다. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        clearIfMarked(e.getBlockPlaced());
    }

    private boolean clearIfMarked(Block block) {
        Chunk chunk = block.getChunk();
        if (!store.hasData(chunk)) return false;
        byte[] data = store.read(chunk);
        if (!store.get(data, block.getWorld(), block.getX(), block.getY(), block.getZ())) return false;
        store.set(data, block.getWorld(), block.getX(), block.getY(), block.getZ(), false);
        store.write(chunk, data);
        return true;
    }
}
