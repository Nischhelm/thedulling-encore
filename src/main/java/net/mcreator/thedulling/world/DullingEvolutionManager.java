package net.mcreator.thedulling.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.mcreator.thedulling.EnchantedLivingHandler;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.mcreator.thedulling.util.DullingEntityTypeTags;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

public final class DullingEvolutionManager {
   public static final TagKey<EntityType<?>> DULL_TYPE_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   public static final String EVO_FIRE = "fire_adapted";
   public static final String EVO_SCULK = "sculk_mastery";
   public static final String EVO_SHADOW_SHELL = "shadow_shell";
   public static final String EVO_ENCHANT = "enchantment_mastery";
   public static final String EVO_VAMPIRISM = "vampirism_harvest";
   public static final List<String> ALL_EVOLUTIONS = List.of("fire_adapted", "sculk_mastery", "enchantment_mastery", "vampirism_harvest", "shadow_shell");

   private DullingEvolutionManager() {
   }

   public static boolean isDull(Entity e) {
      return e.getType().is(DULL_TYPE_TAG) ? true : e.getTags().contains("minecraft:dull");
   }

   public static boolean isUnlocked(MinecraftServer server, String evoId) {
      return DullingEvolutionsSavedData.get(server).unlocked.contains(evoId);
   }

   private static Component getEvolutionUnlockAnnouncement(String evoId) {
      if ("fire_adapted".equals(evoId)) {
         return Component.literal("The Dulling has learned to resist fire. They now have... fire... resistance... well, who woulda thunk.")
            .withStyle(s -> s.withColor(TextColor.fromRgb(16755200)));
      } else if ("shadow_shell".equals(evoId)) {
         return Component.literal("The Dulling has learned to bend the shadows into armor. They now have 50% damage reduction when standing in the dark.")
            .withStyle(s -> s.withColor(TextColor.fromRgb(15)).withBold(true));
      } else if ("sculk_mastery".equals(evoId)) {
         return Component.literal(
               "The Dulling has learned to utilize Sculk. They can now walk without triggering sculk sensors, and will also spawn Sculk Disciples."
            )
            .withStyle(s -> s.withColor(TextColor.fromRgb(54998)));
      } else if ("enchantment_mastery".equals(evoId)) {
         return Component.literal(
               "The Dulling has learned to use Enchantments more efficiently. They now have a 1 in 8 chance to spawn enchanted, granting boosted size and stats."
            )
            .withStyle(s -> s.withColor(TextColor.fromRgb(11141375)));
      } else {
         return "vampirism_harvest".equals(evoId)
            ? Component.literal(
                  "The Dulling has learned to harvest their kills more efficiently. They will now heal for a small percentage of their max HP when killing something."
               )
               .withStyle(s -> s.withColor(TextColor.fromRgb(11141120)))
            : null;
      }
   }

   private static void broadcastEvolutionUnlock(MinecraftServer server, String evoId) {
      Component msg = getEvolutionUnlockAnnouncement(evoId);
      if (msg != null) {
         server.getPlayerList().broadcastSystemMessage(msg, false);
      }
   }

   public static List<String> getLockedEvolutions(MinecraftServer server) {
      DullingEvolutionsSavedData data = DullingEvolutionsSavedData.get(server);
      List<String> locked = new ArrayList<>();

      for (String id : ALL_EVOLUTIONS) {
         if (!data.unlocked.contains(id)) {
            locked.add(id);
         }
      }

      return locked;
   }

   public static void applyAllEvolutions(MinecraftServer server, LivingEntity ent) {
      DullingEvolutionsSavedData data = DullingEvolutionsSavedData.get(server);
      if (data.unlocked.contains("fire_adapted")) {
         applyFireAdaptation(ent);
      }

      if (data.unlocked.contains("shadow_shell")) {
         applyShadowShell(ent);
      }

      if (data.unlocked.contains("sculk_mastery")) {
         applySculkMastery(ent);
      }
   }

   public static boolean unlockEvolution(MinecraftServer server, String evoId) {
      DullingEvolutionsSavedData data = DullingEvolutionsSavedData.get(server);
      if (data.unlocked.contains(evoId)) {
         return false;
      } else {
         data.unlocked.add(evoId);
         data.setDirty();
         broadcastEvolutionUnlock(server, evoId);

         for (ServerLevel level : server.getAllLevels()) {
            for (Entity e : level.getEntities().getAll()) {
               if (e instanceof LivingEntity) {
                  LivingEntity le = (LivingEntity)e;
                  if (isDull(le)) {
                     applyEvolutionById(evoId, le);
                  }
               }
            }
         }

         return true;
      }
   }

