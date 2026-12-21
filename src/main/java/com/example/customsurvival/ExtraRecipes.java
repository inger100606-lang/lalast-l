package com.example.customsurvival;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.java.JavaPlugin;

/** 네더라이트 강화 형판: 다이아몬드 8개 테두리 + 가운데 네더라이트 파편 */
public final class ExtraRecipes implements Listener {
    private final JavaPlugin plugin;
    private final NamespacedKey key;

    public ExtraRecipes(JavaPlugin plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "netherite_template");
    }

    public void register() {
        Bukkit.removeRecipe(key);
        ShapedRecipe recipe = new ShapedRecipe(key, new ItemStack(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
        recipe.shape("AAA", "ABA", "AAA");
        recipe.setIngredient('A', Material.DIAMOND);
        recipe.setIngredient('B', Material.NETHERITE_SCRAP);
        Bukkit.addRecipe(recipe);
        Bukkit.getOnlinePlayers().forEach(p -> p.discoverRecipe(key));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        e.getPlayer().discoverRecipe(key);
    }
}
