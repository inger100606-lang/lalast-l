package com.example.customsurvival;

import org.bukkit.entity.Player;

import java.util.EnumSet;
import java.util.UUID;

public final class ChunkData {
    private final String world;
    private final int x;
    private final int z;
    private final UUID owner;
    private final EnumSet<Flag> allowed;

    public ChunkData(String world, int x, int z, UUID owner, EnumSet<Flag> allowed) {
        this.world = world;
        this.x = x;
        this.z = z;
        this.owner = owner;
        this.allowed = allowed;
    }

    public String world() { return world; }
    public int x() { return x; }
    public int z() { return z; }
    public UUID owner() { return owner; }
    public EnumSet<Flag> allowed() { return allowed; }

    public boolean isOwner(Player player) {
        return owner.equals(player.getUniqueId());
    }

    public boolean allows(Flag flag) {
        return allowed.contains(flag);
    }

    public void toggle(Flag flag) {
        if (!allowed.remove(flag)) {
            allowed.add(flag);
        }
    }

    public String key() {
        return key(world, x, z);
    }

    public static String key(String world, int x, int z) {
        return world + ";" + x + ";" + z;
    }
}
