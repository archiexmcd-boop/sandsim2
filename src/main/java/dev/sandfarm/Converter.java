package dev.sandfarm;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.type.Farmland;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;

public final class Converter {
  private final SandFarmPlugin pl;
  private boolean busy = false;

  public Converter(SandFarmPlugin pl) {
    this.pl = pl;
  }

  // converts the chunks around the player, one chunk per tick
  public void run(Player p, String mode) {
    if (busy) {
      Util.send(p, "<red>A conversion is already running, please wait!");
      return;
    }
    busy = true;
    final World w = p.getWorld();
    final boolean sand = mode.equals("sand");
    int range = pl.getConfig().getInt("chunk-range", 5);
    final int minY = Math.max(pl.getConfig().getInt("min-y", -64), w.getMinHeight());
    final int maxY = Math.min(pl.getConfig().getInt("max-y", 64), w.getMaxHeight() - 2);
    int cx = Math.floorDiv(p.getLocation().getBlockX(), 16);
    int cz = Math.floorDiv(p.getLocation().getBlockZ(), 16);

    final List<int[]> chunks = new ArrayList<>();
    for (int x = cx - range; x <= cx + range - 1; x++) {
      for (int z = cz - range; z <= cz + range - 1; z++) {
        chunks.add(new int[] {x, z});
      }
    }

    pl.data.simWorld(w.getName());
    Util.send(p, "<#FACC15><bold>⟳</bold> <white>Converting the nearest <#FACC15>" + chunks.size()
        + " chunks<white>, this takes a few seconds...");

    new BukkitRunnable() {
      int i = 0;
      long converted = 0;

      @Override
      public void run() {
        if (i >= chunks.size()) {
          pl.data.mode(mode);
          pl.data.save();
          pl.hologram.respawn();
          busy = false;
          if (p.isOnline()) {
            Util.send(p, "<#4ADE80><bold>✔</bold> <white>Done! Converted <#FACC15>" + converted
                + " <white>blocks across <#FACC15>" + chunks.size() + " <white>chunks. Mode: <#FACC15>" + mode + "<white>.");
            Util.sound(p, "entity.player.levelup", 1f, 1.2f);
          }
          cancel();
          return;
        }
        int[] c = chunks.get(i++);
        converted += convertChunk(w, c[0], c[1], minY, maxY, sand);
      }
    }.runTaskTimer(pl, 1L, 1L);
  }

  private long convertChunk(World w, int cx, int cz, int minY, int maxY, boolean sand) {
    long n = 0;
    int bx = cx * 16;
    int bz = cz * 16;
    for (int x = 0; x < 16; x++) {
      for (int z = 0; z < 16; z++) {
        for (int y = minY; y <= maxY; y++) {
          Block b = w.getBlockAt(bx + x, y, bz + z);
          Material t = b.getType();
          if (t.isAir()) continue;
          if (sand) {
            if (t != Material.RED_CONCRETE_POWDER && t.name().endsWith("_CONCRETE_POWDER")) {
              b.setType(Material.RED_CONCRETE_POWDER, false);
              n++;
            }
          } else if (t == Material.DIRT) {
            Block up = b.getRelative(0, 1, 0);
            if (up.getType().isAir()) {
              Farmland fd = (Farmland) Material.FARMLAND.createBlockData();
              fd.setMoisture(fd.getMaximumMoisture());
              b.setBlockData(fd, false);
              Ageable age = (Ageable) Material.WHEAT.createBlockData();
              age.setAge(age.getMaximumAge());
              up.setBlockData(age, false);
              n++;
            }
          }
        }
      }
    }
    return n;
  }
}
