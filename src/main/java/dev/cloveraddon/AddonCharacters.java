package dev.cloveraddon;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.clovercraft.combat.CharacterKit;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Registry of the addon characters. Each borrows the rig, geo and animation clips of a base character. */
public final class AddonCharacters {
   public static final List<String> IDS = List.of("patri", "solene", "magna");
   public static final Map<String, String> RIG = Map.of("patri", "yami", "solene", "noelle", "magna", "luck");
   private static final Map<String, CharacterKit> KITS = new HashMap<>();
   private static JsonObject spec;

   private AddonCharacters() {
   }

   public static boolean is(String id) {
      return id != null && RIG.containsKey(id);
   }

   public static synchronized JsonObject spec() {
      if (spec == null) {
         try (var in = AddonCharacters.class.getResourceAsStream("/cloveraddon/kits.json")) {
            spec = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
         } catch (Exception e) {
            throw new IllegalStateException("cloveraddon: cannot read kits.json", e);
         }
      }

      return spec;
   }

   public static synchronized CharacterKit kit(String id) {
      return KITS.computeIfAbsent(id, i -> new AddonKit(i, spec().getAsJsonObject(i)));
   }

   /** "patri.combo1" -> "licht.combo1"; null when the name does not belong to an addon character. */
   public static String alias(String name) {
      for (String id : IDS) {
         if (name.startsWith(id + ".")) {
            return RIG.get(id) + name.substring(id.length());
         }
      }

      return null;
   }
}
