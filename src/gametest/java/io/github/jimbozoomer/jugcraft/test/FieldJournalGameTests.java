package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.guide.JournalHonours;
import io.github.jimbozoomer.jugcraft.agriculture.BlackpineAtlas;
import io.github.jimbozoomer.jugcraft.guide.FieldJournal;
import io.github.jimbozoomer.jugcraft.guide.QuestChecklist;
import io.github.jimbozoomer.jugcraft.guide.FieldJournal.Edit;
import java.util.HashSet;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public class FieldJournalGameTests {
    @GameTest(maxTicks = 40)
    public void everyObjectiveHasARealVisibleAdvancement(GameTestHelper h) {
        var p = TestPlayers.mock(h);
        var ids = new HashSet<String>();
        var snapshot = FieldJournal.snapshot(p);
        for (var goal : FieldJournal.goals()) {
            h.assertTrue(ids.add(goal.id()), "One place on the path for " + goal.id());
            var holder = p.level().getServer().getAdvancements().get(Jugcraft.id(goal.id()));
            h.assertTrue(holder != null && snapshot.count(goal) >= 0, "Available " + goal.id());
            if (goal.total()>1) {
                var list=QuestChecklist.read(p,goal.id());
                h.assertValueEqual(list.parts().size(),goal.total(),"Every collection has concrete targets");
                h.assertTrue(list.parts().stream().noneMatch(QuestChecklist.Part::done),"No credit for reading");
            }
            h.assertValueEqual(holder.value().requirements().size(), goal.total(), "Matches the server " + goal.id());
        }
        for (var page : BlackpineAtlas.contents().goals()) {
            var goal = FieldJournal.goal("long_night/" + page.goal());
            h.assertTrue(goal != null && goal.total() == page.count(), "Same count in both books " + page.goal());
        }
        h.succeed();
    }

    @GameTest(maxTicks = 60)
    public void honoursArePersonalPermanentAndCannotBeForged(GameTestHelper h) {
        var owner=TestPlayers.mock(h);
        var other=TestPlayers.mock(h);
        var path=FieldJournal.paths().getFirst();
        String id=JournalHonours.key(path);
        for(var p:FieldJournal.paths())h.assertFalse(JournalHonours.title(JournalHonours.key(p)).isEmpty(),"Missing title");
        FieldJournal.edit(owner,new Edit("wear",id));
        h.assertTrue(JournalHonours.worn(owner).isEmpty(),"Locked");
        for(var g:path.goals()){
            var adv=owner.level().getServer().getAdvancements().get(Jugcraft.id(g.id()));
            for(String criterion:adv.value().criteria().keySet())owner.getAdvancements().award(adv,criterion);
        }
        FieldJournal.snapshot(owner);
        FieldJournal.snapshot(owner);
        FieldJournal.edit(owner,new Edit("wear",id));
        FieldJournal.edit(other,new Edit("wear",id));
        h.assertValueEqual(JournalHonours.worn(owner),id,"Wear earned title");
        h.assertTrue(JournalHonours.worn(other).isEmpty() && JournalHonours.stamps(other).isEmpty(),"No shared rewards");
        var first=owner.level().getServer().getAdvancements().get(Jugcraft.id(id));
        for(String criterion:first.value().criteria().keySet())owner.getAdvancements().revoke(first,criterion);
        FieldJournal.snapshot(owner);
        FieldJournal.edit(owner,new Edit("wear","admin"));
        h.assertValueEqual(JournalHonours.worn(owner),id,"Cannot inject a custom string");
        h.assertTrue(JournalHonours.stamps(owner).stream().filter(id::equals).count()==1,"Keep one permanent stamp");
        FieldJournal.edit(owner,new Edit("wear",""));
        h.assertTrue(JournalHonours.worn(owner).isEmpty(),"Remove title");
        h.succeed();
    }

    @GameTest(maxTicks = 40)
    public void personalNotesCannotGrantProgressOrOverflow(GameTestHelper h) {
        var p = TestPlayers.mock(h);
        var other = TestPlayers.mock(h);
        var goal = FieldJournal.goal("long_night/houses");
        var holder = p.level().getServer().getAdvancements().get(Jugcraft.id(goal.id()));
        FieldJournal.edit(p, new Edit("pin", goal.id()));
        FieldJournal.edit(p, new Edit("pin", "unknown"));
        FieldJournal.edit(p, new Edit("grant", goal.id()));
        FieldJournal.edit(p, new Edit("save", "untrusted text"));
        h.assertValueEqual(FieldJournal.notes(p).pin(), goal.id(), "Only listed pins");
        h.assertTrue(FieldJournal.notes(p).marks().isEmpty(), "No free text");
        h.assertValueEqual(FieldJournal.snapshot(p).count(goal), 0, "Cannot write a count");
        for (int i = 0; i <= FieldJournal.LIMIT; i++) {
            var edit = new Edit("save", new UUID(0, i).toString());
            FieldJournal.edit(p, edit);
            FieldJournal.edit(p, edit);
        }
        h.assertValueEqual(FieldJournal.notes(p).marks().size(), FieldJournal.LIMIT, "Bounded");
        FieldJournal.edit(p, new Edit("forget", new UUID(0, 0).toString()));
        h.assertValueEqual(FieldJournal.notes(p).marks().size(), FieldJournal.LIMIT - 1, "No duplicate marks");
        p.getAdvancements().award(holder, "theatre");
        h.assertValueEqual(FieldJournal.snapshot(p).count(goal), 1, "One house");
        var list=QuestChecklist.read(p,goal.id());
        h.assertTrue(list.parts().stream().filter(QuestChecklist.Part::done).map(QuestChecklist.Part::item).toList()
                .equals(java.util.List.of("jugcraft:krampus_glass_rose")),"Identify the actual find");
        h.assertTrue(QuestChecklist.read(other,goal.id()).parts().stream().noneMatch(QuestChecklist.Part::done),"Private checklist");
        h.assertTrue(QuestChecklist.read(p,"../../unknown")==QuestChecklist.EMPTY,"Only known objectives");
        for (String key : holder.value().criteria().keySet()) p.getAdvancements().award(holder, key);
        h.assertValueEqual(FieldJournal.snapshot(p).count(goal), goal.total(), "All houses");
        p.getAdvancements().revoke(holder, "theatre");
        h.assertValueEqual(FieldJournal.snapshot(p).count(goal), goal.total() - 1, "Revocation follows vanilla");
        h.assertTrue(QuestChecklist.read(p,goal.id()).parts().stream().filter(part->!part.done()).map(QuestChecklist.Part::item).toList()
                .equals(java.util.List.of("jugcraft:krampus_glass_rose")),"Revoke just the rose");
        var theirs = FieldJournal.snapshot(other);
        h.assertTrue(theirs.pin().isEmpty() && theirs.marks().isEmpty() && theirs.count(goal) == 0, "Private to each player");
        FieldJournal.edit(p, new Edit("pin", ""));
        h.assertTrue(FieldJournal.notes(p).pin().isEmpty(), "Unpin");
        h.succeed();
    }
}
