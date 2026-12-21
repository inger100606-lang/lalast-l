package com.example.customsurvival;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class ChunkCommands implements CommandExecutor {
    private final ChunkManager manager;
    private final ChunkRecipes recipes;

    public ChunkCommands(ChunkManager manager, ChunkRecipes recipes) {
        this.manager = manager;
        this.recipes = recipes;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("플레이어만 사용할 수 있습니다.");
            return true;
        }
        if (command.getName().equalsIgnoreCase("chunkbuy")) {
            buy(player);
        } else {
            manage(player);
        }
        return true;
    }

    private void buy(Player player) {
        if (player.getWorld().getEnvironment() != World.Environment.NORMAL) {
            player.sendMessage(Component.text("네더와 엔더에서는 청크를 구매할 수 없습니다. 오버월드에서만 가능해요.", NamedTextColor.RED));
            return;
        }
        Location loc = player.getLocation();
        ChunkData existing = manager.get(loc);
        if (existing != null) {
            player.sendMessage(Component.text(
                    existing.isOwner(player) ? "이미 당신이 소유한 청크입니다." : "이미 다른 플레이어가 소유한 청크입니다.",
                    NamedTextColor.RED));
            return;
        }
        if (!recipes.takeTicket(player)) {
            player.sendMessage(Component.text("청크 구매권(죽은 불 산호 블록)이 필요합니다.", NamedTextColor.RED));
            return;
        }
        ChunkData data = manager.claim(loc, player.getUniqueId());
        player.sendMessage(Component.text(
                "청크(" + data.x() + ", " + data.z() + ")를 구매했습니다! /청크관리 로 설정을 변경할 수 있어요.",
                NamedTextColor.GREEN));
    }

    private void manage(Player player) {
        ChunkData data = manager.get(player.getLocation());
        if (data == null) {
            player.sendMessage(Component.text("이 청크는 소유자가 없습니다. 청크 구매권으로 /청크구매 를 해보세요.", NamedTextColor.RED));
            return;
        }
        if (!data.isOwner(player)) {
            player.sendMessage(Component.text("당신이 소유한 청크가 아닙니다.", NamedTextColor.RED));
            return;
        }
        player.openInventory(new ChunkGui(manager, data).getInventory());
    }
}
