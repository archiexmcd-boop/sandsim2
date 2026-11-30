package dev.sandfarm;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.concurrent.ThreadLocalRandom;

public final class BreakListener implements Listener {
  private final SandFarmPlugin pl;

  public BreakListener(SandFarmPlugin pl) {
    this.pl = pl;
  }

  // ---------------- breaking ----------------
  @EventHandler(ignoreCancelled = true)
  public void onBreak(BlockBreakEvent e) {
    Player p = e.getPlayer();
    if (p.getGameMode() == GameMode.CREATIVE) return;
    Block b = e.getBlock();
    if (pl.getConfig().getBoolean("only-in-sim-world") && !pl.isSimWorld(b.getWorld())) return;

    Material t = b.getType();
    if (t == Material.RED_CONCRETE_POWDER) {
      sand(e, p, b);
    } else if (t == Material.WHEAT) {
      wheat(e, p, b);
    }
  }

  private void sand(BlockBreakEvent e, Player p, Block b) {
    ItemStack tool = p.getInventory().getItemInMainHand();
    double mult = 1.0;
    boolean mower = false;
    if (pl.items.isShovel(tool)) {
      ItemMeta m = tool.getItemMeta();
      mult = Items.getDouble(m, pl.K_MULT, 1.0);
      mower = Items.getBool(m, pl.K_MOWER);
    }

    e.setDropItems(false);
    Util.sound(p, "entity.sniffer.drop_seed", 1f, 1f);

    double money = mult;
    long count = 1;
    restoreSand(b);

    if (mower) {
      for (int dx = -1; dx <= 1; dx++) {
        for (int dz = -1; dz <= 1; dz++) {
          if (dx == 0 && dz == 0) continue;
          Block n = b.getRelative(dx, 0, dz);
          if (n.getType() == Material.RED_CONCRETE_POWDER) {
            n.setType(Material.AIR, false);
            restoreSand(n);
            money += mult;
            count++;
          }
        }
      }
    }

    pl.data.sandMined += count;
    double bal = pl.getSandMoney(p) + money;
    pl.setSandMoney(p, bal);
    p.sendActionBar(Util.mm("<#FFE289>+" + Util.fmt(money) + " ѕᴀɴᴅ <gray>[" + Util.fmt(bal) + "]"));
  }

  // sand grows back in the hole with a short pop-in animation
  private void restoreSand(Block b) {
    int ticks = pl.getConfig().getInt("sand-animation-ticks", 8);
    if (ticks <= 0) {
      pl.getServer().getScheduler().runTaskLater(pl, () -> finishSand(b), 1L);
      return;
    }

    BlockDisplay d = b.getWorld().spawn(b.getLocation(), BlockDisplay.class, bd -> {
      bd.setBlock(Material.RED_CONCRETE_POWDER.createBlockData());
      bd.setTransformation(new Transformation(
          new Vector3f(0.495f, 0.495f, 0.495f), new AxisAngle4f(),
          new Vector3f(0.01f, 0.01f, 0.01f), new AxisAngle4f()));
      bd.setInterpolationDelay(0);
      bd.setInterpolationDuration(ticks);
      bd.setPersistent(false);
    });

    // one tick later, grow to full size (the client smooths it out)
    pl.getServer().getScheduler().runTaskLater(pl, () -> {
      if (d.isValid()) {
        d.setTransformation(new Transformation(
            new Vector3f(0f, 0f, 0f), new AxisAngle4f(),
            new Vector3f(1f, 1f, 1f), new AxisAngle4f()));
      }
    }, 1L);

    pl.getServer().getScheduler().runTaskLater(pl, () -> {
      d.remove();
      finishSand(b);
    }, ticks + 2L);
  }

  private void finishSand(Block b) {
    if (b.getType().isAir()) {
      b.setType(Material.RED_CONCRETE_POWDER);
    }
    Location c = b.getLocation().add(0.5, 0.5, 0.5);
    b.getWorld().spawnParticle(Particle.CLOUD, c, 4, 0.2, 0.2, 0.2, 0.01);
    b.getWorld().playSound(c, "block.sand.place", 0.4f, 1f);
  }

