package com.example.customsurvival;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 청크 구매권 제작 체인.
 *  관 산호(다이아/에메랄드/TNT) + 거품 산호(금/네더라이트/위더 해골) + 사방 산호(엔드 크리스탈/드래곤 머리/겉날개)
 *  → 한 줄로 조합 → 죽은 불 산호 블록(= 청크 구매권).
 * 중간 재료와 최종 아이템에는 표식이 있어서 자연 생성된 죽은 산호 블록으로는 대체할 수 없다.
 */
public final class ChunkRecipes implements Listener {
    private final JavaPlugin plugin;
    private final NamespacedKey itemKey;
    private final List<NamespacedKey> recipeKeys = new ArrayList<>();

    public ChunkRecipes(JavaPlugin plugin) {
        this.plugin = plugin;
        this.itemKey = new NamespacedKey(plugin, "chunk_item");
    }

    private ItemStack create(Material material, String type, String loreText) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, type);
        List<Component> lore = List.of(Component.text(loreText, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private void add(String name, ItemStack result, String[] shape, Map<Character, RecipeChoice> ingredients) {
        NamespacedKey key = new NamespacedKey(plugin, name);
        Bukkit.removeRecipe(key);
        ShapedRecipe recipe = new ShapedRecipe(key, result);
        recipe.shape(shape);
        for (Map.Entry<Character, RecipeChoice> entry : ingredients.entrySet()) {
            recipe.setIngredient(entry.getKey(), entry.getValue());
        }
        Bukkit.addRecipe(recipe);
        recipeKeys.add(key);
    }

    private static RecipeChoice mat(Material material) {
        return new RecipeChoice.MaterialChoice(material);
    }

    public void register() {
        ItemStack tube = create(Material.DEAD_TUBE_CORAL_BLOCK, "tube", "청크 구매 재료");
        ItemStack bubble = create(Material.DEAD_BUBBLE_CORAL_BLOCK, "bubble", "청크 구매 재료");
        ItemStack horn = create(Material.DEAD_HORN_CORAL_BLOCK, "horn", "청크 구매 재료");
        ItemStack fire = create(Material.DEAD_FIRE_CORAL_BLOCK, "fire", "청크 구매권 (/청크구매 시 1개 소모)");

        String[] ring = {"ABA", "CAC", "ABA"};

        add("coral_tube", tube, ring, Map.of(
                'A', mat(Material.DIAMOND_BLOCK),
                'B', mat(Material.EMERALD_BLOCK),
                'C', mat(Material.TNT)));

        add("coral_bubble", bubble, ring, Map.of(
                'A', mat(Material.GOLD_BLOCK),
                'B', mat(Material.NETHERITE_INGOT),
                'C', mat(Material.WITHER_SKELETON_SKULL)));

        add("coral_horn", horn, ring, Map.of(
                'A', mat(Material.END_CRYSTAL),
                'B', mat(Material.DRAGON_HEAD),
                'C', mat(Material.ELYTRA)));

        add("coral_fire", fire, new String[]{"ABC"}, Map.of(
                'A', new RecipeChoice.ExactChoice(tube),
                'B', new RecipeChoice.ExactChoice(bubble),
                'C', new RecipeChoice.ExactChoice(horn)));

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.discoverRecipes(recipeKeys);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        e.getPlayer().discoverRecipes(recipeKeys);
    }

    private boolean isTicket(ItemStack item) {
        if (item == null || item.getType() != Material.DEAD_FIRE_CORAL_BLOCK || !item.hasItemMeta()) return false;
        String type = item.getItemMeta().getPersistentDataContainer().get(itemKey, PersistentDataType.STRING);
        return "fire".equals(type);
    }

    /** 인벤토리에서 청크 구매권 1개를 소모한다. 없으면 false. */
    public boolean takeTicket(Player player) {
        PlayerInventory inv = player.getInventory();
        ItemStack[] contents = inv.getStorageContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            if (isTicket(item)) {
                if (item.getAmount() <= 1) {
                    inv.setItem(i, null);
                } else {
                    item.setAmount(item.getAmount() - 1);
                    inv.setItem(i, item);
                }
                return true;
            }
        }
        return false;
    }
}
