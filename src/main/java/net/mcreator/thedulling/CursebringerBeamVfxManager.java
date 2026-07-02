package net.mcreator.thedulling;

import net.mcreator.thedulling.network.CurseBeamVfxS2CPacket;
import net.mcreator.thedulling.network.CurseChargeVfxS2CPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

public final class CursebringerBeamVfxManager {
   private CursebringerBeamVfxManager() {
   }

   public static void startCharge(ServerLevel level, LivingEntity caster, int durationTicks) {
      if (level != null && caster != null && durationTicks > 0) {
         DullingNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> caster), new CurseChargeVfxS2CPacket(caster.getId(), durationTicks));
      }
   }

   public static void stopCharge(ServerLevel level, LivingEntity caster) {
      if (level != null && caster != null) {
         DullingNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> caster), new CurseChargeVfxS2CPacket(caster.getId(), 0));
      }
   }

   public static void fireBeam(ServerLevel level, LivingEntity caster, LivingEntity target, int durationTicks) {
      if (level != null && caster != null && target != null && durationTicks > 0) {
         Vec3 from = caster.position().add(0.0, (double)caster.getBbHeight() * 0.65, 0.0);
         Vec3 to = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
         DullingNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> caster), new CurseBeamVfxS2CPacket(from, to, durationTicks));
      }
   }
}
