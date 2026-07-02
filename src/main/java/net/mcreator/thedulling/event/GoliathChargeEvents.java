package net.mcreator.thedulling.event;

import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.entity.GoliathEntity;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class GoliathChargeEvents {
   private static final double GOLIATH_DEATH_CHARGE_RADIUS = 9.0;
   private static final double GOLIATH_DEATH_CHARGE_RADIUS_SQR = 81.0;

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      LivingEntity dead = event.getEntity();
      if (dead.level() instanceof ServerLevel serverLevel) {
         AABB var7 = dead.getBoundingBox().inflate(9.0);

         for (GoliathEntity goliath : serverLevel.getEntitiesOfClass(
            GoliathEntity.class, var7, goliathx -> goliathx.isAlive() && goliathx.distanceToSqr(dead) <= 81.0 && isDeadEntityEnemyOfGoliath(goliathx, dead)
         )) {
            goliath.addGoliathChargePoints(1);
         }
      }
   }

   private static boolean isDeadEntityEnemyOfGoliath(GoliathEntity source, LivingEntity target) {
      if (source == null || target == null) {
         return false;
      } else if (target == source) {
         return false;
      } else if (target.getType() == source.getType()) {
         return false;
      } else if (NoTargetNamespaceData.isEntityBlocked(source.level(), target)) {
         return false;
      } else {
         if (target instanceof Mob mob && VeilMindControl.isVeiled(mob)) {
            return false;
         }

         return target.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            ? target.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
            : true;
      }
   }
}
