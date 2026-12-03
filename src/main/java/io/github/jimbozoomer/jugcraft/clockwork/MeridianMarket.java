package io.github.jimbozoomer.jugcraft.clockwork;

import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Four chunks, built once on the first successful crossing. Coordinates below are relative to the plaza. */
final class MeridianMarket {
    static final BlockPos CENTER = new BlockPos(16,64,16);
    static final Vec3 ARRIVAL = Vec3.atBottomCenterOf(CENTER.offset(0,1,4));
    private static final BlockPos SEAL = CENTER.below(5);
    private final Map<BlockPos,BlockState> plan = new LinkedHashMap<>();

    static boolean within(Vec3 p) {
        return p.x>0 && p.x<32 && p.z>0 && p.z<32 && p.y>59 && p.y<92;
    }

    static boolean prepare(ServerLevel world) {
        if (!world.dimension().equals(Clockwork.REALM)
                || !world.getWorldBorder().isWithinBounds(CENTER.offset(-15,0,-15))
                || !world.getWorldBorder().isWithinBounds(CENTER.offset(15,0,15))) return false;
        for (int x=0;x<2;x++) for (int z=0;z<2;z++) world.getChunk(x,z);
        if (!world.getBlockState(SEAL).is(Blocks.BEDROCK)) {
            if (!world.getBlockState(SEAL).isAir()) return false;
            var market = new MeridianMarket();
            market.build();
            // A partial first build can resume. Never erase an unrelated block or inventory.
            for (var e : market.plan.entrySet()) {
                var old = world.getBlockState(e.getKey());
                if (!old.isAir() && !old.equals(e.getValue())) return false;
            }
            for (var e : market.plan.entrySet()) {
                if (!world.getBlockState(e.getKey()).equals(e.getValue())
                        && !world.setBlock(e.getKey(),e.getValue(),Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)) return false;
            }
            if (!world.setBlockAndUpdate(SEAL,Blocks.BEDROCK.defaultBlockState())) return false;
        }
        ClockworkElf.requestStaff(world);
        return true;
    }

    private void put(int x,int y,int z,BlockState state) {
        if (Math.abs(x)>15 || Math.abs(z)>15) throw new IllegalArgumentException("Market exceeds four chunks");
        plan.put(CENTER.offset(x,y,z),state);
    }

    private void tile(int x,int y,int z,String name) {
        put(x,y,z,Clockwork.BLOCKS.get(name).defaultBlockState());
    }

    private void prop(int x,int y,int z,String name,Direction front) {
        put(x,y,z,Clockwork.BLOCKS.get(name).defaultBlockState().setValue(FacingDecorationBlock.FACING,front));
    }

    private void slab(int x,int y,int z) {
        put(x,y,z,Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState());
    }

    private void foundation(int x,int y,int z,int radius) {
        for (int dy=0;dy<=radius;dy++) {
            int r = dy<2 ? radius : radius-dy+1;
            for (int a=-r;a<=r;a++) for (int b=-r;b<=r;b++) {
                int d = Math.max(Math.abs(a),Math.abs(b));
                int sum = Math.abs(a)+Math.abs(b);
                if (sum>r+r/2) continue;
                boolean edge = d==r || sum==r+r/2;
                String mat = dy==0 ? (edge ? "brass_frame" : "enamel")
                        : dy==1 && edge ? "cog_tile" : dy==radius-1 ? "brass_frame" : "lapis_brick";
                tile(x+a,y-dy,z+b,mat);
            }
        }
        tile(x,y-radius-1,z,"moon_lens");
    }

    private void bridge(Direction dir) {
        int dx=dir.getStepX(), dz=dir.getStepZ();
        for (int i=5;i<=9;i++) for (int j=-2;j<=2;j++) {
            int x=dx*i+dz*j, z=dz*i+dx*j;
            tile(x,0,z,Math.abs(j)==2 ? "brass_frame" : j==0 ? "dial_index" : "ivory_brick");
            tile(x,-1,z,"lapis_brick");
            if (Math.abs(j)==2) {
                if (i==6 || i==8) {
                    tile(x,1,z,"cog_tile");
                    prop(x,2,z,"star_lantern",dir);
                } else slab(x,1,z);
            }
        }
    }

