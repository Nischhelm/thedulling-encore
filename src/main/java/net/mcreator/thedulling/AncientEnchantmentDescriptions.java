package net.mcreator.thedulling;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.registries.ForgeRegistries;

public final class AncientEnchantmentDescriptions {
   private static final Map<ResourceLocation, String> DESCRIPTIONS = new HashMap<>();
   private static boolean initialized = false;

   private AncientEnchantmentDescriptions() {
   }

   private static void blank(ResourceLocation id) {
      DESCRIPTIONS.put(id, "");
   }

   private static void desc(ResourceLocation id, String text) {
      DESCRIPTIONS.put(id, text);
   }

   private static void initIfNeeded() {
      if (!initialized) {
         initialized = true;
         desc(ResourceLocation.fromNamespaceAndPath("thedulling", "razor_sharpness"), "Same damage boost as Sharpness VII, additionally grants +0.2 attack speed.");
         desc(ResourceLocation.fromNamespaceAndPath("thedulling", "scourge_of_arachne"), "4x damage against arthropods, emit a damaging shockwave upon killing an arthropod.");
         desc(ResourceLocation.fromNamespaceAndPath("thedulling", "infernal_aspect"), "Applies the Inferno effect for 4s on hit.");
         desc(
            ResourceLocation.fromNamespaceAndPath("thedulling", "sweeping_storm"),
            "Same as Sweeping V. On sweep attack, surrounding enemies will be hit by sweep attacks that deal 50% of the attack's damage."
         );
         desc(ResourceLocation.fromNamespaceAndPath("thedulling", "midas_touch"), "Same as Looting V, also gain Luck II upon killing a mob.");
         desc(ResourceLocation.fromNamespaceAndPath("thedulling", "everlasting"), "Same as Unbreaking V. When taking damage, 5% chance to emit a damaging shockwave.");
         desc(
            ResourceLocation.fromNamespaceAndPath("thedulling", "demonic_reflection"),
            "Attackers receive 5-10% of their own damage, stacking up to 20-25% damage reflection with a full set of armor. When taking more than 10 damage in a single hit, emit a damaging shockwave."
         );
         desc(ResourceLocation.fromNamespaceAndPath("thedulling", "titanfist"), "Titanic knockback, 1.5x block and entity reach.");
         desc(ResourceLocation.fromNamespaceAndPath("thedulling", "hadal_respiration"), "Eternal water breathing.");
         desc(
            ResourceLocation.fromNamespaceAndPath("thedulling", "luck_of_the_seven_seas"), "Same as Luck of the Sea V, additionally has 10% chance to duplicate reeled in loot."
         );
         desc(
            ResourceLocation.fromNamespaceAndPath("thedulling", "irresistible_lure"),
            "It practically falls in their mouths! Additionally, living sea creatures are attracted to you while the rod is held."
         );
         desc(
            ResourceLocation.fromNamespaceAndPath("thedulling", "maelstrom"),
            "Same as Riptide V, additionally grants one free Riptide dash out of water. The waterless dash has a 4s cooldown."
         );
         desc(ResourceLocation.fromNamespaceAndPath("thedulling", "whaling"), "Same as Impaling X, additionally grants +3 base damage and +0.4 attack speed universally.");
         desc(ResourceLocation.fromNamespaceAndPath("thedulling", "tempest"), "No longer requires a thunderstorm to summon lightning.");
         desc(ResourceLocation.fromNamespaceAndPath("thedulling", "tantivy"), "Same reload speed as Quick Charge IV. 50% chance to heal 1 HP on reload.");
         desc(
            ResourceLocation.fromNamespaceAndPath("thedulling", "vital_piercing"),
            "Same as Piercing V. Additionally, arrows will apply 10s Bleeding on hit, preventing healing for its duration."
         );
         desc(ResourceLocation.fromNamespaceAndPath("thedulling", "warp_loyalty"), "Trident will teleport back into your hand instead of flying to you.");
         desc(ResourceLocation.fromNamespaceAndPath("thedulling", "olympian_flame"), "Lightning will strike where the arrow lands.");
         desc(ResourceLocation.fromNamespaceAndPath("thedulling", "divine_punch"), "Same as Punch III. Additionally, entities surrounding the victim will be pushed outward.");
         desc(ResourceLocation.fromNamespaceAndPath("thedulling", "volant_power"), "Same as Power VII, additionally grants +20% arrow velocity.");
         desc(ResourceLocation.fromNamespaceAndPath("thedulling", "void_touch"), "Same as Silk Touch. All block drops are teleported directly into your inventory.");
         desc(
            ResourceLocation.fromNamespaceAndPath("thedulling", "glorious_fortune"),
            "Same as Fortune V, additionally has 50% chance for ALL blocks broken to generate a small amount of XP."
         );
         desc(ResourceLocation.fromNamespaceAndPath("thedulling", "industrial_efficiency"), "Same as Efficiency X, additionally grants 1.5x Block Reach.");
         desc(
            ResourceLocation.fromNamespaceAndPath("thedulling", "arcane_infinity"),
            "Same as vanilla Infinity. For ammo that would not be preserved by vanilla Infinity, instead grants 20% chance to preserve such ammo."
         );
         desc(
            ResourceLocation.fromNamespaceAndPath("thedulling", "arrow_storm"),
            "Crossbow will fire a trio of arrows like Multishot, but each of the three arrows will duplicate into three more arrows just before contact with a target."
         );
         desc(
            ResourceLocation.fromNamespaceAndPath("thedulling", "jotunheim_walker"),
            "Same as Frost Walker II, but can also perpetually maintain the ice beneath you, negating the need to keep moving. Also allows walking on Powder Snow, and grants immunity to Magma Block damage."
         );
         desc(
            ResourceLocation.fromNamespaceAndPath("thedulling", "wraith_speed"),
            "Blazing Soul Speed, additionally grants Resistance II and Fire Resistance II while speed boost is active."
         );
         desc(ResourceLocation.fromNamespaceAndPath("thedulling", "shadow_sneak"), "Shadow Speed + Invisibility while crouching.");
         desc(ResourceLocation.fromNamespaceAndPath("thedulling", "convalescence"), "2x the durability repair of Mending, for the same XP cost.");
         desc(
            ResourceLocation.fromNamespaceAndPath("thedulling", "shark_strider"),
            "Ridiculous underwater speed. Gain Dolphin's Grace II for 10s looping while submerged in water."
         );
         desc(
            ResourceLocation.fromNamespaceAndPath("thedulling", "phoenix_falling"),
            "Flat 90% resistance to Fall Damage. When landing from a height greater than 5 blocks, cast a trio of fireballs."
         );
         desc(
            ResourceLocation.fromNamespaceAndPath("thedulling", "abyssal_affinity"),
            "Same as Aqua Affinity. Additionally, grants Haste II for 10s looping while submerged in any liquid."
         );
         desc(
            ResourceLocation.fromNamespaceAndPath("thedulling", "arcane_protection"),
            "Same as Projectile Protection X, along with flat 50% resistance to Magic Damage, does not stack. Ranged attackers receive 10s Glowing and 5s Slowness II +2s per piece."
         );
         desc(
            ResourceLocation.fromNamespaceAndPath("thedulling", "blast_absorption"),
            "Same as Blast Protection X. Restore 5HP +1 per piece and gain 10s Resistance II +2s per piece when taking damage from an explosion."
         );
         desc(
            ResourceLocation.fromNamespaceAndPath("thedulling", "draconic_protection"),
            "Same as Fire Protection X. Attackers receive Inferno for 2s, up to 8s with full set. Standing in Fire or Soul Fire grants 3s Regeneration II, up to 12s with full set."
         );
         desc(
            ResourceLocation.fromNamespaceAndPath("thedulling", "adaptive_protection"),
            "Same as Protection V. When consecutively taking damage from a certain type, become adapted to that damage type. Only 1 adaptation allowed at a time, cannot adapt to magic damage."
         );
         desc(
            ResourceLocation.fromNamespaceAndPath("thedulling", "radiant_smite"),
            "4x damage against undead mobs, gain Absorption III and Regeneration II upon killing an undead mob."
         );
      }
   }

   public static Component get(Enchantment enchantment) {
      initIfNeeded();
      ResourceLocation id = ForgeRegistries.ENCHANTMENTS.getKey(enchantment);
      if (id == null) {
         return Component.literal("").withStyle(ChatFormatting.GOLD);
      } else {
         String text = DESCRIPTIONS.get(id);
         if (text == null) {
            text = "";
         }

         return Component.literal(text).withStyle(ChatFormatting.GOLD);
      }
   }
}