  private void wheat(BlockBreakEvent e, Player p, Block b) {
    // can't be harvested again until it has finished growing
    if (pl.growing.contains(pl.blockKey(b))) {
      e.setCancelled(true);
      return;
    }

    ItemStack tool = p.getInventory().getItemInMainHand();
    double yield = 1.0;
    int luck = 0;
    boolean scythe = false;
    if (pl.items.isHoe(tool)) {
      ItemMeta m = tool.getItemMeta();
      yield = Items.getDouble(m, pl.K_YIELD, 1.0);
      luck = Items.getInt(m, pl.K_LUCK, 0);
      scythe = Items.getBool(m, pl.K_SCYTHE);
    }

    e.setDropItems(false);
    Util.sound(p, "block.crop.break", 1f, 1f);

    double money = yield;
    long count = 1;
    Regrow.start(pl, b);

    if (scythe) {
      for (int dx = -1; dx <= 1; dx++) {
        for (int dz = -1; dz <= 1; dz++) {
          if (dx == 0 && dz == 0) continue;
          Block n = b.getRelative(dx, 0, dz);
          if (n.getType() == Material.WHEAT && !pl.growing.contains(pl.blockKey(n))) {
            n.setType(Material.AIR, false);
            Regrow.start(pl, n);
            money += yield;
            count++;
          }
        }
      }
    }

    String star = "";
    if (ThreadLocalRandom.current().nextDouble() * 100 < luck * 2) {
      money *= 3;
      star = " <gold>★ LUCKY";
    }

    pl.data.farmHarvested += count;
    double bal = pl.getFarmMoney(p) + money;
    pl.setFarmMoney(p, bal);
    p.sendActionBar(Util.mm("<#8CE06B>+" + Util.fmt(money) + " ᴡʜᴇᴀᴛ <gray>[" + Util.fmt(bal) + "]" + star));
  }

  // ---------------- right click menus + trample ----------------
  @EventHandler
  public void onInteract(PlayerInteractEvent e) {
    if (e.getAction() == Action.PHYSICAL) {
      Block b = e.getClickedBlock();
      if (b != null && b.getType() == Material.FARMLAND && pl.isSimWorld(b.getWorld())) {
        e.setCancelled(true);
      }
      return;
    }
    if (e.getHand() != EquipmentSlot.HAND) return;
    if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;

    ItemStack it = e.getItem();
    if (it == null) return;
    if (pl.items.isShovel(it)) {
      e.setUseInteractedBlock(Event.Result.DENY);
      e.setUseItemInHand(Event.Result.DENY);
      pl.menus.openShovel(e.getPlayer());
    } else if (pl.items.isHoe(it)) {
      e.setUseInteractedBlock(Event.Result.DENY);
      e.setUseItemInHand(Event.Result.DENY);
      pl.menus.openHoe(e.getPlayer());
    }
  }

  @EventHandler(ignoreCancelled = true)
  public void onMobTrample(EntityChangeBlockEvent e) {
    Block b = e.getBlock();
    if (b.getType() == Material.FARMLAND && pl.isSimWorld(b.getWorld())) {
      e.setCancelled(true);
    }
  }

  // ---------------- /<warpname> ----------------
  @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
  public void onCommand(PlayerCommandPreprocessEvent e) {
    String msg = e.getMessage();
    if (msg.length() < 2) return;
    String first = msg.substring(1).split(" ")[0].toLowerCase();
    if (!pl.data.hasWarp(first)) return;
    Location loc = pl.data.warp(first);
    if (loc == null) return;

    e.setCancelled(true);
    Player p = e.getPlayer();
    p.teleport(loc);
    Util.send(p, "<#4ADE80><bold>➜</bold> <white>Teleported to <#FACC15>" + first + "<white>!");
    Util.sound(p, "entity.enderman.teleport", 0.6f, 1.2f);
  }
}
