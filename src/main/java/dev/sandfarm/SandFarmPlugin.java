package dev.sandfarm;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.Set;

public final class SandFarmPlugin extends JavaPlugin {
  public NamespacedKey K_SHOVEL, K_HOE, K_SPEED, K_MULT, K_MOWER, K_YIELD, K_LUCK, K_SCYTHE;
  public NamespacedKey K_SANDMONEY, K_FARMMONEY, K_HOLO, K_SPEEDMOD;

  public Data data;
  public Items items;
  public Menus menus;
  public Converter converter;
  public Hologram hologram;

  // wheat blocks that are still growing back
  public final Set<String> growing = new HashSet<>();

  @Override
  public void onEnable() {
    saveDefaultConfig();

    K_SHOVEL = new NamespacedKey(this, "shovel");
    K_HOE = new NamespacedKey(this, "hoe");
    K_SPEED = new NamespacedKey(this, "speed");
    K_MULT = new NamespacedKey(this, "multiplier");
    K_MOWER = new NamespacedKey(this, "lawnmower");
    K_YIELD = new NamespacedKey(this, "yield");
    K_LUCK = new NamespacedKey(this, "luck");
    K_SCYTHE = new NamespacedKey(this, "scythe");
    K_SANDMONEY = new NamespacedKey(this, "sandmoney");
    K_FARMMONEY = new NamespacedKey(this, "farmmoney");
    K_HOLO = new NamespacedKey(this, "hologram");
    K_SPEEDMOD = new NamespacedKey(this, "shovel_speed");

    data = new Data(getDataFolder());
    items = new Items(this);
    menus = new Menus(this);
    converter = new Converter(this);
    hologram = new Hologram(this);

    Bukkit.getPluginManager().registerEvents(menus, this);
    Bukkit.getPluginManager().registerEvents(new BreakListener(this), this);

    Commands commands = new Commands(this);
    String[] names = {"sandsim", "farmsim", "simworld", "setsand", "sand", "freeshovel",
        "joe", "createwarp", "delwarp", "warps", "upgradeitem"};
    for (String n : names) {
      PluginCommand c = getCommand(n);
      if (c != null) {
        c.setExecutor(commands);
        c.setTabCompleter(commands);
      }
    }

    hologram.start();
    // save counters every 5 minutes
    Bukkit.getScheduler().runTaskTimer(this, () -> data.save(), 6000L, 6000L);
  }

  @Override
  public void onDisable() {
    if (data != null) data.save();
  }

  public World simWorld() {
    String n = data.simWorld();
    return n == null ? null : Bukkit.getWorld(n);
  }

  public boolean isSimWorld(World w) {
    String n = data.simWorld();
    return n != null && n.equals(w.getName());
  }

  public String blockKey(Block b) {
    return b.getWorld().getUID() + ":" + b.getX() + "," + b.getY() + "," + b.getZ();
  }

  // player balances live on the player, so they survive restarts
  public double getSandMoney(Player p) {
    Double v = p.getPersistentDataContainer().get(K_SANDMONEY, PersistentDataType.DOUBLE);
    return v == null ? 0 : v;
  }

  public void setSandMoney(Player p, double v) {
    p.getPersistentDataContainer().set(K_SANDMONEY, PersistentDataType.DOUBLE, v);
  }

  public double getFarmMoney(Player p) {
    Double v = p.getPersistentDataContainer().get(K_FARMMONEY, PersistentDataType.DOUBLE);
    return v == null ? 0 : v;
  }

  public void setFarmMoney(Player p, double v) {
    p.getPersistentDataContainer().set(K_FARMMONEY, PersistentDataType.DOUBLE, v);
  }
}
