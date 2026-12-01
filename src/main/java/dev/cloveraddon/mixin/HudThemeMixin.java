package dev.cloveraddon.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives the addon characters a HUD frame theme: Patri = Licht, Solene = Noelle, Magna = Mereoleona (fire). */
@Mixin(targets = "dev.clovercraft.client.fx.HudFx$Theme")
public abstract class HudThemeMixin {
   @Inject(method = "of", at = @At("HEAD"), cancellable = true, remap = false)
   private static void cloveraddon$of(String character, CallbackInfoReturnable<Object> cir) {
      String alias = switch (character) {
         case "patri" -> "LICHT";
         case "solene" -> "NOELLE";
         case "magna" -> "MEREOLEONA";
         default -> null;
      };
      if (alias == null) {
         return;
      }

      try {
         for (Object o : Class.forName("dev.clovercraft.client.fx.HudFx$Theme").getEnumConstants()) {
            if (((Enum<?>)o).name().equals(alias)) {
               cir.setReturnValue(o);
               return;
            }
         }
      } catch (Exception e) {
         System.err.println("[cloveraddon] HUD theme alias failed: " + e);
      }
   }
}
