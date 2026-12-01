package dev.cloveraddon.mixin;

import dev.cloveraddon.AddonLooks;
import java.util.Map;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds Look entries for the addon characters once the renderer's static table is built. */
@Mixin(targets = "dev.clovercraft.client.render.CharacterRenderer")
public abstract class CharacterRendererMixin {
   @Shadow(remap = false)
   @Final
   @Mutable
   private static Map<String, Object> LOOKS;

   @Inject(method = "<clinit>", at = @At("TAIL"), remap = false)
   private static void cloveraddon$looks(CallbackInfo ci) {
      LOOKS = AddonLooks.extend(LOOKS);
   }
}
