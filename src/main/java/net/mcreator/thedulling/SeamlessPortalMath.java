package net.mcreator.thedulling;

import net.mcreator.thedulling.block.SeamlessPortalBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class SeamlessPortalMath {
   public static final double PORTAL_WIDTH = 1.0;
   public static final double PORTAL_HEIGHT = 2.0;
   public static final double SURFACE_OFFSET = 0.018;

   private SeamlessPortalMath() {
   }

   public static SeamlessPortalMath.PortalPose poseFromBlock(BlockGetter level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      Direction facing = Direction.NORTH;
      if (state.hasProperty(SeamlessPortalBlock.FACING)) {
         facing = (Direction)state.getValue(SeamlessPortalBlock.FACING);
      }

      Direction rotation = Direction.NORTH;
      if (state.hasProperty(SeamlessPortalBlock.ROTATION)) {
         rotation = (Direction)state.getValue(SeamlessPortalBlock.ROTATION);
      }

      Vec3 normal = directionVec(facing);
      Vec3 baseSurfaceCenter = new Vec3((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5)
         .subtract(normal.scale(0.5))
         .add(normal.scale(0.018));
      Vec3 up = upVectorForState(facing, rotation);
      Vec3 center = baseSurfaceCenter.add(up.scale(0.5));
      Vec3 right = normal.cross(up).normalize();
      return new SeamlessPortalMath.PortalPose(center, right, up, normal, 1.0, 2.0);
   }

   private static Vec3 directionVec(Direction direction) {
      return new Vec3((double)direction.getStepX(), (double)direction.getStepY(), (double)direction.getStepZ()).normalize();
   }

   private static Vec3 upVectorForState(Direction facing, Direction rotation) {
      if (!rotation.getAxis().isHorizontal()) {
         rotation = Direction.NORTH;
      }

      return facing != Direction.UP && facing != Direction.DOWN ? new Vec3(0.0, 1.0, 0.0) : directionVec(rotation);
   }

   public static Vec3 transformPosition(Vec3 worldPos, SeamlessPortalMath.PortalPose from, SeamlessPortalMath.PortalPose to) {
      Vec3 local = from.worldToLocalPosition(worldPos);
      Vec3 flipped = new Vec3(-local.x, local.y, -local.z);
      return to.localToWorldPosition(flipped);
   }

   public static Vec3 transformDirection(Vec3 worldDirection, SeamlessPortalMath.PortalPose from, SeamlessPortalMath.PortalPose to) {
      Vec3 local = from.worldToLocalDirection(worldDirection);
      Vec3 flipped = new Vec3(-local.x, local.y, -local.z);
      return to.localToWorldDirection(flipped);
   }

   public static AABB portalAabb(SeamlessPortalMath.PortalPose pose, double inflate) {
      Vec3[] corners = portalCorners(pose);
      double minX = Double.POSITIVE_INFINITY;
      double minY = Double.POSITIVE_INFINITY;
      double minZ = Double.POSITIVE_INFINITY;
      double maxX = Double.NEGATIVE_INFINITY;
      double maxY = Double.NEGATIVE_INFINITY;
      double maxZ = Double.NEGATIVE_INFINITY;

      for (Vec3 corner : corners) {
         minX = Math.min(minX, corner.x);
         minY = Math.min(minY, corner.y);
         minZ = Math.min(minZ, corner.z);
         maxX = Math.max(maxX, corner.x);
         maxY = Math.max(maxY, corner.y);
         maxZ = Math.max(maxZ, corner.z);
      }

      return new AABB(minX, minY, minZ, maxX, maxY, maxZ).inflate(inflate);
   }

   public static Vec3[] portalCorners(SeamlessPortalMath.PortalPose pose) {
      Vec3 right = pose.right().scale(pose.width() * 0.5);
      Vec3 up = pose.up().scale(pose.height() * 0.5);
      return new Vec3[]{
         pose.center().subtract(right).subtract(up),
         pose.center().add(right).subtract(up),
         pose.center().add(right).add(up),
         pose.center().subtract(right).add(up)
      };
   }

   public static float yawFromLookVector(Vec3 look) {
      return (float)(Math.atan2(-look.x, look.z) * (180.0 / Math.PI));
   }

   public static float pitchFromLookVector(Vec3 look) {
      double horizontal = Math.sqrt(look.x * look.x + look.z * look.z);
      return (float)(Math.atan2(-look.y, horizontal) * (180.0 / Math.PI));
   }

   public static record PortalPose(Vec3 center, Vec3 right, Vec3 up, Vec3 normal, double width, double height) {
      public double signedDistance(Vec3 worldPos) {
         return worldPos.subtract(this.center).dot(this.normal);
      }

      public Vec3 worldToLocalPosition(Vec3 worldPos) {
         Vec3 relative = worldPos.subtract(this.center);
         return new Vec3(relative.dot(this.right), relative.dot(this.up), relative.dot(this.normal));
      }

      public Vec3 worldToLocalDirection(Vec3 worldDirection) {
         return new Vec3(worldDirection.dot(this.right), worldDirection.dot(this.up), worldDirection.dot(this.normal));
      }

      public Vec3 localToWorldPosition(Vec3 localPos) {
         return this.center.add(this.right.scale(localPos.x)).add(this.up.scale(localPos.y)).add(this.normal.scale(localPos.z));
      }

      public Vec3 localToWorldDirection(Vec3 localDirection) {
         return this.right.scale(localDirection.x).add(this.up.scale(localDirection.y)).add(this.normal.scale(localDirection.z));
      }
   }
}
