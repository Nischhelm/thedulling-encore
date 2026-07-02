package net.mcreator.thedulling.event;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.mcreator.thedulling.block.entity.LootBlockBlockEntity;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class BossLootBlockEvents {
   private static final TagKey<EntityType<?>> BOSS_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "boss"));
   private static final Map<UUID, BossLootBlockEvents.PendingBossLoot> PENDING = new HashMap<>();
   private static final HashSet<UUID> HANDLED_BOSSES = new HashSet<>();
   private static final long PENDING_DELAY_TICKS = 4L;

   @SubscribeEvent(
      priority = EventPriority.LOWEST,
      receiveCanceled = true
   )
   public static void onLivingDrops(LivingDropsEvent event) {
      LivingEntity entity = event.getEntity();
      if (entity.level() instanceof ServerLevel level) {
         if (shouldUseLootBlock(entity)) {
            if (!HANDLED_BOSSES.contains(entity.getUUID())) {
               List<ItemStack> capturedLoot = new ArrayList<>();

               for (ItemEntity itemEntity : event.getDrops()) {
                  if (itemEntity != null) {
                     ItemStack stack = itemEntity.getItem();
                     if (!stack.isEmpty()) {
                        capturedLoot.add(stack.copy());
                     }
                  }
               }

               if (!capturedLoot.isEmpty()) {
                  BossLootBlockEvents.PendingBossLoot pending = getOrCreatePending(entity, level);
                  pending.bossName = entity.getDisplayName().copy();
                  pending.origin = entity.blockPosition();
                  pending.expireGameTime = Math.max(pending.expireGameTime, level.getGameTime() + 4L);
                  pending.loot.clear();
                  pending.loot.addAll(capturedLoot);
                  pending.hasRealItemLoot = true;
                  event.setCanceled(true);
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST,
      receiveCanceled = true
   )
   public static void onLivingExperienceDrop(LivingExperienceDropEvent event) {
      LivingEntity entity = event.getEntity();
      if (entity.level() instanceof ServerLevel level) {
         if (shouldUseLootBlock(entity)) {
            if (!HANDLED_BOSSES.contains(entity.getUUID())) {
               BossLootBlockEvents.PendingBossLoot pending = PENDING.get(entity.getUUID());
               if (pending != null && pending.hasRealItemLoot) {
                  pending.bossName = entity.getDisplayName().copy();
                  pending.origin = entity.blockPosition();
                  pending.storedXp = Math.max(0, event.getDroppedExperience());
                  pending.expireGameTime = Math.max(pending.expireGameTime, level.getGameTime() + 4L);
                  event.setDroppedExperience(0);
                  event.setCanceled(true);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         Iterator<Entry<UUID, BossLootBlockEvents.PendingBossLoot>> it = PENDING.entrySet().iterator();

         while (it.hasNext()) {
            Entry<UUID, BossLootBlockEvents.PendingBossLoot> entry = it.next();
            UUID bossId = entry.getKey();
            BossLootBlockEvents.PendingBossLoot pending = entry.getValue();
            if (pending.level != null && pending.level.getServer() != null) {
               if (pending.level.getGameTime() >= pending.expireGameTime) {
                  placeLootBlockOnce(pending);
                  HANDLED_BOSSES.add(bossId);
                  it.remove();
               }
            } else {
               HANDLED_BOSSES.add(bossId);
               it.remove();
            }
         }
      }
   }

   private static boolean shouldUseLootBlock(LivingEntity entity) {
      if (!entity.getType().is(BOSS_TAG)) {
         return false;
      } else {
         ResourceLocation lootTable = entity.getLootTable();
         return lootTable != null && !BuiltInLootTables.EMPTY.equals(lootTable);
      }
   }

   private static BossLootBlockEvents.PendingBossLoot getOrCreatePending(LivingEntity entity, ServerLevel level) {
      return PENDING.computeIfAbsent(entity.getUUID(), id -> {
         BossLootBlockEvents.PendingBossLoot pending = new BossLootBlockEvents.PendingBossLoot();
         pending.level = level;
         pending.origin = entity.blockPosition();
         pending.bossName = entity.getDisplayName().copy();
         pending.expireGameTime = level.getGameTime() + 4L;
         return pending;
      });
   }

   private static void placeLootBlockOnce(BossLootBlockEvents.PendingBossLoot pending) {
      if (pending.level != null && pending.origin != null) {
         if (pending.hasRealItemLoot && !pending.loot.isEmpty()) {
            ServerLevel level = pending.level;
            BlockPos pos = findPlacementPos(level, pending.origin);
            if (pos != null) {
               boolean placed = level.setBlock(pos, ((Block)ThedullingModBlocks.LOOT_BLOCK.get()).defaultBlockState(), 3);
               if (placed) {
                  if (level.getBlockEntity(pos) instanceof LootBlockBlockEntity lootBe) {
                     lootBe.setBossLoot(pending.bossName, pending.loot, pending.storedXp);
                  } else {
                     level.removeBlock(pos, false);
                  }
               }
            }
         }
      }
   }

   private static BlockPos findPlacementPos(ServerLevel level, BlockPos origin) {
      BlockPos[] quickChecks = new BlockPos[]{origin, origin.above(), origin.above(2), origin.below()};

      for (BlockPos pos : quickChecks) {
         if (canPlaceNewLootBlockAt(level, pos)) {
            return pos.immutable();
         }
      }

      for (int radius = 1; radius <= 3; radius++) {
         for (int dy = 0; dy <= 2; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
               for (int dz = -radius; dz <= radius; dz++) {
                  if (Math.abs(dx) == radius || Math.abs(dz) == radius) {
                     BlockPos posx = origin.offset(dx, dy, dz);
                     if (canPlaceNewLootBlockAt(level, posx)) {
                        return posx.immutable();
                     }
                  }
               }
            }
         }
      }

      return null;
   }

   private static boolean canPlaceNewLootBlockAt(ServerLevel level, BlockPos pos) {
      if (!level.hasChunkAt(pos)) {
         return false;
      } else {
         BlockState state = level.getBlockState(pos);
         if (state.is((Block)ThedullingModBlocks.LOOT_BLOCK.get())) {
            return false;
         } else {
            return level.getBlockEntity(pos) != null ? false : state.canBeReplaced();
         }
      }
   }

   private static class PendingBossLoot {
      private ServerLevel level;
      private BlockPos origin;
      private Component bossName = Component.literal("Unknown Boss");
      private final List<ItemStack> loot = new ArrayList<>();
      private int storedXp = 0;
      private long expireGameTime = 0L;
      private boolean hasRealItemLoot = false;
   }
}
