package dev.cloveraddon.mixin;

import com.google.gson.JsonObject;
import dev.clovercraft.combat.ActionDef;
import dev.clovercraft.combat.ActionLibrary;
import dev.cloveraddon.AddonActions;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ActionLibrary.class)
public abstract class ActionLibraryMixin {
   @Shadow(remap = false)
   private static Map<String, ActionDef> ACTIONS;

   @Shadow(remap = false)
   private static ActionDef parse(JsonObject o) {
      throw new AssertionError();
   }

   @Inject(method = "load", at = @At("TAIL"), remap = false)
   private static void cloveraddon$load(CallbackInfo ci) {
      int n = 0;
      for (JsonObject o : AddonActions.read()) {
         try {
            ActionDef d = parse(o);
            ACTIONS.put(d.id(), d);
            n++;
         } catch (Exception e) {
            System.err.println("[cloveraddon] bad action " + o.get("id") + ": " + e);
         }
      }

      System.out.println("[cloveraddon] registered " + n + " actions");
   }
}
