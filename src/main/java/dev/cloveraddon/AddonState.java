package dev.cloveraddon;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;

/** Server-side state for mana zones (Solene), soul chains (Magna) and delayed hits. */
public final class AddonState {
   public record Zone(ResourceKey<Level> dim, Vec3 center, float radius, int endTick, float damage, int interval, String kind) {
   }

   public static final class Chain {
      public final UUID target;
      public final ResourceKey<Level> dim;
      public final int endTick;
      public final float cut;
      public final float boost;
      public final float leash;
      public int strain;

      public Chain(UUID target, ResourceKey<Level> dim, int endTick, float cut, float boost, float leash) {
         this.target = target;
         this.dim = dim;
         this.endTick = endTick;
         this.cut = cut;
         this.boost = boost;
         this.leash = leash;
      }
   }

   private record Delayed(int at, Runnable run) {
   }

   public static final Map<UUID, Zone> ZONES = new HashMap<>();
   public static final Map<UUID, Chain> CHAINS = new HashMap<>();
   private static final List<Delayed> LATER = new ArrayList<>();

   private AddonState() {
   }

   public static synchronized void later(MinecraftServer server, int delay, Runnable r) {
      if (delay <= 0) {
         r.run();
      } else {
         LATER.add(new Delayed(server.getTickCount() + delay, r));
      }
   }

   public static synchronized void runDue(int now) {
      if (LATER.isEmpty()) {
         return;
      }

      List<Delayed> due = new ArrayList<>();
      LATER.removeIf(d -> {
         if (d.at() <= now) {
            due.add(d);
            return true;
         }

         return false;
      });
      for (Delayed d : due) {
         try {
            d.run().run();
         } catch (Exception e) {
            System.err.println("[cloveraddon] delayed hit failed: " + e);
         }
      }
   }
}
