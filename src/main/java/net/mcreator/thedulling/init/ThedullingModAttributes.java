package net.mcreator.thedulling.init;

import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.Clone;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@EventBusSubscriber(
   bus = Bus.MOD
)
public class ThedullingModAttributes {
   public static final DeferredRegister<Attribute> REGISTRY = DeferredRegister.create(ForgeRegistries.ATTRIBUTES, "thedulling");
   public static final RegistryObject<Attribute> NUTRITION = REGISTRY.register(
      "nutrition", () -> new RangedAttribute("attribute.thedulling.nutrition", 0.0, 0.0, 10.0).setSyncable(true)
   );
   public static final RegistryObject<Attribute> TIER = REGISTRY.register(
      "tier", () -> new RangedAttribute("attribute.thedulling.tier", 0.0, 0.0, 4.0).setSyncable(true)
   );
   public static final RegistryObject<Attribute> STAINATT = REGISTRY.register(
      "stainatt", () -> new RangedAttribute("attribute.thedulling.stainatt", 1.0, 0.0, 1.0).setSyncable(true)
   );
   public static final RegistryObject<Attribute> WARMTH = REGISTRY.register(
      "warmth", () -> new RangedAttribute("attribute.thedulling.warmth", 0.0, 0.0, 1024.0).setSyncable(true)
   );
   public static final RegistryObject<Attribute> DULL = REGISTRY.register(
      "dull", () -> new RangedAttribute("attribute.thedulling.dull", 1.0, 1.0, 2.0).setSyncable(true)
   );
   public static final RegistryObject<Attribute> MANA = REGISTRY.register(
      "mana", () -> new RangedAttribute("attribute.thedulling.mana", 0.0, 0.0, 1024.0).setSyncable(true)
   );
   public static final RegistryObject<Attribute> MANA_COST = REGISTRY.register(
      "mana_cost", () -> new RangedAttribute("attribute.thedulling.mana_cost", 0.0, 0.0, 1024.0).setSyncable(true)
   );
   public static final RegistryObject<Attribute> GRAVITY_SCALE = REGISTRY.register(
      "gravity_scale", () -> new RangedAttribute("attribute.thedulling.gravity_scale", 1.0, 0.0, 4.0).setSyncable(true)
   );

