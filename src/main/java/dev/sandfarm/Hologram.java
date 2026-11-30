package dev.sandfarm;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataType;

import java.util.UUID;

public final class Hologram {
  private final SandFarmPlugin pl;
  private UUID id;

  public Hologram(SandFarmPlugin pl) {
    this.pl = pl;
  }

  public void start() {
    Bukkit.getScheduler().runTaskTimer(pl, this::tick, 40L, 60L);
  }

  // removes the current hologram and spawns a fresh one
  public void respawn() {
    if (id != null) {
      Entity old = Bukkit.getEntity(id);
      if (old != null) old.remove();
      id = null;
    }
    tick();
  }

  private Location location(World w) {
    return new Location(w,
        pl.getConfig().getDouble("hologram.x", 6.5),
        pl.getConfig().getDouble("hologram.y", -58),
        pl.getConfig().getDouble("hologram.z", -5.5),
        (float) pl.getConfig().getDouble("hologram.yaw", 45), 0f);
  }

  private void tick() {
    World w = pl.simWorld();
    if (w == null) return;

    TextDisplay td = null;
    if (id != null && Bukkit.getEntity(id) instanceof TextDisplay found && found.isValid()) {
      td = found;
    }
    if (td == null) {
      Location loc = location(w);
      // clear leftovers from earlier runs
      for (Entity e : loc.getChunk().getEntities()) {
        if (e instanceof TextDisplay && e.getPersistentDataContainer().has(pl.K_HOLO, PersistentDataType.BYTE)) {
          e.remove();
        }
      }
      td = w.spawn(loc, TextDisplay.class, d -> {
        d.setBillboard(Display.Billboard.FIXED);
        d.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
        d.setShadowed(true);
        d.getPersistentDataContainer().set(pl.K_HOLO, PersistentDataType.BYTE, (byte) 1);
      });
      id = td.getUniqueId();
    }
    td.text(Util.mm(text(w)));
  }

  private String text(World w) {
    int players = w.getPlayers().size();
    if (pl.data.mode().equals("farm")) {
      return "<#8CE06B><bold>FARM HARVESTING</bold>\n\n"
          + "<#8CE06B>" + Util.fmt(pl.data.farmHarvested) + " <white>wheat has been harvested globally\n"
          + "<#8CE06B>" + players + " <white>players are farming right now\n\n"
          + "<white>Use <#8CE06B>/spawn<white> to return.";
    }
    return "<#FFE289><bold>SAND MINING</bold>\n\n"
        + "<#FFE289>" + Util.fmt(pl.data.sandMined) + " <white>sand has been mined globally\n"
        + "<#FFE289>" + players + " <white>players are sand mining right now\n\n"
        + "<white>Use <#FFE289>/spawn<white> to return.";
  }
}
