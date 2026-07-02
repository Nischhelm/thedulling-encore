package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.item.SavantArmorItem;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({LivingEntity.class})
public abstract class SavantHelmetDodgeMixin {
   private static final int DODGE_CHANCE = 4;
   private static final int COOLDOWN_TICKS = 5;
   private static final String NBT_DODGE_UNTIL_TICK = "thedulling_savant_dodge_until";

   @Inject(
      method = {"hurt"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void thedulling$savantHelmetDodge(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
      Object ob = this;
      LivingEntity self = (LivingEntity)ob;
      if (!self.level().isClientSide()) {
         if (!(amount <= 0.0F)) {
            ItemStack head = self.getItemBySlot(EquipmentSlot.HEAD);
            if (head.getItem() instanceof SavantArmorItem.Helmet) {
               if (self instanceof Player p && (p.isCreative() || p.isSpectator())) {
                  return;
               }

               if (self.invulnerableTime <= 0) {
                  Entity attacker = source.getEntity();
                  if (attacker instanceof LivingEntity) {
                     Entity direct = source.getDirectEntity();
                     if (direct == null || direct == attacker) {
                        if (attacker instanceof Mob mob) {
                           LivingEntity tgt = mob.getTarget();
                           if (tgt != null && tgt != self) {
                              return;
                           }
                        }

                        long now = self.level().getGameTime();
                        long until = self.getPersistentData().getLong("thedulling_savant_dodge_until");
                        if (now >= until) {
                           if (self.getRandom().nextInt(4) == 0) {
                              self.getPersistentData().putLong("thedulling_savant_dodge_until", now + 5L);
                              if (self.level() instanceof ServerLevel sl) {
                                 SimpleParticleType eye = (SimpleParticleType)ForgeRegistries.PARTICLE_TYPES
                                    .getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "eye"));
                                 if (eye != null) {
                                    sl.sendParticles(eye, self.getX(), self.getEyeY() - 0.1, self.getZ(), 10, 0.25, 0.25, 0.25, 0.01);
                                 }

                                 sl.playSound(null, self.getX(), self.getY(), self.getZ(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 1.0F, 1.5F);
                              }

                              cir.setReturnValue(false);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
