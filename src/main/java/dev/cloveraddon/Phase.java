package dev.cloveraddon;

import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** Day / night lookup used to choose Solaris (day) or Lunaris (night). */
public final class Phase {
   private Phase() {
   }

   public static boolean day() {
      Level lv = null;
      if (FMLEnvironment.dist == Dist.CLIENT) {
         lv = ClientBits.level();
      }

      if (lv == null) {
         var server = ServerLifecycleHooks.getCurrentServer();
         if (server != null) {
            lv = server.overworld();
         }
      }

      if (lv == null) {
         return true;
      }

      long t = lv.getDayTime() % 24000L;
      return t < 12300L || t > 23000L;
   }
}
