package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.entity.FrostshotEntity;
import net.mcreator.thedulling.event.IceSpikeScheduler;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;

public class GlacierItem extends AxeItem {
   private static final UUID BLOCK_REACH_UUID = UUID.fromString("b6a2a1b2-3f6a-4c55-8d8b-1d3b3bcb3d01");
   private static final UUID ENTITY_REACH_UUID = UUID.fromString("5b31db9f-5fe0-4fa5-9ed8-6c9d1b3e0b02");
   private static final UUID MANA_COST_UUID = UUID.fromString("0b9c0f7b-77e4-4d65-9979-2d7f0d77e461");
   private static final String NBT_NEXT_FROST_TICK = "GlacierNextFrostTick";
   private static final String NBT_NEXT_SPIKE_TICK = "GlacierNextSpikeTick";
   private static final int FROSTSHOT_COOLDOWN_TICKS = 5;
   private static final int ICE_SPIKE_COOLDOWN_TICKS = 80;
   private static final float FROST_FAN_YAW_DEG = 10.0F;
   private static final int ICE_SPIKE_COUNT = 10;
   private static final int ICE_SPIKE_DELAY_STEP = 2;
   private static final int ICE_SPIKE_CLEAR_HEIGHT = 4;
   private static final int ICE_SPIKE_SLOPE_SEARCH = 4;
   private static final int SLOW_DURATION_TICKS = 100;
   private static final int SLOW_AMPLIFIER = 2;
   private static final float FULL_CHARGE_THRESHOLD = 0.98F;

