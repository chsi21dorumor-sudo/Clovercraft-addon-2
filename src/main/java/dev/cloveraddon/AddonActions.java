package dev.cloveraddon;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Reads the addon's action packs (one JSON array per character) from this jar. */
public final class AddonActions {
   private AddonActions() {
   }

   public static List<JsonObject> read() {
      List<JsonObject> out = new ArrayList<>();
      for (String id : AddonCharacters.IDS) {
         try (var in = AddonActions.class.getResourceAsStream("/cloveraddon/actions/" + id + ".json")) {
            if (in == null) {
               continue;
            }

            JsonArray arr = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray();
            for (JsonElement e : arr) {
               out.add(e.getAsJsonObject());
            }
         } catch (Exception ex) {
            System.err.println("[cloveraddon] failed to read actions for " + id + ": " + ex);
         }
      }

      return out;
   }
}
