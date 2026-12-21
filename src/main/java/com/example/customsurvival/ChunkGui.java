package com.example.customsurvival;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

/** /청크관리 메뉴. 위 줄은 행동 아이콘, 아래 줄은 허용/금지 표시 (둘 다 클릭하면 전환). */
public final class ChunkGui implements InventoryHolder {
    private static final int ICON_START = 10;
    private static final int PANE_START = 19;

    private final ChunkManager manager;
    private final ChunkData data;
    private final Inventory inventory;

    public ChunkGui(ChunkManager manager, ChunkData data) {
        this.manager = manager;
        this.data = data;
        this.inventory = Bukkit.createInventory(this, 27,
                Component.text("청크 관리 (" + data.x() + ", " + data.z() + ")"));
        refresh();
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void refresh() {
        inventory.clear();
        Flag[] flags = Flag.values();
        for (int i = 0; i < flags.length; i++) {
            boolean on = data.allows(flags[i]);
            inventory.setItem(ICON_START + i, icon(flags[i], on));
            inventory.setItem(PANE_START + i, pane(on));
        }
        inventory.setItem(4, item(Material.PAPER,
                name("다른 플레이어에게 허용할 행동", NamedTextColor.YELLOW),
                List.of(name("클릭해서 허용/금지를 전환하세요.", NamedTextColor.GRAY))));
        for (int i = 0; i < inventory.getSize(); i++) {
            if (inventory.getItem(i) == null) {
                inventory.setItem(i, item(Material.BLACK_STAINED_GLASS_PANE, Component.text(" "), null));
            }
        }
    }

    public void click(Player player, int slot) {
        int index;
        if (slot >= ICON_START && slot < ICON_START + Flag.values().length) {
            index = slot - ICON_START;
        } else if (slot >= PANE_START && slot < PANE_START + Flag.values().length) {
            index = slot - PANE_START;
        } else {
            return;
        }
        data.toggle(Flag.values()[index]);
        manager.save();
        refresh();
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f);
    }

    private static ItemStack icon(Flag flag, boolean on) {
        return item(flag.icon(),
                name(flag.label(), NamedTextColor.WHITE),
                List.of(status(on), name("클릭하여 전환", NamedTextColor.GRAY)));
    }

    private static ItemStack pane(boolean on) {
        return item(on ? Material.LIME_STAINED_GLASS_PANE : Material.RED_STAINED_GLASS_PANE,
                status(on), List.of(name("클릭하여 전환", NamedTextColor.GRAY)));
    }

    private static Component status(boolean on) {
        return on ? name("허용", NamedTextColor.GREEN) : name("금지", NamedTextColor.RED);
    }

    private static Component name(String text, NamedTextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }

    private static ItemStack item(Material material, Component display, List<Component> lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(display);
        if (lore != null) {
            meta.lore(lore);
        }
        stack.setItemMeta(meta);
        return stack;
    }
}