   public GlacierItem() {
      super(new Tier() {
         public int getUses() {
            return 7002;
         }

         public float getSpeed() {
            return 13.0F;
         }

         public float getAttackDamageBonus() {
            return 13.0F;
         }

         public int getLevel() {
            return 4;
         }

         public int getEnchantmentValue() {
            return 15;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.SACRED_BRONZE_INGOT.get())});
         }
      }, 1.0F, -3.1F, new Properties().fireResistant());
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      Multimap<Attribute, AttributeModifier> base = super.getDefaultAttributeModifiers(slot);
      if (slot != EquipmentSlot.MAINHAND) {
         return base;
      } else {
         Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
         b.putAll(base);
         b.put((Attribute)ForgeMod.BLOCK_REACH.get(), new AttributeModifier(BLOCK_REACH_UUID, "Glacier block reach", 1.0, Operation.MULTIPLY_TOTAL));
         b.put((Attribute)ForgeMod.ENTITY_REACH.get(), new AttributeModifier(ENTITY_REACH_UUID, "Glacier entity reach", 1.0, Operation.MULTIPLY_TOTAL));
         b.put((Attribute)ThedullingModAttributes.MANA_COST.get(), new AttributeModifier(MANA_COST_UUID, "Glacier mana cost", 4.0, Operation.ADDITION));
         return b.build();
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.glacier.description_0"));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResultHolder.pass(stack);
      } else if (level.isClientSide) {
         return InteractionResultHolder.success(stack);
      } else if (player instanceof ServerPlayer sp) {
         ServerLevel sl = sp.serverLevel();
         CompoundTag tag = stack.getOrCreateTag();
         long now = sl.getGameTime();
         if (player.isShiftKeyDown()) {
            long nextSpikeTick = tag.getLong("GlacierNextSpikeTick");
            if (now < nextSpikeTick) {
               return InteractionResultHolder.fail(stack);
            } else {
               List<GlacierItem.IceSpikePlacement> row = this.buildIceSpikeRow(sl, player);
               if (row != null && row.size() == 10) {
                  int manaCost = this.getCurrentManaCost(player);
                  if (manaCost > 0 && !ManaPlayerData.spendMana(sp, manaCost)) {
                     return InteractionResultHolder.fail(stack);
                  } else {
                     this.queueIceSpikeRow(sl, player, row);
                     tag.putLong("GlacierNextSpikeTick", now + 80L);
                     player.swing(hand, true);
                     return InteractionResultHolder.success(stack);
                  }
               } else {
                  return InteractionResultHolder.fail(stack);
               }
            }
         } else {
            long nextFrostTick = tag.getLong("GlacierNextFrostTick");
            if (now < nextFrostTick) {
               return InteractionResultHolder.fail(stack);
            } else {
               int manaCost = this.getCurrentManaCost(player);
               if (manaCost > 0 && !ManaPlayerData.spendMana(sp, manaCost)) {
                  return InteractionResultHolder.fail(stack);
               } else {
                  this.fireFrostshotFan(sl, player);
                  sl.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.0F, 1.7F);
                  tag.putLong("GlacierNextFrostTick", now + 5L);
                  player.swing(hand, true);
                  return InteractionResultHolder.success(stack);
               }
            }
         }
      } else {
         return InteractionResultHolder.pass(stack);
      }
   }

   private int getCurrentManaCost(Player player) {
      return !player.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.MANA_COST.get())
         ? 0
         : Mth.ceil(Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
   }

   private void fireFrostshotFan(ServerLevel level, Player player) {
      float[] yawOffsets = new float[]{-10.0F, 0.0F, 10.0F};
      float oldYRot = player.getYRot();
      float oldYHeadRot = player.getYHeadRot();
      float oldBodyRot = player.yBodyRot;

      for (float yawOff : yawOffsets) {
         player.setYRot(oldYRot + yawOff);
         player.setYHeadRot(oldYHeadRot + yawOff);
         player.yBodyRot = oldBodyRot + yawOff;
         FrostshotEntity.shoot(level, player, level.getRandom(), 1.0F);
      }

      player.setYRot(oldYRot);
      player.setYHeadRot(oldYHeadRot);
      player.yBodyRot = oldBodyRot;
   }

   private void queueIceSpikeRow(ServerLevel level, Player owner, List<GlacierItem.IceSpikePlacement> placements) {
      for (int i = 0; i < placements.size(); i++) {
         GlacierItem.IceSpikePlacement p = placements.get(i);
         IceSpikeScheduler.queue(level, p.x, p.groundY, p.z, owner, i * 2);
      }
   }

   private List<GlacierItem.IceSpikePlacement> buildIceSpikeRow(Level level, Player player) {
      Vec3 look = player.getLookAngle();
      Vec3 horiz = new Vec3(look.x, 0.0, look.z);
      if (horiz.lengthSqr() < 1.0E-6) {
         return null;
      } else {
         horiz = horiz.normalize();
         double startDistance = 1.25;
         double spacing = 1.0;
         int guessSupportY = Mth.floor(player.getBoundingBox().minY - 0.2);
         int lastSupportY = guessSupportY;
         List<GlacierItem.IceSpikePlacement> out = new ArrayList<>(10);

         for (int i = 0; i < 10; i++) {
            double dist = startDistance + (double)i * spacing;
            double desiredX = player.getX() + horiz.x * dist;
            double desiredZ = player.getZ() + horiz.z * dist;
            Integer supportY = this.findValidIceSpikeSupport(level, desiredX, desiredZ, lastSupportY);
            if (supportY == null) {
               return null;
            }

            out.add(new GlacierItem.IceSpikePlacement(desiredX, supportY, desiredZ));
            lastSupportY = supportY;
         }

         return out;
      }
   }

   private Integer findValidIceSpikeSupport(Level level, double x, double z, int guessY) {
      int minY = level.getMinBuildHeight();
      int maxY = level.getMaxBuildHeight() - 1;

      for (int off = 0; off <= 4; off++) {
         int[] tries = off == 0 ? new int[]{guessY} : new int[]{guessY + off, guessY - off};

         for (int y : tries) {
            y = Mth.clamp(y, minY, maxY);
            BlockPos support = BlockPos.containing(x, (double)y, z);
            if (!level.hasChunkAt(support)) {
               return null;
            }

            if (this.isValidIceSpikeSupport(level, support) && this.isIceSpikeColumnClear(level, support)) {
               return support.getY();
            }
         }
      }

      return null;
   }

   private boolean isValidIceSpikeSupport(Level level, BlockPos support) {
      BlockState state = level.getBlockState(support);
      return !state.isAir() && state.isCollisionShapeFullBlock(level, support) && state.isFaceSturdy(level, support, Direction.UP);
   }

   private boolean isIceSpikeColumnClear(Level level, BlockPos support) {
      for (int i = 1; i <= 4; i++) {
         BlockPos pos = support.above(i);
         if (!level.hasChunkAt(pos)) {
            return false;
         }

         BlockState state = level.getBlockState(pos);
         if (state.isCollisionShapeFullBlock(level, pos)) {
            return false;
         }
      }

      return true;
   }

   public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
      boolean ok = super.hurtEnemy(stack, target, attacker);
      if (ok && !attacker.level().isClientSide && attacker instanceof Player p) {
         float charge = p.getAttackStrengthScale(0.5F);
         if (charge >= 0.98F) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
         }
      }

      return ok;
   }

   private static class IceSpikePlacement {
      final double x;
      final int groundY;
      final double z;

      IceSpikePlacement(double x, int groundY, double z) {
         this.x = x;
         this.groundY = groundY;
         this.z = z;
      }
   }
}
