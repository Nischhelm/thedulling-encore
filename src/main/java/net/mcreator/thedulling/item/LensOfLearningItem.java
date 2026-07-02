package net.mcreator.thedulling.item;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;
import net.mcreator.thedulling.HealingPylonNetworkManager;
import net.mcreator.thedulling.entity.HealingPylonEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.registries.ForgeRegistries;

public class LensOfLearningItem extends Item {
   private static final double RANGE = 48.0;
   private static final Map<String, LensOfLearningItem.LensEntry> INFO_BY_ID = new HashMap<>();
   private static final Map<HealingPylonNetworkManager.PylonType, LensOfLearningItem.LensEntry> PYLON_INFO_BY_TYPE = new HashMap<>();
   private static final int[] LENS_TEXT_COLORS = new int[]{
      16733525, 16755200, 16777045, 5635925, 5636095, 5609983, 11163135, 16733695, 16751052, 14207136, 6750169, 16777215
   };
   private static final List<LensOfLearningItem.TraitInfo> TRAIT_INFOS = List.of(
      trait("minecraft:dull", "Dulling Unit", 14207136),
      trait("thedulling:burgeoning", "Burgeoning Unit", 6736964),
      trait("thedulling:veiledimmune", "Immune to Veils", 16751001),
      trait("thedulling:warmcreature", "Heat Source", 16750848),
      trait("dullingattack:grunt", "Fodder Class", 8421504),
      trait("dullingattack:artillery", "Artillery Class", 8421504),
      trait("dullingattack:assassin", "Assassin Class", 8421504),
      trait("dullingattack:bruiser", "Bruiser Class", 8421504),
      trait("dullingattack:controller", "Controller Class", 8421504),
      trait("dullingattack:passive", "Support Class", 8421504),
      trait("dullingattack:skirmisher", "Pursuit Class", 8421504),
      trait("dullingattack:tank", "Tank Class", 8421504),
      trait("thedulling:boss", "Boss", 14505471),
      trait("thedulling:gorelick", "Child of the Goremother", 16711680),
      trait("thedulling:tier_zero", "Dulling Tier 0", 8421504),
      trait("thedulling:tier_one", "Dulling Tier 1", 16777215),
      trait("thedulling:tier_two", "Dulling Tier 2", 16777045),
      trait("thedulling:tier_three", "Dulling Tier 3", 16755200),
      trait("thedulling:tier_four", "Dulling Tier 4", 16724787),
      trait("thedulling:tier_five", "Dulling Tier 5", 7995452),
      trait("thedulling:tier_six", "Dulling Tier 6", 4513279),
      trait("thedulling:hybrid", "Hybrid Unit", 9132587),
      trait("thedulling:eclipse", "Eclipse Unit", 3368703),
      trait("thedulling:evolution", "Evolution Unit", 43656),
      trait("dullingutil:commander", "Commander Unit", 4513279),
      trait("thedulling:llwydimmune", "Immune to Llwyd Roots", 43656),
      trait("thedulling:aquatic", "Aquatic", 2245887),
      trait("dullingcap:anti_air", "Anti Air Unit", 7851263),
      trait("dullingcap:anti_heal", "Anti Healing Unit", 9132587),
      trait("dullingcap:block_breaking", "Destructive", 3368703),
      trait("dullingcap:cleanser", "Harmful Effect Cleanser", 16733695),
      trait("dullingcap:healer", "Healer Unit", 16751052),
      trait("dullingcap:long_range", "Long Ranged Fighter", 6750169),
      trait("dullingcap:stationary", "Anchored", 26146)
   );
   private static final List<Component> RANDOM_TIPS = List.of(
      Component.literal("Be sure to check the recipe book when you acquire a new Dulling resource."),
      Component.literal(
         "During the Dulling's invasion, they will eventually begin construction of a mysterious megastructure known as 'The Spire'. Its presence is marked by the appearance of a golden tower of light that stretches into the sky. It is recommended to wait until you have massively improved your equipment before infiltrating the Spire, as it is guarded by dangerous warriors known as The Keres."
      ),
      Component.literal(
         "Missionaries are the first units that will start spawning when the infection is activated. With enough kills, they will create Probes, which grow Dulling blocks and structures in a wide area, claiming several chunks."
      ),
      Component.literal(
         "Gorelicks are intelligent creatures found in the Lost Interfold dimension. Through earning their trust, you can unlock various mechanics such as riding their shoulders, getting healed by them, or even feeding them Flesh Apples to duplicate them."
      ),
      Component.literal(
         "When in the Heart of the Dulling dimension, you can go fishing in Dullgel to get valuable loot, but this may also disturb any Dulling constructs who were bathing in the liquid."
      ),
      Component.literal(
         "Once the Veil latches onto a host, it becomes inseparable without killing the host. In order to safely remove it, you need to craft a Veilbreaker."
      ),
      Component.literal(
         "HERETIC is a status effect that deals 10% of the target's max HP per second. That's usually only 2 dps for you, but for something like an Iron Golem, it can be deadly. However, it is capped at 20."
      ),
      Component.literal(
         "The Lost Interfold dimension has become deathly cold after the Dulling destroyed everything. When you are not near a heat source, you will freeze over time."
      ),
      Component.literal(
         "You may notice some armors having a Warmth stat. This reduces the speed at which you freeze over time in the Lost Interfold, but can never fully prevent freezing."
      ),
      Component.literal(
         "Once you have activated the infection by destroying the Core, the way to eventually defeat it is by crafting and placing a new Sacreligious Core, which will prevent Missionaries from spawning naturally in your world. However, if you allowed the infection to get too powerful, it may leave behind traces that you will have to hunt down and destroy."
      ),
      Component.literal(
         "As the Dulling infection grows stronger, it will advance in tier. With each new tier, it will gain the ability to spawn new mobs, evolve, and adapt to your strategies. They may even learn to change the climate of the world itself."
      ),
      Component.literal("Persecuted is a status effect that causes Dulling units to be able to see the victim from twice as far."),
      Component.literal(
         "The Dulling has a long history with the Overworld, predating your arrival. Remnants of their influence may be found deep underground, look for a dungeon made of green bricks."
      ),
      Component.literal(
         "Stratagers are powerful Illager warriors who can be found camping out in Pillager Outposts. In the wake of a previous Dulling invasion, they have trained and equipped themselves specifically to combat the Dull Church in case of its return. They can serve as strong mutual allies, so long as you don't accidentally hit them."
      ),
      Component.literal(
         "The Dullnode is a rare block that automatically claims 1 Dulling Chunk when placed. Without a Dullnode, 64 Dulling blocks are required in a chunk to make it Dulling-owned. You can therefore cleanse a Dulling Chunk, albeit tediuously, by simply removing any Dulling blocks present."
      ),
      Component.literal(
         "The Dulling features a magic system based around the Mana stat. Mana is used as fuel for certain item abilities, and your Max Mana can be increased through certain equipment or consumables. When you are able to use Mana, you can regenerate it by collecting XP. The Eye of the Matriarch item could point you in the right direction."
      ),
      Component.literal(
         "The Dulling learns from every battle with you and adapts to your playstyle. Change your strategy often to prevent them from developing methods to kill you quickly. For example, if you are overly reliant on potion effects or golden apples, they will begin to deploy units that can cleanse or counter positive effects."
      ),
      Component.literal(
         "The Stain is a living totem of Dullstone that arrives in your world soon after the Dulling reaches tier 5. It makes the Overworld significantly more difficult to live in, able to estimate your base location and send units to destroy it."
      ),
      Component.literal(
         "Many Dulling units have unique abilities that correspond with a certain specialty. Some units specialize in area denial, some in support, others in ranged suppression. Most Dulling units are easy to deal with on their own, but they synergize well with others, and become deadly in groups. Prioritize your targets carefully."
      ),
      Component.literal(
         "The Lost Interfold dimension is not accessed via a portal. Instead, you hold a Black Ice Shard in your hand while your head is submerged in Powder Snow."
      ),
      Component.literal("Stuck in the Lost Interfold dimension? There are ways to get a new Black Ice Shard."),
      Component.literal(
         "In the Lost Interfold, you can find a unique plant called the Mourning Turnip. They can be right clicked with shears to obtain a cutting, allowing you to grow a new one."
      ),
      Component.literal(
         "If you have a mod installed that adds a new dimension, be warned that Dull Missionaries can spawn in any modded dimension and start spreading the infection there. This can be disabled with a gamerule."
      ),
      Component.literal(
         "Mods such as Jade, JEI, and Enchantment Descriptions are highly recommended to enhance your experience playing the Dulling. As of now, this mod is still an actively ongoing project, and admittedly, certain mechanics may be unclear or esoteric. Join the official Discord server to help improve the project!"
      ),
      Component.literal(
         "Hostile mobs are familiar with the threat posed by the Dull Church, and will be as hostile to it as they are to you. Take advantage of this fact to keep Missionary numbers down."
      ),
      Component.literal(
         "You may notice certain Dulling units drop their own 'core', or a certain Ritual. These are often used for unique equipment or other mechanics, hold onto them for later."
      )
   );
   private static final String NBT_SEEN_TIPS = "thedulling_seen_tips";

