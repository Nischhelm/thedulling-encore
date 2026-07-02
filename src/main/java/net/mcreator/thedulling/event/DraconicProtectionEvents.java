package net.mcreator.thedulling.event;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class DraconicProtectionEvents {
   private static final int EQUIV_FIRE_PROT_LEVEL_PER_PIECE = 10;
   private static final int INFERNO_TICKS_PER_PIECE = 40;
   private static final int INFERNO_MAX_TICKS = 160;
   private static final int REGEN_TICKS_PER_PIECE = 60;
   private static final int REGEN_MAX_TICKS = 240;
   private static final int REGEN_AMPLIFIER = 1;
   private static final float FIRE_DAMAGE_REDUCTION_PER_LEVEL = 0.08F;
   private static final float FIRE_DAMAGE_REDUCTION_CAP = 0.8F;
   private static final float BURN_REDUCTION_PER_LEVEL = 0.15F;
   private static final int PARTICLE_EVERY_N_TICKS = 2;
   private static final double MOVE_EPS_SQR = 0.0025;
   private static final String NBT_LAST_FIRE_TICKS = "thedulling_draconic_last_fire_ticks";
   private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      LivingEntity victim = event.getEntity();
      int pieces = countDraconicPieces(victim);
      if (pieces > 0) {
         if (event.getSource().is(DamageTypeTags.IS_FIRE)) {
            int totalVirtualLevel = pieces * 10;
            float reduction = Math.min(0.8F, 0.08F * (float)totalVirtualLevel);
            event.setAmount(event.getAmount() * (1.0F - reduction));
         }

         if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != victim) {
            int dur = Math.min(160, pieces * 40);
            InfernoHandler.applyInferno(attacker, dur);
         }
      }
   }

   @SubscribeEvent
   public static void onLivingTick(LivingTickEvent event) {
      LivingEntity ent = event.getEntity();
      if (ent.level() instanceof ServerLevel level) {
         int pieces = countDraconicPieces(ent);
         if (pieces > 0) {
            dampenFireTicks(ent, pieces);
            if (ent.tickCount % 5 == 0 && isStandingInFireBlock(level, ent)) {
               int dur = Math.min(240, pieces * 60);
               MobEffectInstance cur = ent.getEffect(MobEffects.REGENERATION);
               if (cur == null || cur.getAmplifier() < 1 || cur.getDuration() < dur - 10) {
                  ent.addEffect(new MobEffectInstance(MobEffects.REGENERATION, dur, 1, true, true, true));
               }
            }

            if (ent.tickCount % 2 == 0) {
               Vec3 v = ent.getDeltaMovement();
               double hs = v.x * v.x + v.z * v.z;
               if (hs > 0.0025) {
                  spawnArmorFlames(level, ent, v);
               }
            }
         }
      }
   }

   private static void dampenFireTicks(LivingEntity ent, int pieces) {
      CompoundTag tag = ent.getPersistentData();
      int last = tag.getInt("thedulling_draconic_last_fire_ticks");
      int now = ent.getRemainingFireTicks();
      if (now > last) {
         int totalVirtualLevel = pieces * 10;
         float burnReduction = 0.15F * (float)totalVirtualLevel;
         if (burnReduction > 1.0F) {
            burnReduction = 1.0F;
         }

         int reduced = (int)Math.floor((double)((float)now * (1.0F - burnReduction)));
         if (reduced < 0) {
            reduced = 0;
         }

         ent.setRemainingFireTicks(reduced);
         now = reduced;
      }

      tag.putInt("thedulling_draconic_last_fire_ticks", now);
   }

   private static boolean isStandingInFireBlock(ServerLevel level, LivingEntity ent) {
      BlockPos pos = ent.blockPosition();
      BlockState state = level.getBlockState(pos);
      return state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE);
   }

   private static int countDraconicPieces(LivingEntity ent) {
      int pieces = 0;

      for (EquipmentSlot slot : ARMOR_SLOTS) {
         ItemStack stack = ent.getItemBySlot(slot);
         if (!stack.isEmpty()) {
            int lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.DRACONIC_PROTECTION.get(), stack);
            if (lvl > 0) {
               pieces++;
            }
         }
      }

      return pieces;
   }

   private static void spawnArmorFlames(ServerLevel level, LivingEntity ent, Vec3 motion) {
      Vec3 dir = new Vec3(motion.x, 0.0, motion.z);
      if (dir.lengthSqr() < 1.0E-6) {
         Vec3 look = ent.getLookAngle();
         dir = new Vec3(look.x, 0.0, look.z);
      }

      dir = dir.normalize();
      double backX = dir.x * -0.35;
      double backZ = dir.z * -0.35;

      for (EquipmentSlot slot : ARMOR_SLOTS) {
         ItemStack stack = ent.getItemBySlot(slot);
         if (!stack.isEmpty()) {
            int lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.DRACONIC_PROTECTION.get(), stack);
            if (lvl > 0) {
               double h = (double)ent.getBbHeight();
               double y;
               double spreadXZ;
               double spreadY;
               int count;
               switch (slot) {
                  case HEAD:
                     y = ent.getEyeY() - 0.25;
                     spreadXZ = 0.12;
                     spreadY = 0.1;
                     count = 2;
                     break;
                  case CHEST:
                     y = ent.getY() + h * 0.72;
                     spreadXZ = 0.2;
                     spreadY = 0.15;
                     count = 3;
                     break;
                  case LEGS:
                     y = ent.getY() + h * 0.45;
                     spreadXZ = 0.18;
                     spreadY = 0.12;
                     count = 2;
                     break;
                  case FEET:
                     y = ent.getY() + 0.12;
                     spreadXZ = 0.16;
                     spreadY = 0.08;
                     count = 2;
                     break;
                  default:
                     continue;
               }

               double x = ent.getX() + backX;
               double z = ent.getZ() + backZ;
               level.sendParticles(ParticleTypes.FLAME, x, y, z, count, spreadXZ, spreadY, spreadXZ, 0.01);
            }
         }
      }
   }
}
