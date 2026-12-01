package dev.cloveraddon;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

/** Client-only accessors, kept in their own class so the server never loads Minecraft's client classes. */
final class ClientBits {
   private ClientBits() {
   }

   static Level level() {
      return Minecraft.getInstance().level;
   }
}
