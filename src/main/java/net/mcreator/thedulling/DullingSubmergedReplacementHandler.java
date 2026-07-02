package net.mcreator.thedulling;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.mcreator.thedulling.util.DullingEntityTypeTags;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling"
)
public class DullingSubmergedReplacementHandler {
   private static final int DESPAWN_DELAY_TICKS = 600;
   private static final int CHECK_INTERVAL_TICKS = 20;
   private static final Map<UUID, Integer> submergedTicks = new HashMap<>();
   private static final TagKey<EntityType<?>> DULL_TAG_MINECRAFT = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "submerge"));
   private static final TagKey<EntityType<?>> DULL_TAG_MOD = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "dull"));
   private static final Set<String> SPECIAL_EXCEPTION_DULL_TYPES = Set.of(
      "stain",
      "warpmind",
      "terracube",
      "dullwyrm_head",
      "dullwyrm_body",
      "sycophant",
      "warble",
      "harvester",
      "retribute",
      "exploding_pillar",
      "dullcube",
      "colossus",
      "terraformer",
      "umbraphile",
      "skycaller",
      "the_incredidull",
      "bone_hoarder",
      "dull_priest",
      "priest_reliquary",
      "veil",
      "meteor",
      "yvxz",
      "prophet",
      "the_adapticon",
      "probe",
      "demigod"
   );

   private static boolean isSpecialExceptionDullType(Mob mob) {
      ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
      if (key == null) {
         return false;
      } else {
         String path = key.getPath().toLowerCase(Locale.ROOT);
         return SPECIAL_EXCEPTION_DULL_TYPES.contains(path);
      }
   }

   @SubscribeEvent
   public static void onLivingTick(LivingTickEvent event) {
      LivingEntity ent = event.getEntity();
      if (ent.level() instanceof ServerLevel level) {
         if (ent instanceof Mob mob) {
            if (mob.tickCount % 20 == 0) {
               if (DullingMobSpawnHandler.isAquaticReplacementType(level, mob.getType())) {
                  submergedTicks.remove(mob.getUUID());
               } else if (!isDullTagged(mob)) {
                  submergedTicks.remove(mob.getUUID());
               } else if (DullingEntityTypeTags.isSpecial(mob)) {
                  submergedTicks.remove(mob.getUUID());
               } else {
                  boolean fullySubmergedInWater = isFullySubmergedInWater(level, mob);
                  UUID id = mob.getUUID();
                  if (!fullySubmergedInWater) {
                     submergedTicks.remove(id);
                  } else {
                     int t = submergedTicks.getOrDefault(id, 0) + 20;
                     if (t < 600) {
                        submergedTicks.put(id, t);
                     } else {
                        submergedTicks.remove(id);
                        int tier = DullingWorldData.get(level).getInfectionTier();
                        RandomSource random = level.getRandom();
                        EntityType<? extends Mob> replacementType = DullingMobSpawnHandler.pickAquaticReplacementForTier0to4(level, tier, random);
                        if (replacementType != null) {
                           Mob replacement = (Mob)replacementType.create(level);
                           if (replacement != null) {
                              BlockPos pos = mob.blockPosition();
                              replacement.moveTo(mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), mob.getXRot());
                              replacement.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.NATURAL, null, null);
                              level.addFreshEntity(replacement);
                              mob.discard();
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onEntityLeave(EntityLeaveLevelEvent event) {
      if (event.getEntity() instanceof LivingEntity le) {
         submergedTicks.remove(le.getUUID());
      }
   }

   private static boolean isDullTagged(Mob mob) {
      EntityType<?> type = mob.getType();
      return type.is(DULL_TAG_MINECRAFT) || type.is(DULL_TAG_MOD);
   }

   private static boolean isFullySubmergedInWater(ServerLevel level, LivingEntity e) {
      BlockPos feet = e.blockPosition();
      BlockPos eyes = BlockPos.containing(e.getX(), e.getEyeY(), e.getZ());
      return level.getFluidState(feet).is(FluidTags.WATER) && level.getFluidState(eyes).is(FluidTags.WATER);
   }
}
