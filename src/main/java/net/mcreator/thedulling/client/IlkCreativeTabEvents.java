package net.mcreator.thedulling.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.mcreator.thedulling.init.ThedullingModTabs;
import net.mcreator.thedulling.item.IlkItem;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public class IlkCreativeTabEvents {
   private static List<ItemStack> CACHED_ILKS = null;

   @SubscribeEvent
   public static void buildContents(BuildCreativeModeTabContentsEvent event) {
      if (event.getTab() == ThedullingModTabs.CREATURE_ILK.get()) {
         Level level = Minecraft.getInstance().level;
         if (level != null) {
            if (CACHED_ILKS == null) {
               CACHED_ILKS = buildIlkCache(level);
            }

            for (ItemStack stack : CACHED_ILKS) {
               event.accept(stack.copy());
            }
         }
      }
   }

   private static List<ItemStack> buildIlkCache(Level level) {
      List<EntityType<?>> types = new ArrayList<>(ForgeRegistries.ENTITY_TYPES.getValues());
      types.sort(Comparator.comparing(typex -> {
         ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(typex);
         return key != null ? key.toString() : "";
      }));
      List<ItemStack> result = new ArrayList<>();

      for (EntityType<?> type : types) {
         if (shouldInclude(type, level)) {
            ItemStack ilk = IlkItem.createStoredIlk(type);
            if (!ilk.isEmpty()) {
               result.add(ilk);
            }
         }
      }

      return result;
   }

   private static boolean shouldInclude(EntityType<?> type, Level level) {
      if (type == null) {
         return false;
      } else {
         ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(type);
         if (key == null) {
            return false;
         } else {
            try {
               Entity entity = type.create(level);
               return !(entity instanceof LivingEntity) ? false : !(entity instanceof Player);
            } catch (Throwable var4) {
               return false;
            }
         }
      }
   }
}
