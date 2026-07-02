package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.mcreator.thedulling.entity.GreatDevourerEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent.Post;
import net.minecraftforge.client.event.RenderLivingEvent.Pre;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class GreatDevourerDevourRenderHandler {
   private static final float MIN_DEVOUR_SCALE = 0.08F;
   private static final Set<Integer> PUSHED_RENDER_ENTITIES = new HashSet<>();

   private GreatDevourerDevourRenderHandler() {
   }

   @SubscribeEvent
   public static void onRenderLivingPre(Pre<?, ?> event) {
      LivingEntity victim = event.getEntity();
      if (victim != null && victim.isAlive()) {
         if (!(victim instanceof Player)) {
            GreatDevourerEntity devourer = findDevourerHolding(victim);
            if (devourer != null) {
               float startHealth = devourer.getSyncedDevourStartHealth();
               if (!(startHealth <= 0.0F)) {
                  float healthFrac = Mth.clamp(victim.getHealth() / startHealth, 0.0F, 1.0F);
                  float scale = Mth.lerp(healthFrac, 0.08F, 1.0F);
                  PoseStack pose = event.getPoseStack();
                  pose.pushPose();
                  double yOffset = (double)victim.getBbHeight() * 0.5 * (double)(1.0F - scale);
                  pose.translate(0.0, yOffset, 0.0);
                  pose.scale(scale, scale, scale);
                  PUSHED_RENDER_ENTITIES.add(victim.getId());
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderLivingPost(Post<?, ?> event) {
      if (PUSHED_RENDER_ENTITIES.remove(event.getEntity().getId())) {
         event.getPoseStack().popPose();
      }
   }

   private static GreatDevourerEntity findDevourerHolding(LivingEntity victim) {
      UUID victimUuid = victim.getUUID();

      for (GreatDevourerEntity devourer : victim.level().getEntitiesOfClass(GreatDevourerEntity.class, victim.getBoundingBox().inflate(32.0))) {
         Optional<UUID> held = devourer.getSyncedDevouredTargetUuid();
         if (held.isPresent() && held.get().equals(victimUuid)) {
            return devourer;
         }
      }

      return null;
   }
}
