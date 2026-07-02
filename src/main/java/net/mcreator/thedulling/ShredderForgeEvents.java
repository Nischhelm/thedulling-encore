package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.mcreator.thedullingmixin.LivingEntityExperienceInvoker;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.LootParams.Builder;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class ShredderForgeEvents {
   @SubscribeEvent
   public static void onLivingDrops(LivingDropsEvent event) {
      LivingEntity entity = event.getEntity();
      if (entity.level() instanceof ServerLevel level) {
         if (event.getSource().is(ShredderBlockEntity.SHREDDER_DAMAGE)) {
            if (entity.getPersistentData().getBoolean("TheDullingShredderActive")) {
               if (level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
                  int multiplier = Math.max(2, entity.getPersistentData().getInt("TheDullingShredderLootMultiplier"));
                  Collection<ItemEntity> drops = event.getDrops();
                  List<ItemEntity> originalDrops = new ArrayList<>(drops);

                  for (ItemEntity original : originalDrops) {
                     ShredderBlockEntity.randomizeItemMotion(original, level.random);
                  }

                  for (int i = 1; i < multiplier; i++) {
                     for (ItemEntity original : originalDrops) {
                        ItemStack copy = original.getItem().copy();
                        if (!copy.isEmpty()) {
                           ItemEntity duplicated = new ItemEntity(level, entity.getX(), entity.getY() + 0.6, entity.getZ(), copy);
                           duplicated.setDefaultPickUpDelay();
                           ShredderBlockEntity.randomizeItemMotion(duplicated, level.random);
                           drops.add(duplicated);
                        }
                     }
                  }

                  ResourceLocation specialLoot = ShredderBlockEntity.getSpecialEntityLoot(entity.getType());
                  if (specialLoot != null) {
                     LootParams params = new Builder(level)
                        .withParameter(LootContextParams.THIS_ENTITY, entity)
                        .withParameter(LootContextParams.ORIGIN, entity.position())
                        .withParameter(LootContextParams.DAMAGE_SOURCE, event.getSource())
                        .create(LootContextParamSets.ENTITY);
                     LootTable table = level.getServer().getLootData().getLootTable(specialLoot);
                     List<ItemStack> specialDrops = table.getRandomItems(params);
                     Vec3 origin = new Vec3(entity.getX(), entity.getY() + 0.6, entity.getZ());

                     for (ItemStack stack : specialDrops) {
                        ItemEntity item = new ItemEntity(level, origin.x, origin.y, origin.z, stack.copy());
                        item.setDefaultPickUpDelay();
                        ShredderBlockEntity.randomizeItemMotion(item, level.random);
                        drops.add(item);
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      LivingEntity entity = event.getEntity();
      if (entity.level() instanceof ServerLevel level) {
         if (event.getSource().is(ShredderBlockEntity.SHREDDER_DAMAGE)) {
            if (entity.getPersistentData().getBoolean("TheDullingShredderActive")) {
               if (level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
                  if (!(entity.getKillCredit() instanceof Player)) {
                     int xp = 0;

                     try {
                        xp = ((LivingEntityExperienceInvoker)entity).thedulling$invokeGetExperienceReward();
                     } catch (Throwable var5) {
                     }

                     if (xp > 0) {
                        ExperienceOrb.award(level, entity.position(), xp);
                     }
                  }
               }
            }
         }
      }
   }
}
