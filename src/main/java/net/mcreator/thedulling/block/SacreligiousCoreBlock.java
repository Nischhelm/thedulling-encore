package net.mcreator.thedulling.block;

import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.ApocalypseBeamManager;
import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.InfectionStateData;
import net.mcreator.thedulling.ScreenShakeS2CPacket;
import net.mcreator.thedulling.world.DullingPointsData;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

public class SacreligiousCoreBlock extends Block {
   private static final int BREAK_SHAKE_TICKS = 200;
   private static final float BREAK_SHAKE_INTENSITY = 0.85F;
   private static final int BREAK_SHAKE_DELAY_TICKS = 100;
   private static final int BREAK_MESSAGE_DELAY_TICKS = 400;
   private static final ResourceLocation LAMENTATION_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "lamentation");
   private static final int LAMENTATION_SERVER_LOCKOUT_TICKS = 3600;
   private static long lastLamentationStartServerTick = Long.MIN_VALUE;
   private static final ResourceLocation HEART_DIM_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "the_heart_of_the_dulling");
   private static final ResourceLocation TENEBRITE_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "tenebrite");

   public SacreligiousCoreBlock() {
      super(Properties.of().sound(SoundType.LODESTONE).strength(20.0F, 1200.0F).lightLevel(s -> 15).requiresCorrectToolForDrops());
   }

   public void appendHoverText(ItemStack itemstack, BlockGetter level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("block.thedulling.sacreligious_core.description_0"));
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   private static boolean isTenebrite(BlockState state) {
      Block tenebrite = (Block)ForgeRegistries.BLOCKS.getValue(TENEBRITE_ID);
      return tenebrite != null && state.is(tenebrite);
   }

   private static boolean hasTotem(ServerLevel sl, BlockPos pos) {
      return isTenebrite(sl.getBlockState(pos.above())) && isTenebrite(sl.getBlockState(pos.below()));
   }

   private static boolean isHeartDimension(ServerLevel sl) {
      return sl.dimension().location().equals(HEART_DIM_ID);
   }

   private static boolean isOverworld(ServerLevel sl) {
      return sl.dimension().equals(Level.OVERWORLD);
   }

   private static void sendMessageToDimension(ServerLevel sl, Component msg) {
      for (ServerPlayer p : sl.getServer().getPlayerList().getPlayers()) {
         if (p.serverLevel() == sl) {
            p.sendSystemMessage(msg);
         }
      }
   }

   private void tryDeactivate(ServerLevel sl, BlockPos pos, Player player) {
      if (isHeartDimension(sl)) {
         sl.explode(null, (double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5, 9.0F, ExplosionInteraction.BLOCK);
         sl.removeBlock(pos, false);
      } else if (!InfectionStateData.usesInfectionState(sl)) {
         if (player != null) {
            player.sendSystemMessage(Component.literal("The Core cannot bind to this dimension.").withStyle(ChatFormatting.YELLOW));
         }
      } else if (!hasTotem(sl, pos)) {
         if (player != null) {
            player.sendSystemMessage(Component.literal("The Core needs Tenebrite blocks above and below it to work.").withStyle(ChatFormatting.YELLOW));
         }
      } else {
         if (InfectionStateData.isInfectionActive(sl)) {
            InfectionStateData.setInfectionActive(sl, false);
            DullingPointsData pointsData = DullingPointsData.get(sl);
            int currentPoints = pointsData.getPoints(sl);
            if (currentPoints > 0) {
               int loss = Math.max(1, (int)Math.ceil((double)currentPoints * 0.3));
               pointsData.removePoints(sl, loss);
               DullingWorldData.get(sl).getInfectionTier(sl);
            }

            Component msg = isOverworld(sl)
               ? Component.literal("Your world is safe, for now...").withStyle(ChatFormatting.GREEN)
               : Component.literal("This dimension is safe, for now...").withStyle(ChatFormatting.GREEN);
            if (isOverworld(sl)) {
               for (ServerPlayer p : sl.getServer().getPlayerList().getPlayers()) {
                  p.sendSystemMessage(msg);
               }
            } else {
               sendMessageToDimension(sl, msg);
            }

            sl.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2.0F, 0.7F);
         }
      }
   }

   private static void tryPlayGlobalLamentation(ServerLevel sl) {
      MinecraftServer server = sl.getServer();
      int now = server.getTickCount();
      if (lastLamentationStartServerTick == Long.MIN_VALUE || (long)now - lastLamentationStartServerTick >= 3600L) {
         SoundEvent lamentation = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(LAMENTATION_ID);
         if (lamentation != null) {
            lastLamentationStartServerTick = (long)now;

            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
               p.connection.send(new ClientboundStopSoundPacket(null, SoundSource.MUSIC));
               p.connection
                  .send(
                     new ClientboundSoundPacket(
                        Holder.direct(lamentation), SoundSource.MUSIC, p.getX(), p.getY(), p.getZ(), 1.0F, 1.0F, sl.getRandom().nextLong()
                     )
                  );
            }
         }
      }
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
      super.setPlacedBy(level, pos, state, placer, stack);
      if (level instanceof ServerLevel sl) {
         if (placer instanceof Player player) {
            this.tryDeactivate(sl, pos, player);
         }
      }
   }

   public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean isMoving) {
      super.neighborChanged(state, level, pos, neighborBlock, neighborPos, isMoving);
      if (level instanceof ServerLevel sl) {
         if (neighborPos.equals(pos.above()) || neighborPos.equals(pos.below())) {
            this.tryDeactivate(sl, pos, null);
         }
      }
   }

   public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
      if (level instanceof ServerLevel sl && InfectionStateData.usesInfectionState(sl)) {
         boolean wasActive = InfectionStateData.isInfectionActive(sl);
         if (!wasActive) {
            InfectionStateData.setInfectionActive(sl, true);
            tryPlayGlobalLamentation(sl);
            if (isOverworld(sl)) {
               ApocalypseBeamManager.start(
                  sl,
                  new Vec3((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5),
                  new ApocalypseBeamManager.Settings()
                     .introTicks(100)
                     .beamTicks(300)
                     .riseHeight(2.0)
                     .maxSphereRadius(1.0F)
                     .beamHeight(320)
                     .beamBaseRadius(5.0F)
                     .beamTopRadius(1.5F)
                     .introDestroyRadius(3.0)
               );
               MinecraftServer server = sl.getServer();
               if (player instanceof ServerPlayer sp) {
                  UUID shakePlayerId = sp.getUUID();
                  int shakeRunAt = server.getTickCount() + 100;
                  server.tell(new TickTask(shakeRunAt, () -> {
                     ServerPlayer delayedSp = server.getPlayerList().getPlayer(shakePlayerId);
                     if (delayedSp != null) {
                        DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> delayedSp), new ScreenShakeS2CPacket(200, 0.85F));
                     }
                  }));
               }

               int messageRunAt = server.getTickCount() + 400;
               server.tell(
                  new TickTask(
                     messageRunAt,
                     () -> {
                        Component msgx = Component.literal("Your only source of protection is gone. You have their attention now. Write your eulogy.")
                           .withStyle(ChatFormatting.RED);

                        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                           p.sendSystemMessage(msgx);
                        }
                     }
                  )
               );
            } else {
               Component msg = Component.literal("This dimension is exposed again.").withStyle(ChatFormatting.RED);
               sendMessageToDimension(sl, msg);
               sl.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 2.0F, 0.7F);
            }
         }
      }

      super.playerWillDestroy(level, pos, state, player);
   }
}
