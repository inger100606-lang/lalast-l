package com.example.customsurvival;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 심은 작물이 심은 시점부터 정확히 GROW_MILLIS(5분) 뒤에 다 자라도록 단계를 시간에 맞춰 올려줍니다.
 * 기준은 실제 시간이라 서버가 꺼져 있던 시간도 포함됩니다. (청크가 로드되어 있을 때만 갱신)
 */
public final class CropGrowthManager implements Listener {
    private static final long GROW_MILLIS = 5L * 60L * 1000L;

    private static final Set<Material> CROPS = Set.of(
            Material.WHEAT, Material.CARROTS, Material.POTATOES, Material.BEETROOTS,
            Material.NETHER_WART, Material.COCOA, Material.SWEET_BERRY_BUSH,
            Material.TORCHFLOWER_CROP, Material.MELON_STEM, Material.PUMPKIN_STEM);

    private static final class Entry {
        final String world;
        final int x, y, z;
        final long start;

        Entry(String world, int x, int y, int z, long start) {
            this.world = world;
            this.x = x;
            this.y = y;
            this.z = z;
            this.start = start;
        }
    }

    private final JavaPlugin plugin;
    private final File file;
    private final Map<String, Entry> entries = new HashMap<>();
    private BukkitTask growTask;
    private BukkitTask saveTask;

    public CropGrowthManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "crops.yml");
    }

    private static String key(String world, int x, int y, int z) {
        return world + ";" + x + ";" + y + ";" + z;
    }

    private void track(Block block, long start) {
        String k = key(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
        entries.putIfAbsent(k, new Entry(block.getWorld().getName(), block.getX(), block.getY(), block.getZ(), start));
    }

    // ---------------------------------------------------------------- lifecycle

    public void start() {
        load();
        growTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
        saveTask = Bukkit.getScheduler().runTaskTimer(plugin, this::save, 6000L, 6000L);
    }

    public void stop() {
        if (growTask != null) growTask.cancel();
        if (saveTask != null) saveTask.cancel();
        save();
    }

    private void load() {
        if (!file.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        for (String line : cfg.getStringList("crops")) {
            String[] p = line.split(";");
            if (p.length != 5) continue;
            try {
                Entry en = new Entry(p[0], Integer.parseInt(p[1]), Integer.parseInt(p[2]),
                        Integer.parseInt(p[3]), Long.parseLong(p[4]));
                entries.put(key(en.world, en.x, en.y, en.z), en);
            } catch (NumberFormatException ignored) {
            }
        }
    }

    private void save() {
        List<String> lines = new ArrayList<>();
        for (Entry en : entries.values()) {
            lines.add(en.world + ";" + en.x + ";" + en.y + ";" + en.z + ";" + en.start);
        }
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.set("crops", lines);
        try {
            plugin.getDataFolder().mkdirs();
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("crops.yml 저장 실패: " + e.getMessage());
        }
    }

    // ---------------------------------------------------------------- growth

    private void tick() {
        long now = System.currentTimeMillis();
        Iterator<Entry> it = entries.values().iterator();
        while (it.hasNext()) {
            Entry en = it.next();
            World world = Bukkit.getWorld(en.world);
            if (world == null || !world.isChunkLoaded(en.x >> 4, en.z >> 4)) continue;

            Block block = world.getBlockAt(en.x, en.y, en.z);
            if (block.getType() == Material.SUGAR_CANE) {
                if (growCane(block, now - en.start)) {
                    it.remove();
                }
                continue;
            }
            BlockData data = block.getBlockData();
            if (!CROPS.contains(block.getType()) || !(data instanceof Ageable)) {
                it.remove(); // 수확되었거나 사라진 작물
                continue;
            }

            Ageable age = (Ageable) data;
            int max = age.getMaximumAge();
            long elapsed = now - en.start;
            int target = elapsed >= GROW_MILLIS ? max : (int) (elapsed * max / GROW_MILLIS);
            if (target > age.getAge()) {
                age.setAge(target);
                block.setBlockData(age, false);
            }
            if (target >= max) {
                it.remove(); // 다 자랐으니 추적 종료
            }
        }
    }

    /** 사탕수수: 5분에 걸쳐 1칸 -> 3칸까지 자란다. 다 자랐거나 위가 막혔으면 true. */
    private boolean growCane(Block base, long elapsed) {
        int target = elapsed >= GROW_MILLIS ? 3 : 1 + (int) (elapsed * 2 / GROW_MILLIS);
        for (int k = 1; k < target; k++) {
            Block b = base.getRelative(0, k, 0);
            if (b.getType() == Material.SUGAR_CANE) continue;
            if (b.getType() == Material.AIR) {
                b.setType(Material.SUGAR_CANE, false);
                continue;
            }
            return true; // 위가 막혀 있음
        }
        return target >= 3;
    }

    private static Block caneBase(Block block) {
        Block base = block;
        while (base.getRelative(0, -1, 0).getType() == Material.SUGAR_CANE) {
            base = base.getRelative(0, -1, 0);
        }
        return base;
    }

    // ---------------------------------------------------------------- events

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        Block block = e.getBlockPlaced();
        if (CROPS.contains(block.getType())) {
            track(block, System.currentTimeMillis());
        } else if (block.getType() == Material.SUGAR_CANE
                && block.getRelative(0, -1, 0).getType() != Material.SUGAR_CANE) {
            track(block, System.currentTimeMillis());
        }
    }

    /** 이미 심겨 있던(또는 자연 생성된) 작물은 바닐라 성장이 한 번 일어날 때 현재 단계에 맞춰 추적을 시작한다. */
    @EventHandler(ignoreCancelled = true)
    public void onGrow(BlockGrowEvent e) {
        Block block = e.getBlock();
        if (e.getNewState().getType() == Material.SUGAR_CANE) {
            Block base = caneBase(block);
            int height = block.getY() - base.getY(); // 새로 자라기 전의 높이
            if (base.getType() == Material.SUGAR_CANE && height >= 1 && height < 3) {
                track(base, System.currentTimeMillis() - (long) ((height - 1) / 2.0 * GROW_MILLIS));
            }
            return;
        }
        if (!CROPS.contains(block.getType())) return;
        if (e.getNewState().getType() != block.getType()) return;
        BlockData data = e.getNewState().getBlockData();
        if (!(data instanceof Ageable)) return;
        Ageable age = (Ageable) data;
        if (age.getMaximumAge() <= 0 || age.getAge() >= age.getMaximumAge()) return;
        long start = System.currentTimeMillis()
                - (long) ((double) age.getAge() / age.getMaximumAge() * GROW_MILLIS);
        track(block, start);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Block b = e.getBlock();
        entries.remove(key(b.getWorld().getName(), b.getX(), b.getY(), b.getZ()));
        if (b.getType() == Material.SUGAR_CANE) {
            Block base = caneBase(b);
            int remaining = b.getY() - base.getY(); // 부서지고 남는 높이
            if (remaining >= 1 && remaining < 3) {
                track(base, System.currentTimeMillis() - (long) ((remaining - 1) / 2.0 * GROW_MILLIS));
            }
        }
    }
}
