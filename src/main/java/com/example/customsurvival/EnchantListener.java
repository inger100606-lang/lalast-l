package com.example.customsurvival;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.view.AnvilView;

import java.util.List;

/**
 * 바닐라 최대 레벨(보호 4 / 날카로움 5)까지는 바닐라 그대로,
 * 그 이상은 "같은 레벨 + 같은 레벨" 모루 합성으로 한 단계씩 올려 보호 7 / 날카로움 10까지.
 */
public final class EnchantListener implements Listener {

    private record Rule(Enchantment enchantment, int vanillaMax, int cap) {}

    private static final List<Rule> RULES = List.of(
            new Rule(Enchantment.PROTECTION, 4, 7),
            new Rule(Enchantment.SHARPNESS, 5, 10),
            new Rule(Enchantment.EFFICIENCY, 5, 10));

    @EventHandler
    public void onPrepareAnvil(PrepareAnvilEvent e) {
        AnvilInventory inv = e.getInventory();
        ItemStack first = inv.getFirstItem();
        ItemStack second = inv.getSecondItem();
        if (first == null || second == null) return;

        ItemStack result = e.getResult();
        // 바닐라가 "변화 없음"으로 결과를 비워 둔 경우, 같은 종류 아이템/책끼리일 때만 직접 만든다.
        boolean canBuildFromFirst = second.getType() == first.getType()
                || second.getType() == Material.ENCHANTED_BOOK;

        ItemStack base = null;
        int cost = 0;

        for (Rule rule : RULES) {
            int a = level(first, rule.enchantment());
            int b = level(second, rule.enchantment());
            if (a == 0 || a != b) continue;
            if (a < rule.vanillaMax() || a >= rule.cap()) continue;

            if (base == null) {
                if (result != null) {
                    base = result.clone();
                } else if (canBuildFromFirst) {
                    base = first.clone();
                } else {
                    return;
                }
            }
            int newLevel = a + 1;
            setLevel(base, rule.enchantment(), newLevel);
            cost = Math.max(cost, 15 + newLevel * 2);
        }

        if (base == null) return;

        e.setResult(base);
        AnvilView view = e.getView();
        view.setRepairCost(Math.min(39, Math.max(view.getRepairCost(), cost)));
    }

    private static int level(ItemStack item, Enchantment enchantment) {
        if (item == null || !item.hasItemMeta()) return 0;
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof EnchantmentStorageMeta storage) {
            return storage.getStoredEnchantLevel(enchantment);
        }
        return meta.getEnchantLevel(enchantment);
    }

    private static void setLevel(ItemStack item, Enchantment enchantment, int level) {
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof EnchantmentStorageMeta storage) {
            storage.addStoredEnchant(enchantment, level, true);
        } else {
            meta.addEnchant(enchantment, level, true);
        }
        item.setItemMeta(meta);
    }
}
