package io.github.jimbozoomer.jugcraft.test;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.jimbozoomer.jugcraft.agriculture.WoodlandCamp;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;

/** Furnished reference rooms. Use real item placement, including clearance and facing checks. */
abstract class RoomReview {
    static final InteractionHand HAND=InteractionHand.MAIN_HAND;
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static Block block(String name){return WoodlandCamp.block(name);}
    static BlockPos at(int x,int y,int z){return new BlockPos(x,y,z);}
    static BlockHitResult hit(BlockPos at,Direction face){
        return new BlockHitResult(Vec3.atCenterOf(at).relative(face,.5),face,at,false);
    }
    static void place(ServerPlayer p,String name,int x,int y,int z){place(p,name,x,y,z,Direction.UP,180);}
    static void place(ServerPlayer p,String name,int x,int y,int z,Direction face,float yaw){
        var cell=at(x,y,z);
        var block=block(name);
        check(block!=Blocks.AIR && block.asItem()!=Items.AIR,"Missing "+name);
        p.setYRot(yaw);
        p.setItemInHand(HAND,new ItemStack(block));
        p.getMainHandItem().useOn(new UseOnContext(p,HAND,hit(cell.relative(face.getOpposite()),face)));
        check(p.level().getBlockState(cell).is(block),"Failed to place "+name+" at "+cell+" got "+p.level().getBlockState(cell));
    }
    static void use(ServerPlayer p,BlockPos pos){
        p.setItemInHand(HAND,ItemStack.EMPTY);
        var result=p.level().getBlockState(pos).useWithoutItem(p.level(),p,hit(pos,Direction.SOUTH));
        check(result.consumesAction(),"No action at "+pos);
    }
    static int drops(ServerPlayer p,BlockPos pos,Item item){
        return p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(pos).inflate(5))
            .stream().map(e->e.getItem()).filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();
    }
    static void sit(ServerPlayer p,BlockPos pos){
        use(p,pos);check(p.isPassenger(),"Missing seat at "+pos);p.stopRiding();
    }
    // A real save and chunk unload. Observe existing containers after loading the
    // same positions from disk, including the secondary drawers of wide furniture.
    private static java.util.Map<BlockPos,Block> markDrawers(ServerLevel level){
        var saved=new java.util.HashMap<BlockPos,Block>();
        for(var pos:BlockPos.betweenClosed(-10,65,-1,10,70,6)){
            if(level.getBlockEntity(pos) instanceof io.github.jimbozoomer.jugcraft.agriculture.KitchenCabinetBlockEntity drawer){
                int slot=drawer.getContainerSize()-1;
                check(drawer.getItem(slot).isEmpty(),"Fixture drawer already occupied");
                drawer.setItem(slot,new ItemStack(Items.AMETHYST_SHARD,1+saved.size()));
                drawer.setChanged();
                saved.put(pos.immutable(),level.getBlockState(pos).getBlock());
            }
        }
        return saved;
    }
    private static void recheckDrawers(ServerLevel level,java.util.Map<BlockPos,Block> saved){
        var counts=new java.util.HashSet<Integer>();
        saved.forEach((pos,block)->{
            check(level.getBlockState(pos).is(block),"Furniture lost after reload "+pos);
            var drawer=(net.minecraft.world.Container)level.getBlockEntity(pos);
            check(drawer!=null,"Drawer lost after reload "+pos);
            int slot=drawer.getContainerSize()-1;
            var marker=drawer.getItem(slot);
            check(marker.is(Items.AMETHYST_SHARD)&&counts.add(marker.getCount()),"Lost or copied drawer "+pos);
            drawer.setItem(slot,ItemStack.EMPTY);
            drawer.setChanged();
        });
    }
    abstract String[] build();
    abstract void furnish(ServerPlayer p);
    abstract String[] views();
    int settleTicks(){return 0;}
    void verify(ServerPlayer p){}
    String destination(){return "0 65 4";}
    public void runTest(ClientGameTestContext ctx){
        try(var w=ctx.worldBuilder().adjustSettings(s->{
            for(var preset:s.getNormalPresetList())if(preset.preset().is(WorldPresets.FLAT))s.setWorldType(preset);
            s.setGenerateStructures(false);
        }).create()){
            var host=w.getServer();
            host.runCommand("gamemode creative @p");host.runCommand("tp @p 0 65 11 180 0");
            host.runCommand("time set 2500");host.runCommand("weather clear");
            ctx.waitTicks(30);
            for(String command:build())host.runCommand(command);
            host.runOnServer(s->furnish(s.getPlayerList().getPlayers().getFirst()));
            ctx.getInput().pressKey(InputConstants.KEY_F1);
            host.runCommand("gamemode spectator @p");
            if(settleTicks()>0)ctx.waitTicks(settleTicks());
            for(String view:views()){
                var split=view.split(" ",2);
                host.runCommand("tp @p "+split[1]);
                ctx.waitTicks(27);w.getConnection().waitForChunksRender();ctx.takeScreenshot(split[0]);
            }
            if(Boolean.getBoolean("jugcraft.roomReload")){
                var saved=host.computeOnServer(s->markDrawers(s.overworld()));
                host.runCommand("save-all flush");
                host.runCommand("tp @p 640 90 640");
                host.waitFor(s->{
                    for(int x=-1;x<=0;x++)for(int z=-1;z<=0;z++)
                        if(s.overworld().getChunkSource().getChunkNow(x,z)!=null)return false;
                    return true;
                },1800);
                host.runCommand("tp @p 0 68 3");
                ctx.waitTicks(40);
                host.runOnServer(s->recheckDrawers(s.overworld(),saved));
                System.out.println("Verified room after disk reload, drawers "+saved.size());
            }
            host.runCommand("gamemode survival @p");
            host.runCommand("time set midnight");
            host.runCommand("tp @p "+destination()+" 180 0");
            ctx.waitTicks(12);
            host.runOnServer(s->verify(s.getPlayerList().getPlayers().getFirst()));
            ctx.getInput().pressKey(InputConstants.KEY_F1);
        }
    }
}
