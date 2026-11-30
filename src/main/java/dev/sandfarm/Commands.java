package dev.sandfarm;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class Commands implements CommandExecutor, TabCompleter {
  private final SandFarmPlugin pl;
  private final Map<UUID, Long> shovelCooldown = new HashMap<>();

  public Commands(SandFarmPlugin pl) {
    this.pl = pl;
  }

  @Override
  public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
    if (!(sender instanceof Player p)) {
      sender.sendMessage("Players only.");
      return true;
    }
    switch (cmd.getName().toLowerCase()) {
      case "sandsim" -> sandsim(p, args);
      case "farmsim" -> farmsim(p, args);
      case "simworld" -> simworld(p, args);
      case "setsand" -> setsand(p);
      case "sand" -> sand(p);
      case "freeshovel" -> freeshovel(p);
      case "joe" -> joe(p, args);
      case "createwarp" -> createwarp(p, args);
      case "delwarp" -> delwarp(p, args);
      case "warps" -> warps(p);
      case "upgradeitem" -> upgradeitem(p, args);
      default -> { }
    }
    return true;
  }

  private void give(Player p, ItemStack item) {
    for (ItemStack left : p.getInventory().addItem(item).values()) {
      p.getWorld().dropItemNaturally(p.getLocation(), left);
    }
  }

  private boolean admin(Player p) {
    if (!p.hasPermission("sandfarm.admin")) {
      Util.send(p, "<red>Only ops can do that!");
      return false;
    }
    return true;
  }

  // ---------------- sim commands ----------------
  private void sandsim(Player p, String[] args) {
    String a = args.length > 0 ? args[0].toLowerCase() : "";
    if (a.equals("getshovel")) {
      give(p, pl.items.newShovel());
      Util.send(p, "<#FFE289><bold>✔</bold> <white>Here's your sand shovel!");
      return;
    }
    if (a.equals("tp")) {
      Location loc = pl.data.sandMine();
      if (loc == null) {
        Util.send(p, "<red>No sand mining location is set.");
        return;
      }
      p.teleport(loc);
      return;
    }
    if (!admin(p)) return;
    if (a.equals("setmine")) {
      pl.data.sandMine(p.getLocation());
      pl.data.save();
      Util.send(p, "<#4ADE80><bold>✔</bold> <white>Sand mining location set.");
      return;
    }
    pl.converter.run(p, "sand");
  }

  private void farmsim(Player p, String[] args) {
    if (args.length > 0 && args[0].equalsIgnoreCase("gethoe")) {
      give(p, pl.items.newHoe());
      Util.send(p, "<#8CE06B><bold>✔</bold> <white>Here's your farm hoe!");
      return;
    }
    if (!admin(p)) return;
    pl.converter.run(p, "farm");
  }

  private void simworld(Player p, String[] args) {
    if (!admin(p)) return;
    if (args.length > 0 && args[0].equalsIgnoreCase("hologram")) {
      Location l = p.getLocation();
      pl.getConfig().set("hologram.x", l.getX());
      pl.getConfig().set("hologram.y", l.getY());
      pl.getConfig().set("hologram.z", l.getZ());
      pl.getConfig().set("hologram.yaw", (double) l.getYaw());
      pl.saveConfig();
      pl.data.simWorld(p.getWorld().getName());
      pl.hologram.respawn();
      Util.send(p, "<#4ADE80><bold>✔</bold> <white>Hologram moved to your location.");
      return;
    }
    pl.data.simWorld(p.getWorld().getName());
    pl.data.save();
    Util.send(p, "<#4ADE80><bold>✔</bold> <white>This world is now the sim world.");
  }

  private void setsand(Player p) {
    if (!p.hasPermission("sand.set")) {
      Util.send(p, "<red>You don't have permission to do that!");
      return;
    }
    ItemStack tool = p.getInventory().getItemInMainHand();
    if (tool.getType() == Material.AIR) {
      Util.send(p, "<red>Hold the item you want to use first!");
      return;
    }
    ItemStack copy = tool.clone();
    copy.setAmount(1);
    pl.data.sandItem(copy);
    pl.data.save();
    Util.send(p, "<#4ADE80><bold>✔</bold> <white>Sand item set to <#FFE289>" + tool.getType().name().toLowerCase().replace('_', ' ') + "<white>!");
    Util.sound(p, "entity.experience_orb.pickup", 1f, 1.2f);
  }

  private void sand(Player p) {
    ItemStack item = pl.data.sandItem();
    if (item == null) {
      Util.send(p, "<red>No sand item set yet. An admin needs to run <yellow>/setsand <red>while holding one.");
      return;
    }
    give(p, item.clone());
    Util.send(p, "<#FFE289><bold>✔</bold> <white>Here's your sand!");
  }

  private void freeshovel(Player p) {
    long cooldown = pl.getConfig().getLong("freeshovel-cooldown-seconds", 30) * 1000L;
    long now = System.currentTimeMillis();
    Long last = shovelCooldown.get(p.getUniqueId());
    if (last != null && now - last < cooldown) {
      long left = (cooldown - (now - last) + 999) / 1000;
      Util.send(p, "<white>Please wait <#FFE289>" + left + "s<white> before getting another free shovel!");
      return;
    }
    shovelCooldown.put(p.getUniqueId(), now);
    give(p, pl.items.newShovel());
  }

  // ---------------- farmer joe ----------------
  private void joe(Player p, String[] args) {
    if (args.length > 0 && args[0].equalsIgnoreCase("setitem")) {
      if (!p.hasPermission("farmerjoe.set")) {
        Util.send(p, "<red>You don't have permission to do that!");
        return;
      }
      ItemStack tool = p.getInventory().getItemInMainHand();
      if (tool.getType() == Material.AIR) {
        Util.send(p, "<red>Hold the item you want to use first!");
        return;
      }
      pl.data.joeItem(tool.clone());
      pl.data.save();
      Util.send(p, "<green><bold>✔</bold> <gray>Farmer Joe's item has been set to <yellow>"
          + tool.getType().name().toLowerCase().replace('_', ' ') + "<gray>!");
      Util.sound(p, "entity.experience_orb.pickup", 1f, 1f);
      return;
    }

    ItemStack item = pl.data.joeItem();
    if (item == null) {
      Util.send(p, "<red>Farmer Joe doesn't have an item yet! An admin needs to run <yellow>/joe setitem <red>while holding one.");
      return;
    }

    p.sendMessage("");
    if (pl.getConfig().getBoolean("joe.use-head", true)) {
      String json = "[{\"object\":\"player\",\"player\":{\"name\":\"MHF_Villager\"}},"
          + "{\"text\":\" ᴠɪʟʟᴀɢᴇʀ ᴊᴏᴇ\",\"color\":\"#4ADE80\",\"bold\":true},"
          + "{\"text\":\" ┃ \",\"color\":\"dark_gray\"},"
          + "{\"text\":\"Hey there bud!\",\"color\":\"#FFFFFF\"}]";
      Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "tellraw " + p.getName() + " " + json);
    } else {
      Util.send(p, "<#4ADE80><bold>ᴠɪʟʟᴀɢᴇʀ ᴊᴏᴇ</bold><dark_gray> ┃ <white>Hey there bud!");
    }
    Util.send(p, "<#D1D5DB>Welcome to the <#FACC15><bold>Wheat Farm</bold><#D1D5DB>. Heres an "
        + "<hover:show_text:'<gray>Added to your inventory'><#C084FC><italic>enchanted hoe</italic></hover>"
        + "<#D1D5DB> to mine!");
    p.sendMessage("");

    Util.sound(p, "entity.villager.yes", 1f, 1f);
    Util.sound(p, "entity.player.levelup", 0.4f, 1.5f);
    give(p, item.clone());
  }

  // ---------------- warps ----------------
  private void createwarp(Player p, String[] args) {
    if (!p.hasPermission("warps.create")) {
      Util.send(p, "<red>You don't have permission to do that!");
      return;
    }
    if (args.length == 0) {
      Util.send(p, "<red>Usage: <yellow>/createwarp [warpname]");
      return;
    }
    String name = args[0].toLowerCase();
    if (!name.matches("[a-z0-9_-]+")) {
      Util.send(p, "<red>Warp names can only use letters, numbers, - and _");
      return;
    }
    if (Bukkit.getCommandMap().getCommand(name) != null) {
      Util.send(p, "<red>You can't use that name!");
      return;
    }
    if (pl.data.hasWarp(name)) {
      Util.send(p, "<red>A warp called <yellow>" + name + " <red>already exists! Use <yellow>/delwarp " + name + " <red>first.");
      return;
    }
    pl.data.warp(name, p.getLocation());
    pl.data.save();
    p.sendMessage("");
    Util.send(p, "<#4ADE80><bold>✔</bold> <white>Warp created! <gray>Anyone can now use <#FACC15>/" + name + " <gray>to teleport here.");
    p.sendMessage("");
    Util.sound(p, "entity.experience_orb.pickup", 1f, 1.2f);
  }

  private void delwarp(Player p, String[] args) {
    if (!p.hasPermission("warps.create")) {
      Util.send(p, "<red>You don't have permission to do that!");
      return;
    }
    if (args.length == 0) {
      Util.send(p, "<red>Usage: <yellow>/delwarp [warpname]");
      return;
    }
    String name = args[0].toLowerCase();
    if (!name.matches("[a-z0-9_-]+") || !pl.data.hasWarp(name)) {
      Util.send(p, "<red>There's no warp called <yellow>" + name + "<red>.");
      return;
    }
    pl.data.delWarp(name);
    pl.data.save();
    Util.send(p, "<#F87171><bold>✘</bold> <white>Warp <#FACC15>" + name + " <white>has been deleted.");
  }

  private void warps(Player p) {
    List<String> names = pl.data.warpNames();
    if (names.isEmpty()) {
      Util.send(p, "<red>There are no warps yet.");
      return;
    }
    p.sendMessage("");
    Util.send(p, "<#4ADE80><bold>ᴡᴀʀᴘꜱ");
    for (String n : names) {
      Util.send(p, "<dark_gray> • <#FACC15>/" + n);
    }
    p.sendMessage("");
  }

  // ---------------- upgrade a player's tool ----------------
  private void upgradeitem(Player p, String[] args) {
    if (!admin(p)) return;
    if (args.length < 3) {
      Util.send(p, "<red>Usage: <yellow>/upgradeitem [player] [stat] [value] [set]");
      Util.send(p, "<gray>Shovel stats: speed, multiplier, mower. Hoe stats: yield, luck, scythe.");
      return;
    }
    Player t = Bukkit.getPlayerExact(args[0]);
    if (t == null) {
      Util.send(p, "<red>That player isn't online.");
      return;
    }
    double value;
    try {
      value = Double.parseDouble(args[2]);
    } catch (NumberFormatException ex) {
      Util.send(p, "<red>The value has to be a number.");
      return;
    }
    boolean set = args.length > 3 && args[3].equalsIgnoreCase("set");
    String stat = args[1].toLowerCase();

    ItemStack tool = t.getInventory().getItemInMainHand();
    boolean shovel = pl.items.isShovel(tool);
    boolean hoe = pl.items.isHoe(tool);
    if (!shovel && !hoe) {
      Util.send(p, "<red>" + t.getName() + " isn't holding a shovel or hoe.");
      return;
    }

    ItemMeta m = tool.getItemMeta();
    PersistentDataContainer c = m.getPersistentDataContainer();
    String shown;
    if (stat.equals("speed") && shovel) {
      int cur = Items.getInt(m, pl.K_SPEED, 1);
      int next = (int) Math.max(1, Math.min(1000000, Math.round(set ? value : cur + value)));
      c.set(pl.K_SPEED, PersistentDataType.INTEGER, next);
      shown = String.valueOf(next);
    } else if (stat.equals("multiplier") && shovel) {
      double cur = Items.getDouble(m, pl.K_MULT, 1.0);
      double next = Math.max(0.1, Math.rint((set ? value : cur + value) * 10000) / 10000.0);
      c.set(pl.K_MULT, PersistentDataType.DOUBLE, next);
      shown = "x" + Util.fmt(next);
    } else if (stat.equals("mower") && shovel) {
      boolean on = value >= 1;
      c.set(pl.K_MOWER, PersistentDataType.BYTE, (byte) (on ? 1 : 0));
      shown = on ? "unlocked" : "locked";
    } else if (stat.equals("yield") && hoe) {
      double cur = Items.getDouble(m, pl.K_YIELD, 1.0);
      double next = Math.max(0.1, Math.rint((set ? value : cur + value) * 100) / 100.0);
      c.set(pl.K_YIELD, PersistentDataType.DOUBLE, next);
      shown = "x" + Util.fmt(next);
    } else if (stat.equals("luck") && hoe) {
      int cur = Items.getInt(m, pl.K_LUCK, 0);
      int next = (int) Math.min(25, Math.max(0, Math.round(set ? value : cur + value)));
      c.set(pl.K_LUCK, PersistentDataType.INTEGER, next);
      shown = String.valueOf(next);
    } else if (stat.equals("scythe") && hoe) {
      boolean on = value >= 1;
      c.set(pl.K_SCYTHE, PersistentDataType.BYTE, (byte) (on ? 1 : 0));
      shown = on ? "unlocked" : "locked";
    } else {
      Util.send(p, "<red>That stat doesn't match the item " + t.getName() + " is holding.");
      return;
    }

    tool.setItemMeta(m);
    if (shovel) pl.items.refreshShovel(tool); else pl.items.refreshHoe(tool);
    t.getInventory().setItemInMainHand(tool);

    Util.send(p, "<#4ADE80><bold>✔</bold> <white>" + t.getName() + "'s " + stat + " is now <#FACC15>" + shown + "<white>.");
    if (!t.equals(p)) {
      Util.send(t, "<#4ADE80><bold>✔</bold> <white>Your " + stat + " was upgraded to <#FACC15>" + shown + "<white>.");
    }
    Util.sound(t, "block.anvil.use", 1f, 1f);
  }

  // ---------------- tab complete ----------------
  @Override
  public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
    List<String> options = new ArrayList<>();
    if (cmd.getName().equalsIgnoreCase("upgradeitem")) {
      if (args.length == 1) {
        for (Player online : Bukkit.getOnlinePlayers()) options.add(online.getName());
      } else if (args.length == 2) {
        options = List.of("speed", "multiplier", "mower", "yield", "luck", "scythe");
      } else if (args.length == 4) {
        options = List.of("set");
      }
    } else if (args.length == 1) {
      switch (cmd.getName().toLowerCase()) {
        case "sandsim" -> options = List.of("getshovel", "tp", "setmine");
        case "farmsim" -> options = List.of("gethoe");
        case "simworld" -> options = List.of("hologram");
        case "joe" -> options = List.of("setitem");
        case "delwarp" -> options = pl.data.warpNames();
        default -> { }
      }
    }
    List<String> out = new ArrayList<>();
    String typed = args.length > 0 ? args[args.length - 1].toLowerCase() : "";
    for (String o : options) {
      if (o.startsWith(typed)) out.add(o);
    }
    return out;
  }
}