    private void plaza() {
        foundation(0,0,0,5);
        for (int x=-4;x<=4;x++) for (int z=-4;z<=4;z++) {
            int r=x*x+z*z;
            if (r>20) continue;
            tile(x,0,z,r<=2 ? "sun_lens" : x*z==0 ? "dial_index" : r>=15 ? "brass_frame"
                    : Math.abs(x)==Math.abs(z) ? "star_tile" : "enamel");
        }
        for (int x : new int[]{-3,3}) for (int z : new int[]{-3,3}) {
            tile(x,1,z,"fluted_column");
            prop(x,2,z,"moon_blossom",Direction.SOUTH);
        }
        for (var d : Direction.Plane.HORIZONTAL) bridge(d);
    }

    private void stall(Direction outward,String trim,String left,String right) {
        int dx=outward.getStepX(), dz=outward.getStepZ();
        Direction front=outward.getOpposite();
        foundation(dx*12,0,dz*12,3);
        // Counter, back wall with lit niches, projecting copper canopy and a rooftop shop emblem.
        for (int j=-3;j<=3;j++) {
            int x=13*dx+j*dz, z=13*dz+j*dx;
            for (int h=1;h<=4;h++) {
                tile(x+dx,h,z+dz,Math.abs(j)==3 ? "fluted_column"
                        : h==2 && Math.abs(j)==2 ? "moon_lens" : h==3 ? trim : "lapis_brick");
            }
            for (int i=9;i<=15;i++) {
                int y=5+(3-Math.abs(j))/2;
                tile(i*dx+j*dz,y,i*dz+j*dx,i==9 || i==15 ? "brass_frame" : trim);
                if (Math.abs(j)==2) tile(i*dx+j*dz,5,i*dz+j*dx,"lapis_brick");
                if (j==0) slab(i*dx,y+1,i*dz);
            }
            if (Math.abs(j)==2) prop(x-2*dx,1,z-2*dz,"workbench",front);
            if (Math.abs(j)==1) {
                tile(x-2*dx,1,z-2*dz,dx<0 ? "tide_frieze" : dx>0 ? "eclipse_frieze" : "dawn_frieze");
                prop(x-2*dx,2,z-2*dz,j<0 ? "ledger" : "bell",front);
            }
            if (j==0) {
                slab(x-2*dx,1,z-2*dz);
                slab(x-dx,1,z-dz);
                tile(x+dx,2,z+dz,"ivory_brick");
                tile(x+dx,3,z+dz,"ivory_brick");
                prop(x,1,z,"star_chair",front);
                tile(x+dx,4,z+dz,"sun_lens");
            }
            if (Math.abs(j)==2) {
                prop(x-2*dx,2,z-2*dz,j<0 ? left : right,front);
            }
            if (Math.abs(j)==3) {
                for (int h=1;h<=4;h++) tile(x-3*dx,h,z-3*dz,h==3 ? "sun_lens" : "fluted_column");
                tile(x-3*dx,5,z-3*dz,"cog_tile");
            }
        }
        tile(dx*9,6,dz*9,"star_tile");
        prop(dx*9,7,dz*9,left,front);
        for (int j : new int[]{-3,3}) {
            int x=12*dx+j*dz,z=12*dz+j*dx;
            tile(x,1,z,trim);
            prop(x,2,z,"prism_lamp",front);
        }
    }

