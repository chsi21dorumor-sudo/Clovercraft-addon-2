package dev.cloveraddon;

import dev.clovercraft.combat.ActionDef;
import dev.clovercraft.combat.ActionState;
import dev.clovercraft.combat.CombatServer;
import dev.clovercraft.combat.HardCc;
import dev.clovercraft.registry.ModEffects;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Server handlers for the addon's custom action events (type "addon_*"). */
public final class AddonMagic {
   private AddonMagic() {
   }

   public static void run(ServerPlayer p, ActionState s, ActionDef.Event ev, float mult) {
      if (!(p.level() instanceof ServerLevel)) {
         return;
      }

      switch (ev.type()) {
         case "addon_blast" -> blast(p, s, ev, mult);
         case "addon_beam" -> beam(p, s, ev, mult);
         case "addon_shot" -> shot(p, s, ev, mult, p.getLookAngle(), ev.f("damage", 6.0F));
         case "addon_buckshot" -> buckshot(p, s, ev, mult);
         case "addon_orbs" -> orbs(p, ev, mult);
         case "addon_dash" -> dash(p, s, ev, mult);
         case "addon_buff" -> buff(p, ev);
         case "addon_bind" -> bind(p, ev, mult);
         case "addon_pull" -> pull(p, ev, mult);
         case "addon_zone" -> zone(p, ev, mult);
         case "addon_zone_strike" -> zoneStrike(p, s, ev, mult);
         case "addon_zone_collapse" -> zoneCollapse(p, s, ev, mult);
         case "addon_soul_chain" -> soulChain(p, s, ev, mult);
         case "addon_smash" -> smash(p, s, ev, mult);
         case "addon_strip" -> strip(p, ev);
         case "addon_whip" -> whip(p, s, ev, mult);
         case "addon_rain" -> rain(p, ev, mult);
         default -> {
         }
      }
   }

   // ------------------------------------------------------------------ helpers
   static boolean foe(ServerPlayer p, Entity e) {
      return e instanceof LivingEntity le && e != p && le.isAlive() && !e.isSpectator() && !p.isAlliedTo(e);
   }

   static Vec3 mid(LivingEntity e) {
      return e.position().add(0.0, (double)e.getBbHeight() * 0.5, 0.0);
   }

   static Vec3 ahead(Player p, float forward, float up) {
      float yaw = p.getYRot() * (float) (Math.PI / 180.0);
      return new Vec3(p.getX() - (double)(Mth.sin(yaw) * forward), p.getY() + (double)up, p.getZ() + (double)(Mth.cos(yaw) * forward));
   }

   static ServerLevel lv(ServerPlayer p) {
      return (ServerLevel)p.level();
   }

