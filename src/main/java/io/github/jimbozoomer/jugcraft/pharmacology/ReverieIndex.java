package io.github.jimbozoomer.jugcraft.pharmacology;

import java.util.Arrays;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Portable notes in the first carried Dream Folio. Does not grant items or permissions. */
public final class ReverieIndex {
    private ReverieIndex() {}
    private static final String MARKS="reverie_prints", SWATCHES="reverie_swatches";

    public static int marks(ItemStack book) {
        return book.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getIntOr(MARKS,0)&65535;
    }
    public static long[] swatches(ItemStack book) {
        long[] all=book.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag()
                .getLongArray(SWATCHES).orElseGet(()->new long[0]);
        return Arrays.stream(all).filter(v->v>=0 && v<=FoldedWeave.MAX).limit(8).toArray();
    }
    static void note(ItemStack book,int kind,long design) {
        if (!book.is(DreamStudies.FOLIO)) return;
        if (kind==ReverieScene.WEAVE) {
            var prior=Arrays.stream(swatches(book)).filter(v->v!=design).limit(7);
            var next=java.util.stream.LongStream.concat(java.util.stream.LongStream.of(design),prior).toArray();
            CustomData.update(DataComponents.CUSTOM_DATA,book,t->t.putLongArray(SWATCHES,next));
        } else {
            int bits=marks(book) | (1<<((kind==ReverieScene.SKY?6:0)+(int)design));
            CustomData.update(DataComponents.CUSTOM_DATA,book,t->t.putInt(MARKS,bits));
        }
    }
}
