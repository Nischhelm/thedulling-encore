package net.mcreator.thedulling.item;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

public class BlackIceShardItem extends Item {
   private static final ResourceKey<Level> LOST_INTERFOLD_DIM = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("thedulling", "lost_interfold"));
   private static final String NBT_CD = "thedulling_black_ice_tp_cd";
   private static final int COOLDOWN_TICKS = 60;
   private static final int SLOW_FALLING_TICKS = 400;

   public BlackIceShardItem() {
      super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.UNCOMMON));
   }

   @OnlyIn(Dist.CLIENT)
   public boolean isFoil(ItemStack stack) {
      return true;
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(stack, level, list, flag);
      list.add(Component.translatable("item.thedulling.black_ice_shard.description_0"));
   }

   public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
      if (!level.isClientSide) {
         if (entity instanceof ServerPlayer sp) {
            boolean holding = isSelected || sp.getOffhandItem().getItem() == this;
            if (holding) {
               if (this.isHeadInPowderedSnow(sp)) {
                  long now = level.getGameTime();
                  long nextAllowed = sp.getPersistentData().getLong("thedulling_black_ice_tp_cd");
                  if (now >= nextAllowed) {
                     sp.getPersistentData().putLong("thedulling_black_ice_tp_cd", now + 60L);
                     ResourceKey<Level> currentKey = sp.level().dimension();
                     ResourceKey<Level> targetKey = currentKey == LOST_INTERFOLD_DIM ? Level.OVERWORLD : LOST_INTERFOLD_DIM;
                     ServerLevel target = sp.server.getLevel(targetKey);
                     if (target != null) {
                        consumeFromHands(sp, this);
                        double tx = sp.getX();
                        double tz = sp.getZ();
                        int y = Mth.clamp(200, target.getMinBuildHeight() + 2, target.getMaxBuildHeight() - 2);
                        sp.teleportTo(target, tx, (double)y, tz, sp.getYRot(), sp.getXRot());
                        sp.removeEffect(MobEffects.SLOW_FALLING);
                        sp.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400, 0, false, false, true));
                     }
                  }
               }
            }
         }
      }
   }

   private boolean isHeadInPowderedSnow(ServerPlayer sp) {
      BlockPos eye = BlockPos.containing(sp.getX(), sp.getEyeY(), sp.getZ());
      return sp.level().getBlockState(eye).is(Blocks.POWDER_SNOW);
   }

   private static void consumeFromHands(ServerPlayer sp, Item self) {
      boolean consumed = false;
      if (sp.getMainHandItem().getItem() == self) {
         sp.getInventory().setItem(sp.getInventory().selected, ItemStack.EMPTY);
         consumed = true;
      } else if (sp.getOffhandItem().getItem() == self) {
         sp.getInventory().offhand.set(0, ItemStack.EMPTY);
         consumed = true;
      }

      if (consumed) {
         sp.inventoryMenu.broadcastChanges();
      }
   }

   public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
      Level level = entity.level();
      if (!level.isClientSide) {
         BlockPos pos = entity.blockPosition();
         this.freezeOrQuenchAt(level, pos);
         this.freezeOrQuenchAt(level, pos.below());
         Vec3 c = entity.position();
         BlockPos[] neighbors = new BlockPos[]{
            BlockPos.containing(c.x + 0.3, c.y, c.z),
            BlockPos.containing(c.x - 0.3, c.y, c.z),
            BlockPos.containing(c.x, c.y, c.z + 0.3),
            BlockPos.containing(c.x, c.y, c.z - 0.3)
         };

         for (BlockPos n : neighbors) {
            this.freezeOrQuenchAt(level, n);
         }
      }

      return false;
   }

   private void freezeOrQuenchAt(Level level, BlockPos p) {
      BlockState st = level.getBlockState(p);
      if (st.getFluidState().is(FluidTags.WATER)) {
         level.setBlock(p, Blocks.BLUE_ICE.defaultBlockState(), 3);
      } else {
         if (st.getFluidState().is(FluidTags.LAVA)) {
            level.setBlock(p, Blocks.OBSIDIAN.defaultBlockState(), 3);
         }
      }
   }
}
