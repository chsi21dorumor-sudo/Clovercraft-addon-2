package dev.cloveraddon;

import com.mojang.brigadier.arguments.StringArgumentType;
import dev.clovercraft.character.CharacterSync;
import dev.clovercraft.combat.CombatServer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = CloverAddon.ID)
public final class AddonEvents {
   private AddonEvents() {
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent.Post e) {
      MinecraftServer server = e.getServer();
      int now = server.getTickCount();
      AddonState.runDue(now);
      tickZones(server, now);
      tickChains(server, now);
   }

   private static void tickZones(MinecraftServer server, int now) {
      Iterator<Map.Entry<UUID, AddonState.Zone>> it = AddonState.ZONES.entrySet().iterator();
      while (it.hasNext()) {
         var en = it.next();
         AddonState.Zone z = en.getValue();
         ServerPlayer owner = server.getPlayerList().getPlayer(en.getKey());
         ServerLevel lv = server.getLevel(z.dim());
         if (owner == null || lv == null || now >= z.endTick() || !owner.isAlive()) {
            it.remove();
            continue;
         }

         if (now % 5 == 0) {
            for (int i = 0; i < 16; i++) {
               double a = Math.PI * 2.0 * (double)i / 16.0 + (double)now * 0.03;
               Vec3 at = z.center().add(Math.cos(a) * (double)z.radius(), 0.15, Math.sin(a) * (double)z.radius());
               AddonMagic.puff(lv, i % 2 == 0 ? ("lunar".equals(z.kind()) ? "moon" : "sun") : "moon", at, 1, 0.05, 0.01);
            }
         }

         if (now % z.interval() != 0) {
            continue;
         }

         boolean inside = owner.level().dimension() == z.dim() && owner.position().distanceTo(z.center()) <= (double)z.radius();
         if (inside && !"lunar".equals(z.kind()) && !"solar".equals(z.kind())) {
            owner.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 50, 0, false, false));
            owner.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 50, 0, false, false));
         }

         for (LivingEntity t : lv.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(z.center(), z.center()).inflate((double)z.radius(), 4.0, (double)z.radius()), x -> AddonMagic.foe(owner, x))) {
            if (t.position().distanceTo(z.center()) > (double)z.radius()) {
               continue;
            }

            CombatServer.applyHit(owner, null, null, z.damage(), 0.1F, 0.05F, 6, 0, t, AddonMagic.mid(t), 0);
            if ("solar".equals(z.kind()) || "sunmoon".equals(z.kind())) {
               t.setRemainingFireTicks(Math.max(t.getRemainingFireTicks(), 40));
            }

            if (!"solar".equals(z.kind())) {
               t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, "lunar".equals(z.kind()) ? 1 : 0, false, false));
            }

            if ("lunar".equals(z.kind())) {
               Vec3 v = z.center().subtract(t.position());
               Vec3 flat = new Vec3(v.x, 0.0, v.z);
               if (flat.lengthSqr() > 1.0E-4) {
                  flat = flat.normalize().scale(0.25);
                  t.setDeltaMovement(t.getDeltaMovement().add(flat.x, 0.0, flat.z));
                  t.hurtMarked = true;
               }
            }
         }
      }
   }

   private static void tickChains(MinecraftServer server, int now) {
      Iterator<Map.Entry<UUID, AddonState.Chain>> it = AddonState.CHAINS.entrySet().iterator();
      while (it.hasNext()) {
         var en = it.next();
         AddonState.Chain ch = en.getValue();
         ServerPlayer owner = server.getPlayerList().getPlayer(en.getKey());
         ServerLevel lv = server.getLevel(ch.dim);
         Entity te = lv == null ? null : lv.getEntity(ch.target);
         if (owner == null || te == null || !(te instanceof LivingEntity t) || !t.isAlive() || !owner.isAlive() || now >= ch.endTick || owner.level() != lv) {
            if (owner != null) {
               owner.displayClientMessage(Component.translatable("message.cloveraddon.chain_broke"), true);
            }

            it.remove();
            continue;
         }

         Vec3 a = owner.getEyePosition().subtract(0.0, 0.3, 0.0);
         Vec3 b = AddonMagic.mid(t);
         if (now % 3 == 0) {
            AddonMagic.trail(lv, "soul", a, b, 0.7);
         }

         double dist = a.distanceTo(b);
         if (dist > (double)ch.leash) {
            Vec3 v = owner.position().subtract(t.position());
            Vec3 flat = new Vec3(v.x, 0.0, v.z);
            if (flat.lengthSqr() > 1.0E-4) {
               flat = flat.normalize().scale(0.3);
               t.setDeltaMovement(t.getDeltaMovement().add(flat.x, 0.05, flat.z));
               t.hurtMarked = true;
            }

            if (++ch.strain % 20 == 0) {
               t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0, false, false));
               CombatServer.applyHit(owner, null, null, 1.5F, 0.0F, 0.0F, 0, 0, t, b, 0);
            }

            if (dist > (double)ch.leash * 3.0) {
               it.remove();
            }
         } else if (ch.strain > 0) {
            ch.strain--;
         }
      }
   }

   @SubscribeEvent
   public static void onDamage(LivingIncomingDamageEvent e) {
      if (AddonState.CHAINS.isEmpty()) {
         return;
      }

      Entity attacker = e.getSource().getEntity();
      if (attacker == null) {
         return;
      }

      for (var en : new ArrayList<>(AddonState.CHAINS.entrySet())) {
         AddonState.Chain ch = en.getValue();
         if (attacker.getUUID().equals(ch.target)) {
            e.setAmount(e.getAmount() * ch.cut);
         } else if (e.getEntity().getUUID().equals(ch.target) && attacker.getUUID().equals(en.getKey())) {
            e.setAmount(e.getAmount() * ch.boost);
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
      AddonState.CHAINS.remove(e.getEntity().getUUID());
      AddonState.ZONES.remove(e.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent e) {
      e.getDispatcher().register(
         Commands.literal("cloveraddon")
            .requires(s -> s.hasPermission(2))
            .then(
               Commands.literal("bind")
                  .then(
                     Commands.argument("character", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(AddonCharacters.IDS, b))
                        .executes(ctx -> {
                           CommandSourceStack src = ctx.getSource();
                           String id = StringArgumentType.getString(ctx, "character");
                           if (!AddonCharacters.is(id)) {
                              src.sendFailure(Component.translatable("command.cloveraddon.unknown", id));
                              return 0;
                           }

                           ServerPlayer p = src.getPlayerOrException();
                           CharacterSync.bind(p, id);
                           src.sendSuccess(() -> Component.translatable("command.cloveraddon.bound", id), false);
                           return 1;
                        })
                  )
            )
      );
   }
}
