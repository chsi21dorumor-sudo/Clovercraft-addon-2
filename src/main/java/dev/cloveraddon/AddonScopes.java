package dev.cloveraddon;

import dev.clovercraft.character.CharacterData;
import dev.clovercraft.registry.ModAttachments;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Which visual style (fire / dark / light) a player's effects should use. */
public final class AddonScopes {
   private AddonScopes() {
   }

   private static CharacterData data(Entity e) {
      if (e instanceof Player p) {
         return p.getData(ModAttachments.CHARACTER);
      }

      return null;
   }

   public static boolean fiery(Entity e) {
      CharacterData d = data(e);
      return d != null && "magna".equals(d.character());
   }

   public static boolean dark(Entity e) {
      CharacterData d = data(e);
      if (d == null) {
         return false;
      }

      return "patri".equals(d.character()) && d.form() >= 1 || "solene".equals(d.character()) && d.form() == 2 && d.stage() == 1;
   }

   public static boolean lit(Entity e) {
      CharacterData d = data(e);
      if (d == null) {
         return false;
      }

      return "patri".equals(d.character()) && d.form() == 0 || "solene".equals(d.character()) && d.form() == 2 && d.stage() == 2;
   }
}
