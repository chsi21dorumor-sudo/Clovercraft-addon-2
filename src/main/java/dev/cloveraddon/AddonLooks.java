package dev.cloveraddon;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Builds the renderer "Look" entries (which model parts show in which form) for the addon characters.
 * CharacterRenderer.Look is a private record, so it is created reflectively from an existing entry.
 */
public final class AddonLooks {
   private static final Set<String> SOLARIS = Set.of("sl_rays", "sl_lance_r", "sl_shield_l");
   private static final Set<String> LUNARIS = Set.of("sl_crescent", "sl_glaive_r", "sl_glaive_l", "sl_moon_pauld_r", "sl_moon_pauld_l");

   private AddonLooks() {
   }

   @SuppressWarnings("unchecked")
   public static Map<String, Object> extend(Map<String, Object> base) {
      try {
                  Object luck = base.get("luck");
         Object noelle = base.get("noelle");
         Class<?> lc = noelle.getClass();
         Method mParts = lc.getDeclaredMethod("parts");
         Method mVis = lc.getDeclaredMethod("visible");
         Method mGlow = lc.getDeclaredMethod("baseGlow");
         mParts.setAccessible(true);
         mVis.setAccessible(true);
         mGlow.setAccessible(true);
         Constructor<?> ctor = lc.getDeclaredConstructor(List.class, Map.class, boolean.class);
         ctor.setAccessible(true);
         Map<String, Object> out = new HashMap<>(base);

         // Patri: Yami rig (katana of light). base / dark elf (Yami mana zone set) / blacklight (kikongan set without horns)
         Object yami = base.get("yami");
         Map<String, Set<String>> yv = (Map<String, Set<String>>)mVis.invoke(yami);
         Map<String, Set<String>> pv = new HashMap<>();
         pv.put("base", without(yv.get("base"), "cig"));
         pv.put("darkelf", without(yv.get("manazone"), "cig"));
         pv.put("blacklight", without(yv.get("kikongan"), "cig", "horn"));
         out.put("patri", ctor.newInstance((List<String>)mParts.invoke(yami), pv, mGlow.invoke(yami)));

         // Magna: Luck rig. No claws/horns/shoes; gauntlets only in Soul Chain and Anti-Magic.
         Set<String> gloves = Set.of("lk_glove_r", "lk_glove_l");
         Map<String, Set<String>> mv = new HashMap<>();
         mv.put("base", Set.of());
         mv.put("soulchain", gloves);
         mv.put("antimagic", gloves);
         Set<String> mparts = new TreeSet<>((List<String>)mParts.invoke(luck));
         mparts.addAll(gloves);
         out.put("magna", ctor.newInstance(new ArrayList<>(mparts), mv, mGlow.invoke(luck)));

         // Solene: Noelle rig; Valkyrie/Saint armour recoloured, plus the new Solaris / Lunaris bones.
         Map<String, Set<String>> nv = (Map<String, Set<String>>)mVis.invoke(noelle);
         Map<String, Set<String>> sv = new HashMap<>();
         sv.put("base", strip(nv.get("base")));
         sv.put("manazone", strip(nv.get("valkyrie")));
         Set<String> sol = strip(nv.get("saint"));
         sol.addAll(SOLARIS);
         sv.put("solaris", sol);
         Set<String> lun = strip(nv.get("valkyrie"));
         lun.addAll(LUNARIS);
         sv.put("lunaris", lun);
         Set<String> parts = new TreeSet<>((List<String>)mParts.invoke(noelle));
         parts.addAll(SOLARIS);
         parts.addAll(LUNARIS);
         out.put("solene", ctor.newInstance(new ArrayList<>(parts), sv, mGlow.invoke(noelle)));
         return Map.copyOf(out);
      } catch (Throwable t) {
         System.err.println("[cloveraddon] could not build looks, addon characters fall back to defaults: " + t);
         return base;
      }
   }

   private static Set<String> without(Set<String> in, String... parts) {
      Set<String> out = new HashSet<>();
      for (String s : in) {
         boolean drop = false;
         for (String p : parts) {
            if (s.contains(p)) {
               drop = true;
            }
         }

         if (!drop) {
            out.add(s);
         }
      }

      return out;
   }

   private static Set<String> strip(Set<String> in) {
      Set<String> out = new HashSet<>();
      for (String s : in) {
         if (!s.contains("lance") && !s.contains("wand")) {
            out.add(s);
         }
      }

      return out;
   }
}
