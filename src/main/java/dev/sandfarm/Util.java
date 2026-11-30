package dev.sandfarm;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class Util {
  private static final MiniMessage MM = MiniMessage.miniMessage();
  private static final DecimalFormat DF = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.US));
  private static final String[] SUFFIX = {"QT", "Q", "T", "B", "M", "k"};
  private static final int[] EXP = {18, 15, 12, 9, 6, 3};

  private Util() {}

  public static Component mm(String s) {
    return MM.deserialize(s);
  }

  // item names and lore, no italics
  public static Component item(String s) {
    return MM.deserialize(s).decoration(TextDecoration.ITALIC, false);
  }

  public static void send(CommandSender to, String s) {
    to.sendMessage(mm(s));
  }

  public static void sound(Player p, String key, float volume, float pitch) {
    p.playSound(p.getLocation(), key, volume, pitch);
  }

  // 1500 -> 1.5k, 2300000 -> 2.3M
  public static String fmt(double n) {
    for (int i = 0; i < EXP.length; i++) {
      double d = Math.pow(10, EXP[i]);
      if (n >= d) {
        return DF.format(Math.rint(n / d * 100) / 100.0) + SUFFIX[i];
      }
    }
    return DF.format(Math.rint(n * 100) / 100.0);
  }
}
