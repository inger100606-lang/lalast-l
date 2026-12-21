package com.example.customsurvival;

import org.bukkit.Chunk;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** /월드에딧으로 채운 블록 위치를 청크별 비트맵으로 기록합니다 (청크 데이터에 함께 저장되어 재시작해도 유지). */
public final class NoDropStore {
    private final NamespacedKey key;

    public NoDropStore(JavaPlugin plugin) {
        this.key = new NamespacedKey(plugin, "nodrop");
    }

    private static int size(World world) {
        return (world.getMaxHeight() - world.getMinHeight()) << 5; // 높이 * 256비트 / 8
    }

    private static int index(World world, int x, int y, int z) {
        return ((y - world.getMinHeight()) << 8) | ((z & 15) << 4) | (x & 15);
    }

    public boolean hasData(Chunk chunk) {
        return chunk.getPersistentDataContainer().has(key, PersistentDataType.BYTE_ARRAY);
    }

    /** 항상 올바른 크기의 배열을 돌려줍니다 (데이터가 없으면 빈 배열). */
    public byte[] read(Chunk chunk) {
        byte[] data = chunk.getPersistentDataContainer().get(key, PersistentDataType.BYTE_ARRAY);
        int size = size(chunk.getWorld());
        if (data == null || data.length != size) {
            return new byte[size];
        }
        return data;
    }

    public void write(Chunk chunk, byte[] data) {
        PersistentDataContainer pdc = chunk.getPersistentDataContainer();
        for (byte b : data) {
            if (b != 0) {
                pdc.set(key, PersistentDataType.BYTE_ARRAY, data);
                return;
            }
        }
        pdc.remove(key);
    }

    public boolean get(byte[] data, World world, int x, int y, int z) {
        int i = index(world, x, y, z);
        return (data[i >> 3] & (1 << (i & 7))) != 0;
    }

    public void set(byte[] data, World world, int x, int y, int z, boolean value) {
        int i = index(world, x, y, z);
        if (value) {
            data[i >> 3] |= (1 << (i & 7));
        } else {
            data[i >> 3] &= ~(1 << (i & 7));
        }
    }
}
