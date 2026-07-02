package net.mcreator.thedulling.event;

import net.mcreator.thedulling.enchantment.JotunheimWalkerHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.FrostWalkerEnchantment;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FrostedIceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class JotunheimWalkerEvents {
   private static final int EFFECTIVE_FROST_WALKER_LEVEL = 2;
   private static final int EFFECTIVE_RADIUS = 4;

   private JotunheimWalkerEvents() {
   }

   @SubscribeEvent
   public static void onLivingTick(LivingTickEvent event) {
      LivingEntity living = event.getEntity();
      if (living.level() instanceof ServerLevel level) {
         if (living.isAlive()) {
            if (living.onGround()) {
               if (JotunheimWalkerHooks.hasJotunheimWalker(living)) {
                  FrostWalkerEnchantment.onEntityMoved(living, level, living.blockPosition(), 2);
                  refreshNearbyFrostedIce(living, level);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      if (event.getSource().is(DamageTypes.HOT_FLOOR)) {
         if (JotunheimWalkerHooks.hasJotunheimWalker(event.getEntity())) {
            event.setCanceled(true);
         }
      }
   }

   private static void refreshNearbyFrostedIce(LivingEntity living, ServerLevel level) {
      BlockPos center = living.blockPosition();

      for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, -1, -4), center.offset(4, -1, 4))) {
         if (pos.closerToCenterThan(living.position(), 4.0)) {
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.FROSTED_ICE)) {
               if (state.hasProperty(FrostedIceBlock.AGE) && (Integer)state.getValue(FrostedIceBlock.AGE) != 0) {
                  level.setBlock(pos, (BlockState)state.setValue(FrostedIceBlock.AGE, 0), 2);
                  state = level.getBlockState(pos);
               }

               level.scheduleTick(pos, Blocks.FROSTED_ICE, 60 + level.random.nextInt(41));
            }
         }
      }
   }
}
