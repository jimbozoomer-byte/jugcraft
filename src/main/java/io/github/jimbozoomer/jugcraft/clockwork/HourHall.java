package io.github.jimbozoomer.jugcraft.clockwork;

import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.clockwork.HourKeeper.Court;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A watch seen from inside. Three suspended movements share a hand and an escapement.
 * Coordinates are relative to the axle at the centre. Each court looks outwards. */
final class HourHall {
    static final BlockPos CENTER=new BlockPos(208,64,16);
    static final Vec3 ARRIVAL=Vec3.atBottomCenterOf(CENTER.offset(0,1,10));
    static final BlockPos GATE=CENTER.offset(0,1,13);
    static final BlockPos MARKET_GATE=MeridianMarket.CENTER.offset(0,1,-12);
    private static final BlockPos SEAL=CENTER.below(10);
    private static final Map<ServerLevel,Build> builds=new WeakHashMap<>();
    private static final String INK="enamel", GOLD="brass_frame", STONE="lapis_brick", EYE="open_eye";
    private static final String[] GLASS={"ember_glass","lagoon_glass","violet_glass"};
    private static final String[] SIGN={"bell_lace","mirror_knot","royal_maze"};
    private final Map<BlockPos,BlockState> plan=new LinkedHashMap<>();

    static boolean within(Vec3 p) {
        return p.x>=177 && p.x<240 && p.z>=-15 && p.z<48 && p.y>59 && p.y<107;
    }

    // The first crossing is staged on the server thread. No writes until the whole footprint
    // is checked. Recheck each cell when writing so even a concurrent edit survives.
    static void request(ServerPlayer p) {
        var world=p.level();
        if (!world.getWorldBorder().isWithinBounds(CENTER.offset(-31,0,-31))
                || !world.getWorldBorder().isWithinBounds(CENTER.offset(31,0,31))) {
            Hours.tell(p,"blocked");
        } else if (world.getBlockState(SEAL).is(Blocks.BEDROCK)) {
            Hours.arrive(p);
        } else {
            builds.computeIfAbsent(world,w->new Build()).waiting.add(p.getUUID());
            Hours.tell(p,"winding");
        }
    }

    static void advance(ServerLevel world) {
        var b=builds.get(world);
        if (b==null) return;
        var players=new ArrayList<ServerPlayer>();
        b.waiting.removeIf(id->{
            var p=world.getServer().getPlayerList().getPlayer(id);
            if (p==null || !Hours.waiting(p)) return true;
            players.add(p);
            return false;
        });
        if (players.isEmpty()) { builds.remove(world); return; }
        Boolean done=b.step(world);
        if (done==null) return;
        builds.remove(world);
        for (var p:players) {
            if (done) Hours.arrive(p);
            else Hours.tell(p,"blocked");
        }
    }

    private static final class Build {
        final Set<UUID> waiting=new HashSet<>();
        int chunk;
        boolean writing;
        final HourHall hall=new HourHall();
        Iterator<Map.Entry<BlockPos,BlockState>> cells;
        // null means more work next tick. Loading one chunk at a time also bounds lighting work.
        Boolean step(ServerLevel w) {
            if (!w.getBlockState(SEAL).isAir()) return false;
            if (chunk<16) {
                w.getChunk(11+chunk%4,-1+chunk/4);
                chunk++;
                return null;
            }
            if (cells==null) {
                hall.build();
                cells=hall.plan.entrySet().iterator();
            }
            for (int budget=writing?224:1024;budget>0 && cells.hasNext();budget--) {
                var e=cells.next();
                var old=w.getBlockState(e.getKey());
                if (old.equals(e.getValue())) continue;
                if (!old.isAir()) return false;
                if (writing && !w.setBlock(e.getKey(),e.getValue(),Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)) return false;
            }
            if (cells.hasNext()) return null;
            if (!writing) {
                writing=true;
                cells=hall.plan.entrySet().iterator();
                return null;
            }
            return w.setBlockAndUpdate(SEAL,Blocks.BEDROCK.defaultBlockState());
        }
    }

