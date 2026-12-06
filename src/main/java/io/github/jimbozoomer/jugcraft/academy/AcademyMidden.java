package io.github.jimbozoomer.jugcraft.academy;

import io.github.jimbozoomer.jugcraft.Jugcraft;
import io.github.jimbozoomer.jugcraft.agriculture.FacingDecorationBlock;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import static io.github.jimbozoomer.jugcraft.academy.AcademySecrets.*;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** The glass shop and the surveyor's passage work in rotated player builds as well. */
public final class AcademyMidden {
    private AcademyMidden() {}
    private static final int CAST=16384, MAP=32768, SHELTER=65536;

    static void journal(int known, Consumer<Component> line) {
        line.accept(text((known&CAST)==0?"find_glass":"cast"));
        line.accept(text((known&SHELTER)!=0?"shelter":(known&MAP)!=0?"route":"find_map"));
    }

    static boolean knowsRoute(ServerPlayer p) { return (discoveries(p)&MAP)!=0; }
    static void opened(ServerPlayer p) { remember(p,SHELTER,"shelter"); }

    public static final class Chart extends FacingDecorationBlock {
        public Chart(Properties properties) {
            super(properties,new double[]{.5,0,2,15.5,2.2,14});
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos pos,Player player,BlockHitResult hit) {
            if (player instanceof ServerPlayer p && allowed(p,pos)) remember(p,MAP,"route");
            return InteractionResult.SUCCESS;
        }
    }

    private static Block piece(String path) {
        return BuiltInRegistries.BLOCK.getValue(Jugcraft.id("college_"+path));
    }

    private static boolean aligned(ServerLevel l,BlockPos pos,Direction front,String name) {
        if (!l.hasChunkAt(pos)) return false;
        BlockState state=l.getBlockState(pos);
        return state.is(piece(name)) && state.getValue(FacingDecorationBlock.FACING)==front;
    }

    private static String pigment(ItemStack stack) {
        if (stack.is(Items.GLOWSTONE_DUST)) return "dawn";
        if (stack.is(Items.PRISMARINE_CRYSTALS)) return "tide";
        if (stack.is(Items.AMETHYST_SHARD)) return "dusk";
        return stack.is(Items.REDSTONE)?"ember":null;
    }

    public static final class Hearth extends FacingDecorationBlock {
        public Hearth(Properties properties) {
            super(properties.lightLevel(s -> s.getValue(LIT)?14:2),new double[]{0,0,0,16,14.65,16});
            registerDefaultState(defaultBlockState().setValue(LIT,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(LIT);
        }
        @Override protected void tick(BlockState s,ServerLevel l,BlockPos pos,RandomSource random) {
            if (s.getValue(LIT)) {
                l.setBlockAndUpdate(pos,s.setValue(LIT,false));
                l.playSound(null,pos,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,.4f,1.24f);
            }
        }
        @Override protected InteractionResult useItemOn(ItemStack stack,BlockState s,Level l,BlockPos pos,Player player,
                InteractionHand hand,BlockHitResult hit) {
            if (stack.is(Items.GLASS_BOTTLE) || pigment(stack)!=null)
                return useWithoutItem(s,l,pos,player,hit);
            return super.useItemOn(stack,s,l,pos,player,hand,hit);
        }
        @Override protected InteractionResult useWithoutItem(BlockState s,Level world,BlockPos pos,Player player,BlockHitResult hit) {
            if (!(world instanceof ServerLevel l) || !(player instanceof ServerPlayer p) || p.isSpectator() || !allowed(p,pos))
                return InteractionResult.SUCCESS;
            if (s.getValue(LIT)) {
                p.sendSystemMessage(text("cooling"));
                return InteractionResult.SUCCESS;
            }
            Direction front=s.getValue(FACING), right=front.getClockWise();
            // The player facing the hearth sees the bellows on their left.
            if (!aligned(l,pos.relative(right),front,"foot_bellows")
                    || !aligned(l,pos.relative(right.getOpposite()),front,"star_mould")) {
                p.sendSystemMessage(text("arrange_hearth"));
                return InteractionResult.SUCCESS;
            }
            ItemStack flask=p.getMainHandItem(),dust=p.getOffhandItem();
            if (dust.is(Items.GLASS_BOTTLE)) { var swap=flask; flask=dust; dust=swap; }
            String hue=pigment(dust);
            if (!flask.is(Items.GLASS_BOTTLE) || hue==null) {
                p.sendSystemMessage(text("formula"));
                return InteractionResult.SUCCESS;
            }
            ItemStack output=new ItemStack(piece("bottle_"+hue));
            if (output.isEmpty() || !l.setBlockAndUpdate(pos,s.setValue(LIT,true))) return InteractionResult.SUCCESS;
            l.scheduleTick(pos,this,100);
            flask.consume(1,p);
            dust.consume(1,p);
            p.getInventory().placeItemBackInInventory(output,net.minecraft.util.Prediction.SERVER_ONLY);
            l.playSound(null,pos,SoundEvents.FIRECHARGE_USE,SoundSource.BLOCKS,.36f,1.4f);
            l.sendParticles(ParticleTypes.END_ROD,pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,9,.14,.05,.14,.028);
            remember(p,CAST,"cast");
            return InteractionResult.SUCCESS;
        }
    }
}
