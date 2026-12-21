package com.example.customsurvival;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 캐릭터 머리 위에 "Lv.N" 글자가 떠서 따라다닙니다. (이름표 옆이 아님) */
public final class LevelTagListener implements Listener {
    /** 발 위치 기준 글자 높이. 이름표와 겹치면 숫자를 키우세요. */
    private static final double HEIGHT = 2.65;

    private static final class Tag {
        final TextDisplay display;
        int level = -1;
        boolean shown = true;
        World world;
        double x, y, z;

        Tag(TextDisplay display) {
            this.display = display;
        }
    }

    private final JavaPlugin plugin;
    private final Map<UUID, Tag> tags = new HashMap<>();
    private BukkitTask task;

    public LevelTagListener(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        // 이전 버전에서 만든 이름표 옆 레벨 팀이 남아 있으면 정리
        Scoreboard board = Bukkit.getScoreboardManager().getMainScoreboard();
        for (Team team : new ArrayList<>(board.getTeams())) {
            if (team.getName().matches("lv[0-9a-f]{14}")) {
                team.unregister();
            }
        }
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        for (Tag tag : tags.values()) {
            tag.display.remove();
        }
        tags.clear();
    }

    private Tag create(Player player) {
        Location loc = player.getLocation();
        Location spawn = new Location(loc.getWorld(), loc.getX(), loc.getY() + HEIGHT, loc.getZ());
        TextDisplay display = loc.getWorld().spawn(spawn, TextDisplay.class, d -> {
            d.setBillboard(Display.Billboard.CENTER);
            d.setPersistent(false);
            d.setShadowed(true);
            d.setDefaultBackground(false);
            d.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            d.setTeleportDuration(2);
            d.text(Component.empty());
        });
        Tag tag = new Tag(display);
        tag.world = loc.getWorld();
        tag.x = spawn.getX();
        tag.y = spawn.getY();
        tag.z = spawn.getZ();
        return tag;
    }

    private void tick() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            Tag tag = tags.get(player.getUniqueId());
            if (tag == null || !tag.display.isValid()) {
                if (tag != null) {
                    tag.display.remove();
                }
                tag = create(player);
                tags.put(player.getUniqueId(), tag);
            }

            boolean visible = player.getGameMode() != GameMode.SPECTATOR
                    && !player.isDead()
                    && !player.hasPotionEffect(PotionEffectType.INVISIBILITY);
            int level = player.getLevel();
            if (tag.level != level || tag.shown != visible) {
                tag.level = level;
                tag.shown = visible;
                tag.display.text(visible
                        ? Component.text("Lv." + level, NamedTextColor.GREEN)
                        : Component.empty());
            }

            Location loc = player.getLocation();
            double ty = loc.getY() + HEIGHT;
            if (!loc.getWorld().equals(tag.world) || tag.x != loc.getX() || tag.y != ty || tag.z != loc.getZ()) {
                tag.display.teleport(new Location(loc.getWorld(), loc.getX(), ty, loc.getZ()));
                tag.world = loc.getWorld();
                tag.x = loc.getX();
                tag.y = ty;
                tag.z = loc.getZ();
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Tag tag = tags.remove(e.getPlayer().getUniqueId());
        if (tag != null) {
            tag.display.remove();
        }
    }
}
