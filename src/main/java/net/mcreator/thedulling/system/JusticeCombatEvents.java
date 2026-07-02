package net.mcreator.thedulling.system;

import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.mcreator.thedulling.item.JusticeItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   bus = Bus.FORGE
)
public final class JusticeCombatEvents {
   private static final String PRIMARY_TARGET_ID = "thedulling:justice_primary_target_id";
   private static final String PRIMARY_TARGET_TICK = "thedulling:justice_primary_target_tick";

   private JusticeCombatEvents() {
   }

   @SubscribeEvent
   public static void onAttackEntity(AttackEntityEvent e) {
      Player p = e.getEntity();
      if (!p.level().isClientSide) {
         if (p.getMainHandItem().getItem() instanceof JusticeItem) {
            if (e.getTarget() instanceof LivingEntity le) {
               long var5 = p.level().getGameTime();
               p.getPersistentData().putInt("thedulling:justice_primary_target_id", le.getId());
               p.getPersistentData().putLong("thedulling:justice_primary_target_tick", var5);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent e) {
      LivingEntity target = e.getEntity();
      if (!target.level().isClientSide) {
         if (target.level() instanceof ServerLevel sl) {
            if (e.getSource().getEntity() instanceof Player p) {
               if (e.getSource().getDirectEntity() == p) {
                  if (p.getMainHandItem().getItem() instanceof JusticeItem) {
                     long now = sl.getGameTime();
                     if (p.getPersistentData().getLong("thedulling:justice_primary_target_tick") == now) {
                        if (p.getPersistentData().getInt("thedulling:justice_primary_target_id") == target.getId()) {
                           JusticeSlashManager.tryStartWave((ServerLevel)p.level(), p, false);
                           target.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.CONDEMNATION.get(), 100, 0, false, false, true));
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
