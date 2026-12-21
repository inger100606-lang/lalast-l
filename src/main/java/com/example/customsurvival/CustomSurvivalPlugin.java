package com.example.customsurvival;

import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class CustomSurvivalPlugin extends JavaPlugin {
    private ChunkManager chunkManager;
    private LevelTagListener levelTag;
    private CropGrowthManager crops;

    @Override
    public void onEnable() {
        chunkManager = new ChunkManager(this);
        chunkManager.load();

        ChunkRecipes recipes = new ChunkRecipes(this);
        recipes.register();
        ExtraRecipes extraRecipes = new ExtraRecipes(this);
        extraRecipes.register();

        NoDropStore noDropStore = new NoDropStore(this);
        WorldEditFeature worldEdit = new WorldEditFeature(this, chunkManager, noDropStore);
        SmeltingListener smelting = new SmeltingListener(this);
        levelTag = new LevelTagListener(this);

        ChunkCommands commands = new ChunkCommands(chunkManager, recipes);
        getCommand("chunkbuy").setExecutor(commands);
        getCommand("chunkmanage").setExecutor(commands);
        getCommand("chunkedit").setExecutor(worldEdit);
        getCommand("chunkedit").setTabCompleter(worldEdit);
        getCommand("smeltgive").setExecutor(smelting);
        getCommand("mychunks").setExecutor(new MyChunksCommand(this, chunkManager));

        PluginManager pm = getServer().getPluginManager();
        pm.registerEvents(new ProtectionListener(chunkManager), this);
        pm.registerEvents(new GuiListener(), this);
        pm.registerEvents(new EnchantListener(), this);
        pm.registerEvents(new XpListener(), this);
        pm.registerEvents(new BowListener(), this);
        pm.registerEvents(worldEdit, this);
        pm.registerEvents(new NoDropListener(noDropStore), this);
        pm.registerEvents(smelting, this);
        pm.registerEvents(levelTag, this);
        pm.registerEvents(recipes, this);
        pm.registerEvents(new DragonEggListener(), this);
        pm.registerEvents(new ProtectionScaleListener(), this);

        pm.registerEvents(extraRecipes, this);
        crops = new CropGrowthManager(this);
        pm.registerEvents(crops, this);
        crops.start();

        levelTag.start();

        getServer().getScheduler().runTaskTimer(this, new DragonEggTask(), 20L, 20L);
        getServer().getScheduler().runTaskTimer(this, new EggAnnounceTask(), 6000L, 6000L); // 5분
    }

    @Override
    public void onDisable() {
        if (levelTag != null) {
            levelTag.stop();
        }
        if (crops != null) {
            crops.stop();
        }
        if (chunkManager != null) {
            chunkManager.save();
        }
    }
}