    private void put(BlockPos pos,BlockState state) {
        if (Math.abs(pos.getX()-208)>31 || Math.abs(pos.getZ()-16)>31 || pos.equals(SEAL))
            throw new IllegalStateException("Hour hall out of bounds "+pos);
        plan.put(pos,state);
    }
    private void tile(BlockPos pos,String name) { put(pos,Clockwork.BLOCKS.get(name).defaultBlockState()); }
    private void ornament(BlockPos pos,String name,Direction front) {
        put(pos,Clockwork.BLOCKS.get(name).defaultBlockState().setValue(FacingDecorationBlock.FACING,front));
    }
    private void ring(Court c,int depth,int cy,int radius,String name,boolean broken) {
        for (int x=-radius;x<=radius;x++) for (int y=-radius;y<=radius;y++) {
            if (Math.abs(Math.hypot(x,y)-radius)>.61) continue;
            if (broken && (Math.abs(x)<2 || Math.abs(y)<2 || Math.abs(Math.abs(x)-Math.abs(y))<2)) continue;
            tile(c.at(x,cy+y,depth),name);
        }
    }

    private void build() {
        // A marquetry dial. The layered rim under it reads as a stack of floating gears.
        for (int x=-7;x<=7;x++) for (int z=-7;z<=7;z++) {
            double r=Math.hypot(x,z);
            if (r>7.4) continue;
            int d=Math.abs(x)+Math.abs(z);
            tile(CENTER.offset(x,0,z),r>6.5?GOLD:d==1?"eclipse_glass":d==0?EYE:
                    Math.abs(x)==Math.abs(z)?"star_tile":r>5.25?"dial_index":d%2==0?"ivory_brick":INK);
            if (r>5.6) {
                tile(CENTER.offset(x,-1,z),STONE);
                tile(CENTER.offset(x,-2,z),d%2==0?GOLD:"cog_tile");
            }
            if (r>6.5 && Math.abs(x)>=3 && Math.abs(z)>=3)
                put(CENTER.offset(x,1,z),Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState());
        }
        for (int i=1;i<=8;i++) tile(CENTER.below(i),i==8?"eclipse_glass":GOLD);
        for (int z=5;z<=14;z++) for (int x=-3;x<=3;x++) {
            var p=CENTER.offset(x,0,z);
            tile(p,Math.abs(x)==3?GOLD:x==0?"sun_lens":"ivory_brick");
            if (Math.abs(x)==3 || z==14) {
                put(p.above(),Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState());
                if (z%4==1) {
                    tile(p.above(),"cog_tile");
                    ornament(p.above(2),"star_lantern",Direction.NORTH);
                }
            }
        }
        ornament(GATE,"dial",Direction.NORTH);
        for (int s:new int[]{-1,1}) for (int i=0;i<6;i++)
            tile(GATE.offset(s*Math.min(2,6-i),i,0),i==0 || i==4?GOLD:"fluted_column");
        tile(GATE.above(6),EYE);
        for (var c:Court.values()) court(c);
        sky();
    }

