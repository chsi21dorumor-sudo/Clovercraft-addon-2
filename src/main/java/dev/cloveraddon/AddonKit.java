package dev.cloveraddon;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.clovercraft.character.CharacterData;
import dev.clovercraft.combat.ActionDef;
import dev.clovercraft.combat.ActionLibrary;
import dev.clovercraft.combat.ActionState;
import dev.clovercraft.combat.CharacterKit;
import dev.clovercraft.combat.CombatLogic;
import dev.clovercraft.combat.Mastery;
import dev.clovercraft.combat.Ranks;
import dev.clovercraft.config.BalanceConfig;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

/** One data-driven kit for all three addon characters (tables come from kits.json). */
public class AddonKit implements CharacterKit {
   private final String id;
   private final List<String> forms = new ArrayList<>();
   private final Map<String, List<String>> skills = new HashMap<>();
   private final List<List<String>> unlocks = new ArrayList<>();
   private final Map<String, int[]> formOf = new HashMap<>();
   private final Map<Integer, String> formAction = new HashMap<>();
   private final boolean solene;
   private final boolean patri;
   private final boolean magna;

   public AddonKit(String id, JsonObject spec) {
      this.id = id;
      this.solene = id.equals("solene");
      this.patri = id.equals("patri");
      this.magna = id.equals("magna");
      for (JsonElement e : spec.getAsJsonArray("forms")) {
         this.forms.add(e.getAsString());
      }

      for (var en : spec.getAsJsonObject("skills").entrySet()) {
         List<String> l = new ArrayList<>();
         for (JsonElement e : en.getValue().getAsJsonArray()) {
            l.add(e.getAsString());
         }

         this.skills.put(en.getKey(), l);
      }

      for (JsonElement r : spec.getAsJsonArray("unlocks")) {
         List<String> l = new ArrayList<>();
         for (JsonElement e : r.getAsJsonArray()) {
            l.add(e.getAsString());
         }

         this.unlocks.add(l);
      }

      for (var en : spec.getAsJsonObject("formOf").entrySet()) {
         JsonArray a = en.getValue().getAsJsonArray();
         this.formOf.put(en.getKey(), new int[]{a.get(0).getAsInt(), a.get(1).getAsInt()});
      }

      for (var en : spec.getAsJsonObject("formAction").entrySet()) {
         this.formAction.put(Integer.parseInt(en.getKey()), en.getValue().getAsString());
      }
   }

   @Override
   public String id() {
      return this.id;
   }

   private static int clampForm(CharacterData d) {
      return Math.max(0, Math.min(2, d.form()));
   }

   /** Form keys above base that apply to this player, highest first. */
   private List<String> chain(CharacterData d) {
      int f = clampForm(d);
      List<String> out = new ArrayList<>();
      if (f >= 2) {
         out.add(this.formKey(d));
      }

      if (f >= 1) {
         out.add(this.forms.get(1));
      }

      return out;
   }

   private String move(CharacterData d, String name) {
      for (String key : this.chain(d)) {
         String aid = this.id + "/" + key + "/" + name;
         if (ActionLibrary.get(aid) != null) {
            return aid;
         }
      }

      return this.id + "/" + name;
   }

   private String skill(CharacterData d, int slot) {
      for (String key : this.chain(d)) {
         List<String> l = this.skills.get(key);
         if (l != null && slot < l.size()) {
            String aid = l.get(slot);
            if (ActionLibrary.get(aid) != null && Ranks.unlocked(aid, d)) {
               return aid;
            }
         }
      }

      return this.skills.get(this.forms.get(0)).get(slot);
   }

   private String transformTo(int to) {
      if (this.solene && to == 2) {
         return Phase.day() ? "solene/transform/solaris" : "solene/transform/lunaris";
      }

      return this.formAction.get(to);
   }

