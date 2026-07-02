package net.mcreator.thedulling;

import net.mcreator.thedulling.block.entity.AncientReactorBlockEntity;
import net.mcreator.thedulling.block.entity.BurgeoningHeartBlockEntity;
import net.mcreator.thedulling.block.entity.DisplayCageBlockEntity;
import net.mcreator.thedulling.block.entity.LlwydCoreBlockEntity;
import net.mcreator.thedulling.block.entity.LootBlockBlockEntity;
import net.mcreator.thedulling.block.entity.MourningTurnipPlantBlockEntity;
import net.mcreator.thedulling.block.entity.OmegaAltarBlockEntity;
import net.mcreator.thedulling.block.entity.RedstoneCogboxBlockEntity;
import net.mcreator.thedulling.block.entity.RitualCoreBlockEntity;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.Builder;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ThedullingModBlockEntities {
   public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "thedulling");
   public static final RegistryObject<BlockEntityType<RedstoneCogboxBlockEntity>> REDSTONE_COGBOX = BLOCK_ENTITIES.register(
      "redstone_cogbox", () -> Builder.of(RedstoneCogboxBlockEntity::new, new Block[]{(Block)ThedullingModBlocks.REDSTONE_COGBOX.get()}).build(null)
   );
   public static final RegistryObject<BlockEntityType<RitualCoreBlockEntity>> RITUAL_CORE = BLOCK_ENTITIES.register(
      "ritual_core", () -> Builder.of(RitualCoreBlockEntity::new, new Block[]{(Block)ThedullingModBlocks.RITUAL_CORE.get()}).build(null)
   );
   public static final RegistryObject<BlockEntityType<OmegaAltarBlockEntity>> OMEGA_ALTAR = BLOCK_ENTITIES.register(
      "omega_altar", () -> Builder.of(OmegaAltarBlockEntity::new, new Block[]{(Block)ThedullingModBlocks.OMEGA_ALTAR.get()}).build(null)
   );
   public static final RegistryObject<BlockEntityType<AncientReactorBlockEntity>> ANCIENT_REACTOR = BLOCK_ENTITIES.register(
      "ancient_reactor", () -> Builder.of(AncientReactorBlockEntity::new, new Block[]{(Block)ThedullingModBlocks.ANCIENT_REACTOR.get()}).build(null)
   );
   public static final RegistryObject<BlockEntityType<MourningTurnipPlantBlockEntity>> MOURNING_TURNIP_PLANT = BLOCK_ENTITIES.register(
      "mourning_turnip_plant",
      () -> Builder.of(MourningTurnipPlantBlockEntity::new, new Block[]{(Block)ThedullingModBlocks.MOURNING_TURNIP_PLANT.get()}).build(null)
   );
   public static final RegistryObject<BlockEntityType<LlwydCoreBlockEntity>> LLWYD_CORE = BLOCK_ENTITIES.register(
      "llwyd_core", () -> Builder.of(LlwydCoreBlockEntity::new, new Block[]{(Block)ThedullingModBlocks.LLWYD_CORE.get()}).build(null)
   );
   public static final RegistryObject<BlockEntityType<DisplayCageBlockEntity>> DISPLAY_CAGE = BLOCK_ENTITIES.register(
      "display_cage", () -> Builder.of(DisplayCageBlockEntity::new, new Block[]{(Block)ThedullingModBlocks.DISPLAY_CAGE.get()}).build(null)
   );
   public static final RegistryObject<BlockEntityType<ShredderBlockEntity>> SHREDDER = BLOCK_ENTITIES.register(
      "shredder",
      () -> Builder.of(
               ShredderBlockEntity::new,
               new Block[]{
                  (Block)ThedullingModBlocks.SHREDDER.get(),
                  (Block)ThedullingModBlocks.VERGLASTEEL_SHREDDER.get(),
                  (Block)ThedullingModBlocks.SACRED_SHREDDER.get()
               }
            )
            .build(null)
   );
   public static final RegistryObject<BlockEntityType<LootBlockBlockEntity>> LOOT_BLOCK = BLOCK_ENTITIES.register(
      "loot_block", () -> Builder.of(LootBlockBlockEntity::new, new Block[]{(Block)ThedullingModBlocks.LOOT_BLOCK.get()}).build(null)
   );
   public static final RegistryObject<BlockEntityType<BurgeoningHeartBlockEntity>> BURGEONING_HEART = BLOCK_ENTITIES.register(
      "burgeoning_heart", () -> Builder.of(BurgeoningHeartBlockEntity::new, new Block[]{(Block)ThedullingModBlocks.BURGEONING_HEART.get()}).build(null)
   );

   private ThedullingModBlockEntities() {
   }
}