    private void court(Court c) {
        String glass=GLASS[c.ordinal()], sign=SIGN[c.ordinal()];
        Direction front=c.side.getOpposite();
        // Three paths with bent hour marks lead to three readable keyboards.
        for (int d=5;d<=17;d++) {
            int width=d<10?3:Math.min(6,3+d-9);
            if (d>=16) width-=d-15;
            for (int x=-width;x<=width;x++) {
                int a=Math.abs(x);
                var pos=c.at(x,0,d);
                tile(pos,a==width?GOLD:a==0?(d%3==0?sign:glass):a==width-1?INK:
                        (a+d)%5==0?glass:"ivory_brick");
                if (a==width || d==17 || (d==16 && a>=4)) {
                    tile(pos.below(),sign);
                    tile(pos.below(2),STONE);
                    put(pos.above(),Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState());
                    if (a==width && (d==7 || d==12 || d==17)) {
                        tile(pos.above(),sign);
                        ornament(pos.above(2),"star_lantern",front);
                        for (int i=3;i<8;i++) tile(pos.below(i),i==7?glass:GOLD);
                    }
                }
            }
        }
        for (int i=1;i<=3;i++) {
            tile(c.key(i).below(),sign);
            ornament(c.key(i),Hours.KEYS.get(i-1),front);
        }
        // The rings are behind the elf. Gaps frame pieces of the inverted skyline.
        ring(c,30,8,11,GOLD,false);
        ring(c,29,8,12,glass,true);
        ring(c,31,8,14,STONE,false);
        for (int i=0;i<12;i++) {
            double angle=i*Math.PI/6;
            for (int r=12;r<=14;r++)
                tile(c.at((int)Math.round(r*Math.sin(angle)),8+(int)Math.round(r*Math.cos(angle)),30),
                        r==12?sign:r==13?GOLD:glass);
        }
        for (int s:new int[]{-1,1}) {
            spire(c,s*16,28,18+s*3,glass,sign);
            spire(c,s*12,24,-6+s*2,glass,sign);
            spire(c,s*8,21,-11-s*2,glass,sign);
            // Loose index marks orbit out of the plane of the dial.
            for (int i=0;i<7;i++) {
                int d=18+i, y=4+i*2+s;
                tile(c.at(s*(8+i),y,d),i%2==0?glass:GOLD);
            }
        }
        // A pointed counterweight beneath each robe.
        for (int i=0;i<10;i++) {
            int r=i<2?3:i<5?2:i<7?1:0;
            for (int x=-r;x<=r;x++) for (int z=-r;z<=r;z++)
                if (Math.abs(x)+Math.abs(z)<=r+1)
                    tile(c.at(x,-4-i,25+z),i==9?glass:i%3==0?GOLD:i==1?sign:STONE);
        }
    }

    private void spire(Court c,int x,int z,int tip,String glass,String sign) {
        int step=tip>0?1:-1;
        for (int y=0;y<16;y++) {
            int r=y<3?0:y<7?1:2;
            for (int i=-r;i<=r;i++) for (int j=-r;j<=r;j++) {
                if (Math.abs(i)+Math.abs(j)>r+1 || (r==2 && i==0 && j==0)) continue;
                String tile=y==0?glass:y==3 || y==7 || y==14?GOLD:y==9?sign:
                        y>=11 && y<=13 && (i==0 || j==0)?glass:STONE;
                tile(c.at(x+i,tip+y*step,z+j),tile);
            }
        }
    }

    private void sky() {
        // A second, upside-down dial. At its centre an enormous open eye looks straight down.
        for (int x=-16;x<=16;x++) for (int z=-16;z<=16;z++) {
            double r=Math.hypot(x,z);
            double a=Math.abs(x)+Math.abs(z)*1.8;
            if (Math.abs(r-16)<.6 || Math.abs(r-12)<.53)
                tile(CENTER.offset(x,r>14?27:25,z),r>14?GOLD:"violet_glass");
            if (a<10) tile(CENTER.offset(x,23,z),a>=8?GOLD:r<1.7?INK:r<3.6?"lagoon_glass":"ivory_brick");
            if (Math.abs(r-14)<.7 && Math.abs(Math.sin(Math.atan2(z,x)*6))<.15)
                tile(CENTER.offset(x,26,z),"eclipse_glass");
        }
        // Stars have an echo beneath the bridges, inverted and shifted by one hour.
        var random=new java.util.Random(13);
        for (int i=0;i<145;i++) {
            int x=random.nextInt(61)-30,z=random.nextInt(61)-30;
            int y=30+random.nextInt(15);
            tile(CENTER.offset(x,y,z),i%4==0?GLASS[i%3]:"sun_lens");
            tile(CENTER.offset(-z,9-y,x),i%3==0?"eclipse_glass":"moon_lens");
        }
    }
}
