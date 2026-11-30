package dev.sandfarm;

import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Data {
  private final File file;
  private final YamlConfiguration yml;
  public long sandMined;
  public long farmHarvested;

  public Data(File folder) {
    folder.mkdirs();
    file = new File(folder, "data.yml");
    yml = YamlConfiguration.loadConfiguration(file);
    sandMined = yml.getLong("sand-mined", 0);
    farmHarvested = yml.getLong("farm-harvested", 0);
  }

  public String simWorld() { return yml.getString("sim-world"); }
  public void simWorld(String name) { yml.set("sim-world", name); }

  public String mode() { return yml.getString("mode", "sand"); }
  public void mode(String mode) { yml.set("mode", mode); }

  public ItemStack sandItem() { return yml.getItemStack("sand-item"); }
  public void sandItem(ItemStack item) { yml.set("sand-item", item); }

  public ItemStack joeItem() { return yml.getItemStack("joe-item"); }
  public void joeItem(ItemStack item) { yml.set("joe-item", item); }

  public Location sandMine() { return yml.getLocation("sand-mine"); }
  public void sandMine(Location loc) { yml.set("sand-mine", loc); }

  public Location warp(String name) { return yml.getLocation("warps." + name); }
  public void warp(String name, Location loc) { yml.set("warps." + name, loc); }
  public boolean hasWarp(String name) { return yml.isSet("warps." + name); }
  public void delWarp(String name) { yml.set("warps." + name, null); }

  public List<String> warpNames() {
    ConfigurationSection s = yml.getConfigurationSection("warps");
    if (s == null) return new ArrayList<>();
    List<String> list = new ArrayList<>(s.getKeys(false));
    Collections.sort(list);
    return list;
  }

  public void save() {
    yml.set("sand-mined", sandMined);
    yml.set("farm-harvested", farmHarvested);
    try {
      yml.save(file);
    } catch (IOException ex) {
      ex.printStackTrace();
    }
  }
}
