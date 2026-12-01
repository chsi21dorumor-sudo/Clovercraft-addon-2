package dev.cloveraddon;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/** Clover Craft addon: three new grimoires (Patri, Solene, Magna). */
@Mod(CloverAddon.ID)
public class CloverAddon {
   public static final String ID = "cloveraddon";

   public CloverAddon(IEventBus modBus) {
      AddonItems.ITEMS.register(modBus);
      AddonItems.TABS.register(modBus);
   }
}
