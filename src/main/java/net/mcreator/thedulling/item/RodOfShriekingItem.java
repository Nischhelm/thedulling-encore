package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class RodOfShriekingItem extends Item {
   private static final UUID MANA_COST_MODIFIER_UUID = UUID.fromString("f2f47d1d-daa3-492d-b619-4a4d0a6969f1");
   private static final double SONIC_RANGE = 15.0;
   private static final float SONIC_DAMAGE = 20.0F;
   private static final double SONIC_KNOCKBACK = 2.5;

   public RodOfShriekingItem() {
      super(new Properties().stacksTo(1).durability(125).rarity(Rarity.RARE));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.rod_of_shrieking.description_0"));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (level.isClientSide()) {
         return InteractionResultHolder.sidedSuccess(stack, true);
      } else if (player instanceof ServerPlayer serverPlayer) {
         int manaCost = Mth.ceil(Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
         if (!ManaPlayerData.spendMana(serverPlayer, manaCost)) {
            return InteractionResultHolder.fail(stack);
         } else {
            Vec3 start = player.getEyePosition();
            Vec3 dir = player.getLookAngle().normalize();
            Vec3 maxEnd = start.add(dir.scale(15.0));
            LivingEntity target = findFirstHitEntity(level, player, start, maxEnd);
            Vec3 beamEnd = maxEnd;
            if (target != null) {
               Vec3 targetCenter = target.getBoundingBox().getCenter();
               beamEnd = targetCenter;
               target.hurt(player.damageSources().sonicBoom(player), 20.0F);
               target.push(dir.x * 2.5, 0.25, dir.z * 2.5);
               target.hasImpulse = true;
            }

            spawnSonicBeam((ServerLevel)level, start, beamEnd);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.0F, 1.0F);
            if (!player.getAbilities().instabuild) {
               stack.hurtAndBreak(1, serverPlayer, p -> p.broadcastBreakEvent(hand));
            }

            return InteractionResultHolder.sidedSuccess(stack, false);
         }
      } else {
         return InteractionResultHolder.fail(stack);
      }
   }

   private static LivingEntity findFirstHitEntity(Level level, Player shooter, Vec3 start, Vec3 end) {
      AABB searchBox = new AABB(start, end).inflate(1.0);
      LivingEntity closest = null;
      double closestDistSqr = Double.MAX_VALUE;

      for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, searchBox, e -> e.isAlive() && e != shooter)) {
         AABB box = target.getBoundingBox().inflate(0.5);
         if (box.contains(start)) {
            return target;
         }

         Optional<Vec3> clip = box.clip(start, end);
         if (clip.isPresent()) {
            double distSqr = start.distanceToSqr(clip.get());
            if (distSqr < closestDistSqr) {
               closestDistSqr = distSqr;
               closest = target;
            }
         }
      }

      return closest;
   }

   private static void spawnSonicBeam(ServerLevel level, Vec3 start, Vec3 end) {
      Vec3 diff = end.subtract(start);
      double length = diff.length();
      if (length < 1.0E-6) {
         level.sendParticles(ParticleTypes.SONIC_BOOM, start.x, start.y, start.z, 1, 0.0, 0.0, 0.0, 0.0);
      } else {
         Vec3 dir = diff.normalize();
         int steps = Math.max(1, Mth.ceil(length / 1.25));

         for (int i = 0; i <= steps; i++) {
            double t = (double)i / (double)steps;
            Vec3 pos = start.add(dir.scale(length * t));
            level.sendParticles(ParticleTypes.SONIC_BOOM, pos.x, pos.y, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
         }
      }
   }

   public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
      return repair.is(Items.ECHO_SHARD) || super.isValidRepairItem(toRepair, repair);
   }

   public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getAttributeModifiers(slot, stack));
      if (slot == EquipmentSlot.MAINHAND) {
         builder.put(
            (Attribute)ThedullingModAttributes.MANA_COST.get(),
            new AttributeModifier(MANA_COST_MODIFIER_UUID, "Rod of Shrieking mana cost", 3.0, Operation.ADDITION)
         );
      }

      return builder.build();
   }
}
