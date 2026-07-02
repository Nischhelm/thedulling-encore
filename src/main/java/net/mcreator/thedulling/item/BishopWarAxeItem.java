package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.world.VanityWaveManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public class BishopWarAxeItem extends AxeItem {
   private static final String NBT_PENDING = "BishopPendingShockwave";
   private static final String NBT_MIN_TICK = "BishopMinShockwaveTick";
   private static final int COOLDOWN_TICKS = 5;
   private static final double LEAP_VY = 1.0;
   private static final double SHOCK_HALF = 2.5;
   private static final float SHOCK_DAMAGE = 7.0F;
   private static final int SHOCK_RING = 2;
   private static final UUID MANA_COST_MODIFIER_UUID = UUID.fromString("5b8f55cb-7f23-4ae8-aea1-9652b08a24f8");
   private static final AttributeModifier MANA_COST_MODIFIER = new AttributeModifier(
      MANA_COST_MODIFIER_UUID, "Bishop War Axe mana cost", 1.0, Operation.ADDITION
   );

   public BishopWarAxeItem() {
      super(new Tier() {
         public int getUses() {
            return 4800;
         }

         public float getSpeed() {
            return 11.0F;
         }

         public float getAttackDamageBonus() {
            return 10.0F;
         }

         public int getLevel() {
            return 4;
         }

         public int getEnchantmentValue() {
            return 14;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.BISHOP_CORE.get())});
         }
      }, 1.0F, -3.0F, new Properties());
   }

   public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getAttributeModifiers(slot, stack));
      if (slot == EquipmentSlot.MAINHAND) {
         builder.put((Attribute)ThedullingModAttributes.MANA_COST.get(), MANA_COST_MODIFIER);
      }

      return builder.build();
   }

   private static int getCurrentManaCost(Player player) {
      double totalCost = Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get()));
      return Mth.ceil(totalCost);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player.getCooldowns().isOnCooldown(this)) {
         return InteractionResultHolder.pass(stack);
      } else {
         if (!level.isClientSide) {
            if (!(player instanceof ServerPlayer sp)) {
               return InteractionResultHolder.pass(stack);
            }

            int manaCost = getCurrentManaCost(player);
            if (manaCost > 0 && !ManaPlayerData.spendMana(sp, manaCost)) {
               return InteractionResultHolder.fail(stack);
            }
         }

         player.getCooldowns().addCooldown(this, 5);
         if (!level.isClientSide) {
            SoundEvent grunt = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "grunt"));
            if (grunt != null) {
               level.playSound(null, player.getX(), player.getY(), player.getZ(), grunt, SoundSource.PLAYERS, 1.0F, 1.0F);
            }
         }

         Vec3 vel = player.getDeltaMovement();
         double vx = vel.x;
         double vz = vel.z;
         if (player.isSprinting()) {
            Vec3 look = player.getLookAngle();
            double fx = look.x;
            double fz = look.z;
            double flen = Math.sqrt(fx * fx + fz * fz);
            if (flen < 1.0E-4) {
               flen = 1.0;
            }

            fx /= flen;
            fz /= flen;
            double forwardBoost = 0.85;
            vx += fx * forwardBoost;
            vz += fz * forwardBoost;
            double maxHoriz = 1.35;
            double hlen = Math.sqrt(vx * vx + vz * vz);
            if (hlen > maxHoriz) {
               double s = maxHoriz / hlen;
               vx *= s;
               vz *= s;
            }
         }

         player.setDeltaMovement(vx, 1.0, vz);
         player.hasImpulse = true;
         if (!level.isClientSide) {
            CompoundTag tag = stack.getOrCreateTag();
            tag.putBoolean("BishopPendingShockwave", true);
            tag.putLong("BishopMinShockwaveTick", level.getGameTime() + 2L);
         }

         return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
      }
   }

   public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
      super.inventoryTick(stack, level, entity, slot, selected);
      if (!level.isClientSide) {
         if (entity instanceof Player player) {
            CompoundTag tag = stack.getTag();
            if (tag != null && tag.getBoolean("BishopPendingShockwave")) {
               long minTick = tag.getLong("BishopMinShockwaveTick");
               if (player.onGround() && level.getGameTime() >= minTick) {
                  tag.putBoolean("BishopPendingShockwave", false);
                  if (level instanceof ServerLevel serverLevel) {
                     BlockPos origin = player.blockPosition().below();
                     VanityWaveManager.Settings s = VanityWaveManager.Settings.defaults()
                        .maxRing(2)
                        .stepTicks(1)
                        .findSolidRange(2, 1)
                        .baseUpVel(0.6)
                        .upVelFalloffPerRing(0.05)
                        .upVelClamp(0.22, 0.75)
                        .heightFromVel(1.35F, 0.28F, 0.9F)
                        .anim(1, 3, 1, 7)
                        .transform(0.01F, 1.015F, 2.0F)
                        .viewRange(64.0F);
                     VanityWaveManager.start(serverLevel, origin, s);
                  }

                  level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0F, 1.0F);
                  AABB box = new AABB(
                     player.getX() - 2.5, player.getY() - 0.5, player.getZ() - 2.5, player.getX() + 2.5, player.getY() + 1.5, player.getZ() + 2.5
                  );

                  for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e != player)) {
                     DamageSource src = level.damageSources().playerAttack(player);
                     target.hurt(src, 7.0F);
                     double vy = 1.0 + level.random.nextDouble() * 0.2;
                     Vec3 tv = target.getDeltaMovement();
                     target.setDeltaMovement(tv.x * 0.1, vy, tv.z * 0.1);
                     target.hasImpulse = true;
                  }

                  if (level instanceof ServerLevel server) {
                     int baseX = Mth.floor(player.getX());
                     int baseY = Mth.floor(player.getY()) - 1;
                     int baseZ = Mth.floor(player.getZ());

                     for (int dx = -2; dx <= 2; dx++) {
                        for (int dz = -2; dz <= 2; dz++) {
                           BlockPos p = new BlockPos(baseX + dx, baseY, baseZ + dz);
                           BlockState st = server.getBlockState(p);
                           server.sendParticles(
                              new BlockParticleOption(ParticleTypes.BLOCK, st),
                              (double)p.getX() + 0.5,
                              (double)baseY + 1.0,
                              (double)p.getZ() + 0.5,
                              10,
                              0.25,
                              0.1,
                              0.25,
                              0.08
                           );
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.bishop_war_axe.description_0"));
   }
}
