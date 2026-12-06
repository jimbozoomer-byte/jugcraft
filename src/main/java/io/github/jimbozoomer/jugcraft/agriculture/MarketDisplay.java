package io.github.jimbozoomer.jugcraft.agriculture;

import io.github.jimbozoomer.jugcraft.concordance.Authority;
import java.util.EnumMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import org.jspecify.annotations.Nullable;

/** Four individually addressable places. The ordinary showcase owns saving, sync, comparators and drops. */
public final class MarketDisplay extends FoodDisplayBlock {
    public enum Style { FLOWERS, TRAY, STEPS }
    private final Style style;
    private final EnumMap<Direction,VoxelShape> shapes=new EnumMap<>(Direction.class);

    private final EnumMap<Direction,VoxelShape[]> outlines=new EnumMap<>(Direction.class);

    MarketDisplay(Properties p,Style style) {
        super(FoodDisplay.PLATTER,style==Style.FLOWERS?SoundEvents.GRASS_PLACE:SoundEvents.WOOD_PLACE,p);
        this.style=style;
        double[][] boxes=switch(style) {
            case FLOWERS -> new double[][]{{0,0,4,16,5,12}};
            case TRAY -> new double[][]{{0,0,0,16,1.25,16}};
            case STEPS -> new double[][]{{0,0,0,16,1.25,8},{0,0,8,16,4.25,16}};
        };
        for (Direction f:Direction.Plane.HORIZONTAL) {
            VoxelShape base=LongDecorationBlock.shape(boxes,f);
            shapes.put(f,base);
            VoxelShape[] masks=new VoxelShape[16];
            masks[0]=base;
            for(int i=0;i<4;i++) {
                double r=flowers()?1.85:3.45;
                double[] stock={x(i)-r,y(i),z(i)-r,x(i)+r,flowers()?14:y(i)+3.25,z(i)+r};
                VoxelShape part=LongDecorationBlock.shape(new double[][]{stock},f);
                for(int j=0;j<(1<<i);j++) masks[j|(1<<i)]=Shapes.or(masks[j],part);
            }
            outlines.put(f,masks);
        }
    }

    public boolean flowers() { return style==Style.FLOWERS; }
    public float x(int slot) { return flowers()?2+4*slot:4+8*(slot%2); }
    public float z(int slot) { return flowers()?7+2*(slot%2):4+8*(slot/2); }
    public float y(int slot) { return flowers()?5:style==Style.STEPS && slot>=2?4.25F:1.25F; }

    public @Nullable Identifier visual(ItemStack stack) {
        return (flowers()?MarketStock.FLOWERS:MarketStock.PASTRIES).get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    @Override public boolean accepts(ItemStack stack) { return visual(stack)!=null; }

    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext context) {
        int mask=0;
        if (l.getBlockEntity(p) instanceof ShowcaseBlockEntity stock)
            for(int i=0;i<4;i++) if(!stock.get(i).isEmpty()) mask|=1<<i;
        return outlines.get(s.getValue(FACING))[mask];
    }

    @Override protected VoxelShape getCollisionShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext context) {
        return shapes.get(s.getValue(FACING));
    }

    @Override public int place(BlockState s,BlockPos p,Vec3 hit) {
        double[] at=ShowcaseBlockEntity.local(s.getValue(FACING),(hit.x-p.getX())*16,(hit.z-p.getZ())*16);
        if (flowers()) return Math.clamp((int)(at[0]/4),0,3);
        return (at[0]>=8?1:0)+(at[1]>=8?2:0);
    }

    private InteractionResult use(BlockState s,Level l,BlockPos p,Player who,InteractionHand hand,
                                  ItemStack item,BlockHitResult hit) {
        if (!(l.getBlockEntity(p) instanceof ShowcaseBlockEntity stock)) return InteractionResult.PASS;
        if (!Authority.mayChange(l,who,p)) return InteractionResult.FAIL;
        int slot=place(s,p,hit.getLocation());
        // Return the original stack. An empty hand on the rim can also lift the nearest item.
        if (stock.get(slot).isEmpty() && item.isEmpty()) {
            int nearest=-1;
            double best=Double.POSITIVE_INFINITY;
            for (int i=0;i<places();i++) {
                if (stock.get(i).isEmpty()) continue;
                double d=Math.pow(x(i)-x(slot),2)+Math.pow(z(i)-z(slot),2);
                if (d<best) { nearest=i; best=d; }
            }
            if (nearest<0) return InteractionResult.PASS;
            slot=nearest;
        }
        return stock.use(slot,item,who,hand,this);
    }

    @Override protected InteractionResult useItemOn(ItemStack item,BlockState s,Level l,BlockPos p,Player who,
                                                     InteractionHand hand,BlockHitResult hit) {
        if (!item.isEmpty() && !accepts(item)) return InteractionResult.PASS;
        return use(s,l,p,who,hand,item,hit);
    }

    @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player who,BlockHitResult hit) {
        return use(s,l,p,who,InteractionHand.MAIN_HAND,ItemStack.EMPTY,hit);
    }
}
