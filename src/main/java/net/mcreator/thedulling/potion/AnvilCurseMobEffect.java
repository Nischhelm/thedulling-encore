package net.mcreator.thedulling.potion;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

public class AnvilCurseMobEffect extends MobEffect {
   private static final String NBT_NEXT_TICK = "thedulling_anvilcurse_next";

   public AnvilCurseMobEffect() {
      super(MobEffectCategory.NEUTRAL, 3821401);
   }

   public List<ItemStack> getCurativeItems() {
      return new ArrayList<>();
   }

   public boolean isDurationEffectTick(int duration, int amplifier) {
      return true;
   }

   public void applyEffectTick(LivingEntity entity, int amplifier) {
      Level level = entity.level();
      if (!level.isClientSide && level instanceof ServerLevel sl) {
         long now = sl.getGameTime();
         CompoundTag tag = entity.getPersistentData();
         long next = tag.getLong("thedulling_anvilcurse_next");
         if (now >= next) {
            double rate = 0.5 * (double)(1 + Math.max(0, amplifier));
            int interval = (int)Math.max(2.0, Math.floor(20.0 / Math.max(0.001, rate)));
            tag.putLong("thedulling_anvilcurse_next", now + (long)interval);
            double topY = entity.getY() + (double)entity.getBbHeight();
            double spawnY = topY + 2.0;
            spawnY = Mth.clamp(spawnY, (double)(sl.getMinBuildHeight() + 1), (double)(sl.getMaxBuildHeight() - 2));
            double sx = entity.getX();
            double sz = entity.getZ();
            BlockPos spawnPos = BlockPos.containing(sx, spawnY, sz);
            BlockPos abovePos = spawnPos.above();
            if (sl.isEmptyBlock(spawnPos) && sl.isEmptyBlock(abovePos)) {
               FallingBlockEntity f = FallingBlockEntity.fall(sl, spawnPos, Blocks.ANVIL.defaultBlockState());
               f.setHurtsEntities(1.0F, 40);
               f.dropItem = false;
               f.getPersistentData().putBoolean("thedulling_anvilcurse_fb", true);
               RandomSource rng = entity.getRandom();
               f.setPos(f.getX() + (rng.nextDouble() - 0.5) * 0.1, f.getY(), f.getZ() + (rng.nextDouble() - 0.5) * 0.1);
               sl.addFreshEntity(f);
            }
         }
      }
   }
}
