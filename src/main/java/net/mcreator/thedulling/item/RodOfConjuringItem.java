package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.entity.FriendlyShatteredConstructEntity;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class RodOfConjuringItem extends Item {
   private static final UUID MANA_COST_MODIFIER_UUID = UUID.fromString("3dc996cf-99be-4d50-a623-b8d5d6a7819d");

   public RodOfConjuringItem() {
      super(new Properties().durability(225).fireResistant().rarity(Rarity.EPIC));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.rod_of_conjuring.description_0"));
   }

   public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getAttributeModifiers(slot, stack));
      if (slot == EquipmentSlot.MAINHAND) {
         builder.put(
            (Attribute)ThedullingModAttributes.MANA_COST.get(),
            new AttributeModifier(MANA_COST_MODIFIER_UUID, "Rod of Conjuring mana cost", 10.0, Operation.ADDITION)
         );
      }

      return builder.build();
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player.getCooldowns().isOnCooldown(this)) {
         return InteractionResultHolder.fail(stack);
      } else if (player instanceof ServerPlayer serverPlayer) {
         BlockPos spawnPos = this.findSummonPosition((ServerLevel)level, serverPlayer);
         if (spawnPos == null) {
            return InteractionResultHolder.fail(stack);
         } else {
            int manaCost = Mth.ceil(Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
            if (!ManaPlayerData.spendMana(serverPlayer, manaCost)) {
               return InteractionResultHolder.fail(stack);
            } else {
               FriendlyShatteredConstructEntity construct = new FriendlyShatteredConstructEntity(
                  (EntityType<FriendlyShatteredConstructEntity>)ThedullingModEntities.FRIENDLY_SHATTERED_CONSTRUCT.get(), level
               );
               construct.moveTo((double)spawnPos.getX() + 0.5, (double)spawnPos.getY(), (double)spawnPos.getZ() + 0.5, player.getYRot(), 0.0F);
               construct.finalizeSpawn((ServerLevel)level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.MOB_SUMMONED, null, null);
               construct.setOwner(serverPlayer);
               level.addFreshEntity(construct);
               ((ServerLevel)level).sendParticles(ParticleTypes.SNOWFLAKE, construct.getX(), construct.getY(0.6), construct.getZ(), 24, 0.45, 0.45, 0.45, 0.04);
               level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.0F, 1.5F);
               player.getCooldowns().addCooldown(this, 600);
               stack.hurtAndBreak(1, serverPlayer, p -> p.broadcastBreakEvent(hand));
               return InteractionResultHolder.consume(stack);
            }
         }
      } else {
         return InteractionResultHolder.sidedSuccess(stack, true);
      }
   }

   private BlockPos findSummonPosition(ServerLevel level, Player player) {
      FriendlyShatteredConstructEntity preview = new FriendlyShatteredConstructEntity(
         (EntityType<FriendlyShatteredConstructEntity>)ThedullingModEntities.FRIENDLY_SHATTERED_CONSTRUCT.get(), level
      );
      int baseX = Mth.floor(player.getX());
      int baseY = Mth.floor(player.getBoundingBox().minY);
      int baseZ = Mth.floor(player.getZ());
      int[][] offsets = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}, {0, 0}};
      int[] yOffsets = new int[]{0, 1, -1};

      for (int dy : yOffsets) {
         for (int[] offset : offsets) {
            BlockPos pos = new BlockPos(baseX + offset[0], baseY + dy, baseZ + offset[1]);
            if (this.canSummonAt(level, preview, pos)) {
               return pos;
            }
         }
      }

      return null;
   }

   private boolean canSummonAt(ServerLevel level, FriendlyShatteredConstructEntity entity, BlockPos pos) {
      BlockPos below = pos.below();
      BlockState belowState = level.getBlockState(below);
      boolean validSupport = belowState.isCollisionShapeFullBlock(level, below)
         || belowState.getFluidState().is(FluidTags.WATER)
         || belowState.getFluidState().is(FluidTags.LAVA);
      return !validSupport
         ? false
         : level.noCollision(
            entity, entity.getDimensions(entity.getPose()).makeBoundingBox((double)pos.getX() + 0.5, (double)pos.getY(), (double)pos.getZ() + 0.5)
         );
   }

   public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
      return repair.is((Item)ThedullingModItems.VERGLASTEEL_INGOT.get()) || super.isValidRepairItem(toRepair, repair);
   }
}
