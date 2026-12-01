package dev.cloveraddon.mixin;

import dev.clovercraft.client.anim.AnimClip;
import dev.clovercraft.client.anim.AnimLibrary;
import dev.clovercraft.client.anim.SpringChain;
import dev.cloveraddon.AddonCharacters;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets "patri.idle", "magna.walk" ... resolve to the borrowed rig's clips ("licht.idle", "luck.walk" ...). */
@Mixin(AnimLibrary.class)
public abstract class AnimLibraryMixin {
   @Shadow(remap = false)
   private static volatile Map<String, AnimClip> clips;
   @Shadow(remap = false)
   private static volatile Map<String, SpringChain.Params[]> springs;

   @Inject(method = "get", at = @At("HEAD"), cancellable = true, remap = false)
   private static void cloveraddon$get(String name, CallbackInfoReturnable<AnimClip> cir) {
      String alias = AddonCharacters.alias(name);
      if (alias != null) {
         AnimClip c = clips.get(name);
         cir.setReturnValue(c != null ? c : clips.get(alias));
      }
   }

   @Inject(method = "springs", at = @At("HEAD"), cancellable = true, remap = false)
   private static void cloveraddon$springs(String character, CallbackInfoReturnable<SpringChain.Params[]> cir) {
      String rig = AddonCharacters.RIG.get(character);
      if (rig != null) {
         SpringChain.Params[] p = springs.get(character);
         cir.setReturnValue(p != null ? p : springs.get(rig));
      }
   }
}
