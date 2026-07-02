package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.WandOfBuildingConfirmMessage;
import net.mcreator.thedulling.WandOfBuildingData;
import net.mcreator.thedulling.item.WandOfBuildingItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public final class WandOfBuildingClient {
   private static boolean locked = false;
   private static Axis lockedAxis = Axis.X;
   private static int lockedAxisValue = 0;
   private static final double FACE_ASSIST_RANGE = 8.0;

   private WandOfBuildingClient() {
   }

   @SubscribeEvent
   public static void onUseKey(InteractionKeyMappingTriggered event) {
      if (event.isUseItem()) {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer player = mc.player;
         if (player != null && mc.screen == null) {
            ItemStack stack = player.getMainHandItem();
            if (!(stack.getItem() instanceof WandOfBuildingItem) || !WandOfBuildingData.isArmed(stack)) {
               locked = false;
            } else if (!player.isCrouching()) {
               WandOfBuildingClient.Preview preview = getPreview(player, stack);
               if (preview != null) {
                  DullingNetwork.CHANNEL.sendToServer(new WandOfBuildingConfirmMessage(InteractionHand.MAIN_HAND, preview.axis, preview.corner));
                  locked = false;
                  event.setCanceled(true);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onAttackKey(InteractionKeyMappingTriggered event) {
      if (event.isAttack()) {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer player = mc.player;
         if (player != null && mc.screen == null) {
            ItemStack stack = player.getMainHandItem();
            if (stack.getItem() instanceof WandOfBuildingItem && WandOfBuildingData.isArmed(stack)) {
               WandOfBuildingClient.Preview preview = getPreview(player, stack);
               if (preview != null) {
                  if (!locked) {
                     locked = true;
                     lockedAxis = preview.axis;
                     lockedAxisValue = getAxisValue(preview.corner, preview.axis);
                  } else {
                     locked = false;
                  }

                  event.setCanceled(true);
               }
            } else {
               locked = false;
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS) {
         Minecraft mc = Minecraft.getInstance();
         LocalPlayer player = mc.player;
         if (player != null) {
            ItemStack stack = player.getMainHandItem();
            if (stack.getItem() instanceof WandOfBuildingItem && WandOfBuildingData.isArmed(stack)) {
               WandOfBuildingClient.Preview preview = getPreview(player, stack);
               if (preview != null) {
                  Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
                  AABB box = makeBlockBox(preview.origin, preview.corner).move(-cam.x, -cam.y, -cam.z);
                  PoseStack poseStack = event.getPoseStack();
                  BufferSource buffer = mc.renderBuffers().bufferSource();
                  VertexConsumer vc = buffer.getBuffer(RenderType.lines());
                  LevelRenderer.renderLineBox(poseStack, vc, box, 1.0F, 1.0F, 1.0F, 1.0F);
                  buffer.endBatch(RenderType.lines());
               }
            } else {
               locked = false;
            }
         }
      }
   }

   private static WandOfBuildingClient.Preview getPreview(LocalPlayer player, ItemStack stack) {
      BlockPos origin = WandOfBuildingData.getOrigin(stack);
      if (origin == null) {
         locked = false;
         return null;
      } else {
         BlockHitResult hit = getNearbyFaceHit(player);
         BlockPos playerPos = player.blockPosition();
         BlockPos dynamicTarget = buildDynamicTarget(player, playerPos, hit);
         if (!locked) {
            int dx = dynamicTarget.getX() - origin.getX();
            int dy = dynamicTarget.getY() - origin.getY();
            int dz = dynamicTarget.getZ() - origin.getZ();
            Axis fallbackAxis = hit != null ? hit.getDirection().getAxis() : axisFromLook(player);
            Axis axis;
            if (shouldPreferVertical(origin, playerPos)) {
               axis = Axis.Y;
            } else {
               axis = chooseAxis(dx, dy, dz, fallbackAxis);
            }
            BlockPos corner = switch (axis) {
               case X -> new BlockPos(dynamicTarget.getX(), origin.getY(), origin.getZ());
               case Y -> new BlockPos(origin.getX(), dynamicTarget.getY(), origin.getZ());
               case Z -> new BlockPos(origin.getX(), origin.getY(), dynamicTarget.getZ());
               default -> throw new IncompatibleClassChangeError();
            };
            return new WandOfBuildingClient.Preview(origin, corner, axis);
         } else {
            BlockPos corner = switch (lockedAxis) {
               case X -> new BlockPos(lockedAxisValue, playerPos.getY(), playerPos.getZ());
               case Y -> new BlockPos(playerPos.getX(), lockedAxisValue, playerPos.getZ());
               case Z -> new BlockPos(playerPos.getX(), playerPos.getY(), lockedAxisValue);
               default -> throw new IncompatibleClassChangeError();
            };
            return new WandOfBuildingClient.Preview(origin, corner, lockedAxis);
         }
      }
   }

   private static BlockPos buildDynamicTarget(LocalPlayer player, BlockPos playerPos, BlockHitResult hit) {
      int x = playerPos.getX();
      int y = playerPos.getY();
      int z = playerPos.getZ();
      if (hit != null && hit.getType() == Type.BLOCK) {
         BlockPos adjacent = hit.getBlockPos().relative(hit.getDirection());
         switch (hit.getDirection().getAxis()) {
            case X:
               x = adjacent.getX();
               break;
            case Y:
               y = adjacent.getY();
               break;
            case Z:
               z = adjacent.getZ();
         }
      }

      return new BlockPos(x, y, z);
   }

   private static Axis axisFromLook(LocalPlayer player) {
      Vec3 look = player.getViewVector(1.0F);
      double ax = Math.abs(look.x);
      double ay = Math.abs(look.y);
      double az = Math.abs(look.z);
      if (ax >= ay && ax >= az) {
         return Axis.X;
      } else {
         return ay >= ax && ay >= az ? Axis.Y : Axis.Z;
      }
   }

   private static boolean shouldPreferVertical(BlockPos origin, BlockPos playerPos) {
      int ax = Math.abs(playerPos.getX() - origin.getX());
      int ay = Math.abs(playerPos.getY() - origin.getY());
      int az = Math.abs(playerPos.getZ() - origin.getZ());
      return ay >= 2 && ax <= 1 && az <= 1 ? true : ay >= 3 && ay > ax + az;
   }

   private static BlockHitResult getNearbyFaceHit(LocalPlayer player) {
      ClientLevel level = player.clientLevel;
      if (level == null) {
         return null;
      } else {
         Vec3 eye = player.getEyePosition();
         Vec3 look = player.getViewVector(1.0F);
         Vec3 end = eye.add(look.scale(8.0));
         BlockHitResult hit = level.clip(new ClipContext(eye, end, Block.OUTLINE, Fluid.NONE, player));
         return hit.getType() == Type.BLOCK ? hit : null;
      }
   }

   private static Axis chooseAxis(int dx, int dy, int dz, Axis fallback) {
      int ax = Math.abs(dx);
      int ay = Math.abs(dy);
      int az = Math.abs(dz);
      if (ax == 0 && ay == 0 && az == 0) {
         return fallback;
      } else if (ay >= 2 && ay >= ax - 1 && ay >= az - 1) {
         return Axis.Y;
      } else if (ax >= ay && ax >= az) {
         return Axis.X;
      } else {
         return ay >= ax && ay >= az ? Axis.Y : Axis.Z;
      }
   }

   private static int getAxisValue(BlockPos pos, Axis axis) {
      return switch (axis) {
         case X -> pos.getX();
         case Y -> pos.getY();
         case Z -> pos.getZ();
         default -> throw new IncompatibleClassChangeError();
      };
   }

   private static AABB makeBlockBox(BlockPos a, BlockPos b) {
      double minX = (double)Math.min(a.getX(), b.getX());
      double minY = (double)Math.min(a.getY(), b.getY());
      double minZ = (double)Math.min(a.getZ(), b.getZ());
      double maxX = (double)Math.max(a.getX(), b.getX()) + 1.0;
      double maxY = (double)Math.max(a.getY(), b.getY()) + 1.0;
      double maxZ = (double)Math.max(a.getZ(), b.getZ()) + 1.0;
      return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
   }

   private static final class Preview {
      private final BlockPos origin;
      private final BlockPos corner;
      private final Axis axis;

      private Preview(BlockPos origin, BlockPos corner, Axis axis) {
         this.origin = origin;
         this.corner = corner;
         this.axis = axis;
      }
   }
}