    private void belfry() {
        foundation(0,0,-12,3);
        // The public exit sits beneath an open arch. Four illuminated faces keep the tower legible from the side.
        prop(0,1,-12,"dial",Direction.SOUTH);
        for (int x : new int[]{-2,2}) for (int z : new int[]{-10,-14}) {
            for (int y=1;y<=8;y++) tile(x,y,z,switch(y) {
                case 1,5,8 -> "brass_frame";
                case 4 -> "sun_lens";
                default -> "fluted_column";
            });
            prop(x,9,z,"star_lantern",Direction.SOUTH);
        }
        for (int x=-2;x<=2;x++) for (int z=-2;z<=2;z++) {
            tile(x,5,z-12,"lapis_brick");
            tile(x,8,z-12,"brass_frame");
            if (Math.abs(x)<2 && Math.abs(z)<2) {
                tile(x,9,z-12,"enamel");
                if (x==0 || z==0) tile(x,10,z-12,"cog_tile");
            }
        }
        for (var d : Direction.Plane.HORIZONTAL) {
            int x=d.getStepX(),z=d.getStepZ();
            for (int j=-1;j<=1;j++) {
                tile(2*x+j*z,6,-12+2*z+j*x,"ivory_brick");
                tile(2*x+j*z,7,-12+2*z+j*x,j==0 ? "sun_lens" : "dial_index");
                if (j!=0) tile(2*x+j*z,4,-12+2*z+j*x,"brass_frame");
            }
            var clock=(TowerClock)Clockwork.BLOCKS.get("tower_clock");
            var origin=CENTER.offset(2*x,6,-12+2*z).relative(d.getClockWise());
            for (int i=0;i<9;i++) plan.put(clock.partPos(origin,d,i),clock.defaultBlockState()
                    .setValue(TowerClock.FACING,d).setValue(clock.partProperty(),i));
        }
        // A narrow, lit spire makes the exit readable from behind the instrument stalls.
        for (int sign : new int[]{-1,1}) {
            tile(sign*3,8,-12,"moon_lens");
            tile(sign*3,9,-12,"brass_frame");
            tile(sign*2,10,-12,"brass_frame");
            tile(sign,11,-12,"brass_frame");
        }
        tile(0,11,-12,"sun_lens");
        prop(0,12,-12,"bell",Direction.SOUTH);
    }

    private void satellite(int x,int z,int h,String gem) {
        // Suspended compass points sit outside the walking route.
        foundation(x,h,z,2);
        tile(x,h+1,z,"cog_tile");
        tile(x,h+2,z,gem);
        for (int dx=-2;dx<=2;dx++) for (int dy=-2;dy<=2;dy++) {
            if (Math.abs(dx)+Math.abs(dy)==3 || Math.abs(dx)+Math.abs(dy)==2 && dx*dy==0)
                tile(x+dx,h+4+dy,z,"brass_frame");
        }
        tile(x,h+4,z,gem);
        prop(x,h+7,z,"star_lantern",Direction.SOUTH);
    }

    private void build() {
        plaza();
        stall(Direction.WEST,"star_tile","orrery","telescope");
        stall(Direction.EAST,"rose_tile","gear_press","watch_tray");
        stall(Direction.SOUTH,"enamel","hourglass","tea_service");
        belfry();
        satellite(-10,-10,4,"sun_lens");
        satellite(10,-10,7,"moon_lens");
        satellite(10,10,3,"sun_lens");
        satellite(-10,10,6,"moon_lens");
        // Split the arch at its crown so the large dial is visible from the arrival tile.
        for (int s : new int[]{-1,1}) {
            for (int y=1;y<=5;y++) tile(3*s,y,-8,y==3 ? "moon_lens" : "brass_frame");
            tile(3*s,6,-8,"sun_lens");
            prop(3*s,7,-8,"star_lantern",Direction.SOUTH);
            tile(2*s,5,-8,"brass_frame");
            tile(2*s,0,-8,"lapis_brick");
            tile(3*s,0,-8,"cog_tile");
        }
        plan.remove(SEAL); // Commit marker is always written last.
    }
}
