package io.github.jimbozoomer.jugcraft.academy;

import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import io.github.jimbozoomer.jugcraft.concordance.ConcordanceProgress;
import io.github.jimbozoomer.jugcraft.concordance.JugcraftConcordance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

import static io.github.jimbozoomer.jugcraft.academy.AcademySecrets.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** Wind marks are personal observations. The brief glow is shared, including in replicas. */
public final class AcademyWind {
    private AcademyWind() {}
    private static final int BREATH=512, FEATHER=1024, BELL=2048, LECTURE=4096, AUGUR=8192;
    private static final int ALL=BREATH|FEATHER|BELL;

    static void journal(int known,java.util.function.Consumer<net.minecraft.network.chat.Component> line) {
        line.accept(text((known&LECTURE)!=0?"lecture":(known&ALL)==ALL?"return_marks":"find_marks"));
        if ((known&LECTURE)==0) {
            if ((known&BREATH)!=0) line.accept(text("breath"));
            if ((known&FEATHER)!=0) line.accept(text("feather"));
            if ((known&BELL)!=0) line.accept(text("bell"));
        }
        line.accept(text((known&AUGUR)==0?"find_augur":"augur"));
    }

    static void recognition(ServerPlayer p,AcademyFaculty f) {
        int known=discoveries(p);
        if (f==AcademyFaculty.MAGISTER && (known&AUGUR)!=0) p.sendSystemMessage(text("heard"));
        if (f==AcademyFaculty.STUDENT && (known&LECTURE)!=0) p.sendSystemMessage(text("whistle"));
    }

    public static final class Reading extends FacingDecorationBlock {
        private final boolean chimes;
        public Reading(Properties p,boolean chimes) {
            super(chimes?p.noCollision():p,chimes?new double[]{1,1,7,15,16,9}:new double[]{.5,0,2,15.5,2,14});
            this.chimes=chimes;
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player player,BlockHitResult hit) {
            if (player instanceof ServerPlayer p && allowed(p,pos)) {
                if (chimes) {
                    l.playSound(null,pos,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,.55f,p.isShiftKeyDown()?.8f:1.3f);
                    p.sendSystemMessage(text("chimes"));
                } else if ((discoveries(p)&ALL)==ALL) remember(p,LECTURE,"lecture");
                else p.sendSystemMessage(text("find_marks"));
            }
            return InteractionResult.SUCCESS;
        }
    }

    public static final class Beacon extends FacingDecorationBlock {
        private final String name;
        public Beacon(Properties p,String name) {
            super((name.equals("font")?p:p.randomTicks()).lightLevel(s -> s.getValue(LIT)?12:1),
                    name.equals("font")?new double[]{1,0,1,15,16,15}:new double[]{0,0,0,16,16,16});
            this.name=name;
            registerDefaultState(defaultBlockState().setValue(LIT,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(LIT);
        }
        private void wake(ServerLevel l,BlockPos pos,BlockState s) {
            if (s.getValue(LIT)) return;
            l.setBlock(pos,s.setValue(LIT,true),Block.UPDATE_CLIENTS);
            l.scheduleTick(pos,this,90);
            var front=s.getValue(FACING);
            var c=net.minecraft.world.phys.Vec3.atCenterOf(pos).add(front.getStepX()*.62,0,front.getStepZ()*.62);
            l.sendParticles(name.equals("font")?ParticleTypes.SOUL:ParticleTypes.SNOWFLAKE,
                    c.x,c.y+.24,c.z,16,.36,.2,.36,.025);
        }
        @Override protected void tick(BlockState s,ServerLevel l,BlockPos pos,RandomSource r) {
            if (s.getValue(LIT)) l.setBlock(pos,s.setValue(LIT,false),Block.UPDATE_CLIENTS);
        }
        @Override protected void randomTick(BlockState s,ServerLevel l,BlockPos pos,RandomSource r) {
            if (!name.equals("font") && l.canSeeSky(pos.above())) wake(l,pos,s);
        }
        private static boolean clue(ItemStack stack) {
            return stack.is(JugcraftConcordance.RESEARCH_NOTES_ITEM);
        }
        @Override protected InteractionResult useItemOn(ItemStack stack,BlockState s,Level l,BlockPos pos,Player player,
                InteractionHand hand,BlockHitResult hit) {
            if (name.equals("font") && clue(stack)) return useWithoutItem(s,l,pos,player,hit);
            return super.useItemOn(stack,s,l,pos,player,hand,hit);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player player,BlockHitResult hit) {
            if (!(l instanceof ServerLevel level) || !(player instanceof ServerPlayer p) || !allowed(p,pos))
                return InteractionResult.SUCCESS;
            if (name.equals("font")) {
                if (!clue(p.getMainHandItem()) && !clue(p.getOffhandItem())) {
                    p.sendSystemMessage(text("find_augur"));
                    return InteractionResult.SUCCESS;
                }
                wake(level,pos,s);
                remember(p,AUGUR,"augur");
                String topic=p.isShiftKeyDown()?"listen":ConcordanceProgress.knowledge(p).entries().isEmpty()?"first":"scholar";
                p.sendSystemMessage(text(topic));
            } else {
                wake(level,pos,s);
                remember(p,switch (name) {
                    case "breath" -> BREATH;
                    case "feather" -> FEATHER;
                    case "bell" -> BELL;
                    default -> throw new IllegalStateException(name);
                },name);
                if ((discoveries(p)&ALL)==ALL) p.sendSystemMessage(text("return_marks"));
            }
            return InteractionResult.SUCCESS;
        }
    }
}
