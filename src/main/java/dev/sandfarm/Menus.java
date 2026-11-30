package dev.sandfarm;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public final class Menus implements Listener {
  public enum Type { SHOVEL, HOE }

  public static final class Holder implements InventoryHolder {
    final Type type;
    Inventory inv;

    Holder(Type type) {
      this.type = type;
    }

    @Override
    public Inventory getInventory() {
      return inv;
    }
  }

  private final SandFarmPlugin pl;

  public Menus(SandFarmPlugin pl) {
    this.pl = pl;
  }

  private ItemStack icon(Material mat, String name, String... lore) {
    ItemStack it = new ItemStack(mat);
    ItemMeta m = it.getItemMeta();
    m.displayName(Util.item(name));
    List<Component> l = new ArrayList<>();
    for (String s : lore) {
      l.add(s.isEmpty() ? Component.empty() : Util.item(s));
    }
    m.lore(l);
    it.setItemMeta(m);
    return it;
  }

  // ---------------- shovel menu ----------------
  public void openShovel(Player p) {
    Holder h = new Holder(Type.SHOVEL);
    Inventory inv = Bukkit.createInventory(h, InventoryType.HOPPER, Util.mm("<dark_gray>ѕʜᴏᴠᴇʟ"));
    h.inv = inv;
    fillShovel(p, inv);
    p.openInventory(inv);
  }

  private void fillShovel(Player p, Inventory inv) {
    ItemMeta m = p.getInventory().getItemInMainHand().getItemMeta();
    int speed = Items.getInt(m, pl.K_SPEED, 1);
    double mult = Items.getDouble(m, pl.K_MULT, 1.0);
    boolean mower = Items.getBool(m, pl.K_MOWER);

    String mowerPrice = mower ? "<white>Price: <red>Already Owned" : "<white>Price: <#FFE289>" + Util.fmt(10000 * mult);
    inv.setItem(0, icon(Material.YELLOW_DYE, "<#FBDF69>Lawn Mower <dark_gray>[One Time]",
        "<dark_gray>ᴜᴘɢʀᴀᴅᴇ", "", mowerPrice));
    inv.setItem(1, icon(Material.LIGHT_BLUE_DYE, "<#70EAFF>+1 Speed",
        "<dark_gray>ᴜᴘɢʀᴀᴅᴇ", "", "<white>Price: <#FFE289>" + Util.fmt(speed * 100)));
    inv.setItem(2, icon(Material.SUNFLOWER, "<#FFE289>Balance: " + Util.fmt(pl.getSandMoney(p))));
    inv.setItem(3, icon(Material.PURPLE_DYE, "<#AA4AFF>+" + Util.fmt(mult * 0.1) + " Multiplier",
        "<dark_gray>ᴜᴘɢʀᴀᴅᴇ", "", "<white>Price: <#FFE289>" + Util.fmt(mult * 50)));
  }

  // ---------------- hoe menu ----------------
  public void openHoe(Player p) {
    Holder h = new Holder(Type.HOE);
    Inventory inv = Bukkit.createInventory(h, InventoryType.HOPPER, Util.mm("<dark_gray>ʜᴏᴇ"));
    h.inv = inv;
    fillHoe(p, inv);
    p.openInventory(inv);
  }

  private void fillHoe(Player p, Inventory inv) {
    ItemMeta m = p.getInventory().getItemInMainHand().getItemMeta();
    double yield = Items.getDouble(m, pl.K_YIELD, 1.0);
    int luck = Items.getInt(m, pl.K_LUCK, 0);
    boolean scythe = Items.getBool(m, pl.K_SCYTHE);

    String scythePrice = scythe ? "<white>Price: <red>Already Owned" : "<white>Price: <#8CE06B>" + Util.fmt(25000 * yield);
    inv.setItem(0, icon(Material.SHEARS, "<#8CE06B>Scythe <dark_gray>[One Time]",
        "<dark_gray>ᴜᴘɢʀᴀᴅᴇ", "", "<white>Harvests nearby wheat", scythePrice));
    inv.setItem(1, icon(Material.GRAY_STAINED_GLASS_PANE, " "));
    inv.setItem(2, icon(Material.WHEAT, "<#8CE06B>Balance: " + Util.fmt(pl.getFarmMoney(p))));
    inv.setItem(3, icon(Material.ORANGE_DYE, "<#FFB347>+" + Util.fmt(yield * 0.1) + " Yield",
        "<dark_gray>ᴜᴘɢʀᴀᴅᴇ", "", "<white>Price: <#8CE06B>" + Util.fmt(yield * 75)));
    String luckPrice = luck >= 25 ? "<white>Price: <red>MAX" : "<white>Price: <#8CE06B>" + Util.fmt((luck + 1) * 250);
    inv.setItem(4, icon(Material.PINK_DYE, "<#FF9AF0>+1 Luck",
        "<dark_gray>ᴜᴘɢʀᴀᴅᴇ", "", "<white>Chance for 3x wheat", luckPrice));
  }

  // ---------------- clicks ----------------
  @EventHandler
  public void onDrag(InventoryDragEvent e) {
    if (e.getInventory().getHolder() instanceof Holder) e.setCancelled(true);
  }

  @EventHandler
  public void onClick(InventoryClickEvent e) {
    if (!(e.getInventory().getHolder() instanceof Holder h)) return;
    e.setCancelled(true);
    if (e.getClickedInventory() != e.getView().getTopInventory()) return;
    Player p = (Player) e.getWhoClicked();
    ItemStack tool = p.getInventory().getItemInMainHand();

    if (h.type == Type.SHOVEL) {
      if (!pl.items.isShovel(tool)) { p.closeInventory(); return; }
      shovelClick(p, tool, e.getSlot());
      fillShovel(p, h.inv);
    } else {
      if (!pl.items.isHoe(tool)) { p.closeInventory(); return; }
      hoeClick(p, tool, e.getSlot());
      fillHoe(p, h.inv);
    }
  }

  private void ok(Player p) { Util.sound(p, "block.anvil.use", 1f, 1f); }
  private void no(Player p) { Util.sound(p, "block.note_block.bass", 1f, 1f); }

  private void shovelClick(Player p, ItemStack tool, int slot) {
    ItemMeta m = tool.getItemMeta();
    int speed = Items.getInt(m, pl.K_SPEED, 1);
    double mult = Items.getDouble(m, pl.K_MULT, 1.0);
    boolean mower = Items.getBool(m, pl.K_MOWER);
    double bal = pl.getSandMoney(p);

    if (slot == 0) {
      double cost = 10000 * mult;
      if (mower || bal < cost) { no(p); return; }
      pl.setSandMoney(p, bal - cost);
      m.getPersistentDataContainer().set(pl.K_MOWER, PersistentDataType.BYTE, (byte) 1);
    } else if (slot == 1) {
      double cost = speed * 100;
      if (bal < cost) { no(p); return; }
      pl.setSandMoney(p, bal - cost);
      m.getPersistentDataContainer().set(pl.K_SPEED, PersistentDataType.INTEGER, speed + 1);
    } else if (slot == 3) {
      double cost = mult * 50;
      if (bal < cost) { no(p); return; }
      pl.setSandMoney(p, bal - cost);
      double next = Math.rint((mult + mult * 0.1) * 10000) / 10000.0;
      m.getPersistentDataContainer().set(pl.K_MULT, PersistentDataType.DOUBLE, next);
    } else {
      return;
    }
    tool.setItemMeta(m);
    pl.items.refreshShovel(tool);
    p.getInventory().setItemInMainHand(tool);
    ok(p);
  }

  private void hoeClick(Player p, ItemStack tool, int slot) {
    ItemMeta m = tool.getItemMeta();
    double yield = Items.getDouble(m, pl.K_YIELD, 1.0);
    int luck = Items.getInt(m, pl.K_LUCK, 0);
    boolean scythe = Items.getBool(m, pl.K_SCYTHE);
    double bal = pl.getFarmMoney(p);

    if (slot == 0) {
      double cost = 25000 * yield;
      if (scythe || bal < cost) { no(p); return; }
      pl.setFarmMoney(p, bal - cost);
      m.getPersistentDataContainer().set(pl.K_SCYTHE, PersistentDataType.BYTE, (byte) 1);
    } else if (slot == 3) {
      double cost = yield * 75;
      if (bal < cost) { no(p); return; }
      pl.setFarmMoney(p, bal - cost);
      double next = Math.rint((yield + yield * 0.1) * 100) / 100.0;
      m.getPersistentDataContainer().set(pl.K_YIELD, PersistentDataType.DOUBLE, next);
    } else if (slot == 4) {
      double cost = (luck + 1) * 250;
      if (luck >= 25 || bal < cost) { no(p); return; }
      pl.setFarmMoney(p, bal - cost);
      m.getPersistentDataContainer().set(pl.K_LUCK, PersistentDataType.INTEGER, luck + 1);
    } else {
      return;
    }
    tool.setItemMeta(m);
    pl.items.refreshHoe(tool);
    p.getInventory().setItemInMainHand(tool);
    ok(p);
  }
}