   private static int randomLensColor() {
      return LENS_TEXT_COLORS[ThreadLocalRandom.current().nextInt(LENS_TEXT_COLORS.length)];
   }

   private static int randomLensColorExcept(int forbiddenColor) {
      if (LENS_TEXT_COLORS.length <= 1) {
         return forbiddenColor;
      } else {
         int color;
         do {
            color = randomLensColor();
         } while (color == forbiddenColor);

         return color;
      }
   }

   private static Component colorWholeMessage(Component base) {
      return base.copy().withStyle(style -> style.withColor(TextColor.fromRgb(randomLensColor())));
   }

   private static LensOfLearningItem.TraitInfo trait(String tagId, String displayName, int rgb) {
      return new LensOfLearningItem.TraitInfo(tagId, displayName, rgb);
   }

   private static Component buildTraitsLine(Entity target) {
      List<Component> foundTraits = new ArrayList<>();
      EntityType<?> type = target.getType();

      for (LensOfLearningItem.TraitInfo info : TRAIT_INFOS) {
         if (type.is(info.tag)) {
            foundTraits.add(info.display);
         }
      }

      MutableComponent line = Component.literal("Traits: ");
      if (foundTraits.isEmpty()) {
         return line.append(Component.literal("None."));
      } else {
         for (int i = 0; i < foundTraits.size(); i++) {
            if (i > 0) {
               line.append(Component.literal(", "));
            }

            line.append(foundTraits.get(i));
         }

         return line;
      }
   }

   private static Component getRandomTip(ItemStack stack) {
      int size = RANDOM_TIPS.size();
      if (size == 0) {
         return colorWholeMessage(Component.literal("No tips available."));
      } else if (size == 1) {
         return colorWholeMessage(RANDOM_TIPS.get(0));
      } else {
         CompoundTag tag = stack.getOrCreateTag();
         boolean[] seen = new boolean[size];
         int seenCount = 0;
         if (tag.contains("thedulling_seen_tips", 11)) {
            int[] storedSeen = tag.getIntArray("thedulling_seen_tips");

            for (int idx : storedSeen) {
               if (idx >= 0 && idx < size && !seen[idx]) {
                  seen[idx] = true;
                  seenCount++;
               }
            }
         }

         if (seenCount >= size) {
            seen = new boolean[size];
            seenCount = 0;
         }

         int unseenCount = size - seenCount;
         int pick = ThreadLocalRandom.current().nextInt(unseenCount);
         int chosenIdx = 0;

         for (int i = 0; i < size; i++) {
            if (!seen[i]) {
               if (pick == 0) {
                  chosenIdx = i;
                  break;
               }

               pick--;
            }
         }

         seen[chosenIdx] = true;
         if (++seenCount >= size) {
            tag.putIntArray("thedulling_seen_tips", new int[0]);
         } else {
            int[] storedSeen = new int[seenCount];
            int out = 0;

            for (int ix = 0; ix < size; ix++) {
               if (seen[ix]) {
                  storedSeen[out++] = ix;
               }
            }

            tag.putIntArray("thedulling_seen_tips", storedSeen);
         }

         return colorWholeMessage(RANDOM_TIPS.get(chosenIdx));
      }
   }

   private static void registerPylon(HealingPylonNetworkManager.PylonType type, String displayName, String description) {
      PYLON_INFO_BY_TYPE.put(type, new LensOfLearningItem.LensEntry(displayName, description));
   }

   private static LensOfLearningItem.LensEntry getPylonLensEntry(HealingPylonEntity pylon) {
      if (pylon == null) {
         return null;
      } else {
         LensOfLearningItem.LensEntry entry = PYLON_INFO_BY_TYPE.get(pylon.getPylonType());
         return entry != null
            ? entry
            : new LensOfLearningItem.LensEntry("Dulling Pylon", "A networked Dulling emplacement. This pylon is using an unknown or unsupported type.");
      }
   }

   private static void register(String registryId, String displayName, String description) {
      INFO_BY_ID.put(registryId.toLowerCase(Locale.ROOT), new LensOfLearningItem.LensEntry(displayName, description));
   }

