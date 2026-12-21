package com.example.customsurvival;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * /월드에딧 <블록> 또는 /월드에딧 삭제
 * 나무도끼를 받고, 내 청크 안의 두 블록을 우클릭하면 그 사이를 채우거나(삭제) 합니다. 도끼는 사용 후 사라집니다.
 */
public final class WorldEditFeature implements CommandExecutor, TabCompleter, Listener {
    private static final int MAX_VOLUME = 500_000; // 한 번에 채울 수 있는 최대 블록 수
    private static final int BATCH = 20_000;       // 한 틱에 처리하는 블록 수

    private record Entry(Chunk chunk, byte[] data) {}

    private static final class Session {
        final Material material;
        Block first;

        Session(Material material) {
            this.material = material;
        }
    }

    private final JavaPlugin plugin;
    private final ChunkManager manager;
    private final NoDropStore store;
    private final NamespacedKey wandKey;
    private final Map<UUID, Session> sessions = new HashMap<>();

    public WorldEditFeature(JavaPlugin plugin, ChunkManager manager, NoDropStore store) {
        this.plugin = plugin;
        this.manager = manager;
        this.store = store;
        this.wandKey = new NamespacedKey(plugin, "wand");
    }

    // ---------------------------------------------------------------- command

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("플레이어만 사용할 수 있습니다.");
            return true;
        }
        if (args.length == 0) {
            player.sendMessage(Component.text("사용법: /월드에딧 <블록이름>  또는  /월드에딧 삭제", NamedTextColor.YELLOW));
            return true;
        }

        ChunkData here = manager.get(player.getLocation());
        if (here == null || !here.isOwner(player)) {
            player.sendMessage(Component.text("내가 소유한 청크 안에서만 사용할 수 있습니다.", NamedTextColor.RED));
            return true;
        }

        Material material;
        if (args[0].equals("삭제") || args[0].equalsIgnoreCase("delete")) {
            material = Material.AIR;
        } else {
            material = Material.matchMaterial(args[0]);
            if (material == null || !material.isBlock() || material.isAir()) {
                player.sendMessage(Component.text("'" + args[0] + "' 은(는) 사용할 수 없는 블록입니다. (예: stone, oak_planks)",
                        NamedTextColor.RED));
                return true;
            }
        }

        removeWands(player);
        if (!player.getInventory().addItem(createWand(player, material)).isEmpty()) {
            player.sendMessage(Component.text("인벤토리에 빈 칸이 없습니다.", NamedTextColor.RED));
            return true;
        }
        sessions.put(player.getUniqueId(), new Session(material));
        player.sendMessage(Component.text("나무도끼로 내 청크 안의 두 블록을 차례로 우클릭하세요.", NamedTextColor.GREEN));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length != 1) return out;
        String prefix = args[0].toLowerCase();
        if ("삭제".startsWith(args[0])) out.add("삭제");
        for (Material m : Material.values()) {
            if (m.isLegacy() || !m.isBlock() || m.isAir()) continue;
            String name = m.name().toLowerCase();
            if (name.startsWith(prefix)) out.add(name);
            if (out.size() >= 50) break;
        }
        return out;
    }

    // ---------------------------------------------------------------- wand

    private ItemStack createWand(Player player, Material material) {
        ItemStack wand = new ItemStack(Material.WOODEN_AXE);
        ItemMeta meta = wand.getItemMeta();
        meta.displayName(Component.text("월드에딧 도끼", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false));
        String mode = material == Material.AIR ? "삭제" : material.name().toLowerCase() + " 채우기";
        List<Component> lore = List.of(
                Component.text("모드: " + mode, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("블록 두 곳을 우클릭하세요.", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        meta.getPersistentDataContainer().set(wandKey, PersistentDataType.STRING, player.getUniqueId().toString());
        wand.setItemMeta(meta);
        return wand;
    }

    private String wandOwner(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(wandKey, PersistentDataType.STRING);
    }

    private void removeWands(Player player) {
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            if (wandOwner(contents[i]) != null) {
                player.getInventory().setItem(i, null);
            }
        }
    }

    private boolean ownsChunkOf(Player player, Block block) {
        ChunkData data = manager.get(block);
        return data != null && data.isOwner(player);
    }

    // ---------------------------------------------------------------- clicks

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND || e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        String owner = wandOwner(e.getItem());
        if (owner == null) return;

        e.setCancelled(true); // 도끼로 나무 껍질 벗기기 등 방지
        Player player = e.getPlayer();
        Session session = sessions.get(player.getUniqueId());
        if (session == null || !owner.equals(player.getUniqueId().toString())) {
            removeWands(player);
            player.sendMessage(Component.text("사용할 수 없는 도끼입니다. 다시 /월드에딧 을 입력하세요.", NamedTextColor.RED));
            return;
        }

        Block clicked = e.getClickedBlock();
        if (clicked == null) return;
        if (!ownsChunkOf(player, clicked)) {
            player.sendMessage(Component.text("내가 소유한 청크의 블록만 선택할 수 있습니다.", NamedTextColor.RED));
            return;
        }

        if (session.first == null) {
            session.first = clicked;
            player.sendMessage(Component.text("첫 번째 지점 선택: " + clicked.getX() + ", " + clicked.getY() + ", " + clicked.getZ()
                    + "  - 두 번째 지점을 우클릭하세요.", NamedTextColor.AQUA));
        } else {
            startFill(player, session, session.first, clicked);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        sessions.remove(e.getPlayer().getUniqueId());
    }

    private void startFill(Player player, Session session, Block a, Block b) {
        World world = a.getWorld();
        if (!world.equals(b.getWorld())) {
            session.first = null;
            player.sendMessage(Component.text("두 지점이 서로 다른 월드입니다. 다시 선택하세요.", NamedTextColor.RED));
            return;
        }
        int minX = Math.min(a.getX(), b.getX()), maxX = Math.max(a.getX(), b.getX());
        int minY = Math.min(a.getY(), b.getY()), maxY = Math.max(a.getY(), b.getY());
        int minZ = Math.min(a.getZ(), b.getZ()), maxZ = Math.max(a.getZ(), b.getZ());

        long volume = (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
        if (volume > MAX_VOLUME) {
            session.first = null;
            player.sendMessage(Component.text("영역이 너무 큽니다. (최대 " + MAX_VOLUME + "블록, 선택: " + volume + "블록) 첫 지점부터 다시 선택하세요.",
                    NamedTextColor.RED));
            return;
        }

        for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
            for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                ChunkData data = manager.get(world.getName(), cx, cz);
                if (data == null || !data.isOwner(player)) {
                    session.first = null;
                    player.sendMessage(Component.text("선택한 영역에 내가 소유하지 않은 청크가 포함되어 있습니다. 첫 지점부터 다시 선택하세요.",
                            NamedTextColor.RED));
                    return;
                }
            }
        }

        sessions.remove(player.getUniqueId());
        removeWands(player);
        player.sendMessage(Component.text(
                (session.material == Material.AIR ? "삭제" : "채우기") + " 시작 (" + volume + "블록)...", NamedTextColor.GREEN));
        new FillTask(player.getUniqueId(), world, session.material, minX, minY, minZ, maxX, maxY, maxZ)
                .runTaskTimer(plugin, 0L, 1L);
    }

    // ---------------------------------------------------------------- fill

    private final class FillTask extends BukkitRunnable {
        private final UUID playerId;
        private final World world;
        private final Material material;
        private final int minX, minZ, maxX, maxY, maxZ;
        private int x, y, z;

        FillTask(UUID playerId, World world, Material material,
                 int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
            this.playerId = playerId;
            this.world = world;
            this.material = material;
            this.minX = minX;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxY = maxY;
            this.maxZ = maxZ;
            this.x = minX;
            this.y = minY;
            this.z = minZ;
        }

        @Override
        public void run() {
            Map<Long, Entry> cache = new HashMap<>();
            boolean mark = material != Material.AIR;
            int count = 0;

            while (count < BATCH && y <= maxY) {
                Block block = world.getBlockAt(x, y, z);
                block.setType(material, false);

                long chunkKey = (((long) (x >> 4)) << 32) ^ ((z >> 4) & 0xffffffffL);
                Entry entry = cache.get(chunkKey);
                if (entry == null) {
                    Chunk chunk = block.getChunk();
                    entry = new Entry(chunk, store.read(chunk));
                    cache.put(chunkKey, entry);
                }
                store.set(entry.data(), world, x, y, z, mark);

                count++;
                x++;
                if (x > maxX) {
                    x = minX;
                    z++;
                    if (z > maxZ) {
                        z = minZ;
                        y++;
                    }
                }
            }

            for (Entry entry : cache.values()) {
                store.write(entry.chunk(), entry.data());
            }

            if (y > maxY) {
                cancel();
                Player player = Bukkit.getPlayer(playerId);
                if (player != null) {
                    player.sendMessage(Component.text("완료되었습니다!", NamedTextColor.GREEN));
                }
            }
        }
    }
}
