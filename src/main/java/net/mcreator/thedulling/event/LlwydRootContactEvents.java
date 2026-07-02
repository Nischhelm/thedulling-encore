package net.mcreator.thedulling.event;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class LlwydRootContactEvents {
   private static final TagKey<EntityType<?>> LLWYD_IMMUNE = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "llwydimmune"));

   @SubscribeEvent
   public static void onLivingTick(LivingTickEvent event) {
      LivingEntity living = event.getEntity();
      if (living != null && living.isAlive()) {
         if (!living.level().isClientSide()) {
            if (living.tickCount % 3 == 0) {
               if (!living.getType().is(LLWYD_IMMUNE)) {
                  if (isTouchingLlwydRoot(living)) {
                     MobEffectInstance current = living.getEffect((MobEffect)ThedullingModMobEffects.LLWYD_CURSE.get());
                     if (current == null || current.getDuration() <= 10) {
                        living.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.LLWYD_CURSE.get(), 40, 0, false, true, true));
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean isTouchingLlwydRoot(LivingEntity living) {
      AABB box = living.getBoundingBox().inflate(0.06);
      int minX = Mth.floor(box.minX);
      int minY = Mth.floor(box.minY);
      int minZ = Mth.floor(box.minZ);
      int maxX = Mth.floor(box.maxX);
      int maxY = Mth.floor(box.maxY);
      int maxZ = Mth.floor(box.maxZ);
      MutableBlockPos cursor = new MutableBlockPos();

      for (int x = minX; x <= maxX; x++) {
         for (int y = minY; y <= maxY; y++) {
            for (int z = minZ; z <= maxZ; z++) {
               cursor.set(x, y, z);
               if (living.level().getBlockState(cursor).is((Block)ThedullingModBlocks.LLWYD_ROOT.get())) {
                  return true;
               }
            }
         }
      }

      return false;
   }
}
