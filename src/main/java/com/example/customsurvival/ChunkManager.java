package com.example.customsurvival;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ChunkManager {
    private final JavaPlugin plugin;
    private final File file;
    private final Map<String, ChunkData> chunks = new HashMap<>();

    public ChunkManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "chunks.yml");
    }

    public ChunkData get(Location loc) {
        if (loc == null || loc.getWorld() == null) return null;
        return chunks.get(ChunkData.key(loc.getWorld().getName(), loc.getBlockX() >> 4, loc.getBlockZ() >> 4));
    }

    public ChunkData get(String world, int chunkX, int chunkZ) {
        return chunks.get(ChunkData.key(world, chunkX, chunkZ));
    }

    public ChunkData get(Block block) {
        return chunks.get(ChunkData.key(block.getWorld().getName(), block.getX() >> 4, block.getZ() >> 4));
    }

    public java.util.List<ChunkData> ownedBy(UUID owner) {
        java.util.List<ChunkData> list = new java.util.ArrayList<>();
        for (ChunkData d : chunks.values()) {
            if (d.owner().equals(owner)) list.add(d);
        }
        return list;
    }

    public ChunkData claim(Location loc, UUID owner) {
        ChunkData data = new ChunkData(
                loc.getWorld().getName(), loc.getBlockX() >> 4, loc.getBlockZ() >> 4,
                owner, EnumSet.noneOf(Flag.class));
        chunks.put(data.key(), data);
        save();
        return data;
    }

    public void load() {
        if (!file.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = cfg.getConfigurationSection("chunks");
        if (section == null) return;
        for (String k : section.getKeys(false)) {
            ConfigurationSection c = section.getConfigurationSection(k);
            if (c == null) continue;
            String world = c.getString("world");
            String ownerStr = c.getString("owner");
            if (world == null || ownerStr == null) continue;
            EnumSet<Flag> allowed = EnumSet.noneOf(Flag.class);
            for (String name : c.getStringList("allowed")) {
                try {
                    allowed.add(Flag.valueOf(name));
                } catch (IllegalArgumentException ignored) {
                }
            }
            ChunkData data = new ChunkData(world, c.getInt("x"), c.getInt("z"),
                    UUID.fromString(ownerStr), allowed);
            chunks.put(data.key(), data);
        }
        plugin.getLogger().info("청크 " + chunks.size() + "개를 불러왔습니다.");
    }

    public void save() {
        YamlConfiguration cfg = new YamlConfiguration();
        int i = 0;
        for (ChunkData d : chunks.values()) {
            String p = "chunks." + i++;
            cfg.set(p + ".world", d.world());
            cfg.set(p + ".x", d.x());
            cfg.set(p + ".z", d.z());
            cfg.set(p + ".owner", d.owner().toString());
            cfg.set(p + ".allowed", d.allowed().stream().map(Enum::name).toList());
        }
        try {
            plugin.getDataFolder().mkdirs();
            cfg.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("chunks.yml 저장 실패: " + e.getMessage());
        }
    }
}
