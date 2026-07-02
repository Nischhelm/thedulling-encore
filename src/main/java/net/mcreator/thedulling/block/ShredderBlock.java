package net.mcreator.thedulling.block;

import java.util.List;
import javax.annotation.Nullable;
import net.mcreator.thedulling.ShredderBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class ShredderBlock extends Block implements EntityBlock {
   public static final float DEFAULT_MAX_BLOCK_HARDNESS = 3.0F;
   public static final float DEFAULT_ENTITY_DAMAGE_LIMIT = 50.0F;
   public static final float DEFAULT_MAX_ENTITY_MAX_HEALTH = 100.0F;
   public static final float DEFAULT_MAX_ENTITY_WIDTH = 1.0F;
   public static final float DEFAULT_BLOCK_SHRED_SPEED = 1.0F;
   public float maxBlockHardness;
   public float entityDamageLimit;
   public float maxEntityMaxHealth;
   public float maxEntityWidth;
   public float blockShredSpeed;

   public ShredderBlock() {
      this(3.0F, 50.0F, 1.0F);
   }

   public ShredderBlock(float maxBlockHardness, float entityDamageLimit) {
      this(maxBlockHardness, entityDamageLimit, 1.0F);
   }

   public ShredderBlock(float maxBlockHardness, float entityDamageLimit, float blockShredSpeed) {
      this(maxBlockHardness, entityDamageLimit, blockShredSpeed, Properties.of().sound(SoundType.STONE).strength(3.0F).requiresCorrectToolForDrops());
   }

   public ShredderBlock(float maxBlockHardness, float entityDamageLimit, float blockShredSpeed, Properties properties) {
      super(properties);
      this.maxBlockHardness = maxBlockHardness;
      this.entityDamageLimit = entityDamageLimit;
      this.blockShredSpeed = blockShredSpeed;
      this.maxEntityMaxHealth = 100.0F;
      this.maxEntityWidth = 1.0F;
   }

   public void appendHoverText(ItemStack itemstack, BlockGetter level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("block.thedulling.shredder.description_0"));
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   @Nullable
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new ShredderBlockEntity(pos, state);
   }

   @Nullable
   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
      return level.isClientSide ? null : (tickLevel, tickPos, tickState, blockEntity) -> {
         if (blockEntity instanceof ShredderBlockEntity shredder) {
            ShredderBlockEntity.serverTick(tickLevel, tickPos, tickState, shredder);
         }
      };
   }
}
