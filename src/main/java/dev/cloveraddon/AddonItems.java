package dev.cloveraddon;

import dev.clovercraft.character.GrimoireItem;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class AddonItems {
   public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CloverAddon.ID);
   public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CloverAddon.ID);
   public static final Map<String, DeferredItem<? extends Item>> GRIMOIRES = new LinkedHashMap<>();

   static {
      for (String c : AddonCharacters.IDS) {
         GRIMOIRES.put(c, ITEMS.register(c + "_grimoire", () -> new GrimoireItem(c)));
      }
   }

   public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register(
      "main",
      () -> CreativeModeTab.builder()
         .title(Component.translatable("itemGroup.cloveraddon"))
         .icon(() -> new ItemStack(GRIMOIRES.get("patri").get()))
         .displayItems((params, out) -> GRIMOIRES.values().forEach(i -> out.accept(i.get())))
         .build()
   );

   private AddonItems() {
   }
}
