package dev.cloveraddon.mixin;

import dev.clovercraft.combat.CharacterKit;
import dev.clovercraft.combat.Kits;
import dev.cloveraddon.AddonCharacters;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Kits.class)
public abstract class KitsMixin {
   @Inject(method = "of(Ljava/lang/String;)Ldev/clovercraft/combat/CharacterKit;", at = @At("HEAD"), cancellable = true, remap = false)
   private static void cloveraddon$of(String character, CallbackInfoReturnable<CharacterKit> cir) {
      if (AddonCharacters.is(character)) {
         cir.setReturnValue(AddonCharacters.kit(character));
      }
   }
}
