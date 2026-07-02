package net.mcreator.thedulling;

import net.mcreator.thedulling.client.BurgeoningSolarRenderEvents;
import net.mcreator.thedulling.client.HealingPylonRenderEvents;
import net.mcreator.thedulling.client.ManaHudOverlay;
import net.mcreator.thedulling.client.render.NullifierTetherVfxRenderer;
import net.mcreator.thedulling.client.render.RadiationFieldRenderer;
import net.mcreator.thedulling.client.render.ShadowOrbRenderer;
import net.mcreator.thedulling.client.renderer.ActiveSecurityBlockRenderer;
import net.mcreator.thedulling.client.renderer.AncientSquidRenderer;
import net.mcreator.thedulling.client.renderer.ArcaneOrbRenderer;
import net.mcreator.thedulling.client.renderer.BloodVortexRenderer;
import net.mcreator.thedulling.client.renderer.BoneSpikeRenderer;
import net.mcreator.thedulling.client.renderer.BurgeoningSporeRenderer;
import net.mcreator.thedulling.client.renderer.ConsumptionVortexRenderer;
import net.mcreator.thedulling.client.renderer.CycloneRenderer;
import net.mcreator.thedulling.client.renderer.DarkEnergyProjectileRenderer;
import net.mcreator.thedulling.client.renderer.DarkLanceRenderer;
import net.mcreator.thedulling.client.renderer.DisplayCageBlockEntityRenderer;
import net.mcreator.thedulling.client.renderer.DullstoneBoulderRenderer;
import net.mcreator.thedulling.client.renderer.EnergyVortexRenderer;
import net.mcreator.thedulling.client.renderer.EssenceRuneRenderer;
import net.mcreator.thedulling.client.renderer.HolyBladeRenderer;
import net.mcreator.thedulling.client.renderer.HypernovaCoreRenderer;
import net.mcreator.thedulling.client.renderer.HypernovaExplosionRenderer;
import net.mcreator.thedulling.client.renderer.IceBoulderRenderer;
import net.mcreator.thedulling.client.renderer.IceSpikeRenderer;
import net.mcreator.thedulling.client.renderer.KeresLanceRenderer;
import net.mcreator.thedulling.client.renderer.LightningOrbEntityRenderer;
import net.mcreator.thedulling.client.renderer.LootBlockBlockEntityRenderer;
import net.mcreator.thedulling.client.renderer.MagmaBoulderRenderer;
import net.mcreator.thedulling.client.renderer.NebulaBoomRenderer;
import net.mcreator.thedulling.client.renderer.NebulaChargeRenderer;
import net.mcreator.thedulling.client.renderer.NullifierCollapseVfxRenderer;
import net.mcreator.thedulling.client.renderer.PlasmaSphereRenderer;
import net.mcreator.thedulling.client.renderer.RisingBlockRenderer;
import net.mcreator.thedulling.client.renderer.RootSpikeRenderer;
import net.mcreator.thedulling.client.renderer.SpikeTrapRenderer;
import net.mcreator.thedulling.client.renderer.TestBeamRenderer;
import net.mcreator.thedulling.client.renderer.UmbralBlackHoleRenderer;
import net.mcreator.thedulling.client.renderer.VenomSpikeRenderer;
import net.mcreator.thedulling.client.renderer.WaterBoltRenderer;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public final class ThedullingModClient {
   private ThedullingModClient() {
   }

   @SubscribeEvent
   public static void onClientSetup(FMLClientSetupEvent event) {
      event.enqueueWork(() -> {
         ItemBlockRenderTypes.setRenderLayer((Block)ThedullingModBlocks.EMBERSTONE.get(), RenderType.cutout());
         ItemBlockRenderTypes.setRenderLayer((Block)ThedullingModBlocks.RITUAL_CORE.get(), RenderType.cutout());
         EntityRenderers.register((EntityType)ThedullingModEntities.UMBRAL_BLACK_HOLE.get(), UmbralBlackHoleRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.RISING_BLOCK.get(), RisingBlockRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.TEST_BEAM.get(), TestBeamRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.ROOT_SPIKE.get(), RootSpikeRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.SPIKE_TRAP.get(), SpikeTrapRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.CONSUMPTION_VORTEX.get(), ConsumptionVortexRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.PLASMA_SPHERE.get(), PlasmaSphereRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.HYPERNOVA_CORE.get(), HypernovaCoreRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.HYPERNOVA_EXPLOSION.get(), HypernovaExplosionRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.ENERGY_VORTEX.get(), EnergyVortexRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.SHADOW_ORB.get(), ShadowOrbRenderer::new);
         event.enqueueWork(() -> {
            EntityRenderers.register((EntityType)ThedullingModEntities.NEBULA_CHARGE.get(), NebulaChargeRenderer::new);
            EntityRenderers.register((EntityType)ThedullingModEntities.NEBULA_BOOM.get(), NebulaBoomRenderer::new);
         });
         BlockEntityRenderers.register((BlockEntityType)ThedullingModBlockEntities.DISPLAY_CAGE.get(), DisplayCageBlockEntityRenderer::new);
         ItemBlockRenderTypes.setRenderLayer((Block)ThedullingModBlocks.SHINE_PETALS.get(), RenderType.cutout());
         EntityRenderers.register((EntityType)ThedullingModEntities.ANCIENT_SQUID.get(), AncientSquidRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.ARCANE_ORB.get(), ArcaneOrbRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.ACTIVE_SECURITY_BLOCK.get(), ActiveSecurityBlockRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.CYCLONE.get(), CycloneRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.WATER_BOLT.get(), WaterBoltRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.RADIATION_FIELD.get(), RadiationFieldRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.HOLY_BLADE.get(), HolyBladeRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.BLOOD_VORTEX.get(), BloodVortexRenderer::new);
         BlockEntityRenderers.register((BlockEntityType)ThedullingModBlockEntities.LOOT_BLOCK.get(), LootBlockBlockEntityRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.KERES_LANCE.get(), KeresLanceRenderer::new);
         MinecraftForge.EVENT_BUS.register(new BurgeoningSolarRenderEvents());
         MinecraftForge.EVENT_BUS.register(new HealingPylonRenderEvents());
         EntityRenderers.register((EntityType)ThedullingModEntities.NULLIFIER_COLLAPSE_VFX.get(), NullifierCollapseVfxRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.DARK_LANCE.get(), DarkLanceRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.BURGEONING_SPORE.get(), BurgeoningSporeRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.NULLIFIER_TETHER_VFX.get(), NullifierTetherVfxRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.LIGHTNING_ORB.get(), LightningOrbEntityRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.ESSENCE_RUNE.get(), EssenceRuneRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.DRIFTER_EYE_PROJECTILE.get(), ThrownItemRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.BONE_SPIKE.get(), BoneSpikeRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.DULLSTONE_BOULDER.get(), DullstoneBoulderRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.ICE_SPIKE.get(), IceSpikeRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.DARK_ENERGY_PROJECTILE.get(), DarkEnergyProjectileRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.ICE_BOULDER.get(), IceBoulderRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.MAGMA_BOULDER.get(), MagmaBoulderRenderer::new);
         EntityRenderers.register((EntityType)ThedullingModEntities.VENOM_SPIKE.get(), VenomSpikeRenderer::new);
      });
   }

   @SubscribeEvent
   public static void registerGuiOverlays(RegisterGuiOverlaysEvent event) {
      event.registerAbove(VanillaGuiOverlay.AIR_LEVEL.id(), "mana_bar", ManaHudOverlay.OVERLAY);
   }
}
