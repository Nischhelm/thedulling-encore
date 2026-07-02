package net.mcreator.thedullingmixin.client;

import net.mcreator.thedulling.InfectionClientState;
import net.mcreator.thedulling.InfectionStateData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({LivingEntityRenderer.class})
public abstract class DullingVillagerAlwaysShakingMixin {
   @Inject(
      method = {"isShaking(Lnet/minecraft/world/entity/LivingEntity;)Z"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void thedulling$forceVillagerShake(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
      if (entity instanceof Villager) {
         if (isInfectionActiveClient()) {
            cir.setReturnValue(true);
         }
      }
   }

   private static boolean isInfectionActiveClient() {
      Minecraft mc = Minecraft.getInstance();
      if (mc == null) {
         return false;
      } else {
         try {
            MinecraftServer srv = mc.getSingleplayerServer();
            if (srv != null) {
               ServerLevel overworld = srv.getLevel(Level.OVERWORLD);
               if (overworld != null) {
                  return InfectionStateData.isInfectionActive(overworld);
               }
            }
         } catch (Throwable var3) {
         }

         return InfectionClientState.isActive();
      }
   }
}
