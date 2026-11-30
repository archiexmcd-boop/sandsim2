package dev.sandfarm;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public final class Items {
  private final SandFarmPlugin pl;

  public Items(SandFarmPlugin pl) {
    this.pl = pl;
  }

  // ---- tag helpers ----
  public static int getInt(ItemMeta m, NamespacedKey k, int def) {
    if (m == null) return def;
    Integer v = m.getPersistentDataContainer().get(k, PersistentDataType.INTEGER);
    return v == null ? def : v;
  }

  public static double getDouble(ItemMeta m, NamespacedKey k, double def) {
    if (m == null) return def;
    Double v = m.getPersistentDataContainer().get(k, PersistentDataType.DOUBLE);
    return v == null ? def : v;
  }

  public static boolean getBool(ItemMeta m, NamespacedKey k) {
    if (m == null) return false;
    Byte v = m.getPersistentDataContainer().get(k, PersistentDataType.BYTE);
    return v != null && v == 1;
  }

  private boolean has(ItemStack it, NamespacedKey k) {
    if (it == null || !it.hasItemMeta()) return false;
    return it.getItemMeta().getPersistentDataContainer().has(k, PersistentDataType.BYTE);
  }

  public boolean isShovel(ItemStack it) { return has(it, pl.K_SHOVEL); }
  public boolean isHoe(ItemStack it) { return has(it, pl.K_HOE); }

  // ---- shovel ----
  public ItemStack newShovel() {
    ItemStack it = new ItemStack(Material.WOODEN_SHOVEL);
    ItemMeta m = it.getItemMeta();
    m.setUnbreakable(true);
    m.addEnchant(Enchantment.EFFICIENCY, 255, true);
    m.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE);
    m.displayName(Util.item("<#FFE289><bold>SHOVEL"));
    PersistentDataContainer c = m.getPersistentDataContainer();
    c.set(pl.K_SHOVEL, PersistentDataType.BYTE, (byte) 1);
    c.set(pl.K_SPEED, PersistentDataType.INTEGER, 1);
    c.set(pl.K_MULT, PersistentDataType.DOUBLE, 1.0);
    it.setItemMeta(m);
    refreshShovel(it);
    return it;
  }

  // rewrites lore and speed bonus from the stored tags
  public void refreshShovel(ItemStack it) {
    ItemMeta m = it.getItemMeta();
    int speed = getInt(m, pl.K_SPEED, 1);
    double mult = getDouble(m, pl.K_MULT, 1.0);
    m.lore(List.of(
        Util.item("<dark_gray>ᴛᴏᴏʟ"),
        Component.empty(),
        Util.item("<white>Speed: <#FFE289>" + Util.fmt(speed)),
        Util.item("<white>Multiplier: <#FFE289>x" + Util.fmt(mult)),
        Component.empty(),
        Util.item("<#FFE289>Right-Click to upgrade")));
    m.removeAttributeModifier(Attribute.MOVEMENT_SPEED);
    if (speed > 1) {
      m.addAttributeModifier(Attribute.MOVEMENT_SPEED, new AttributeModifier(
          pl.K_SPEEDMOD, speed * 0.001, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
    }
    it.setItemMeta(m);
  }

  // ---- hoe ----
  public ItemStack newHoe() {
    ItemStack it = new ItemStack(Material.WOODEN_HOE);
    ItemMeta m = it.getItemMeta();
    m.setUnbreakable(true);
    m.addEnchant(Enchantment.EFFICIENCY, 255, true);
    m.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE);
    m.displayName(Util.item("<#8CE06B><bold>HOE"));
    PersistentDataContainer c = m.getPersistentDataContainer();
    c.set(pl.K_HOE, PersistentDataType.BYTE, (byte) 1);
    c.set(pl.K_YIELD, PersistentDataType.DOUBLE, 1.0);
    c.set(pl.K_LUCK, PersistentDataType.INTEGER, 0);
    it.setItemMeta(m);
    refreshHoe(it);
    return it;
  }

  public void refreshHoe(ItemStack it) {
    ItemMeta m = it.getItemMeta();
    double yield = getDouble(m, pl.K_YIELD, 1.0);
    int luck = getInt(m, pl.K_LUCK, 0);
    m.lore(List.of(
        Util.item("<dark_gray>ᴛᴏᴏʟ"),
        Component.empty(),
        Util.item("<white>Yield: <#8CE06B>x" + Util.fmt(yield)),
        Util.item("<white>Luck: <#8CE06B>" + Util.fmt(luck)),
        Component.empty(),
        Util.item("<#8CE06B>Right-Click to upgrade")));
    it.setItemMeta(m);
  }
}
