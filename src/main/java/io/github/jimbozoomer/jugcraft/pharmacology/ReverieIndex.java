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
    public static int songs(ItemStack book) {
        return book.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getIntOr("reverie_songs",0)&63;
    }
    static void teach(ItemStack book,int song) {
        if (!book.is(DreamStudies.FOLIO)) return;
        int bits=songs(book)|(1<<song);
        CustomData.update(DataComponents.CUSTOM_DATA,book,t->t.putInt("reverie_songs",bits));
    }
    public static int tides(ItemStack book) {
        return book.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getIntOr("reverie_tides",0)&127;
    }
    public static int plays(ItemStack book) {
        return book.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag()
                .getIntOr("reverie_plays",0)&((1<<ShadowTheatre.PLAYS)-1);
    }
    public static long[] swatches(ItemStack book) {
        long[] all=book.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag()
                .getLongArray(SWATCHES).orElseGet(()->new long[0]);
        return Arrays.stream(all).filter(v->v>=0 && v<=FoldedWeave.MAX).limit(8).toArray();
    }
    static void note(ItemStack book,int kind,long design) {
        if (!book.is(DreamStudies.FOLIO)) return;
        if (kind==ReverieScene.TIDE) {
            int bits=tides(book)|(1<<(int)design);
            CustomData.update(DataComponents.CUSTOM_DATA,book,t->t.putInt("reverie_tides",bits));
        } else if (kind==ReverieScene.THEATRE) {
            int bits=plays(book)|(1<<(int)design);
            CustomData.update(DataComponents.CUSTOM_DATA,book,t->t.putInt("reverie_plays",bits));
        } else if (kind==ReverieScene.WEAVE) {
            var prior=Arrays.stream(swatches(book)).filter(v->v!=design).limit(7);
            var next=java.util.stream.LongStream.concat(java.util.stream.LongStream.of(design),prior).toArray();
            CustomData.update(DataComponents.CUSTOM_DATA,book,t->t.putLongArray(SWATCHES,next));
        } else {
            int bits=marks(book) | (1<<((kind==ReverieScene.SKY?6:0)+(int)design));
            CustomData.update(DataComponents.CUSTOM_DATA,book,t->t.putInt(MARKS,bits));
        }
    }
}
