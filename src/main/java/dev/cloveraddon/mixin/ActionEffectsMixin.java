package dev.cloveraddon.mixin;

import dev.clovercraft.combat.ActionDef;
import dev.clovercraft.combat.ActionEffects;
import dev.clovercraft.combat.ActionState;
import dev.cloveraddon.AddonMagic;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ActionEffects.class)
public abstract class ActionEffectsMixin {
   @Inject(method = "run", at = @At("HEAD"), cancellable = true, remap = false)
   private static void cloveraddon$run(ServerPlayer p, ActionState s, ActionDef.Event ev, float mult, CallbackInfo ci) {
      if (ev.type().startsWith("addon_")) {
         AddonMagic.run(p, s, ev, mult);
         ci.cancel();
      }
   }
}
