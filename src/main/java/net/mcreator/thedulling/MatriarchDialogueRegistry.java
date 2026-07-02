package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public class MatriarchDialogueRegistry {
   private static final List<MatriarchDialogueSequence> SEQUENCES = new ArrayList<>();

   private static void register(MatriarchDialogueSequence sequence) {
      SEQUENCES.add(sequence);
   }

   public static MatriarchDialogueSequence getNextSequence(ServerLevel level, ServerPlayer player) {
      for (MatriarchDialogueSequence sequence : SEQUENCES) {
         if (sequence.isAvailable(level, player) && !MatriarchDialogueManager.hasSeenSequence(player, sequence.getId())) {
            return sequence;
         }
      }

      for (MatriarchDialogueSequence sequencex : SEQUENCES) {
         if (sequencex.isAvailable(level, player) && sequencex.isRepeatable()) {
            return sequencex;
         }
      }

      return null;
   }

   static {
      register(
         MatriarchDialogueSequence.builder("first_contact")
            .message("Who disturbs one of my hearts? Ah, I see thee, little thing. Thou art not one of them.", 20)
            .message("Thou must wonder what I am. I was wrought by this world, that I might guard it from the dark powers who raise monuments to nothing.", 20)
            .message(
               "They are gone from this world; only traces remain. Yet they may return. In their absence, my roots grow esurient. Wilt thou aid me, little thing?",
               20
            )
            .build()
      );
      register(
         MatriarchDialogueSequence.builder("starter_quest_offer")
            .availableWhen(
               (level, player) -> MatriarchDialogueManager.hasSeenSequence(player, "first_contact")
                     && !MatriarchQuestManager.isQuestActive(player, MatriarchQuestRegistry.STARTER_IRON.getId())
                     && !MatriarchQuestManager.isQuestCompleted(player, MatriarchQuestRegistry.STARTER_IRON.getId())
            )
            .onStart((level, player) -> MatriarchQuestManager.giveTrackerIfMissing(player))
            .message("I am glad thou wouldst aid us. My roots are strong, yet they do not bite deep enough to seize the ferrous stone I desire.", 20)
            .message(
               "I have watched thee, little thing. I have watched how thou cuttest and shapest the ground beneath us. Thou canst reach the ferrous stone. Bring it unto us.",
               20
            )
            .onFinish((level, player) -> MatriarchQuestManager.assignQuest(player, MatriarchQuestRegistry.STARTER_IRON))
            .build()
      );
      register(
         MatriarchDialogueSequence.builder("starter_quest_complete")
            .availableWhen(
               (level, player) -> MatriarchQuestManager.isQuestActive(player, MatriarchQuestRegistry.STARTER_IRON.getId())
                     && MatriarchQuestManager.isQuestTurnInPending(player, MatriarchQuestRegistry.STARTER_IRON.getId())
            )
            .message("We shall remember thy kindliness. Now; thy reward.", 20)
            .message(
               "These leaves are of the Tree of Life. The Arcane courses through them. Learn from the Arcane, little thing, and it shall ready thee for the dark ones.",
               20
            )
            .onFinish((level, player) -> {
               if (MatriarchQuestManager.finishQuestTurnIn(player, MatriarchQuestRegistry.STARTER_IRON)) {
                  MatriarchQuestManager.giveItemOrDrop(player, new ItemStack((ItemLike)ThedullingModItems.HALLOWED_LEAF.get(), 15));
               }
            })
            .build()
      );
      register(
         MatriarchDialogueSequence.builder("infection_quest_offer")
            .availableWhen(
               (level, player) -> MatriarchQuestManager.isQuestCompleted(player, MatriarchQuestRegistry.STARTER_IRON.getId())
                     && InfectionStateData.hasOverworldInfectionEverActivated(level)
                     && !MatriarchQuestManager.isQuestActive(player, MatriarchQuestRegistry.INFECTION_BASIC_CORES.getId())
                     && !MatriarchQuestManager.isQuestCompleted(player, MatriarchQuestRegistry.INFECTION_BASIC_CORES.getId())
            )
            .message(
               "Little thing. A great calamity hath come to my notice. The Core hath been destroyed. I know not who did this, yet when I find them, they shall know my wrath.",
               20
            )
            .message(
               "This world is no longer safe. The dark ones are coming. Thou must prove unto us that thou canst stand against them. Face them. Take that which makes their shells move. We shall be watching, little thing.",
               20
            )
            .onFinish((level, player) -> MatriarchQuestManager.assignQuest(player, MatriarchQuestRegistry.INFECTION_BASIC_CORES))
            .build()
      );
      register(
         MatriarchDialogueSequence.builder("infection_quest_complete")
            .availableWhen(
               (level, player) -> MatriarchQuestManager.isQuestActive(player, MatriarchQuestRegistry.INFECTION_BASIC_CORES.getId())
                     && MatriarchQuestManager.isQuestTurnInPending(player, MatriarchQuestRegistry.INFECTION_BASIC_CORES.getId())
            )
            .message(
               "Thou art battered, little thing. Thou hast proved thyself, yet thou wilt not endure when their forces wax stronger. Therefore, we shall strengthen thee.",
               20
            )
            .message(
               "Take this fruit of my body; it shall nourish and invigorate thee. Consume it. Thy flesh shall be joined more closely to the Arcane. With this strength, thou shalt not be battered so easily.",
               20
            )
            .onFinish((level, player) -> {
               if (MatriarchQuestManager.finishQuestTurnIn(player, MatriarchQuestRegistry.INFECTION_BASIC_CORES)) {
                  MatriarchQuestManager.giveItemOrDrop(player, new ItemStack((ItemLike)ThedullingModItems.EMERALD_APPLE.get(), 1));
               }
            })
            .build()
      );
      register(
         MatriarchDialogueSequence.builder("node_quest_offer")
            .availableWhen(
               (level, player) -> MatriarchQuestManager.isQuestCompleted(player, MatriarchQuestRegistry.INFECTION_BASIC_CORES.getId())
                     && !MatriarchQuestManager.isQuestActive(player, MatriarchQuestRegistry.DESTROY_NODE.getId())
                     && !MatriarchQuestManager.isQuestCompleted(player, MatriarchQuestRegistry.DESTROY_NODE.getId())
            )
            .message(
               "Thou fightest the dark ones. We shall aid thee with knowledge. Their bodies are pure, formless darkness—yet, paradoxically, blindingly bright. Their shapes cannot abide in worlds beyond their own; they must carve vessels from the stone that grows beneath their feet.",
               20
            )
            .message(
               "They must grow an abundance of this stone to darken our world. Yet there is an exception. The Prophets of the Church fashion Nodes, augmented such that they darken the world even without such abundance. Seek out the Prophets, and destroy their Nodes.",
               20
            )
            .onFinish((level, player) -> MatriarchQuestManager.assignQuest(player, MatriarchQuestRegistry.DESTROY_NODE))
            .build()
      );
      register(
         MatriarchDialogueSequence.builder("node_quest_complete")
            .availableWhen(
               (level, player) -> MatriarchQuestManager.isQuestActive(player, MatriarchQuestRegistry.DESTROY_NODE.getId())
                     && MatriarchQuestManager.isQuestTurnInPending(player, MatriarchQuestRegistry.DESTROY_NODE.getId())
            )
            .message(
               "Thou art small, little thing, yet thy strength grows vast. Many others once served me—little things like thee. They cast down the Church, yet the labour was too great to bear. One by one they faded, and I did not stir again. Until now.",
               20
            )
            .message(
               "Thou art not many, yet thou art capable of defeating the Church. This thou hast shown me. Of the hundreds who served me in ages past, few possessed the strength to destroy the Prophets. Thou art not ready for that end as yet, yet thou hast the potential to cast away the dark ones forever. Take these saplings and raise them well. When they are grown, take of their flesh; it may be shaped into many wonders.",
               20
            )
            .onFinish((level, player) -> {
               if (MatriarchQuestManager.finishQuestTurnIn(player, MatriarchQuestRegistry.DESTROY_NODE)) {
                  MatriarchQuestManager.giveItemOrDrop(player, new ItemStack((ItemLike)ThedullingModItems.ELDERWOOD_SAPLING.get(), 2));
               }
            })
            .build()
      );
      register(
         MatriarchDialogueSequence.builder("thulite_quest_offer")
            .availableWhen(
               (level, player) -> MatriarchQuestManager.isQuestCompleted(player, MatriarchQuestRegistry.DESTROY_NODE.getId())
                     && !MatriarchQuestManager.isQuestActive(player, MatriarchQuestRegistry.THULITE_QUEST.getId())
                     && !MatriarchQuestManager.isQuestCompleted(player, MatriarchQuestRegistry.THULITE_QUEST.getId())
            )
            .message(
               "The others—the little things like thee—once raised rings of dark stone and filled them with strange light. When they stepped within, they did not emerge from the farther side. I am told these were gateways to a world beyond. The little things named it 'Nether'. My roots cannot pierce such gateways, for they scorch my bark.",
               20
            )
            .message(
               "Thou must go unto 'Nether', little thing. I have heard there are traces of the Arcane within its twisted lands. Find those traces, and bring them here. I have prepared something special as thy reward.",
               20
            )
            .onFinish((level, player) -> MatriarchQuestManager.assignQuest(player, MatriarchQuestRegistry.THULITE_QUEST))
            .build()
      );
      register(
         MatriarchDialogueSequence.builder("thulite_quest_complete")
            .availableWhen(
               (level, player) -> MatriarchQuestManager.isQuestActive(player, MatriarchQuestRegistry.THULITE_QUEST.getId())
                     && MatriarchQuestManager.isQuestTurnInPending(player, MatriarchQuestRegistry.THULITE_QUEST.getId())
            )
            .message("Thou hast returned. Let me see what thou hast brought.", 20)
            .message("...I see. These crystals may be wrought into many wonders. It would be wise to gather more of them, little thing. Now; thy reward.", 20)
            .message(
               "My roots drew this vile shard from the Missionaries of the dark ones. I can sense its properties. The strange force that filled the rings of dark stone also courses through this crystal. Yet it may not lead unto 'Nether'. Prepare thyself for the journey ahead, little thing.",
               20
            )
            .onFinish((level, player) -> {
               if (MatriarchQuestManager.finishQuestTurnIn(player, MatriarchQuestRegistry.THULITE_QUEST)) {
                  MatriarchQuestManager.giveItemOrDrop(player, new ItemStack((ItemLike)ThedullingModItems.BLACK_ICE_SHARD.get(), 1));
               }
            })
            .build()
      );
      register(
         MatriarchDialogueSequence.builder("entropite_quest_offer")
            .availableWhen(
               (level, player) -> MatriarchQuestManager.isQuestCompleted(player, MatriarchQuestRegistry.THULITE_QUEST.getId())
                     && !MatriarchQuestManager.isQuestActive(player, MatriarchQuestRegistry.ENTROPITE_QUEST.getId())
                     && !MatriarchQuestManager.isQuestCompleted(player, MatriarchQuestRegistry.ENTROPITE_QUEST.getId())
            )
            .message(
               "There are innumerable worlds beyond this one, little thing. So very many have been consumed by the dark ones. Yet strength may be drawn even from their ruin. In their haste to unmake all things, they oft create new powers that may be turned against them.",
               20
            )
            .message(
               "I have been told of a second world once visited by the others before thee. They named it 'End', for the dark ones had already devoured much of its life. Yet they left in their wake a strange metal, one that may assume many shapes and holds untold potential.",
               20
            )
            .message(
               "Go unto 'End', little thing. Bring me the metal that shifts its form, and I shall guide its shape into a wondrous weapon for thee to wield.",
               20
            )
            .onFinish((level, player) -> MatriarchQuestManager.assignQuest(player, MatriarchQuestRegistry.ENTROPITE_QUEST))
            .build()
      );
      register(
         MatriarchDialogueSequence.builder("entropite_quest_complete")
            .availableWhen(
               (level, player) -> MatriarchQuestManager.isQuestActive(player, MatriarchQuestRegistry.ENTROPITE_QUEST.getId())
                     && MatriarchQuestManager.isQuestTurnInPending(player, MatriarchQuestRegistry.ENTROPITE_QUEST.getId())
            )
            .message(
               "I have lived through countless millennia and watched empires rise and fall. Yet thy deeds have begun to draw more joy from me than I have felt in ages.",
               20
            )
            .message("Thy reward, little thing: a fine weapon for my champion.", 20)
            .onFinish((level, player) -> {
               if (MatriarchQuestManager.finishQuestTurnIn(player, MatriarchQuestRegistry.ENTROPITE_QUEST)) {
                  MatriarchQuestManager.giveItemOrDrop(player, new ItemStack((ItemLike)ThedullingModItems.ROD_OF_ENDING.get(), 1));
               }
            })
            .build()
      );
      register(
         MatriarchDialogueSequence.builder("verglasite_quest_offer")
            .availableWhen(
               (level, player) -> MatriarchQuestManager.isQuestCompleted(player, MatriarchQuestRegistry.ENTROPITE_QUEST.getId())
                     && MatriarchTravelFlags.hasVisitedLostInterfold(player)
                     && !MatriarchQuestManager.isQuestActive(player, MatriarchQuestRegistry.VERGLASITE_QUEST.getId())
                     && !MatriarchQuestManager.isQuestCompleted(player, MatriarchQuestRegistry.VERGLASITE_QUEST.getId())
            )
            .message(
               "The shard I gave thee, little thing. I sense that thou hast discovered its capability. Tell me—had that world beyond already been visited by the dark ones?",
               20
            )
            .message(
               "...I see. We shall not let this deter us from unearthing its secrets. I sense it may yet aid us in our efforts to repel the dark ones once more.",
               20
            )
            .message("Return to the world that is cold beyond compare, little thing. Retrieve its treasures, and bring them unto me.", 20)
            .onFinish((level, player) -> MatriarchQuestManager.assignQuest(player, MatriarchQuestRegistry.VERGLASITE_QUEST))
            .build()
      );
      register(
         MatriarchDialogueSequence.builder("verglasite_quest_complete")
            .availableWhen(
               (level, player) -> MatriarchQuestManager.isQuestActive(player, MatriarchQuestRegistry.VERGLASITE_QUEST.getId())
                     && MatriarchQuestManager.isQuestTurnInPending(player, MatriarchQuestRegistry.VERGLASITE_QUEST.getId())
            )
            .message(
               "So thou hast faced the perils of that cold and lifeless world, and returned triumphant. Thou art proving harder to break than I first judged, little thing.",
               20
            )
            .message(
               "I can sense the properties of this metal. It is akin to the dark metal of 'Nether', from which blades were fashioned to withstand the fire. I shall shape this into something more useful for thee.",
               20
            )
            .onFinish((level, player) -> {
               if (MatriarchQuestManager.finishQuestTurnIn(player, MatriarchQuestRegistry.VERGLASITE_QUEST)) {
                  MatriarchQuestManager.giveItemOrDrop(player, new ItemStack((ItemLike)ThedullingModItems.VERGLASTEEL_INGOT.get(), 1));
               }
            })
            .build()
      );
      register(
         MatriarchDialogueSequence.builder("plant_seed_quest_offer")
            .availableWhen(
               (level, player) -> MatriarchQuestManager.isQuestCompleted(player, MatriarchQuestRegistry.VERGLASITE_QUEST.getId())
                     && !MatriarchQuestManager.isQuestActive(player, MatriarchQuestRegistry.PLANT_BURGEONING_SEED.getId())
                     && !MatriarchQuestManager.isQuestCompleted(player, MatriarchQuestRegistry.PLANT_BURGEONING_SEED.getId())
            )
            .message(
               "My champion. Thou hast faced the dark ones, and lived. Thou hast faced the world that is cold beyond compare. Thou hast faced the fires of 'Nether' and the desolation of 'End'.",
               20
            )
            .message(
               "I see now that thou art worthy. Worthy to ignite my spark, and revive my roots which have long ached for battle. Thou shalt bear my seed, my spark, and plant it in the soil.",
               20
            )
            .onFinish((level, player) -> {
               MatriarchQuestManager.assignQuest(player, MatriarchQuestRegistry.PLANT_BURGEONING_SEED);
               MatriarchQuestManager.giveItemOrDrop(player, new ItemStack((ItemLike)ThedullingModItems.BURGEONINGSEED.get(), 1));
            })
            .build()
      );
      register(
         MatriarchDialogueSequence.builder("plant_seed_quest_complete")
            .availableWhen(
               (level, player) -> MatriarchQuestManager.isQuestActive(player, MatriarchQuestRegistry.PLANT_BURGEONING_SEED.getId())
                     && MatriarchQuestManager.isQuestTurnInPending(player, MatriarchQuestRegistry.PLANT_BURGEONING_SEED.getId())
            )
            .message(
               "So thou hast planted the seed. Thy reward is this: from that seed, the first of many trees shall grow. From their roots, my children shall rise, and aid thee in purging the dark ones from this world.",
               20
            )
            .message(
               "But know this, my champion. Thou dost not command my children. Thou shalt not harm my children. Else they shall burn thee from the scarred face of this world, as they shall the dark ones.",
               20
            )
            .onFinish((level, player) -> MatriarchQuestManager.finishQuestTurnIn(player, MatriarchQuestRegistry.PLANT_BURGEONING_SEED))
            .build()
      );
      register(
         MatriarchDialogueSequence.builder("all_dulling_advancements_offer")
            .availableWhen(
               (level, player) -> MatriarchQuestManager.isQuestCompleted(player, MatriarchQuestRegistry.PLANT_BURGEONING_SEED.getId())
                     && !MatriarchQuestManager.isQuestActive(player, MatriarchQuestRegistry.ALL_DULLING_ADVANCEMENTS.getId())
                     && !MatriarchQuestManager.isQuestCompleted(player, MatriarchQuestRegistry.ALL_DULLING_ADVANCEMENTS.getId())
            )
            .message(
               "Thou hast garnered many Advancements, my champion. I fear I have little more to ask of thee. I wish only to see thee grow and bloom into something as fair as my children. Seek out more of these Advancements. In time, we shall purge the dark ones.",
               20
            )
            .onFinish((level, player) -> MatriarchQuestManager.assignQuest(player, MatriarchQuestRegistry.ALL_DULLING_ADVANCEMENTS))
            .build()
      );
      register(
         MatriarchDialogueSequence.builder("all_dulling_advancements_complete")
            .availableWhen(
               (level, player) -> MatriarchQuestManager.isQuestActive(player, MatriarchQuestRegistry.ALL_DULLING_ADVANCEMENTS.getId())
                     && MatriarchQuestManager.isQuestTurnInPending(player, MatriarchQuestRegistry.ALL_DULLING_ADVANCEMENTS.getId())
            )
            .message(
               "I have nothing more to offer thee, my champion. We are free from the grasp of the Church. Now I shall rest once more, until I am needed again.",
               20
            )
            .onFinish((level, player) -> MatriarchQuestManager.finishQuestTurnIn(player, MatriarchQuestRegistry.ALL_DULLING_ADVANCEMENTS))
            .build()
      );
   }
}