   static List<LivingEntity> foesNear(ServerPlayer p, Vec3 c, double r) {
      return p.level().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r + 1.0), e -> foe(p, e) && mid(e).distanceTo(c) <= r + (double)e.getBbWidth() * 0.5);
   }

   static void hit(ServerPlayer p, ActionState s, LivingEntity t, float dmg, ActionDef.Event ev, int heavy) {
      CombatServer.applyHit(
         p, null, s, dmg, ev.f("knockback", 0.6F), ev.f("lift", 0.2F), (int)ev.f("stagger", 12.0F), (int)ev.f("hitstop", 3.0F), t, mid(t), heavy
      );
      int burn = (int)ev.f("burn", 0.0F);
      if (burn > 0 && t.isAlive()) {
         t.setRemainingFireTicks(Math.max(t.getRemainingFireTicks(), burn));
      }
   }

   static ParticleOptions[] kind(String k) {
      return switch (k) {
         case "flame" -> new ParticleOptions[]{ParticleTypes.FLAME, ParticleTypes.LARGE_SMOKE};
         case "sun" -> new ParticleOptions[]{ParticleTypes.FLAME, ParticleTypes.END_ROD};
         case "moon" -> new ParticleOptions[]{ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.END_ROD};
         case "dark" -> new ParticleOptions[]{ParticleTypes.SQUID_INK, ParticleTypes.PORTAL};
         case "soul" -> new ParticleOptions[]{ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.SOUL};
         default -> new ParticleOptions[]{ParticleTypes.END_ROD, ParticleTypes.GLOW};
      };
   }

   static void puff(ServerLevel l, String k, Vec3 at, int n, double spread, double speed) {
      for (ParticleOptions o : kind(k)) {
         l.sendParticles(o, at.x, at.y, at.z, n, spread, spread, spread, speed);
      }
   }

   static void trail(ServerLevel l, String k, Vec3 from, Vec3 to, double step) {
      Vec3 d = to.subtract(from);
      double len = d.length();
      if (len < 0.1) {
         return;
      }

      Vec3 u = d.scale(1.0 / len);
      ParticleOptions[] ps = kind(k);
      int i = 0;
      for (double t = 0.0; t <= len; t += step, i++) {
         Vec3 at = from.add(u.scale(t));
         l.sendParticles(ps[i % ps.length], at.x, at.y, at.z, 1, 0.05, 0.05, 0.05, 0.01);
      }
   }

   // ------------------------------------------------------------------ damage shapes
   private static void blast(ServerPlayer p, ActionState s, ActionDef.Event ev, float mult) {
      Vec3 c = ahead(p, ev.f("forward", 1.5F), ev.f("up", 1.0F));
      float r = ev.f("radius", 2.5F);
      float dmg = ev.f("damage", 4.0F) * mult;
      int heavy = (int)ev.f("heavy", 0.0F);
      for (LivingEntity e : foesNear(p, c, r)) {
         hit(p, s, e, dmg, ev, heavy);
      }

      puff(lv(p), ev.s("particle", "flame"), c, Math.min(60, (int)(r * 8.0F)), r * 0.35, 0.12);
      lv(p).sendParticles(r >= 3.0F ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION, c.x, c.y, c.z, 1, 0.0, 0.0, 0.0, 0.0);
   }

   private static void beam(ServerPlayer p, ActionState s, ActionDef.Event ev, float mult) {
      Vec3 from = p.getEyePosition();
      Vec3 dir = Vec3.directionFromRotation(p.getXRot() + ev.f("pitch", 0.0F), p.getYRot() + ev.f("yaw", 0.0F));
      float len = ev.f("length", 16.0F);
      float w = ev.f("width", 1.0F);
      Vec3 to = from.add(dir.scale((double)len));
      BlockHitResult br = p.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
      if (br.getType() != HitResult.Type.MISS) {
         to = br.getLocation();
      }

      double real = from.distanceTo(to);
      float dmg = ev.f("damage", 5.0F) * mult;
      for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate((double)w + 1.0), x -> foe(p, x))) {
         Vec3 m = mid(e);
         double t = m.subtract(from).dot(dir);
         if (t >= -0.5 && t <= real + 0.5) {
            Vec3 closest = from.add(dir.scale(Mth.clamp(t, 0.0, real)));
            if (closest.distanceTo(m) <= (double)w * 0.5 + (double)e.getBbWidth() * 0.5 + 0.3) {
               hit(p, s, e, dmg, ev, w >= 2.0F ? 2 : 1);
            }
         }
      }

      trail(lv(p), ev.s("particle", "light"), from.add(dir.scale(1.0)).subtract(0.0, 0.25, 0.0), to, 0.6);
      puff(lv(p), ev.s("particle", "light"), to, 12, 0.4, 0.1);
   }

   private static void shot(ServerPlayer p, ActionState s, ActionDef.Event ev, float mult, Vec3 dir, float baseDamage) {
      Vec3 from = p.getEyePosition();
      float range = ev.f("range", 24.0F);
      Vec3 to = from.add(dir.scale((double)range));
      Vec3 impact = to;
      BlockHitResult br = p.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
      if (br.getType() != HitResult.Type.MISS) {
         impact = br.getLocation();
         to = impact;
      }

      double best = from.distanceTo(to);
      for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.5), x -> foe(p, x))) {
         Optional<Vec3> h = e.getBoundingBox().inflate(0.4).clip(from, to);
         if (h.isPresent() && from.distanceTo(h.get()) < best) {
            best = from.distanceTo(h.get());
            impact = h.get();
         }
      }

      String pk = ev.s("particle", "flame");
      trail(lv(p), pk, from.add(dir.scale(1.0)).subtract(0.0, 0.25, 0.0), impact, 0.5);
      float r = ev.f("radius", 2.5F);
      for (LivingEntity e : foesNear(p, impact, r)) {
         hit(p, s, e, baseDamage * mult, ev, r >= 3.0F ? 2 : 1);
      }

      puff(lv(p), pk, impact, Math.min(60, (int)(r * 9.0F)), r * 0.35, 0.14);
      lv(p).sendParticles(r >= 3.0F ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION, impact.x, impact.y, impact.z, 1, 0.0, 0.0, 0.0, 0.0);
   }

   private static void buckshot(ServerPlayer p, ActionState s, ActionDef.Event ev, float mult) {
      int n = Math.max(1, (int)ev.f("count", 5.0F));
      float spread = ev.f("spread", 24.0F);
      for (int i = 0; i < n; i++) {
         float off = n == 1 ? 0.0F : ((float)i / (float)(n - 1) - 0.5F) * spread;
         Vec3 dir = Vec3.directionFromRotation(p.getXRot(), p.getYRot() + off);
         shot(p, s, ev, mult, dir, ev.f("damage", 3.0F));
      }
   }

   private static void orbs(ServerPlayer p, ActionDef.Event ev, float mult) {
      List<LivingEntity> targets = new ArrayList<>(foesNear(p, p.position(), ev.f("range", 16.0F)));
      if (targets.isEmpty()) {
         return;
      }

      targets.sort(Comparator.comparingDouble(e -> e.distanceToSqr(p)));
      int n = Math.max(1, (int)ev.f("count", 4.0F));
      int step = Math.max(1, (int)ev.f("step", 2.0F));
      float dmg = ev.f("damage", 3.0F) * mult;
      String pk = ev.s("particle", "light");
      float sky = ev.f("sky", 0.0F);
      for (int i = 0; i < n; i++) {
         LivingEntity e = targets.get(i % targets.size());
         AddonState.later(p.getServer(), i * step, () -> {
            if (e.isAlive() && p.isAlive()) {
               trail(lv(p), pk, sky > 0.0F ? mid(e).add(0.0, (double)sky, 0.0) : p.getEyePosition().subtract(0.0, 0.3, 0.0), mid(e), 0.5);
               puff(lv(p), pk, mid(e), 8, 0.25, 0.08);
               CombatServer.applyHit(p, null, null, dmg, ev.f("knockback", 0.4F), 0.1F, (int)ev.f("stagger", 8.0F), (int)ev.f("hitstop", 2.0F), e, mid(e), 0);
               int burn = (int)ev.f("burn", 0.0F);
               if (burn > 0 && e.isAlive()) {
                  e.setRemainingFireTicks(Math.max(e.getRemainingFireTicks(), burn));
               }
            }
         });
      }
   }

   private static void dash(ServerPlayer p, ActionState s, ActionDef.Event ev, float mult) {
      Vec3 look = p.getLookAngle();
      Vec3 dir = new Vec3(look.x, 0.0, look.z);
      if (dir.lengthSqr() < 1.0E-4) {
         return;
      }

      dir = dir.normalize();
      float dist = ev.f("distance", 8.0F);
      Vec3 start = p.position();
      Vec3 pos = start;
      for (double d = 0.5; d <= (double)dist; d += 0.5) {
         Vec3 np = start.add(dir.scale(d));
         AABB bb = p.getBoundingBox().move(np.subtract(start));
         if (!p.level().noCollision(p, bb)) {
            break;
         }

         pos = np;
      }

      float dmg = ev.f("damage", 5.0F) * mult;
      Vec3 end = pos;
      for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(2.0), x -> foe(p, x))) {
         Vec3 m = e.position();
         Vec3 seg = end.subtract(start);
         double len2 = Math.max(1.0E-4, seg.lengthSqr());
         double t = Mth.clamp(m.subtract(start).dot(seg) / len2, 0.0, 1.0);
         if (start.add(seg.scale(t)).distanceTo(m) <= 1.8 + (double)e.getBbWidth() * 0.5) {
            hit(p, s, e, dmg, ev, 1);
         }
      }

      String pk = ev.s("particle", "light");
      trail(lv(p), pk, start.add(0.0, 1.0, 0.0), end.add(0.0, 1.0, 0.0), 0.4);
      p.connection.teleport(end.x, end.y, end.z, p.getYRot(), p.getXRot());
      puff(lv(p), pk, end.add(0.0, 1.0, 0.0), 14, 0.4, 0.1);
   }

   // ------------------------------------------------------------------ support
   private static void buff(ServerPlayer p, ActionDef.Event ev) {
      int t = (int)ev.f("ticks", 100.0F);
      add(p, MobEffects.DAMAGE_RESISTANCE, t, (int)ev.f("resist", 0.0F));
      add(p, MobEffects.DAMAGE_BOOST, t, (int)ev.f("strength", 0.0F));
      add(p, MobEffects.MOVEMENT_SPEED, t, (int)ev.f("speed", 0.0F));
      add(p, MobEffects.REGENERATION, t, (int)ev.f("regen", 0.0F));
      add(p, MobEffects.ABSORPTION, t, (int)ev.f("absorb", 0.0F));
      float heal = ev.f("heal", 0.0F);
      if (heal > 0.0F) {
         p.heal(heal);
      }

      if (ev.b("cleanse", false)) {
         for (MobEffectInstance i : new ArrayList<>(p.getActiveEffects())) {
            if (i.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
               p.removeEffect(i.getEffect());
            }
         }

         p.removeEffect(ModEffects.BOUND);
      }
   }

   private static void add(ServerPlayer p, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> eff, int ticks, int level) {
      if (level > 0) {
         p.addEffect(new MobEffectInstance(eff, ticks, level - 1, false, true));
      }
   }

   private static void strip(ServerPlayer p, ActionDef.Event ev) {
      float r = ev.f("radius", 6.0F);
      int t = (int)ev.f("ticks", 120.0F);
      for (LivingEntity e : foesNear(p, p.position(), r)) {
         for (MobEffectInstance i : new ArrayList<>(e.getActiveEffects())) {
            if (i.getEffect().value().isBeneficial()) {
               e.removeEffect(i.getEffect());
            }
         }

         e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, t, 0, false, true));
         puff(lv(p), "dark", mid(e), 6, 0.3, 0.05);
      }
   }

   // ------------------------------------------------------------------ crowd control
   private static void bind(ServerPlayer p, ActionDef.Event ev, float mult) {
      float range = ev.f("range", 12.0F);
      double cos = Math.cos(Math.toRadians(ev.f("cone", 60.0F) * 0.5F));
      Vec3 look = p.getLookAngle();
      float dmg = ev.f("damage", 3.0F) * mult;
      String pk = ev.s("particle", "dark");
      for (LivingEntity e : foesNear(p, p.position(), range)) {
         Vec3 to = mid(e).subtract(p.getEyePosition());
         if (to.length() < 1.5 || to.normalize().dot(look) >= cos) {
            int t = HardCc.ticks(e, (int)ev.f("ticks", 40.0F), false);
            if (t > 0) {
               e.addEffect(new MobEffectInstance(ModEffects.BOUND, t, 0, false, false, false));
            }

            float pullV = ev.f("pull", 0.0F);
            if (pullV > 0.0F) {
               Vec3 v = p.position().subtract(e.position()).normalize().scale((double)pullV);
               e.setDeltaMovement(v.x, 0.15, v.z);
               e.hurtMarked = true;
            }

            trail(lv(p), pk, p.getEyePosition().subtract(0.0, 0.3, 0.0), mid(e), 0.4);
            CombatServer.applyHit(p, null, null, dmg, 0.0F, 0.0F, 10, 1, e, mid(e), 0);
         }
      }
   }

   private static void pull(ServerPlayer p, ActionDef.Event ev, float mult) {
      float range = ev.f("range", 10.0F);
      float str = ev.f("strength", 1.0F);
      float dmg = ev.f("damage", 0.0F) * mult;
      String pk = ev.s("particle", "moon");
      boolean chainedOnly = ev.b("chained", false);
      AddonState.Chain ch = AddonState.CHAINS.get(p.getUUID());
      for (LivingEntity e : foesNear(p, p.position(), range)) {
         if (chainedOnly && (ch == null || !ch.target.equals(e.getUUID()))) {
            continue;
         }

         Vec3 v = p.position().subtract(e.position());
         Vec3 flat = new Vec3(v.x, 0.0, v.z);
         if (flat.lengthSqr() > 1.0E-4) {
            flat = flat.normalize().scale((double)str);
         }

         e.setDeltaMovement(flat.x, 0.25, flat.z);
         e.hurtMarked = true;
         trail(lv(p), pk, mid(e), p.getEyePosition().subtract(0.0, 0.3, 0.0), 0.5);
         if (dmg > 0.0F) {
            CombatServer.applyHit(p, null, null, dmg, 0.0F, 0.0F, 8, 1, e, mid(e), 0);
         }
      }
   }

   // ------------------------------------------------------------------ Solene: mana zone
   private static void zone(ServerPlayer p, ActionDef.Event ev, float mult) {
      float r = ev.f("radius", 8.0F);
      int ticks = (int)ev.f("ticks", 200.0F);
      AddonState.ZONES.put(
         p.getUUID(),
         new AddonState.Zone(p.level().dimension(), p.position(), r, p.getServer().getTickCount() + ticks, ev.f("damage", 2.0F) * mult, Math.max(4, (int)ev.f("interval", 20.0F)), ev.s("kind", "sunmoon"))
      );
      p.displayClientMessage(Component.translatable("message.cloveraddon.zone_open"), true);
      for (int i = 0; i < 48; i++) {
         double a = Math.PI * 2.0 * (double)i / 48.0;
         Vec3 at = p.position().add(Math.cos(a) * (double)r, 0.2, Math.sin(a) * (double)r);
         puff(lv(p), i % 2 == 0 ? "sun" : "moon", at, 2, 0.1, 0.02);
      }
   }

   private static void zoneStrike(ServerPlayer p, ActionState s, ActionDef.Event ev, float mult) {
      AddonState.Zone z = AddonState.ZONES.get(p.getUUID());
      Vec3 origin = z != null ? z.center() : p.position();
      double reach = z != null ? (double)z.radius() + 2.0 : (double)ev.f("range", 12.0F);
      reach = Math.max(reach, 6.0);
      LivingEntity best = null;
      double bd = Double.MAX_VALUE;
      for (LivingEntity e : foesNear(p, origin, reach)) {
         double d = e.distanceToSqr(p);
         if (d < bd) {
            bd = d;
            best = e;
         }
      }

      if (best == null) {
         return;
      }

      Vec3 dir = best.position().subtract(p.position());
      dir = new Vec3(dir.x, 0.0, dir.z);
      dir = dir.lengthSqr() < 1.0E-4 ? p.getLookAngle() : dir.normalize();
      Vec3 dest = best.position().add(dir.scale(1.3));
      if (!p.level().noCollision(p, p.getBoundingBox().move(dest.subtract(p.position())))) {
         dest = best.position().subtract(dir.scale(1.3));
      }

      trail(lv(p), "sun", p.position().add(0.0, 1.0, 0.0), dest.add(0.0, 1.0, 0.0), 0.4);
      p.connection.teleport(dest.x, dest.y, dest.z, p.getYRot(), p.getXRot());
      float dmg = ev.f("damage", 8.0F) * mult * (z != null ? 1.5F : 1.0F);
      hit(p, s, best, dmg, ev, 1);
      puff(lv(p), "moon", mid(best), 16, 0.4, 0.12);
   }

   private static void zoneCollapse(ServerPlayer p, ActionState s, ActionDef.Event ev, float mult) {
      AddonState.Zone z = AddonState.ZONES.remove(p.getUUID());
      float dmg = ev.f("damage", 20.0F) * mult;
      if (z == null) {
         Vec3 c = ahead(p, 3.0F, 1.0F);
         for (LivingEntity e : foesNear(p, c, 4.0)) {
            hit(p, s, e, dmg * 0.4F, ev, 1);
         }

         puff(lv(p), "sun", c, 30, 1.2, 0.15);
         return;
      }

      for (LivingEntity e : foesNear(p, z.center(), (double)z.radius())) {
         hit(p, s, e, dmg, ev, 2);
      }

      for (int i = 0; i < 10; i++) {
         double a = Math.PI * 2.0 * (double)i / 10.0;
         Vec3 at = z.center().add(Math.cos(a) * (double)z.radius() * 0.7, 0.5, Math.sin(a) * (double)z.radius() * 0.7);
         puff(lv(p), i % 2 == 0 ? "sun" : "moon", at, 20, 0.8, 0.2);
      }

      lv(p).sendParticles(ParticleTypes.EXPLOSION_EMITTER, z.center().x, z.center().y + 0.5, z.center().z, 3, 1.5, 0.2, 1.5, 0.0);
   }

   // ------------------------------------------------------------------ Magna: soul chain
   private static void soulChain(ServerPlayer p, ActionState s, ActionDef.Event ev, float mult) {
      Vec3 look = p.getLookAngle();
      float range = ev.f("range", 22.0F);
      LivingEntity best = null;
      double bd = Double.MAX_VALUE;
      for (LivingEntity e : foesNear(p, p.position(), range)) {
         Vec3 to = mid(e).subtract(p.getEyePosition());
         double d = to.length();
         if (d > 1.0 && to.scale(1.0 / d).dot(look) > 0.9 && d < bd) {
            bd = d;
            best = e;
         }
      }

      Vec3 from = p.getEyePosition().subtract(0.0, 0.3, 0.0);
      if (best == null) {
         trail(lv(p), "flame", from, from.add(look.scale(10.0)), 0.5);
         return;
      }

      int now = p.getServer().getTickCount();
      AddonState.CHAINS.put(
         p.getUUID(), new AddonState.Chain(best.getUUID(), p.level().dimension(), now + (int)ev.f("ticks", 400.0F), ev.f("cut", 0.5F), ev.f("boost", 1.35F), ev.f("leash", 12.0F))
      );
      trail(lv(p), "flame", from, mid(best), 0.4);
      puff(lv(p), "soul", mid(best), 30, 0.5, 0.1);
      best.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, false, false));
      CombatServer.applyHit(p, null, s, 4.0F * mult, 0.3F, 0.2F, 16, 4, best, mid(best), 1);
      p.displayClientMessage(Component.translatable("message.cloveraddon.chain_linked"), true);
   }

   private static void smash(ServerPlayer p, ActionState s, ActionDef.Event ev, float mult) {
      Vec3 c = ahead(p, 2.2F, 1.0F);
      float r = ev.f("radius", 4.0F);
      AddonState.Chain ch = AddonState.CHAINS.get(p.getUUID());
      for (LivingEntity e : foesNear(p, c, r)) {
         float dmg = ev.f("damage", 20.0F) * mult;
         if (ch != null && ch.target.equals(e.getUUID())) {
            dmg *= 1.5F;
         }

         hit(p, s, e, dmg, ev, 2);
      }

      puff(lv(p), "flame", c, 50, r * 0.4, 0.2);
      lv(p).sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y, c.z, 2, 0.8, 0.2, 0.8, 0.0);
   }

   // ------------------------------------------------------------------ Patri: whip and sword rain
   private static void whip(ServerPlayer p, ActionState s, ActionDef.Event ev, float mult) {
      float r = ev.f("radius", 10.0F);
      float arc = ev.f("arc", 150.0F);
      float dmg = ev.f("damage", 8.0F) * mult;
      String pk = ev.s("particle", "light");
      double half = (double)arc / 2.0;
      float yaw = p.getYRot();
      for (LivingEntity e : foesNear(p, p.position(), r)) {
         Vec3 d = mid(e).subtract(p.position());
         double ang = Math.toDegrees(Math.atan2(-d.x, d.z));
         if (arc >= 359.0F || Math.abs(Mth.wrapDegrees(ang - (double)yaw)) <= half) {
            hit(p, s, e, dmg, ev, 1);
         }
      }

      Vec3 eye = p.getEyePosition().subtract(0.0, 0.4, 0.0);
      int segs = Math.max(6, (int)(arc / 20.0F));
      Vec3 prev = null;
      for (int i = 0; i <= segs; i++) {
         double a = Math.toRadians((double)yaw - half + (double)arc * (double)i / (double)segs);
         Vec3 pt = eye.add(-Math.sin(a) * (double)r * 0.9, 0.1 + 0.5 * Math.sin(Math.PI * (double)i / (double)segs), Math.cos(a) * (double)r * 0.9);
         if (prev != null) {
            trail(lv(p), pk, prev, pt, 0.5);
         }

         if (i % 2 == 0) {
            trail(lv(p), pk, eye, pt, 0.9);
         }

         prev = pt;
      }
   }

   private static void rain(ServerPlayer p, ActionDef.Event ev, float mult) {
      Vec3 c = ahead(p, ev.f("forward", 8.0F), 0.0F);
      float r = ev.f("radius", 7.0F);
      int n = Math.max(1, (int)ev.f("count", 12.0F));
      int span = Math.max(1, (int)ev.f("span", 20.0F));
      float dmg = ev.f("damage", 4.0F) * mult;
      float h = ev.f("height", 9.0F);
      float hr = ev.f("hit_radius", 1.8F);
      String pk = ev.s("particle", "light");
      float kb = ev.f("knockback", 0.4F);
      int stg = (int)ev.f("stagger", 8.0F);
      for (int i = 0; i < n; i++) {
         int delay = i * span / n;
         double a = p.getRandom().nextDouble() * Math.PI * 2.0;
         double rr = Math.sqrt(p.getRandom().nextDouble()) * (double)r;
         Vec3 g = c.add(Math.cos(a) * rr, 0.0, Math.sin(a) * rr);
         AddonState.later(p.getServer(), delay, () -> {
            if (p.isAlive()) {
               ServerLevel l = lv(p);
               trail(l, pk, g.add(0.0, (double)h, 0.0), g, 0.6);
               puff(l, pk, g, 10, 0.3, 0.1);
               l.sendParticles(ParticleTypes.EXPLOSION, g.x, g.y + 0.3, g.z, 1, 0.0, 0.0, 0.0, 0.0);
               for (LivingEntity e : foesNear(p, g, (double)hr)) {
                  CombatServer.applyHit(p, null, null, dmg, kb, 0.1F, stg, 2, e, mid(e), 0);
               }
            }
         });
      }
   }
}