   @Nullable
   @Override
   public String wanted(int input, int arg, @Nullable ActionState cur, long now, CharacterData d, CombatLogic.Ctx ctx) {
      switch (input) {
         case 0:
            if (!this.armed(d, cur)) {
               return null;
            } else if (cur != null && cur.def.has("dash") && cur.time(now) <= 9) {
               return this.move(d, "dash_slash");
            } else if (!ctx.onGround() && !ctx.flying()) {
               return ctx.airAttackUsed() ? null : this.move(d, "air");
            } else {
               if (cur != null && cur.def.combo() != null) {
                  return cur.def.combo().next();
               }

               return this.move(d, "combo1");
            }
         case 1:
            if (!this.armed(d, cur)) {
               return null;
            }

            return !ctx.onGround() && !ctx.flying() ? null : this.move(d, "charge");
         case 2:
            if (cur != null && cur.def.hold() != null && !cur.def.has("guard")) {
               ActionDef.Hold h = cur.def.hold();
               return cur.time(now) < h.minRelease() ? h.tap() : h.release();
            }

            return null;
         case 3:
            int a = Math.floorMod(arg, 360);
            if (a >= 45 && a < 315) {
               if (a < 135) {
                  return this.move(d, "dash_l");
               }

               if (a < 225) {
                  return this.move(d, "dash_b");
               }

               return this.move(d, "dash_r");
            }

            return this.move(d, "dash_f");
         case 9:
            if (d.form() == 0) {
               return this.transformTo(1);
            } else {
               if (d.form() != 1) {
                  return this.id + "/revert/base";
               }

               String two = this.transformTo(2);
               return d.meter() >= 70.0F && Ranks.unlocked(two, d) && Mastery.ready(two, d) && !ctx.spent(two) ? two : this.id + "/revert/base";
            }
         case 10:
            return null;
         case 11:
            return d.stance() ? this.id + "/close" : this.id + "/open";
         default:
            int slot = input - 4;
            return slot >= 0 && slot <= 4 ? this.skill(d, slot) : null;
      }
   }

   @Override
   public String guard(CharacterData d) {
      return this.move(d, "guard");
   }

   @Override
   public boolean superArmour(ActionState st, long now) {
      return st.def.armoured(st.time(now));
   }

   @Override
   public float attackStamina(ActionDef def) {
      if (def.id().endsWith("dash_slash")) {
         return 0.1F;
      }

      boolean form = false;
      for (int i = 1; i < this.forms.size(); i++) {
         if (def.id().contains("/" + this.forms.get(i) + "/") && !def.id().contains("/skill/")) {
            form = true;
         }
      }

      if (def.has("heavy")) {
         return form ? 0.45F : 0.4F;
      }

      return form ? 0.24F : 0.2F;
   }

   @Nullable
   @Override
   public String weaponBone() {
      return this.patri ? "sword_katana_r" : null;
   }

   @Override
   public boolean weaponInForm(CharacterData d) {
      return true;
   }

   @Override
   public boolean manaShield() {
      return this.solene || this.patri;
   }

   @Override
   public float healthScale() {
      return this.magna ? 1.15F : 1.0F;
   }

   @Override
   public float toughness() {
      return this.magna ? 0.05F : 0.03F;
   }

   @Override
   public float formMultiplier(CharacterData d) {
      return BalanceConfig.formPower(d.form(), 1);
   }

   @Override
   public float formDrain(CharacterData d) {
      float[] drain = this.magna ? new float[]{0.0F, 0.1F, 0.17F} : this.patri ? new float[]{0.0F, 0.09F, 0.16F} : new float[]{0.0F, 0.08F, 0.15F};
      return drain[clampForm(d)];
   }

   @Override
   public float meterFromHits(CharacterData d) {
      return 0.5F;
   }

   @Override
   public boolean canFly(CharacterData d) {
      return !this.magna && d.form() >= 1;
   }

   @Override
   public int flightLook(CharacterData d) {
      if (this.patri) {
         return 5;
      }

      return this.solene ? 6 : 0;
   }

   @Override
   public int flightRank() {
      return 0;
   }

   @Override
   public String formKey(CharacterData d) {
      int f = clampForm(d);
      if (this.solene && f == 2) {
         return d.stage() == 2 ? "solaris" : "lunaris";
      }

      return this.forms.get(f);
   }

   @Override
   public List<String> formNames() {
      return this.forms;
   }

   @Override
   public int[] formOf(String name) {
      int[] r = this.formOf.get(name);
      return r != null ? r : new int[]{0, 1};
   }

   @Override
   public String masteryKey(CharacterData d) {
      return this.solene && d.form() == 2 ? "eclipse" : this.formKey(d);
   }

   @Override
   public List<String> masteryForms() {
      return this.solene ? List.of("manazone", "eclipse") : CharacterKit.super.masteryForms();
   }

   @Override
   public String formAction(int form) {
      return this.formAction.getOrDefault(form, this.formAction.get(1));
   }

   @Override
   public List<String> unlocks(int rank) {
      return this.unlocks.get(Math.max(0, Math.min(this.unlocks.size() - 1, rank)));
   }
}