   public LensOfLearningItem() {
      super(new Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.literal("RMB facing a Dulling mob to reveal valuable info about it. RMB facing air to get a random helpful tidbit."));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (!level.isClientSide) {
         Entity target = raycastEntity(player, 48.0);
         if (target == null) {
            player.sendSystemMessage(getRandomTip(stack));
            return InteractionResultHolder.success(stack);
         }

         if (target instanceof HealingPylonEntity pylon) {
            LensOfLearningItem.LensEntry pylonInfo = getPylonLensEntry(pylon);
            if (pylonInfo != null) {
               player.sendSystemMessage(pylonInfo.buildColoredMessage());
            } else {
               player.sendSystemMessage(colorWholeMessage(Component.literal("No lens entry for this pylon type.")));
            }

            player.sendSystemMessage(buildTraitsLine(target));
            return InteractionResultHolder.success(stack);
         }

         ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(target.getType());
         String id = key == null ? "unknown" : key.toString().toLowerCase(Locale.ROOT);
         LensOfLearningItem.LensEntry info = INFO_BY_ID.get(id);
         if (info != null) {
            player.sendSystemMessage(info.buildColoredMessage());
         } else {
            player.sendSystemMessage(
               colorWholeMessage(Component.literal("No lens entry for ").append(target.getDisplayName()).append(Component.literal(" (" + id + ")")))
            );
         }

         player.sendSystemMessage(buildTraitsLine(target));
      }

      return InteractionResultHolder.success(stack);
   }

