package com.example.customsurvival;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.List;
import java.util.UUID;

/** /내청크: 소유한 청크 목록(좌표)을 보여주고, 근처의 내 청크 바깥 경계를 10초간 파티클로 표시합니다. */
public final class MyChunksCommand implements CommandExecutor {
    private static final int MAX_LINES = 20;
    private static final int SHOW_RADIUS = 4;     // 내 위치 기준 청크 반경
    private static final int SHOW_REPEATS = 20;   // 10틱 * 20 = 10초

    private final JavaPlugin plugin;
    private final ChunkManager manager;

    public MyChunksCommand(JavaPlugin plugin, ChunkManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("플레이어만 사용할 수 있습니다.");
            return true;
        }

        List<ChunkData> owned = manager.ownedBy(player.getUniqueId());
        if (owned.isEmpty()) {
            player.sendMessage(Component.text("소유한 청크가 없습니다. /청크구매 로 구매할 수 있어요.", NamedTextColor.RED));
            return true;
        }

        player.sendMessage(Component.text("내 청크 " + owned.size() + "개", NamedTextColor.GREEN));
        int shown = 0;
        for (ChunkData d : owned) {
            if (shown++ >= MAX_LINES) {
                player.sendMessage(Component.text("... 외 " + (owned.size() - MAX_LINES) + "개", NamedTextColor.GRAY));
                break;
            }
            int minX = d.x() << 4, minZ = d.z() << 4;
            player.sendMessage(Component.text(
                    "- " + d.world() + " 청크(" + d.x() + ", " + d.z() + ")  중심 X " + (minX + 8) + ", Z " + (minZ + 8)
                            + "  (X " + minX + "~" + (minX + 15) + ", Z " + minZ + "~" + (minZ + 15) + ")",
                    NamedTextColor.WHITE));
        }
        player.sendMessage(Component.text("근처에 있는 내 청크의 경계를 10초간 표시합니다.", NamedTextColor.GRAY));

        UUID id = player.getUniqueId();
        new BukkitRunnable() {
            int runs = 0;

            @Override
            public void run() {
                Player p = plugin.getServer().getPlayer(id);
                if (p == null || !p.isOnline() || runs++ >= SHOW_REPEATS) {
                    cancel();
                    return;
                }
                drawBorders(p);
            }
        }.runTaskTimer(plugin, 0L, 10L);
        return true;
    }

    private void drawBorders(Player player) {
        World world = player.getWorld();
        String worldName = world.getName();
        Location loc = player.getLocation();
        int pcx = loc.getBlockX() >> 4;
        int pcz = loc.getBlockZ() >> 4;
        double y1 = loc.getY() + 0.5;
        double y2 = loc.getY() + 2.0;

        for (int dx = -SHOW_RADIUS; dx <= SHOW_RADIUS; dx++) {
            for (int dz = -SHOW_RADIUS; dz <= SHOW_RADIUS; dz++) {
                int cx = pcx + dx;
                int cz = pcz + dz;
                ChunkData d = manager.get(worldName, cx, cz);
                if (d == null || !d.isOwner(player)) continue;

                double x0 = cx << 4, x1 = x0 + 16;
                double z0 = cz << 4, z1 = z0 + 16;

                if (!ownedByPlayer(player, worldName, cx, cz - 1)) line(player, x0, z0, x1, z0, y1, y2);
                if (!ownedByPlayer(player, worldName, cx, cz + 1)) line(player, x0, z1, x1, z1, y1, y2);
                if (!ownedByPlayer(player, worldName, cx - 1, cz)) line(player, x0, z0, x0, z1, y1, y2);
                if (!ownedByPlayer(player, worldName, cx + 1, cz)) line(player, x1, z0, x1, z1, y1, y2);
            }
        }
    }

    private boolean ownedByPlayer(Player player, String world, int cx, int cz) {
        ChunkData d = manager.get(world, cx, cz);
        return d != null && d.isOwner(player);
    }

    /** (ax,az)에서 (bx,bz)까지 1블록 간격으로 두 줄 높이에 파티클을 그린다 (본인에게만 보임). */
    private void line(Player player, double ax, double az, double bx, double bz, double y1, double y2) {
        for (int i = 0; i < 16; i++) {
            double x = ax + (bx - ax) * (i + 0.5) / 16.0;
            double z = az + (bz - az) * (i + 0.5) / 16.0;
            player.spawnParticle(Particle.HAPPY_VILLAGER, x, y1, z, 1, 0, 0, 0, 0);
            player.spawnParticle(Particle.HAPPY_VILLAGER, x, y2, z, 1, 0, 0, 0, 0);
        }
    }
}
