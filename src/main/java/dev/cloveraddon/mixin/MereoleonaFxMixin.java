package dev.cloveraddon.mixin;

import dev.cloveraddon.AddonScopes;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "dev.clovercraft.client.fx.MereoleonaFx")
public abstract class MereoleonaFxMixin {
   @Inject(method = "fiery", at = @At("HEAD"), cancellable = true, remap = false)
   private static void cloveraddon$scope(Entity e, CallbackInfoReturnable<Boolean> cir) {
      if (AddonScopes.fiery(e)) {
         cir.setReturnValue(true);
      }
   }
}
