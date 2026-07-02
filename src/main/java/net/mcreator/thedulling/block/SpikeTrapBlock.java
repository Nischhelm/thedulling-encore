package net.mcreator.thedulling.block;

import java.util.List;
import net.mcreator.thedulling.entity.SpikeTrapEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.AABB;

public class SpikeTrapBlock extends Block {
   private static final TagKey<EntityType<?>> STONY_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "spikeable"));

   public SpikeTrapBlock() {
      super(Properties.of().sound(SoundType.CHAIN).strength(2.0F).requiresCorrectToolForDrops());
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
      if (!level.isClientSide && entity instanceof LivingEntity living && living.getType().is(STONY_TAG) && isActuallyOnTopFace(pos, living)) {
         AABB checkBox = new AABB(
            (double)pos.getX(), (double)pos.getY() - 4.0, (double)pos.getZ(), (double)(pos.getX() + 1), (double)pos.getY() + 3.0, (double)(pos.getZ() + 1)
         );
         boolean hasTrapAlready = !level.getEntitiesOfClass(SpikeTrapEntity.class, checkBox).isEmpty();
         if (!hasTrapAlready) {
            SpikeTrapEntity trap = new SpikeTrapEntity((EntityType<? extends SpikeTrapEntity>)ThedullingModEntities.SPIKE_TRAP.get(), level);
            trap.setOrigin((double)pos.getX() + 0.5, pos.getY(), (double)pos.getZ() + 0.5);
            trap.setPreferredTarget(living);
            level.addFreshEntity(trap);
         }
      }

      super.stepOn(level, pos, state, entity);
   }

   private static boolean isActuallyOnTopFace(BlockPos pos, Entity entity) {
      return entity.getBoundingBox().minY >= (double)pos.getY() + 0.9;
   }

   public void appendHoverText(ItemStack itemstack, BlockGetter world, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, world, list, flag);
      list.add(
         Component.literal(
            "Traps Dulling units with damaging spikes when they walk atop it. Cannot trap ones that are too heavy or that fly/hover above the ground."
         )
      );
   }
}
