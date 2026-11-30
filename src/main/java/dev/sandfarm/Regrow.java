package dev.sandfarm;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.type.Farmland;
import org.bukkit.scheduler.BukkitRunnable;

public final class Regrow {
  private Regrow() {}

  // grows wheat back through all 8 stages, then frees the block for breaking again
  public static void start(SandFarmPlugin pl, Block b) {
    final String key = pl.blockKey(b);
    if (!pl.growing.add(key)) return;
    final int total = Math.max(8, pl.getConfig().getInt("wheat-regrow-ticks", 20));

    new BukkitRunnable() {
      int t = 0;
      int last = -1;

      @Override
      public void run() {
        t++;
        if (t == 1) {
          Block below = b.getRelative(0, -1, 0);
          Material bt = below.getType();
          if (bt == Material.DIRT || bt == Material.FARMLAND) {
            Farmland fd = (Farmland) Material.FARMLAND.createBlockData();
            fd.setMoisture(fd.getMaximumMoisture());
            below.setBlockData(fd, false);
          }
        }
        int stage = Math.min(7, (t * 8) / total);
        if (stage != last) {
          last = stage;
          Ageable age = (Ageable) Material.WHEAT.createBlockData();
          age.setAge(stage);
          b.setBlockData(age, false);
          Location c = b.getLocation().add(0.5, 0.5, 0.5);
          b.getWorld().playSound(c, "block.grass.place", 0.3f, 1f + stage * 0.1f);
        }
        if (t >= total) {
          Location c = b.getLocation().add(0.5, 0.5, 0.5);
          b.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, c, 6, 0.3, 0.3, 0.3, 0);
          pl.growing.remove(key);
          cancel();
        }
      }
    }.runTaskTimer(pl, 1L, 1L);
  }
}