   private static void applyEvolutionById(String evoId, LivingEntity ent) {
      if ("fire_adapted".equals(evoId)) {
         applyFireAdaptation(ent);
      }

      if ("sculk_mastery".equals(evoId)) {
         applySculkMastery(ent);
      }

      if ("vampirism_harvest".equals(evoId)) {
         applyVampirismHarvest(ent);
      }

      if ("shadow_shell".equals(evoId)) {
         applyShadowShell(ent);
      }
   }

   private static void applyFireAdaptation(LivingEntity ent) {
      MobEffectInstance cur = ent.getEffect(MobEffects.FIRE_RESISTANCE);
      if (cur == null || cur.getAmplifier() < 1 || cur.getDuration() < 200) {
         ent.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, Integer.MAX_VALUE, 1, true, false, false));
      }
   }

   private static void applyShadowShell(LivingEntity ent) {
      MobEffect eff = (MobEffect)ThedullingModMobEffects.SHADOW_SHELL.get();
      MobEffectInstance cur = ent.getEffect(eff);
      if (cur == null || cur.getDuration() < 200 || cur.getAmplifier() < 0) {
         ent.addEffect(new MobEffectInstance(eff, Integer.MAX_VALUE, 0, true, false, false));
      }
   }

   private static void applyVampirismHarvest(LivingEntity ent) {
      MobEffect eff = (MobEffect)ThedullingModMobEffects.VAMPIRISM.get();
      MobEffectInstance cur = ent.getEffect(eff);
      if (cur == null || cur.getDuration() < 200 || cur.getAmplifier() < 0) {
         ent.addEffect(new MobEffectInstance(eff, Integer.MAX_VALUE, 0, true, false, false));
      }
   }

   private static void applySculkMastery(LivingEntity ent) {
      MobEffect eff = (MobEffect)ThedullingModMobEffects.MUFFLED.get();
      MobEffectInstance cur = ent.getEffect(eff);
      if (cur == null || cur.getAmplifier() < 0 || cur.getDuration() < 200) {
         ent.addEffect(new MobEffectInstance(eff, Integer.MAX_VALUE, 0, true, false, false));
      }
   }

   @EventBusSubscriber(
      modid = "thedulling",
      bus = Bus.FORGE
   )
   public static class EnchantmentEvolutionSpawnListener {
      private static final String NBT_ENCHANT_ROLL_DONE = "thedulling_evo_enchant_roll_done";
      private static final Set<String> ENCHANT_TYPE_BLACKLIST = Set.of(
         "stain",
         "warpmind",
         "terracube",
         "dullwyrm_head",
         "dullwyrm_body",
         "sycophant",
         "warble",
         "harvester",
         "retribute",
         "exploding_pillar",
         "dullcube",
         "colossus",
         "terraformer",
         "umbraphile",
         "skycaller",
         "the_incredidull",
         "bone_hoarder",
         "dull_priest",
         "priest_reliquary",
         "veil",
         "meteor",
         "yvxz",
         "praefectus",
         "demigod",
         "devastator",
         "the_adapticon"
      );

      @SubscribeEvent
      public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
         if (event.getLevel() instanceof ServerLevel level) {
            if (!event.loadedFromDisk()) {
               if (event.getEntity() instanceof LivingEntity le) {
                  if (DullingEvolutionManager.isDull(le)) {
                     if (!DullingEntityTypeTags.isSpecial(le)) {
                        MinecraftServer server = level.getServer();
                        if (server != null) {
                           if (DullingEvolutionManager.isUnlocked(server, "enchantment_mastery")) {
                              if (!le.getPersistentData().getBoolean("thedulling_evo_enchant_roll_done")) {
                                 le.getPersistentData().putBoolean("thedulling_evo_enchant_roll_done", true);
                                 if (!EnchantedLivingHandler.isEnchanted(le)) {
                                    if (level.getRandom().nextInt(8) == 0) {
                                       EnchantedLivingHandler.setEnchanted(le, true);
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
