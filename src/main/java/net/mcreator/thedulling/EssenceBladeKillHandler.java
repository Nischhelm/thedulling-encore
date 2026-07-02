package net.mcreator.thedulling;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.mcreator.thedulling.entity.EssenceRuneEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.item.EssenceBladeItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling"
)
public final class EssenceBladeKillHandler {
   private static final int RUNE_COOLDOWN_TICKS = 200;
   private static final float MIN_TARGET_MAX_HEALTH = 16.0F;
   private static final Map<UUID, Long> NEXT_RUNE_SPAWN_TICK = new HashMap<>();

   private EssenceBladeKillHandler() {
   }

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      LivingEntity slain = event.getEntity();
      if (slain.level() instanceof ServerLevel level) {
         if (!(slain.getMaxHealth() < 16.0F)) {
            if (event.getSource().getEntity() instanceof LivingEntity attacker) {
               ItemStack weapon = attacker.getMainHandItem();
               if (weapon.getItem() instanceof EssenceBladeItem) {
                  long gameTime = level.getGameTime();
                  UUID attackerId = attacker.getUUID();
                  long nextAllowedTick = NEXT_RUNE_SPAWN_TICK.getOrDefault(attackerId, 0L);
                  if (gameTime >= nextAllowedTick) {
                     EssenceRuneEntity rune = (EssenceRuneEntity)((EntityType)ThedullingModEntities.ESSENCE_RUNE.get()).create(level);
                     if (rune != null) {
                        rune.moveTo(slain.getX(), slain.getY() + 0.05, slain.getZ(), level.random.nextFloat() * 360.0F, 0.0F);
                        level.addFreshEntity(rune);
                        NEXT_RUNE_SPAWN_TICK.put(attackerId, gameTime + 200L);
                        cleanupOldCooldowns(gameTime);
                     }
                  }
               }
            }
         }
      }
   }

   private static void cleanupOldCooldowns(long gameTime) {
      Iterator<Entry<UUID, Long>> iterator = NEXT_RUNE_SPAWN_TICK.entrySet().iterator();

      while (iterator.hasNext()) {
         Entry<UUID, Long> entry = iterator.next();
         if (gameTime > entry.getValue() + 1200L) {
            iterator.remove();
         }
      }
   }
}