   @SubscribeEvent
   public static void addAttributes(EntityAttributeModificationEvent event) {
      List.of((EntityType)ThedullingModEntities.SNATCHER.get(), (EntityType)ThedullingModEntities.COLLECTOR.get())
         .stream()
         .filter(DefaultAttributes::hasSupplier)
         .map(entityType -> (EntityType)entityType)
         .collect(Collectors.toList())
         .forEach(entity -> event.add(entity, (Attribute)NUTRITION.get()));
      List.of((EntityType)ThedullingModEntities.APOSTLE.get())
         .stream()
         .filter(DefaultAttributes::hasSupplier)
         .map(entityType -> (EntityType)entityType)
         .collect(Collectors.toList())
         .forEach(entity -> event.add(entity, (Attribute)TIER.get()));
      List.of((EntityType)ThedullingModEntities.STAIN.get())
         .stream()
         .filter(DefaultAttributes::hasSupplier)
         .map(entityType -> (EntityType)entityType)
         .collect(Collectors.toList())
         .forEach(entity -> event.add(entity, (Attribute)STAINATT.get()));
      event.add(EntityType.PLAYER, (Attribute)WARMTH.get());
      List.of(
            (EntityType)ThedullingModEntities.ABDUCTOR.get(),
            (EntityType)ThedullingModEntities.APOSTLE.get(),
            (EntityType)ThedullingModEntities.ARCANE_ENERGY.get(),
            (EntityType)ThedullingModEntities.BISHOP.get(),
            (EntityType)ThedullingModEntities.BLOOMING_PRAETORIAN.get(),
            (EntityType)ThedullingModEntities.BLOOMING_ZEALOT.get(),
            (EntityType)ThedullingModEntities.BUILDER.get(),
            (EntityType)ThedullingModEntities.CATALYZER.get(),
            (EntityType)ThedullingModEntities.CHOIR.get(),
            (EntityType)ThedullingModEntities.COLLECTOR.get(),
            (EntityType)ThedullingModEntities.COLOSSUS.get(),
            (EntityType)ThedullingModEntities.COLOSSUS_EYE.get(),
            (EntityType)ThedullingModEntities.CONFORMIST.get(),
            (EntityType)ThedullingModEntities.CRUSHER.get(),
            (EntityType)ThedullingModEntities.CURSEBRINGER.get(),
            (EntityType)ThedullingModEntities.DEACON.get(),
            (EntityType)ThedullingModEntities.DEMIGOD.get(),
            (EntityType)ThedullingModEntities.DESTROYER.get(),
            (EntityType)ThedullingModEntities.DULL_HEALER.get(),
            (EntityType)ThedullingModEntities.DULL_PRIEST.get(),
            (EntityType)ThedullingModEntities.DULLBLAST.get(),
            (EntityType)ThedullingModEntities.DULLCHEST.get(),
            (EntityType)ThedullingModEntities.DULLCOPTER.get(),
            (EntityType)ThedullingModEntities.DULLCUBE.get(),
            (EntityType)ThedullingModEntities.DULLGUNNER.get(),
            (EntityType)ThedullingModEntities.DULLHOVER.get(),
            (EntityType)ThedullingModEntities.DULLSHOT.get(),
            (EntityType)ThedullingModEntities.DULLWYRM_BODY.get(),
            (EntityType)ThedullingModEntities.DULLWYRM_HEAD.get(),
            (EntityType)ThedullingModEntities.ENDULLMAN.get(),
            (EntityType)ThedullingModEntities.EXPLODING_PILLAR.get(),
            (EntityType)ThedullingModEntities.FROSTSHOT.get(),
            (EntityType)ThedullingModEntities.GAZE.get(),
            (EntityType)ThedullingModEntities.GLUTTON.get(),
            (EntityType)ThedullingModEntities.GOSPELER.get(),
            (EntityType)ThedullingModEntities.GRASPER.get(),
            (EntityType)ThedullingModEntities.HARUSPEX.get(),
            (EntityType)ThedullingModEntities.HARVESTER.get(),
            (EntityType)ThedullingModEntities.HEXRINGER.get(),
            (EntityType)ThedullingModEntities.HULKING_ABBOT.get(),
            (EntityType)ThedullingModEntities.INJECTOR.get(),
            (EntityType)ThedullingModEntities.JUDGEMENT.get(),
            (EntityType)ThedullingModEntities.MACROLIQUARY.get(),
            (EntityType)ThedullingModEntities.NOVACULA.get(),
            (EntityType)ThedullingModEntities.OBSIDIAN_BLAST.get(),
            (EntityType)ThedullingModEntities.OBSIDIAN_VERDICT.get(),
            (EntityType)ThedullingModEntities.PRAEFECTUS.get(),
            (EntityType)ThedullingModEntities.PRAETORIAN.get(),
            (EntityType)ThedullingModEntities.PREACHER.get(),
            (EntityType)ThedullingModEntities.PRIEST_RELIQUARY.get(),
            (EntityType)ThedullingModEntities.PROPHET.get(),
            (EntityType)ThedullingModEntities.PROSECUTOR.get(),
            (EntityType)ThedullingModEntities.PROTECTOR.get(),
            (EntityType)ThedullingModEntities.RAMPART.get(),
            (EntityType)ThedullingModEntities.RELIQUARY.get(),
            (EntityType)ThedullingModEntities.RETRIBUTE.get(),
            (EntityType)ThedullingModEntities.REVEREND.get(),
            (EntityType)ThedullingModEntities.ROLLER.get(),
            (EntityType)ThedullingModEntities.RUNNER.get(),
            (EntityType)ThedullingModEntities.SAVANT.get(),
            (EntityType)ThedullingModEntities.SAWBLADE.get(),
            (EntityType)ThedullingModEntities.SCULK_DISCIPLE.get(),
            (EntityType)ThedullingModEntities.SEA_SHAMBLER.get(),
            (EntityType)ThedullingModEntities.SEAWALKER.get(),
            (EntityType)ThedullingModEntities.SENTINEL.get(),
            (EntityType)ThedullingModEntities.SHAMBLER.get(),
            (EntityType)ThedullingModEntities.SHAMBLING.get(),
            (EntityType)ThedullingModEntities.SKYCALLER.get(),
            (EntityType)ThedullingModEntities.SLAGSHOT.get(),
            (EntityType)ThedullingModEntities.SNATCHER.get(),
            (EntityType)ThedullingModEntities.STAIN.get(),
            (EntityType)ThedullingModEntities.STALKER.get(),
            (EntityType)ThedullingModEntities.SUBJUGATOR.get(),
            (EntityType)ThedullingModEntities.SUMMONER.get(),
            (EntityType)ThedullingModEntities.SYCOPHANT.get(),
            (EntityType)ThedullingModEntities.TERRAFORMER.get(),
            (EntityType)ThedullingModEntities.THE_INCREDIDULL.get(),
            (EntityType)ThedullingModEntities.UMBRAPHILE.get(),
            (EntityType)ThedullingModEntities.VEIL.get(),
            (EntityType)ThedullingModEntities.WARBLE.get(),
            (EntityType)ThedullingModEntities.WARPMIND.get(),
            (EntityType)ThedullingModEntities.WATCHFUL_SHAMBLER.get(),
            (EntityType)ThedullingModEntities.WYRDSHOT.get(),
            (EntityType)ThedullingModEntities.YVXZ.get(),
            (EntityType)ThedullingModEntities.GELBOMB.get(),
            (EntityType)ThedullingModEntities.DIVINE_VOID.get(),
            (EntityType)ThedullingModEntities.DEVASTATOR.get(),
            (EntityType)ThedullingModEntities.ROOT_REAPER.get(),
            (EntityType)ThedullingModEntities.MYCOFEX.get(),
            (EntityType)ThedullingModEntities.MISSIONARY.get(),
            (EntityType)ThedullingModEntities.DIMENSIONAL_ENERGY.get(),
            (EntityType)ThedullingModEntities.LEGATUS.get(),
            (EntityType)ThedullingModEntities.BUTCHER.get(),
            (EntityType)ThedullingModEntities.DRILLER.get(),
            (EntityType)ThedullingModEntities.TORTURED_SOUL.get(),
            (EntityType)ThedullingModEntities.PLAGUER.get(),
            (EntityType)ThedullingModEntities.GREAT_DEVOURER.get(),
            (EntityType)ThedullingModEntities.DULLWARK.get(),
            (EntityType)ThedullingModEntities.VILLAGE_EATER.get(),
            (EntityType)ThedullingModEntities.EVISCERATOR.get(),
            (EntityType)ThedullingModEntities.THE_ADAPTICON.get(),
            (EntityType)ThedullingModEntities.PROBE.get(),
            (EntityType)ThedullingModEntities.FONTANUS.get(),
            (EntityType)ThedullingModEntities.GULPER.get(),
            (EntityType)ThedullingModEntities.KER.get(),
            (EntityType)ThedullingModEntities.KERES_LEADER.get(),
            (EntityType)ThedullingModEntities.NULLIFIER.get(),
            (EntityType)ThedullingModEntities.NULLIFIER_HEART.get(),
            (EntityType)ThedullingModEntities.INQUISITOR.get(),
            (EntityType)ThedullingModEntities.HEALING_PYLON.get(),
            (EntityType)ThedullingModEntities.BONE_HOARDER.get(),
            (EntityType)ThedullingModEntities.DECEIVER.get(),
            (EntityType)ThedullingModEntities.SEPULCHRE_ANCHORITE.get(),
            (EntityType)ThedullingModEntities.STARGAZER_ANCHORITE.get(),
            (EntityType)ThedullingModEntities.HOLY_VASSAL.get(),
            (EntityType)ThedullingModEntities.KAISER.get(),
            (EntityType)ThedullingModEntities.ARCHON.get(),
            (EntityType)ThedullingModEntities.BLACKGUARD.get(),
            (EntityType)ThedullingModEntities.GOLIATH.get(),
            (EntityType)ThedullingModEntities.CHRONOMANCER.get(),
            (EntityType)ThedullingModEntities.SALACIAN.get(),
            (EntityType)ThedullingModEntities.FIRSTBORN_AVATAR.get(),
            (EntityType)ThedullingModEntities.MOCKERY.get()
         )
         .stream()
         .filter(DefaultAttributes::hasSupplier)
         .map(entityType -> (EntityType)entityType)
         .collect(Collectors.toList())
         .forEach(entity -> event.add(entity, (Attribute)DULL.get()));
      event.add(EntityType.PLAYER, (Attribute)MANA.get());
      event.add(EntityType.PLAYER, (Attribute)MANA_COST.get());
      event.add(EntityType.PLAYER, (Attribute)GRAVITY_SCALE.get());
   }

   @EventBusSubscriber
   public static class PlayerAttributesSync {
      @SubscribeEvent
      public static void playerClone(Clone event) {
         Player oldPlayer = event.getOriginal();
         Player newPlayer = event.getEntity();
         newPlayer.getAttribute((Attribute)ThedullingModAttributes.WARMTH.get())
            .setBaseValue(oldPlayer.getAttribute((Attribute)ThedullingModAttributes.WARMTH.get()).getBaseValue());
         newPlayer.getAttribute((Attribute)ThedullingModAttributes.MANA.get())
            .setBaseValue(oldPlayer.getAttribute((Attribute)ThedullingModAttributes.MANA.get()).getBaseValue());
         newPlayer.getAttribute((Attribute)ThedullingModAttributes.MANA_COST.get())
            .setBaseValue(oldPlayer.getAttribute((Attribute)ThedullingModAttributes.MANA_COST.get()).getBaseValue());
         newPlayer.getAttribute((Attribute)ThedullingModAttributes.GRAVITY_SCALE.get())
            .setBaseValue(oldPlayer.getAttribute((Attribute)ThedullingModAttributes.GRAVITY_SCALE.get()).getBaseValue());
      }
   }
}
