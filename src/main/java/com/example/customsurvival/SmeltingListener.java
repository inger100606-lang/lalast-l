package com.example.customsurvival;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 곡괭이 전용 인챈트 "재련" (아이템 설명에 "재련" 이 표시됨).
 * - 책장이 하나도 없는 마법부여대에서 곡괭이를 부여할 때 CHANCE 확률로 붙는다. (섬세한 손길과는 함께 붙지 않음)
 * - 철/금 원석은 원석 대신 주괴, 고대 잔해는 네더라이트 파편 대신 네더라이트 주괴가 나온다.
 */
public final class SmeltingListener implements Listener, CommandExecutor {
    /** 책장 0개 마법부여대에서 곡괭이를 부여할 때 재련이 붙을 확률 (0.0 ~ 1.0) */
    private static final double CHANCE = 0.5;

    private static final Set<Material> ORES = Set.of(
            Material.IRON_ORE, Material.DEEPSLATE_IRON_ORE,
            Material.GOLD_ORE, Material.DEEPSLATE_GOLD_ORE,
            Material.ANCIENT_DEBRIS);

    private static final Map<Material, Material> RESULT = Map.of(
            Material.RAW_IRON, Material.IRON_INGOT,
            Material.RAW_GOLD, Material.GOLD_INGOT,
            Material.ANCIENT_DEBRIS, Material.NETHERITE_INGOT);

    private final JavaPlugin plugin;
    private final NamespacedKey key;

    public SmeltingListener(JavaPlugin plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "smelting");
    }

    private boolean hasMark(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    private void mark(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
        lore.add(Component.text("재련", NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        item.setItemMeta(meta);
    }

    private static int countBookshelves(Block table) {
        int count = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) != 2 && Math.abs(dz) != 2) continue;
                for (int dy = 0; dy <= 1; dy++) {
                    if (table.getRelative(dx, dy, dz).getType() == Material.BOOKSHELF) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    @EventHandler
    public void onEnchant(EnchantItemEvent e) {
        if (!Tag.ITEMS_PICKAXES.isTagged(e.getItem().getType())) return;
        if (countBookshelves(e.getEnchantBlock()) != 0) return;
        // 섬세한 손길과는 같이 붙지 않는다
        if (e.getItem().containsEnchantment(Enchantment.SILK_TOUCH)
                || e.getEnchantsToAdd().containsKey(Enchantment.SILK_TOUCH)) return;
        if (ThreadLocalRandom.current().nextDouble() >= CHANCE) return;

        // 부여가 끝난 다음 틱에 마법부여대 슬롯의 곡괭이에 재련을 붙인다.
        Bukkit.getScheduler().runTask(plugin, () -> {
            ItemStack item = e.getInventory().getItem(0);
            if (item != null && Tag.ITEMS_PICKAXES.isTagged(item.getType()) && !hasMark(item)) {
                mark(item);
                e.getInventory().setItem(0, item);
            }
        });
    }

    /** 재련 + 섬세한 손길 조합은 모루에서도 막는다. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onAnvil(PrepareAnvilEvent e) {
        ItemStack result = e.getResult();
        if (result == null) return;
        if (hasMark(result) && result.containsEnchantment(Enchantment.SILK_TOUCH)) {
            e.setResult(null);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(BlockDropItemEvent e) {
        ItemStack tool = e.getPlayer().getInventory().getItemInMainHand();
        if (!hasMark(tool)) return;
        if (!ORES.contains(e.getBlockState().getType())) return;

        for (Item drop : e.getItems()) {
            ItemStack stack = drop.getItemStack();
            Material out = RESULT.get(stack.getType());
            if (out != null) {
                drop.setItemStack(new ItemStack(out, stack.getAmount()));
            }
        }
    }

    /** 관리자 테스트용: /재련부여 (들고 있는 곡괭이에 부여) */
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("플레이어만 사용할 수 있습니다.");
            return true;
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (!Tag.ITEMS_PICKAXES.isTagged(hand.getType())) {
            player.sendMessage(Component.text("곡괭이를 손에 들고 사용하세요.", NamedTextColor.RED));
            return true;
        }
        if (hasMark(hand)) {
            player.sendMessage(Component.text("이미 재련이 부여되어 있습니다.", NamedTextColor.RED));
            return true;
        }
        if (hand.containsEnchantment(Enchantment.SILK_TOUCH)) {
            player.sendMessage(Component.text("섬세한 손길이 있는 곡괭이에는 재련을 부여할 수 없습니다.", NamedTextColor.RED));
            return true;
        }
        mark(hand);
        player.getInventory().setItemInMainHand(hand);
        player.sendMessage(Component.text("재련을 부여했습니다.", NamedTextColor.GRAY));
        return true;
    }
}
