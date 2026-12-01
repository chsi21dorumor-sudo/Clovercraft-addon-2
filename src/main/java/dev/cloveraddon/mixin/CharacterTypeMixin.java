package dev.cloveraddon.mixin;

import dev.clovercraft.character.CharacterType;
import dev.cloveraddon.AddonCharacters;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CharacterType.class)
public abstract class CharacterTypeMixin {
   @Inject(method = "exists", at = @At("HEAD"), cancellable = true, remap = false)
   private static void cloveraddon$exists(String id, CallbackInfoReturnable<Boolean> cir) {
      if (AddonCharacters.is(id)) {
         cir.setReturnValue(true);
      }
   }
}
