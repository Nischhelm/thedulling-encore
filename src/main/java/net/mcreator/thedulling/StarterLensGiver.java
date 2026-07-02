package net.mcreator.thedulling;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerEvent.Clone;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling"
)
public class StarterLensGiver {
   private static final String TAG_GOT_LENS = "thedulling_got_lens_of_learning";

   @SubscribeEvent
   public static void onPlayerLoggedIn(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer sp) {
         CompoundTag data = sp.getPersistentData();
         if (!data.getBoolean("thedulling_got_lens_of_learning")) {
            Item lens = (Item)ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "lens_of_learning"));
            if (lens != null && lens != Items.AIR) {
               ItemStack stack = new ItemStack(lens);
               boolean added = sp.getInventory().add(stack);
               if (!added) {
                  sp.drop(stack, false);
               }

               data.putBoolean("thedulling_got_lens_of_learning", true);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerClone(Clone event) {
      CompoundTag oldData = event.getOriginal().getPersistentData();
      event.getEntity().getPersistentData().putBoolean("thedulling_got_lens_of_learning", oldData.getBoolean("thedulling_got_lens_of_learning"));
   }
}