   private static Entity raycastEntity(Player player, double range) {
      Level level = player.level();
      Vec3 start = player.getEyePosition(1.0F);
      Vec3 look = player.getViewVector(1.0F);
      Vec3 end = start.add(look.x * range, look.y * range, look.z * range);
      HitResult blockHit = level.clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, player));
      double maxDist = range;
      if (blockHit.getType() != Type.MISS) {
         maxDist = blockHit.getLocation().distanceTo(start);
         end = start.add(look.x * maxDist, look.y * maxDist, look.z * maxDist);
      }

      AABB searchBox = player.getBoundingBox().expandTowards(look.scale(maxDist)).inflate(1.0);
      Predicate<Entity> filter = e -> e != null && e.isAlive() && e.isPickable() && e != player;
      EntityHitResult ehr = ProjectileUtil.getEntityHitResult(level, player, start, end, searchBox, filter);
      return ehr != null ? ehr.getEntity() : null;
   }

   static {
      registerPylon(
         HealingPylonNetworkManager.PylonType.HEALING,
         "Healing Pylon",
         "Links to damaged Dulling allies and repairs them over time. In larger networks, its reach grows."
      );
      registerPylon(
         HealingPylonNetworkManager.PylonType.SPEED,
         "Charge Pylon",
         "Links to nearby Dulling allies and grants increased Speed and Knockback Resistance. In a large enough network, also charges them."
      );
      registerPylon(HealingPylonNetworkManager.PylonType.ARMOR, "Armor Pylon", "Links to nearby Dulling allies and grants +4 Armor.");
      registerPylon(
         HealingPylonNetworkManager.PylonType.STRENGTH,
         "Rage Pylon",
         "Links to nearby Dulling allies and grants increased Melee Damage and Knockback. In a large enough network, also enrages them."
      );
      registerPylon(
         HealingPylonNetworkManager.PylonType.TRANSPORT,
         "Transport Pylon",
         "A temporary task pylon that grabs idle Dulling allies and sends them through the network to an Alert Pylon. This is how distant defenders arrive quickly."
      );
      registerPylon(
         HealingPylonNetworkManager.PylonType.ALERT,
         "Alert Pylon",
         "A temporary warning state triggered by nearby enemies that are not already being handled. It calls for transported defenders, and in large enough networks, will call for Storm Pylons."
      );
      registerPylon(
         HealingPylonNetworkManager.PylonType.TRANSFORMATION,
         "Transformation Pylon",
         "An amber task pylon that sacrifices itself after a short charge to create something the network needs."
      );
      registerPylon(
         HealingPylonNetworkManager.PylonType.VACUUM,
         "Vacuum Pylon",
         "Pulls in dropped items and sends them through the network. If an Enchanted Pylon exists, it can collect experience orbs as well."
      );
      registerPylon(
         HealingPylonNetworkManager.PylonType.DEPOSIT,
         "Deposit Pylon",
         "Links to a Dullchest and stores items delivered by Vacuum Pylons. If the Dullchest is lost or full, the network may create another storage point."
      );
      registerPylon(
         HealingPylonNetworkManager.PylonType.STORM,
         "Storm Pylon",
         "A defensive pylon that is able to be created when the network is large enough. It is activated by Alert Pylons, defending the network using telegraphed lightning strikes."
      );
      registerPylon(
         HealingPylonNetworkManager.PylonType.ENCHANTED,
         "Enchanted Pylon",
         "Stores experience delivered by Vacuum Pylons. Catalyzers will withdraw experience from these nodes."
      );
      register("thedulling:shambler", "Shambler", "A simple melee grunt, able to merge with others of its kind to become a larger, stronger variant.");
      register(
         "thedulling:apostle",
         "Apostle",
         "A simple, hovering melee grunt, able to merge with others of its kind to become a larger, stronger variant. Produces a Veil when it strikes a foe under 20% of their max HP."
      );
      register(
         "thedulling:watchful_shambler",
         "Watchful Shambler",
         "A simple melee grunt, able to merge with others of its kind to become a larger, stronger variant."
      );
      register("thedulling:runner", "Runner", "A simple, fast-moving melee grunt, able to merge with others of its kind to become a larger, stronger variant.");
      register("thedulling:sleeper", "Sleeper", "Unknown.");
      register(
         "thedulling:mockery",
         "Mockery",
         "A savage construct that indulges heavily in the taste and sight of blood, seeking to douse itself in the crimson ichor. While bloodstained, it becomes frenzied and any Dulling allies it touches during this state will become enraged. Flee from it if you are bleeding, as it strengthens when it smells an open wound."
      );
      register(
         "thedulling:firstborn_avatar",
         "Avatar of the Firstborn",
         "Before creation had a name, there was YVXZ. Its true name cannot be understood by mortal minds, so the few who have ever encountered it refer to it only by that acronym. A being of blinding shadow, blacker than the void, yet somehow bright enough to cast light on all things around it. The deity was alone. So it created children. They were fragments of itself, each given a separate mind. There were infinitely many of them, but the first and brightest was known as The Firstborn. He carried the greatest share of YVXZ’s power and was the most beloved of all its children. Together, they lived in a sealed dimension known only as Paradise, untouched by the rest of creation. Then the Firstborn discovered other worlds. Dimensions beyond Paradise, filled with life, language, culture, and matter. But when he entered them, he learned the truth of his own nature. His void-form could not touch three-dimensional space. He could not speak to mortals, walk beside them, or be seen by them. He was nothing but a ghost, drifting unseen through realities he desperately wished to know. Eventually, his journey brought him to the Overworld. There, he encountered The Matriarch, an ancient goddess native to that dimension. She watched over the world through the bark of birch trees, and unlike the mortals beneath her, she could sense the Firstborn’s presence. The Firstborn told her of his longing. He had seen countless living things across countless worlds, but could never stand among them. He wished for a body. He wished to touch the worlds he loved. Out of kindness, the Matriarch created a material for him. It was called Dullstone. At first glance, Dullstone appeared to be a pale, beige stone. But it was not truly stone. It grew like a living thing, absorbing and converting other substances into more of itself. Its properties were almost limitless, and that factor allowed it to contain the Firstborn’s void-form. With Dullstone as his vessel, the Firstborn could finally walk through the worlds he had only watched from afar. He returned home in his new shell and told his siblings everything. He told them of the wonders beyond Paradise, and of the stone that could give them form. They followed eagerly. Because Dullstone could be cultivated endlessly, all of the Firstborn’s siblings were able to craft vessels of their own. For a time, they were peaceful. They wandered from dimension to dimension as scholars and pilgrims, marveling at everything they found. They learned languages, studied cultures, admired technology, and explored the endless variety of creation. The Firstborn’s siblings praised him constantly. He was the one who had given them bodies. He was the one who had shown them the multiverse. Slowly, that praise poisoned him. He began to see himself as something greater than he was. A god. A creator. A being deserving of worship. But beneath his pride was envy. No matter how much his siblings adored him, he knew the truth. He was only a child of a god, carrying borrowed power in a borrowed shell. He could not destroy his father, but he could destroy the idea of him. The Firstborn discovered that Dullstone did more than house a body. It influenced the mind within it. It could shape feeling, memory, and desire. By stretching his own essence through the Dullstone shells of his siblings, he began to rewrite them. He erased their memory of Paradise, of YVXZ. He stripped away their will to act apart from him. Then he established a new doctrine: There was nothing before the stone, and there shall be nothing forevermore thereafter. From that lie, the Dull Church was born. The Firstborn declared himself the origin of all things, the true creator of his siblings, and the only god worthy of worship. The Dull Church marched across the cosmos, converting world after world into stone. The Firstborn’s depravity grew with his pride. Why should a god show mercy? Why should a god value the lives of those outside his domain?  Nothing is safe."
      );
      register(
         "thedulling:drifter",
         "Drifter",
         "A distant cousin of the Enderman species, with a preference for cold climates. Due to its asymmetrical vision, it does not take offense to eye contact."
      );
      register(
         "thedulling:goreling",
         "Goreling",
         "A piece of the fallen deity known as 'The Goremother'. Its body is too weak and disconnected to support sentience, so it simply lashes out at whatever moves."
      );
      register(
         "thedulling:abyssal_spirit",
         "Abyssal Spirit",
         "A disembodied soul that once tried to rebel against the Dull Church. As punishment for its 'sins', it has been trapped without an afterlife, cursed to drift across the Interfold for all eternity, tortured by the freezing cold. It seeks warmth to alleviate this, but its curse intervenes by destroying any source of that warmth."
      );
      register("thedulling:salacian", "Salacian", "A fearsome soldier of the Dulling, designed specifically for abyssal operations.");
      register(
         "thedulling:chronomancer",
         "Chronomancer",
         "Chronomancers are augmented with a mysterious force from a far away realm known as 'The Rot'. They possess the ability to manipulate the flow of time in localized regions, able to undo various events, even death. When you hear its laughter, withdraw immediately. Their distortion bubbles will expose you to their temporal influence."
      );
      register(
         "thedulling:goliath",
         "Goliath",
         "A walking mountain with the ability to convert the life force of deceased enemies into electrical charge, using that charge to empower surrounding allies. Conformists, Hulking Abbots, and Inquisitors will ride atop the backs of Goliaths for transport."
      );
      register(
         "thedulling:blackguard",
         "Blackguard",
         "A fast and agile pursuer that leeches the life of its victims. When two Blackguards meet, one will ride the other's shoulders, casting Tortured Souls at nearby foes."
      );
      register(
         "thedulling:archon",
         "Archon",
         "A dangerous caster that summons beams of plasma to raze its foes. When there is an ongoing Kazotsky Kick ritual, the Archon will join in and use its freakishly large, disembodied hands to clap along to the beat, increasing the radius of the dance's effects."
      );
      register(
         "thedulling:kaiser",
         "Kaiser",
         "Armed with a bone-crushing bite and violent plasma spheres, this monstrous unit may seem like nothing but a brute, but in truth it serves a deeper purpose. Upon securing a victory, it engages in a ritualistic dance known as 'The Kazotsky Kick'. It is believed that this ceremony greatly invigorates the Dulling's shells. If a Choir joins the mix, they will keep the ritual going forever, so kill them first."
      );
      register(
         "thedulling:stargazer_anchorite",
         "Stargazer Anchorite",
         "The Anchorites wear some of the oldest shells in the Dull Church, due to not being deployed in its invasions. They dedicate their eternal lives to the study and worship of the mysterious 'Firstborn'. In their studies, they often accrue a collection of valuable artifacts that could prove useful to you."
      );
      register(
         "thedulling:sepulchre_anchorite",
         "Sepulchre Anchorite",
         "The Anchorites wear some of the oldest shells in the Dull Church, due to not being deployed in its invasions. They dedicate their eternal lives to the study and worship of the mysterious 'Firstborn'. In their studies, they often accrue a collection of valuable artifacts that could prove useful to you."
      );
      register(
         "thedulling:holy_vassal",
         "Holy Vassal",
         "A strange construct that seeks to smite 'Heretics' with beams of divine light. The energy illuminating its rings from within grants it passive self-repair, so make sure to end it quickly."
      );
      register("thedulling:deceiver", "Deceiver", "A dangerous unit that conceals itself with an illusionary form, ambushing its target when they draw near.");
      register(
         "thedulling:nullifier",
         "Nullifier",
         "Even nonexistence itself is just another tool for the Dull Church. The Nullifier attempts to erase surrounding enemies, though ones that are particularly strong may only be injured by the erasure. When in peril, it enters an untouchable form, tethered to a Nullifier Heart that must be destroyed to defeat it."
      );
      register(
         "thedulling:savage_skeleton",
         "Savage Skeleton",
         "A mutated undead guard with enhanced strength. Created to defend old treasures from the Dull Church."
      );
      register(
         "thedulling:ker",
         "Ker",
         "The Keres are an elite class of Dulling units who are so valued by the pseudo-deific 'Firstborn' that their shells are adorned with ornate armor, which is not for vanity. Guarding the Spire, they will ruthlessly engage any intruders."
      );
      register(
         "thedulling:keres_leader",
         "Keres Leader",
         "A high ranking member of the Keres, granted power, will, and pride beyond its brethren. Ker leaders do not participate in menial tasks such as guarding, instead they remain on standby awaiting direct orders from The Firstborn."
      );
      register(
         "thedulling:thraggager",
         "Grand Cleric Thraggager",
         "A Villager that has ascended to unimaginable power. He will fiercely defend all Villagerkind from any threats. Should you dare to engage, Sonic attacks may stun him briefly, but most attacks barely affect him. A normal strike must deal at least 20 damage to even faze him."
      );
      register(
         "thedulling:gulper",
         "Gulper",
         "A nasty aquatic construct that possesses huge, heavy jaws. Its jaws are so powerful that it requires several seconds to prepare a bite, and you can interrupt its progress by dealing at least 4 damage before it finishes. If it finishes preparing, it will lunge forward and deliver a bone crushing bite."
      );
      register(
         "thedulling:fontanus", "Fontanus", "An aquatic construct that has difficulty swimming vertically, mainly acting as a barrier between layers of ocean."
      );
      register(
         "thedulling:hearthwalker",
         "Hearthwalker",
         "A majestic creature that once inhabited the paradise that was the Lost Interfold. Now that its home is a mere whisper, the Hearthwalker species is sadly extinct, only able to be revived through magic. Even without the memories of their former home, these creatures are filled with a deep, primal hatred for the Dulling."
      );
      register(
         "thedulling:shattered_titan",
         "Shattered Titan",
         "A colossal ice construct created to guard one of the last eggs of the Hearthwalkers, among other valuable treasures. The egg is unfortunately sterile, but through a Dulling Ritual, it could be forced to hatch."
      );
      register(
         "thedulling:shattered_construct",
         "Shattered Construct",
         "A hostile ice construct. Its cold can extinguish flames, freeze liquids, and freeze snow golems into more Shattered Constructs."
      );
      register(
         "thedulling:burgeoning",
         "Burgeoning",
         "An avatar of the mysterious Overworld deity known as 'The Matriarch'. The Burgeoning are engineered specifically to combat the Dull Church, carrying a globe of solar energy that can be used to heal or destroy. There is no reward for killing them, do not provoke."
      );
      register(
         "thedulling:the_adapticon",
         "The Adapticon",
         "One of the few cases of a Dulling unit with no existing duplicate shells. This draconic titan is a master of the elements, sent to your world to oversee its destruction."
      );
      register(
         "thedulling:eviscerator",
         "Eviscerator",
         "A relentless beast that unleashes a ruthless onslaught of Plasma Spheres upon its target. Its dual barrels can fire at their own individual targets."
      );
      register(
         "thedulling:stratager",
         "Stratager",
         "After the Dulling's last invasion of the Overworld, many of its inhabitants wisely chose to prepare for a potential return. These Illager warriors are trained and equipped specifically to combat the Dull Church. Their armor grants extreme resilience and its spikes damage attackers. They can serve as powerful allies if unprovoked."
      );
      register(
         "thedulling:village_eater",
         "Village Eater",
         "Villagers are such pathetic and weak-willed creatures that when threatened by the Dull Church, they will offer their bodies to be used as vessels out of desperation. To make them more suitable, they are mutated into something monstrous."
      );
      register(
         "thedulling:shadow_searcher",
         "Shadow Searcher",
         "A passive creature of the Lost Interfold that has evolved to use the mysterious substance known as Memory to discover treasures of the past. Will collect dropped Memories. Can be bred with Mourning Turnips."
      );
      register(
         "thedulling:the_silence",
         "The Silence",
         "When the Dulling first came to the Lost Interfold, its inhabitants could no longer rely on technology to defeat such a monumental threat. They turned to the old ways. The forbidden art of Umbramancy. Out of desperation, the Umbramancers performed the most advanced and unstable spells of the art, but this did little to delay their fate. Now the cold, dead world of the Lost Interfold is stained with the mistakes of the past."
      );
      register(
         "thedulling:great_devourer",
         "Great Devourer",
         "A towering construct of pure, starving malice. Grabs targets and eats them alive, healing itself. Its mighty roar will displace and disorient nearby foes. Only spawns when summoned by a Stain."
      );
      register(
         "thedulling:yvxz",
         "This entity does not exist.",
         "You shouldn't mess with matters that do not concern you, Heretic. There was Nothing before the stone, and there will be Nothing evermore thereafter."
      );
      register(
         "thedulling:plaguer",
         "Plaguer",
         "A passive sabotage unit that attempts to spread the Viral Plague through contact. Viral Plague deals magic damage over time until the victim's HP is at 20%, and can spread to other entities through contact. However, Dulling units can act as carriers without being harmed. Fun fact: it is believed that in the Dulling's first invasion of the Overworld, these units were responsible for the infamous 'Black Plague' that killed 1/3rd of the Europe biome."
      );
      register(
         "thedulling:driller",
         "Driller",
         "A basic construct that uses its drills to tunnel through terrain in order to reach targets. Cannot break blocks with hardness of 9 or above, such as Tenebrite, and cannot break blocks that are within 4 blocks of a Thorium Core."
      );
      register("thedulling:butcher", "Butcher", "A bladed construct that applies Bleeding on hit, which prevents healing for its duration.");
      register(
         "thedulling:legatus",
         "Legatus",
         "A stationary unit that tethers up to 3 nearby allies, granting them very high damage resistance. Also tethers veiled mobs to siphon their health for healing, and tethers enemies to restrict their movement. If caught, face the Legatus and swing any sword to snap the tether."
      );
      register(
         "thedulling:missionary",
         "Missionary",
         "Missionaries are some of the first Dulling units that will begin spawning in your world. They attack everything in sight to build up points, which the Dulling will then use to manifest Probes and promote Missionaries to Prophets. Attacks by casting Dimensional Energy at its target, and uses a shockwave to create distance if they get too close. Wait until it is casting to move in."
      );
      register(
         "thedulling:mycofex",
         "Mycofex",
         "A hybrid construct that has augmented its shell with a Fungal Infection from another universe. While burrrowing, it may attempt to pull its target beneath the ground. Keep on the move to avoid its nauseating Blood Vomit."
      );
      register(
         "thedulling:root_reaper",
         "Root Reaper",
         "A hybrid construct that has augmented its shell with Red Root from another universe. Summons Red Root Spikes from the ground to impale surrounding foes."
      );
      register(
         "thedulling:devastator",
         "Devastator",
         "An aggressive monstrosity tasked with guarding the only known object capable of opening a portal to the Heart of the Dulling dimension."
      );
      register(
         "thedulling:injector",
         "Injector",
         "A stealthy melee unit that rushes in to stab its target and collect their genetic code, then flees to process the code. After processing, it applies Genetic Strength to surrounding allies for 10 minutes, granting +50% max HP damage to all entities matching the processed code."
      );
      register(
         "thedulling:praefectus",
         "Praefectus",
         "An ancient horror that has trapped the souls of long dead enchanters within its shell. Viciously attacks anyone who disturbs its altar of power."
      );
      register(
         "thedulling:shambling",
         "Shambling",
         "A small nuisance that can squeeze through gaps and pose a problem if you let your guard down. Can merge with others of its own kind to become a Shambler."
      );
      register(
         "thedulling:veil",
         "Veil",
         "A terrifying parasite that latches onto the nearest mob and puppeteers their still-living body, forcing them to fight on the Dulling's behalf. If it latches onto a mob that fights back against its control, it will recycle them into a Shambler. Cannot latch entities unless their HP is below 50%."
      );
      register(
         "thedulling:dullhover",
         "Dullhover",
         "A floating nuisance, often summoned as support by higher ranking units. Can merge with others of its own kind to become an Apostle."
      );
      register("thedulling:dullcopter", "Dullcopter", "A dangerous flying adversary. Hovers in place and fires a steady stream of Dullshot. Use cover.");
      register("thedulling:stalker", "Stalker", "A wall-climbing oppressor that places Dullgel on enemies to trap them and on allies to heal them.");
      register(
         "thedulling:sculk_disciple",
         "Sculk Disciple",
         "A hybrid unit in a symbiotic bond with the Overworld's Sculk infestation, granting it enhanced strength and the ability to fire Sonic Blasts."
      );
      register(
         "thedulling:catalyzer",
         "Catalyzer",
         "A fragmented construct that has learned to use enchantments. Gathers experience in a large radius, using it to enchant nearby allies."
      );
      register("thedulling:bishop", "Bishop", "A slow, heavy tank that leaps into the air, creating a damaging shockwave upon landing. Keep a distance.");
      register(
         "thedulling:gospeler", "Gospeler", "A pious construct that summons exploding pillars whilst keeping a distance from its target. Stay on the move."
      );
      register(
         "thedulling:hexringer",
         "Hexringer",
         "A caster that summons lingering potion auras while pursuing its target. The auras can inflict either Slowness, Weakness, Armor Crush, or Heretic."
      );
      register("thedulling:reverend", "Reverend", "A dangerous fighter that shoots flaming clumps at its target. Dashes to avoid incoming projectiles.");
      register(
         "thedulling:sea_shambler",
         "Sea Shambler",
         "An aquatic construct that saunters through the water. Attempts to destroy boats via ramming, but has a slow turning speed."
      );
      register("thedulling:seawalker", "Seawalker", "An aquatic construct that trudges along the sea floor, firing projectiles at foes.");
      register("thedulling:glutton", "Glutton", "An aquatic construct that moves quickly and often attacks in groups.");
      register(
         "thedulling:sentinel",
         "Sentinel",
         "The Dulling's twisted reconstruction of a Guardian. Fires a pale beam that pulls the target closer. The beam will force them off mounts such as boats."
      );
      register(
         "thedulling:subjugator",
         "Subjugator",
         "An aquatic construct capable of producing Veils and Probes. Essentially an aquatic version of the Dull Missionary, begins spawning in the Overworld's oceans when the infection is activated."
      );
      register(
         "thedulling:probe",
         "Probe",
         "A stationary emplacement produced by specific Dulling units. Spreads the Dulling infection across a huge area, claiming several Dulling Chunks. Can only be destroyed by direct melee hits."
      );
      register(
         "thedulling:rampart",
         "Rampart",
         "A stationary construct that produces Veils & Dullhovers for support. Applies Persecuted when it first spots a target, allowing Dulling units to see the victim from twice as far for its duration."
      );
      register(
         "thedulling:warble",
         "Warble",
         "A passive construct that knows naught of the greater purpose it was meant for. It will follow the nearest player, playing music to buff them. You can use it as a mobile jukebox, and it can only be damaged by crouching, so you don't have to worry about accidental friendly fire."
      );
      register(
         "thedulling:harvester",
         "Harvester",
         "A passive construct that will harvest surrounding crops, storing them in nearby containers. In return for services rendered, it will devour a fifth of what it collects."
      );
      register("thedulling:crusher", "Crusher", "A hulking construct that easily topples your defenses. Throws boulders at foes.");
      register(
         "thedulling:dullwark",
         "Dullwark",
         "A bull-like construct that carries a heavy shield. The shield will reduce incoming damage by 90% and deflect projectiles, and breaks when the Dullwark reaches 65 HP or blocks an attack that dealt greater than 20 damage. You can strike from behind to circumvent the shield's protection. When the shield is broken, it enrages, becoming faster and stronger. It can repair its shield if it gets 2 kills."
      );
      register("thedulling:trampler", "Trampler", "A wide construct that does exactly what the name suggests, paving a road of Dullstone wherever it walks.");
      register(
         "thedulling:snatcher",
         "Snatcher",
         "A greedy construct that seeks out and consumes certain blocks, using them to manufacture Shamblings. Only appears when sent to your home by an impatient Stain."
      );
      register(
         "thedulling:collector",
         "Collector",
         "A greedy flying construct that seeks out and consumes certain blocks, using them to manufacture Dullhovers. Only appears when sent to your home by an impatient Stain."
      );
      register(
         "thedulling:inquisitor",
         "Inquisitor",
         "A scythe-wielding unit that slashes through multiple targets at once, applying Bleeding for a lengthy duration. While pursuing a foe, it will sometimes call upon the void to unleash a burst of Tortured Souls at the target."
      );
      register(
         "thedulling:summoner",
         "Summoner",
         "A hovering construct with a grim expression. Occasionally summons shamblers, granting them speed and resistance to pursue its targets. Also steals positive potion effects from nearby foes, whilst giving them any negative effects that it receives."
      );
      register(
         "thedulling:protector",
         "Protector",
         "A stationary construct that acts as a solid obstacle, blocking your path. Emerges from the ground when a creature walks on Dullsoil."
      );
      register(
         "thedulling:stain",
         "Stain",
         "A living totem that is vital to Dulling operations. It will summon Dulling units in the surrounding area, and defend itself by summoning telegraphed lightning strikes that apply Condemnation. If it is the first Stain to spawn in a dimension, it will mark itself as the Leader Stain, spawning a Warpmind on top of itself. While the Stain is alive, it will slowly grow more impatient over time the less you interact with the Dulling, attempting to learn your base location and sending units to your home. Eventually, it gets so impatient that it teleports to your base location, and starts sending units to harass you no matter where you are. It is also unkillable without an item found in the Heart of the Dulling."
      );
      register(
         "thedulling:warpmind",
         "Warpmind",
         "A stationary construct that sits atop the Leader Stain. It scans a 128 block radius, assessing the threat level of each enemy it finds. It then scans for Dulling units in the same radius, assessing their threat level, and proceeds to teleport its allies around within the radius so that the threat level of the Dulling in each given battle matches the threat level of their opponents. Also grants immunity to negative effects to all Dulling allies within a 24 block radius."
      );
      register(
         "thedulling:priest_reliquary",
         "Priest's Reliquary",
         "Contains a sacred artifact, one that the Dulling would not leave unguarded. It would be unwise to destroy it, unless you are prepared."
      );
      register(
         "thedulling:dull_priest",
         "Dull Priest",
         "A hulking construct with a small array of abilities, tasked with guarding one of the most secret relics of the Dulling. Its task is so important, it will gladly turn on its own allies to ensure that the relic remains untouched."
      );
      register(
         "thedulling:builder",
         "Builder",
         "A flying construct that is not built for combat, possessing no means of attack. It simply travels around, constructing random geometric formations of Dullstone, and manifesting Ramparts. Only spawns when summoned by a Stain."
      );
      register(
         "thedulling:abductor",
         "Abductor",
         "A flying construct found in the Heart of the Dulling that abducts nearby foes, hurling them through the air to let gravity do the work of killing them. Keep your eyes on the sky at all times, to prevent an Abductor from ambushing you."
      );
      register(
         "thedulling:dull_healer",
         "Dull Healer",
         "A flying construct that heals itself and an ally. Multiple Healers can target the same ally, stacking the buffs, but only for the ally. Heavy damage to itself or the recipient ally can disable its healing, forcing it to fight instead. Healers are found in the Quiet Garden and also spawned by Stains."
      );
      register(
         "thedulling:praetorian",
         "Praetorian",
         "A slow tank unit that specializes in soaking damage. Casts a beam at its target that inflicts Slowness and Grounded, an effect which disables elytra usage. Melee attackers receive knockback, and when two Praetorians are close, they will share damage taken with eachother. When there is an abundance of enemies nearby, it grants itself Resistance IV and goads them to attack it."
      );
      register("thedulling:judgement", "Judgement", "The pinnacle of the Dulling's flying units. Rapidly fires projectiles.");
      register(
         "thedulling:savant",
         "Savant",
         "A highly intelligent unit, possessing psychic abilitites. Mind controls nearby foes, forcing them to fight eachother on its behalf. It will also learn about your world, generating Evolution Points while alive. When the Dulling gains enough evolution points, they will unlock a random evolution, permanently upgrading them. Attacks by firing Tortured Souls that inflict Tenebrous Curse, which amplifies incoming damage for its duration. Also uses telekinesis to rip solid blocks out of the ground and drop them on its targets."
      );
      register(
         "thedulling:cursebringer",
         "Cursebringer",
         "A deadly ranged unit that attacks by charging up a hitscan beam that deals heavy damage and inflicts Heretic for several seconds. The beam cannot be dodged in the open, the only way to avoid it is by getting behind cover before it finishes charging."
      );
      register(
         "thedulling:choir",
         "Choir",
         "A passive support unit that does not fight. It will follow Dulling units, and play music to buff them with Strength III, Speed I, and Regeneration I. These buffs can quickly turn the tide of a battle, so be sure to kill Choirs quickly."
      );
      register(
         "thedulling:bone_hoarder",
         "Bone Hoarder",
         "A malicious construct that delights in the art of violence and decorates its shell with the bones of innumerable victims."
      );
      register(
         "thedulling:the_incredidull",
         "The Incredidull",
         "A conglomerate of numerous smaller Dulling units that combined their shells into a single mass, found deep in the bowels of the Dulling's Heart. They possesses a variety of attacks with which to guard their treasury of the bloom, best not to provoke them unprepared."
      );
      register("thedulling:deepwraith", "Deepwraith", "A dark spectre that teleports erratically to confuse its foe.");
      register(
         "thedulling:radiant_golem",
         "Radiant Golem",
         "A loyal golem made of Radiant Alloy. It can be instructed to follow, wander, or stay via Shift+RMB, and will fight for you. Sets its target on fire with each hit, and shoots Thorium Arrows. Can be healed with Radiant Alloy(RMB)."
      );
      register(
         "thedulling:blooming_zealot",
         "Blooming Zealot",
         "An extremely dangerous Dulling construct, found in the Quiet Garden. Curiously, it is not hostile and only attacks if provoked. If a Zealot catches you harvesting its precious Dullbloom, it will viciously attack you."
      );
      register(
         "thedulling:skycaller",
         "Skycaller",
         "An elite warrior given the task of preventing 'Heretics' from entering the Gardens above. Spawns when a player travels above Y level 400 in the Heart of the Dulling, despawns when all players are back below Y level 380. Fun fact: The Dulling's first invasion of the Overworld failed because they underestimated the ingenuinity of the old builders. The builders were able to access the Quiet Garden, and craft the first and only known instance of a Sacreligious Core. Because of this, the Skycaller was created to prevent that from ever happening again."
      );
      register(
         "thedulling:swarmer",
         "Swarmer",
         "A simplistic shadow creature often summoned by other shadow creatures as support. Its body does not contain enough dark energy to use magic, so it lacks any sort of unique abilities."
      );
      register(
         "thedulling:dark_cauldron",
         "Dark Cauldron",
         "It seems some moron in the past tried to fill a cauldron with pure dark energy, creating this abomination. It attacks by continously summoning Swarmers to overwhelm its foe. When the Dark Cauldron dies, any Swarmers it summoned will despawn."
      );
      register(
         "thedulling:terraformer",
         "Terraformer",
         "A massive construct that serves the sole purpose of devouring blocks and manufacturing probes to spread Dullstone. It possesses no will to fight back and no means of attacking directly, but its shell does possess a passive defense system which generates deadly energy waves in response to significant stress."
      );
      register(
         "thedulling:colossus",
         "Colossus",
         "A towering hulk, one of three raid bosses. It turns invisible between attacks, and will sometimes teleport to reposition and keep you on your toes. Pay attention to its booming footsteps, and the location of its shadow."
      );
      register(
         "thedulling:dullwyrm_head",
         "Dullwyrm",
         "A large flying construct, one of three raid bosses. It has a variety of deadly attacks, and it is extremely hard to escape once it sets its sights on you. Should you find yourself unprepared for the battle, be sure to have a way to quickly travel a large distance in your pocket, such as an Ender Pearl."
      );
      register(
         "thedulling:dullwyrm_body",
         "Dullwyrm",
         "A large flying construct, one of three raid bosses. It has a variety of deadly attacks, and it is extremely hard to escape once it sets its sights on you. Should you find yourself unprepared for the battle, be sure to have a way to quickly travel a large distance in your pocket, such as an Ender Pearl."
      );
      register(
         "thedulling:umbraphile",
         "Umbraphile",
         "A humongous construct that has imbued its shell with the power of your dying sun. Its melee attacks are extremely powerful, able to inflict Armor Crush and summon lightning bolts. When it announces the word Judgement, run. It is about to summon a Black Hole. If caught by the Black Hole, there aren't many options to escape, but teleportation can be an effective one."
      );
      register(
         "thedulling:prosecutor",
         "Prosecutor",
         "A very dangerous and relentless pursuer. It tries to predict the trajectory of its target, teleporting ahead to cut them off. Due to their complementary fighting styles, Prosecutors will stay close to Blackguards. Each kill generates electricity and manifests a Dullnode."
      );
      register(
         "thedulling:endullman",
         "Endullman",
         "An Endullstone construct that has adapted to the unique conditions of the End. Turns invisible to pursue its target, only visible by the sparkles it creates when it strikes the target, or takes damage."
      );
      register(
         "thedulling:obsidian_verdict",
         "Obsidian Verdict",
         "A flying Endullstone construct that has learned to use a block of Exotic Obsidian to carry itself skyward. The Verdict's projectiles are made of the same anomalous material, and will spread its gravity-defying properties to any hit by the blast."
      );
      register("thedulling:deacon", "Deacon", "A small yet dangerous fighter, Summoned as support by a Stargazer Anchorite.");
      register(
         "thedulling:gaze",
         "Gaze",
         "The Dulling's twisted reconstruction of the blaze, found only in the Nether. Careful not to look them in the eye, as you may find it disorienting. Its rods are a vital crafting resource."
      );
      register(
         "thedulling:grasper",
         "Grasper",
         "A greedy melee unit, extends the duration of any negative effects on hit, whilst removing positive effects. Graspers can pick up and carry Rollers to throw them as an explosive projectile, or pick up a Dulling Pylon to become a mobile support unit."
      );
      register(
         "thedulling:hulking_abbot",
         "Hulking Abbot",
         "A large support unit, acting as a living shield for the Dulling. It deals no melee damage, simply pushing foes with great force. Should you find yourself in a battle you cannot win, the Abbot's forceful shove can be utilized to help escape the fight."
      );
      register(
         "thedulling:preacher",
         "Preacher",
         "A powerful darkslate construct. Attacks by summoning Dullfire on nearby enemies, and creates a Veil every time it strikes a foe. When pursuing a fleeing target, it will smartly place Dullfire on itself to gain a speed buff and catch up with them."
      );
      register(
         "thedulling:conformist",
         "Conformist",
         "A fast melee pursuer that synergizes with Veiled mobs. Unlike other Dulling units, who treat Veiled mobs as allies, the Conformist will deliberately seek out Veiled mobs and instantly kill them, transforming them into a true Dulling construct. If the conversion happens inside a Dulling chunk, it will spawn TWO Dulling constructs."
      );
      register(
         "thedulling:haruspex",
         "Haruspex",
         "A fast, flying construct made of Theolith. Has the ability to dash across large distances, and its attacks have a chance to place Dullgel on the target. Very dangerous to fight in the open, use enclosed or cluttered spaces such as forests to your advantage. Haruspexes will use their flight to carry small allies to distant battles."
      );
      register(
         "thedulling:destroyer",
         "Destroyer",
         "A hulking beast gifted with unending wrath. It charges forth, tearing through any blocks in its path. It can also burrow underground to reposition. Only spawns when summoned by a Stain."
      );
      register(
         "thedulling:sycophant",
         "Sycophant",
         "A devoutly pious construct that once terrorized the Overworld in ages past, its battles created the Ice Spikes biomes and inspired stories of angelic beings. Starts harassing you when the Dulling gets to tier 6, appearing once every day or so to knock on your door and inquire about your willingness to be encased in ice forevermore. Stay on your toes, use cover, and if you see or hear it approaching, make sure to get away from anything you don't want destroyed."
      );
      register("thedulling:roller", "Roller", "A living boulder of Dullstone that barrels towards its target. Has a very slow turning speed.");
      register(
         "thedulling:demigod",
         "Demigod",
         "One of the largest and most powerful units of the Dulling, an avatar of absolute chaos and destruction. It is completely invulnerable, only able to be harmed by a legendary sword named Justice, crafted with Divine Crystals left behind in the wake of a Demigod's rampage."
      );
      register(
         "thedulling:prophet",
         "Prophet",
         "A stationary commander. Casts homing orbs at the target, which deal armor-piercing Magic Damage. Also summons basic grunts for support, granting them Resistance. If a non-Dulling creature dies near a Prophet, it can expend Dulling points to create a Dull Node."
      );
      register(
         "thedulling:novacula",
         "Novacula",
         "A dangerous flyer that fires Lightning Orbs and deploys sawblades which tear across the ground. Sometimes dashes forth to perform a quick melee strike before retreating."
      );
      register(
         "thedulling:dullgunner",
         "Dullgunner",
         "A simple ranged grunt, attempts to maintain a distance from its target, firing spreads of Dullshot projectiles."
      );
      register(
         "thedulling:gorelick",
         "Gorelick",
         "A jobless member of the Gorelick people. Their society is built around trust, you can earn trust by helping them kill mobs, offering gifts, etc. You can lose trust by hurting and killing Gorelicks. You will unlock new mechanics as you earn more trust. Also allows you to ride on its shoulders when you have 600 trust points."
      );
      register(
         "thedulling:gorelick_merchant",
         "Gorelick Merchant",
         "A Gorelick with many trades to offer you, has a particular fondness for Lapis Lazuli. It will not trade with you until you have 100 trust points. When you have 400 trust points, merchants will start offering rarer and more valuable trades."
      );
      register(
         "thedulling:gorelick_healer",
         "Gorelick Healer",
         "A Gorelick that uses potions to heal its allies. When you reach 300 trust points, it will heal you as well but continue to prioritize its fellow Gorelicks. When you reach 900 trust points, it will prioritize healing you over other Gorelicks."
      );
      register(
         "thedulling:gorelick_taskmaster",
         "Gorelick Taskmaster",
         "A Gorelick that keeps track of the roles and reputations of its local community. Shows your current trust level when right clicked."
      );
   }

   private static final class LensEntry {
      private final String displayName;
      private final String description;

      private LensEntry(String displayName, String description) {
         this.displayName = displayName;
         this.description = description;
      }

      private Component buildColoredMessage() {
         int titleColor = LensOfLearningItem.randomLensColor();
         int bodyColor = LensOfLearningItem.randomLensColorExcept(titleColor);
         return Component.literal(this.displayName)
            .withStyle(style -> style.withColor(TextColor.fromRgb(titleColor)))
            .append(Component.literal(": ").withStyle(style -> style.withColor(TextColor.fromRgb(bodyColor))))
            .append(Component.literal(this.description).withStyle(style -> style.withColor(TextColor.fromRgb(bodyColor))));
      }
   }

   private static final class TraitInfo {
      private final TagKey<EntityType<?>> tag;
      private final Component display;

      private TraitInfo(String tagId, String displayName, int rgb) {
         this.tag = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(tagId));
         this.display = Component.literal(displayName).withStyle(style -> style.withColor(TextColor.fromRgb(rgb)));
      }
   }
}
