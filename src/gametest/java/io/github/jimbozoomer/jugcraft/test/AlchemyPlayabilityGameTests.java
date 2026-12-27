package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.concordance.RateGate;
import io.github.jimbozoomer.jugcraft.concordance.assay.*;
import io.github.jimbozoomer.jugcraft.concordance.equivalence.Assay;
import io.github.jimbozoomer.jugcraft.fluid.JugcraftFluids;
import io.github.jimbozoomer.jugcraft.fluid.StoredFluid;
import io.github.jimbozoomer.jugcraft.jimtafacts.industry.MatterWorkshops;
import io.github.jimbozoomer.jugcraft.juganism.BinEntity;
import io.github.jimbozoomer.jugcraft.juganism.Juganism;
import io.github.jimbozoomer.jugcraft.juganism.MekaEquipment;
import io.github.jimbozoomer.jugcraft.tools.Chargeable;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.*;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

/** Universal prices and real transaction/ownership boundaries, including the former default-diamond regression. */
public class AlchemyPlayabilityGameTests {
    private static ServerPlayer player(GameTestHelper h){return ConnectedAlchemyGameTests.player(h);}
    private static ItemStack item(String id){return new ItemStack(BuiltInRegistries.ITEM.getValue(io.github.jimbozoomer.jugcraft.Jugcraft.id(id)));}
    private static ItemStack vanilla(String id){return new ItemStack(BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(id)));}
    private static void press(net.minecraft.world.inventory.AbstractContainerMenu m,ServerPlayer p,int action){RateGate.forget(p.getUUID());m.clickMenuButton(p,action);}
    private static AlchemyPatternMenu tablet(ServerPlayer p){return new AlchemyPatternMenu(1,p.getInventory(),()->true,ItemStack.EMPTY);}
    private static ServerPlayer fresh(GameTestHelper h){
        // Vanilla's in-level mock always reports Creative; use a real player for mode-sensitive checks.
        var profile=new com.mojang.authlib.GameProfile(UUID.randomUUID(),"fresh-alchemy-player");
        var p=new ServerPlayer(h.getLevel().getServer(),h.getLevel(),profile,net.minecraft.server.level.ClientInformation.createDefault());
        var connection=new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        h.getLevel().getServer().getPlayerList().placeNewPlayer(connection,p,net.minecraft.server.network.CommonListenerCookie.createInitial(profile,false));
        TestPlayers.track(h,p);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        h.assertTrue(!p.isCreative()&&!p.isSpectator()&&!Assaying.knows(p),"Fixture is an ordinary survival player without research");return p;
    }
    @GameTest(maxTicks=20)public void freshPlayerDissolvesLearnsAndWithdrawsWithoutResearch(GameTestHelper h){
        var p=fresh(h);var m=tablet(p);m.getSlot(0).set(new ItemStack(Items.OAK_LOG));
        h.assertTrue(m.stillValid(p),"Tablet opens immediately");press(m,p,0);
        h.assertTrue(Assaying.balance(p)==32&&AlchemyPatterns.known(p).contains("minecraft:oak_log"),"Dissolution still consumes and teaches the pattern");
        press(m,p,1);h.assertTrue(m.getSlot(1).getItem().is(Items.OAK_LOG)&&Assaying.balance(p)==0,"Withdrawal pays full price without a research gate");
        h.assertTrue(!Assaying.knows(p),"Using equipment does not silently grant unrelated research");h.succeed();
    }
    @GameTest(maxTicks=30)public void builderLearnsAndBuysExactFractionalBatches(GameTestHelper h){
        var p=fresh(h);
        var m=openTablet(p);
        int ring=AlchemyPatternMenu.GHOST_START;
        var slab=item("citadel_ashlar_slab");
        h.assertTrue(!slab.isEmpty()&&TabletOutputs.allowed(slab),"Ashlar slab is available");
        m.search("citadel_ashlar_slab");
        h.assertTrue(!m.getSlot(ring).hasItem(),"A fresh player must first learn the sample");
        slab.setCount(4);
        Assaying.setBalance(p,0);
        m.getSlot(0).set(slab);
        press(m,p,0);
        m.broadcastChanges();
        h.assertTrue(Assaying.balance(p)==17&&m.unitNumerator(ring)==17&&m.unitDenominator(ring)==4,
                "Four ashlar slabs return exactly 17 essence");
        h.assertTrue(m.directCount(ring)==4&&m.directCost(ring)==17,"Quote respects funds");
        m.transfer(p,m.transfer(ring));
        h.assertTrue(Assaying.balance(p)==0&&p.getInventory().countItem(item("citadel_ashlar_slab").getItem())==4,"Paid once");
        p.closeContainer();
        h.succeed();
    }

    @GameTest(maxTicks=30)public void savedBuilderPatternsReappearWithoutGrantingStorageOrRestrictedMaterials(GameTestHelper h){
        var p=player(h);
        String old="jugcraft:millworks_paving";
        p.setAttached(AlchemyPatterns.KNOWN,List.of(old));
        p.setAttached(AlchemyPatterns.FAVORITES,List.of(old));
        Assaying.setBalance(p,142);
        var m=openTablet(p);
        int ring=AlchemyPatternMenu.GHOST_START;
        m.search("millworks_paving");
        m.broadcastChanges();
        h.assertTrue(m.directCount(ring)==64&&m.directCost(ring)==141,"64 paving cost 141 with the bucket returned");
        m.transfer(p,m.transfer(ring));
        h.assertTrue(p.getInventory().countItem(item("millworks_paving").getItem())==64&&Assaying.balance(p)==1,
                "Pre-existing knowledge can pay for a full stack");
        h.assertTrue(AlchemyPatterns.favorites(p).contains(old),"Favorite preserved");
        var coffer=item("citadel_coffer");
        h.assertTrue(TabletOutputs.allowed(coffer),"Plain default");
        coffer.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND))));
        h.assertTrue(!TabletOutputs.allowed(coffer)&&!AlchemyPatterns.learn(p,coffer),"No stored contents");
        h.assertTrue(!TabletOutputs.allowed(item("chiselworks_array/quartz"))&&!TabletOutputs.allowed(new ItemStack(Items.QUARTZ_BLOCK)),
                "No reversible quartz shortcut");
        for(String name:List.of("ecology_snow_brick_wall","ecology_ice_brick_stairs","cavern_gingerbread_bricks",
                "chocolate_shop_white_slab","coquette_rosebud_baubles","furnitureworks_cherry_kitchen_sink","giant_santa_hat"))
            h.assertTrue(TabletOutputs.allowed(item(name)),"Missing "+name);
        p.closeContainer();
        h.succeed();
    }

    @GameTest(maxTicks=20)public void eyeHiddenTransactionSlotsNeverSwallowShiftClickedItems(GameTestHelper h){
        var p=fresh(h);p.getInventory().setItem(9,new ItemStack(Items.IRON_INGOT,12));
        var menu=new AlchemyPatternMenu(1,p.getInventory(),()->true,item("mercurial_eye"));
        h.assertTrue(menu.eye()&&!menu.getSlot(0).isActive()&&!menu.getSlot(1).isActive(),"Eye has no transaction sockets");
        menu.quickMoveStack(p,2);
        h.assertTrue(menu.getSlot(0).getItem().isEmpty()&&p.getInventory().getItem(9).getCount()==12,"Shift-click leaves real items visible in the inventory");
        h.assertTrue(!menu.getSlot(0).mayPlace(new ItemStack(Items.GOLD_INGOT)),"Hidden socket cannot accept direct placement either");h.succeed();
    }
    @GameTest(maxTicks=20)public void freshPlayerCanEquipTradedCharms(GameTestHelper h){
        var p=fresh(h);
        for(var i:List.of(AlchemicalGear.TALISMAN,AlchemicalGear.BAND,ElementalAmulets.EVERTIDE,ElementalAmulets.VOLCANITE,AlchemyArtifacts.ITEMS.get("harvest_goddess_band"))){
            h.assertTrue(((eu.pb4.trinkets.api.callback.TrinketCallback)i).canEquip(new ItemStack(i),null,p),"Traded charm is equippable: "+i);
        }h.succeed();
    }
    @GameTest(maxTicks=20)public void equippedGemHelmetNeedsNoResearchOrHeldItemActivation(GameTestHelper h){
        var p=fresh(h);var helmet=item("gem_helmet");p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,helmet);Assaying.setBalance(p,20);
        h.assertTrue(GemAbilities.activate(p,0)&&helmet.has(AlchemicalGear.ACTIVE),"Explicit control enables the actual equipped item");
        GemAbilities.pulse(p);h.assertTrue(p.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION)&&Assaying.balance(p)==16,"Ability still pays its normal essence cost");
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,ItemStack.EMPTY);RateGate.forget(p.getUUID());
        h.assertTrue(!GemAbilities.activate(p,0),"No owned equipped item means no ability");h.succeed();
    }
    @GameTest(maxTicks=20)public void oldUnresearchedFactoryMigratesOfflineWithoutLosingContents(GameTestHelper h){
        var p=fresh(h);var pos=new BlockPos(2,3,2);h.setBlock(pos,AlchemicalWorkshops.BLOCKS.get("condenser_mk1"));
        var be=h.getBlockEntity(pos,AlchemicalWorkshopBlockEntity.class);be.placedBy(p);be.setEssence(512);be.setItem(1,new ItemStack(Items.OAK_LOG));
        var saved=be.saveWithoutMetadata(h.getLevel().registryAccess());saved.putBoolean("factory_authorized",false);
        be.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess(),saved));
        h.getLevel().getServer().getPlayerList().remove(p);be.pulse(null);
        h.assertTrue(be.getItem(5).is(Items.OAK_LOG)&&be.essence()==480,"Legacy false research flag no longer locks a legitimately owned machine");
        try(var claims=TestClaims.open()){claims.block(be.getBlockPos(),UUID.randomUUID());be.pulse(null);h.assertTrue(be.essence()==480,"Migration preserves claim boundaries");}h.succeed();
    }
    @GameTest(maxTicks=20)public void unresearchedScaleWorksButSpectatorsCannotDissolve(GameTestHelper h){
        var p=fresh(h);var iron=new ItemStack(Items.IRON_INGOT);
        Assaying.use(p,p.level(),iron,ItemStack.EMPTY);Assaying.use(p,p.level(),iron,ItemStack.EMPTY);
        h.assertTrue(iron.isEmpty()&&Assaying.balance(p)==256,"Scale is usable without research");
        p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);h.assertTrue(p.isSpectator(),"Fixture entered spectator mode");var gold=new ItemStack(Items.GOLD_INGOT);
        Assaying.use(p,p.level(),gold,ItemStack.EMPTY);Assaying.use(p,p.level(),gold,ItemStack.EMPTY);
        h.assertTrue(!gold.isEmpty()&&Assaying.balance(p)==256&&!AlchemicalGear.ready(p),"Spectator state still forbids equipment transactions");h.succeed();
    }
    @GameTest(maxTicks=40)public void everyRegisteredDefaultItemHasPositiveValue(GameTestHelper h){
        var salvage=new HashSet<String>();
        try(var in=AlchemyValues.class.getResourceAsStream("/data/jugcraft/alchemy/values.json")){
            var rows=com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(Objects.requireNonNull(in),
                    java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("items");
            rows.entrySet().forEach(entry->{
                var row=entry.getValue().getAsJsonObject();
                if(row.has("formable")&&!row.get("formable").getAsBoolean())salvage.add(entry.getKey());
            });
        }catch(java.io.IOException e){throw new AssertionError(e);}
        h.assertTrue(salvage.size()==605,"Expected all 605 salvage-only JUGANISM prices");
        var p=player(h);
        int checked=0;
        for(var item:BuiltInRegistries.ITEM){
            if(item==Items.AIR)continue;
            var stack=new ItemStack(item);
            var id=BuiltInRegistries.ITEM.getKey(item).toString();
            var m=AlchemicalWorkshopBlockEntity.material(stack);
            boolean restricted=salvage.remove(id);
            h.assertTrue(m!=null&&m.formable()!=restricted&&m.dissolvable()&&Assay.form(m,1)>0,"Default price and policy for "+id);
            if(restricted)h.assertTrue(MatterWorkshops.cost(stack)==0&&!TabletOutputs.allowed(stack)&&!AlchemyPatterns.learn(p,stack)
                    &&!AlchemyPatterns.building(stack),"Salvage cannot become a pattern for "+id);
            checked++;
        }
        h.assertTrue(salvage.isEmpty()&&AlchemyPatterns.known(p).isEmpty(),"Unknown salvage records "+salvage);
        h.assertTrue(checked>3000,"Full registry, not the historical 45-item whitelist");h.succeed();
    }

    @GameTest(maxTicks=40)public void juganismSalvagePaysOnceWithoutTeaching(GameTestHelper h){
        var p=player(h);
        var menu=openTablet(p);
        for(var name:List.of("osmium_nugget","basic_pressurized_tube","module_base","basic_energy_cube",
                "blueprint_builder","heavy_water_bucket","qio_drive_hyper_dense","meka_tool")){
            var sample=item(name);
            var m=AlchemicalWorkshopBlockEntity.material(sample);
            h.assertTrue(m!=null&&!m.formable()&&m.dissolvable(),"Salvage policy for "+name);
            int count=sample.getMaxStackSize();
            long gain=Math.multiplyExact(m.value().numerator(),count)/m.value().denominator();
            h.assertTrue(gain>0&&gain<=Assay.MAX_BALANCE&&Assay.dissolve(m,1)*count<=gain,"Batch rounding for "+name);
            menu.getSlot(0).set(sample.copyWithCount(count));
            Assaying.setBalance(p,Assay.MAX_BALANCE-gain+1);
            var request=menu.transfer(0);
            menu.transfer(p,request);
            h.assertTrue(menu.receiptError()&&menu.getSlot(0).getItem().getCount()==count
                    &&Assaying.balance(p)==Assay.MAX_BALANCE-gain+1,"A short ledger preserves the batch of "+name);
            Assaying.setBalance(p,Assay.MAX_BALANCE-gain);
            menu.transfer(p,request);
            h.assertTrue(!menu.receiptError()&&!menu.getSlot(0).hasItem()&&Assaying.balance(p)==Assay.MAX_BALANCE,
                    "One batch rounds down once for "+name);
            // Leave room for another payment, so a failed replay cannot be explained by the wallet cap.
            Assaying.setBalance(p,Assay.MAX_BALANCE/2);
            menu.transfer(p,request);
            h.assertTrue(menu.receiptError()&&!Assaying.form(p,sample)&&!menu.canMake()&&AlchemyPatterns.known(p).isEmpty()
                    &&Assaying.balance(p)==Assay.MAX_BALANCE/2,"No replay, learning or formation of "+name);
        }
        p.closeContainer();
        h.succeed();
    }

    @GameTest(maxTicks=30)public void salvageBelowOneGrainCannotBurnForNothing(GameTestHelper h){
        var p=player(h);
        var tiny=item("bio_fuel");
        var m=AlchemicalWorkshopBlockEntity.material(tiny);
        h.assertTrue(m!=null&&!m.formable()&&Assay.dissolve(m,1)==0,"A sub-grain salvage material");
        var menu=openTablet(p);
        long before=Assaying.balance(p);
        for(int slot:new int[]{0,2}){
            menu.getSlot(slot).set(tiny.copy());
            menu.transfer(p,menu.transfer(slot));
            h.assertTrue(menu.receiptError()&&!menu.canDissolve()&&menu.getSlot(slot).getItem().getCount()==1
                    &&Assaying.balance(p)==before,"Staged and quick transfers preserve sub-grain salvage");
        }
        p.closeContainer();
        var level=p.level();
        for(int i=0;i<2;i++)Assaying.use(p,level,tiny,ItemStack.EMPTY);
        h.assertTrue(tiny.getCount()==1&&Assaying.balance(p)==before,"Scale protects a sub-grain sample");
        int count=1;
        while(count<tiny.getMaxStackSize()&&Assay.dissolve(m,count)==0)count++;
        long gain=Assay.dissolve(m,count);
        h.assertTrue(gain>0,"An ordinary batch pays");
        var batch=tiny.copyWithCount(count);
        Assaying.setBalance(p,Assay.MAX_BALANCE);
        for(int i=0;i<2;i++)Assaying.use(p,level,batch,ItemStack.EMPTY);
        h.assertTrue(batch.getCount()==count&&Assaying.balance(p)==Assay.MAX_BALANCE,
                "A full ledger cannot shrink the batch to a zero-grain payment");
        Assaying.setBalance(p,Assay.MAX_BALANCE-gain);
        for(int i=0;i<2;i++)Assaying.use(p,level,batch,ItemStack.EMPTY);
        h.assertTrue(batch.isEmpty()&&Assaying.balance(p)==Assay.MAX_BALANCE,"Scale pays the full batch when it fits");
        h.succeed();
    }

    @GameTest(maxTicks=30)public void oldTechnologyFavoriteStaysSavedButCannotBeReproduced(GameTestHelper h){
        var p=player(h);
        String id="jugcraft:basic_energy_cube";
        var cube=item("basic_energy_cube");
        p.setAttached(AlchemyPatterns.KNOWN,List.of(id));
        p.setAttached(AlchemyPatterns.FAVORITES,List.of(id));
        Assaying.setBalance(p,Assay.MAX_BALANCE);
        var menu=openTablet(p);
        menu.search("basic_energy_cube");
        int ring=AlchemyPatternMenu.GHOST_START;
        menu.transfer(p,new AlchemyPatterns.Transfer(menu.containerId,ring,BuiltInRegistries.ITEM.getId(cube.getItem()),1,false));
        press(menu,p,1);
        h.assertTrue(!menu.getSlot(ring).hasItem()&&!menu.getSlot(1).hasItem()&&!menu.canMake()
                &&p.getInventory().countItem(cube.getItem())==0,"A saved pattern cannot restore a retired withdrawal");
        p.closeContainer();
        var legacy=new TransmutationMenu(2,p.getInventory(),()->true);
        legacy.getSlot(1).set(cube.copy());
        press(legacy,p,1);
        h.assertTrue(legacy.stillValid(p)&&!legacy.canForm()&&!legacy.getSlot(2).hasItem(),
                "An authorized legacy menu refuses the old pattern");
        var gem=item("gem_of_eternal_density");
        gem.set(AlchemicalGear.ACTIVE,Unit.INSTANCE);
        gem.set(AlchemyAutomation.FILTER,List.of("minecraft:stone"));
        gem.set(AlchemyPatterns.TARGET,id);
        var chest=new SimpleContainer(gem,new ItemStack(Items.STONE),ItemStack.EMPTY);
        h.assertTrue(!AlchemyAutomation.convert(p,chest,gem,0,3)&&chest.getItem(1).is(Items.STONE)
                &&chest.getItem(2).isEmpty()&&Assaying.balance(p)==Assay.MAX_BALANCE,"An old gem target cannot spend or convert");
        h.assertTrue(AlchemyPatterns.known(p).equals(List.of(id))&&AlchemyPatterns.favorites(p).equals(List.of(id)),
                "Keep saved knowledge and favorite intact");
        h.succeed();
    }

    /** Reconstitute the linked-drive and installed-upgrade components used by saved equipment. */
    @SuppressWarnings("unchecked")
    private static <T> void fitted(ItemStack stack,String id,T value){
        var key=io.github.jimbozoomer.jugcraft.Jugcraft.id(id);
        var type=(DataComponentType<T>)BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(key);
        stack.set(Objects.requireNonNull(type),value);
    }

    @GameTest(maxTicks=30)public void juganismStoredStateSurvivesTabletAndCondenserIntake(GameTestHelper h){
        var p=player(h);
        var cube=item("basic_energy_cube");
        h.assertTrue(Chargeable.charge(cube,500)==500,"A working energy cube");
        var bin=item("basic_bin");
        bin.set(Juganism.binContents,new BinEntity.Contents(ItemVariant.of(Items.DIAMOND),64));
        var tank=item("basic_fluid_tank");
        tank.set(JugcraftFluids.STORED_FLUID,new StoredFluid(FluidVariant.of(Fluids.WATER),1));
        var tool=item("meka_tool");
        fitted(tool,"mekasuit_units",1L);
        h.assertTrue(MekaEquipment.Upgrade.ENERGY.count(tool)==1,"A fitted energy module");
        var drive=item("qio_drive_hyper_dense");
        fitted(drive,"qio_serial",UUID.randomUUID());

        var pos=new BlockPos(2,3,2);
        h.setBlock(pos,AlchemicalWorkshops.BLOCKS.get("condenser_mk2"));
        var machine=h.getBlockEntity(pos,AlchemicalWorkshopBlockEntity.class);
        machine.placedBy(p);
        machine.setItem(AlchemicalWorkshopBlockEntity.SAMPLE,new ItemStack(Items.OAK_LOG));
        int feed=AlchemicalWorkshopBlockEntity.INPUT_FIRST;
        var menu=openTablet(p);
        long before=Assaying.balance(p);
        for(var sample:List.of(cube,bin,tank,tool,drive)){
            h.assertTrue(AlchemicalWorkshopBlockEntity.material(sample)==null&&!machine.canPlaceItem(feed,sample),
                    "Protected technology input "+sample);
            // A plain-stack request can arrive after that slot has acquired a charge, cargo or an upgrade.
            menu.getSlot(2).set(new ItemStack(sample.getItem()));
            var request=menu.transfer(2);
            menu.getSlot(2).set(sample.copy());
            menu.transfer(p,request);
            h.assertTrue(menu.receiptError()&&ItemStack.matches(menu.getSlot(2).getItem(),sample)
                    &&Assaying.balance(p)==before,"A stale request leaves equipment untouched");
            machine.setItem(feed,sample.copy());
            machine.pulse(p);
            h.assertTrue(ItemStack.matches(machine.getItem(feed),sample)&&machine.essence()==0
                    &&machine.getItem(AlchemicalWorkshopBlockEntity.OUTPUT_FIRST).isEmpty(),"Preloaded cargo stays intact");
        }
        p.closeContainer();
        h.succeed();
    }

    @GameTest(maxTicks=30)public void condenserCannotCopyTechnologyOrConsumeFeedWhenFull(GameTestHelper h){
        var p=player(h);
        var pos=new BlockPos(2,3,2);
        h.setBlock(pos,AlchemicalWorkshops.BLOCKS.get("condenser_mk2"));
        var machine=h.getBlockEntity(pos,AlchemicalWorkshopBlockEntity.class);
        machine.placedBy(p);
        int sample=AlchemicalWorkshopBlockEntity.SAMPLE,feed=AlchemicalWorkshopBlockEntity.INPUT_FIRST;
        int out=AlchemicalWorkshopBlockEntity.OUTPUT_FIRST;
        var cube=item("basic_energy_cube");
        h.assertTrue(!machine.canPlaceItem(sample,cube)&&machine.canPlaceItem(feed,cube),"Empty equipment is fuel only");
        machine.setItem(sample,cube);
        machine.setEssence(machine.capacity());
        machine.pulse(p);
        h.assertTrue(machine.status()==AlchemicalWorkshopBlockEntity.INVALID_SAMPLE&&machine.getItem(out).isEmpty()
                &&machine.essence()==machine.capacity(),"Even a preloaded machine target cannot be copied");

        var logs=new ItemStack(Items.OAK_LOG);
        machine.setItem(sample,logs);
        machine.setEssence(0);
        machine.setItem(feed,cube);
        for(int i=out;i<AlchemicalWorkshopBlockEntity.SLOTS;i++)machine.setItem(i,logs.copyWithCount(logs.getMaxStackSize()));
        machine.pulse(p);
        h.assertTrue(machine.status()==AlchemicalWorkshopBlockEntity.OUTPUT_FULL&&machine.getItem(feed).getCount()==1
                &&machine.essence()==0,"Check output space before consuming the machine");
        long value=Assay.dissolve(AlchemicalWorkshopBlockEntity.material(cube),1);
        machine.setItem(out,ItemStack.EMPTY);
        machine.pulse(p);
        h.assertTrue(machine.getItem(feed).isEmpty()&&machine.getItem(out).is(Items.OAK_LOG)
                &&machine.essence()+machine.cost()*machine.getItem(out).getCount()==value,
                "The accepted machine pays exactly once across all output and retained essence");
        h.succeed();
    }
    @GameTest(maxTicks=20)public void familiarValuesAndNoFormationSurcharge(GameTestHelper h){
        var expected=Map.of(Items.DIAMOND,8192L,Items.IRON_INGOT,256L,Items.GOLD_INGOT,2048L,Items.COAL,128L,Items.OAK_LOG,32L,Items.OAK_PLANKS,8L);
        expected.forEach((item,value)->{var m=AlchemicalWorkshopBlockEntity.material(new ItemStack(item));h.assertTrue(Assay.form(m,1)==value&&Assay.dissolve(m,1)==value,"Reference value and no surcharge: "+item);});h.succeed();
    }
    /** Optional full review uses the same explicit input list as the offline pricing audit. */
    private static List<String> buildingSamples(){
        String path=System.getProperty("jugcraft.exerciseBuildingReview");
        if(path==null)return List.of("jugcraft:krampus_bellstone","jugcraft:twigworks_silt_shingles",
            "jugcraft:wilds_clawed_log","minecraft:cinnabar_slab","minecraft:sulfur_bricks");
        var ids=new TreeSet<String>();
        try(var reader=java.nio.file.Files.newBufferedReader(java.nio.file.Path.of(path))){
            for(var entry:com.google.gson.JsonParser.parseReader(reader).getAsJsonArray()){
                var group=entry.getAsJsonObject();
                if(group.get("allow").getAsBoolean())
                    for(var id:group.getAsJsonArray("items"))ids.add(id.getAsString());
            }
        }catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
        if(ids.isEmpty())throw new IllegalArgumentException("Empty building review");
        return List.copyOf(ids);
    }

    @GameTest(maxTicks=60) public void buildersLearnSearchAndPayForEveryReviewedSample(GameTestHelper h){
        var p=player(h);
        var samples=buildingSamples();
        for(String id:samples){
            var key=net.minecraft.resources.Identifier.parse(id);
            var sample=new ItemStack(BuiltInRegistries.ITEM.getValue(key));
            h.assertTrue(TabletOutputs.allowed(sample)&&!AlchemyPatterns.known(p).contains(id),"Needs a first sample of "+id);
            var material=AlchemicalWorkshopBlockEntity.material(sample);
            int count=sample.getMaxStackSize();
            long cost=Assay.form(material,count),credit=Assay.dissolve(material,count);
            h.assertTrue(cost>0&&credit<=cost,"Invalid batch price for "+id);
            var menu=openTablet(p);
            Assaying.setBalance(p,0);
            menu.getSlot(0).set(sample.copyWithCount(count));
            menu.broadcastChanges();
            menu.transfer(p,menu.transfer(0));
            h.assertTrue(menu.getSlot(0).getItem().isEmpty()&&Assaying.balance(p)==credit
                &&AlchemyPatterns.known(p).contains(id),"Full batch must teach and credit "+id);
            Assaying.setBalance(p,cost);
            menu.search(id.substring(Math.max(0,id.length()-48)));
            int slot=AlchemyPatternMenu.GHOST_START;
            int end=slot+AlchemyPatternMenu.PAGE_SIZE;
            while(slot<end&&!menu.getSlot(slot).getItem().is(sample.getItem()))slot++;
            h.assertTrue(slot<end&&menu.directCount(slot)==count&&menu.directCost(slot)==cost,"Missing or wrong quote for "+id);
            menu.transfer(p,menu.transfer(slot));
            h.assertTrue(Assaying.balance(p)==0&&p.getInventory().countItem(sample.getItem())==count,
                "Exact paid inventory delivery for "+id);
            p.closeContainer();
            for(int i=0;i<p.getInventory().getContainerSize();i++)
                if(p.getInventory().getItem(i).is(sample.getItem()))p.getInventory().setItem(i,ItemStack.EMPTY);
        }
        System.out.println("Checked paid building batches for "+samples.size()+" learned patterns");
        h.succeed();
    }

    @GameTest(maxTicks=40) public void paidFurniturePatternsSurvivePlayerDataRoundTrip(GameTestHelper h){
        var p=player(h);
        String id="jugcraft:cider_cupboard";
        var sample=item("cider_cupboard");
        h.assertTrue(TabletOutputs.allowed(sample)&&!AlchemyPatterns.known(p).contains(id),"A new builder needs a cupboard sample");
        var material=AlchemicalWorkshopBlockEntity.material(sample);
        long cost=Assay.form(material,1),gain=Assay.dissolve(material,1);
        h.assertTrue(cost>0&&gain<=cost,"No profitable cupboard cycle");
        var menu=openTablet(p);
        long before=Assaying.balance(p);
        menu.getSlot(0).set(sample.copy());menu.broadcastChanges();menu.transfer(p,menu.transfer(0));
        h.assertTrue(!menu.getSlot(0).hasItem()&&Assaying.balance(p)==before+gain&&AlchemyPatterns.known(p).contains(id),
            "Dissolving learns and credits the sample once");
        AlchemyPatterns.favorite(p,id);
        p.closeContainer();
        var playerId=p.getUUID();
        TestPlayers.leave(p);
        p=TestPlayers.again(h,playerId);
        h.assertTrue(!p.isCreative()&&!p.isSpectator(),"Still a survival player after logging back in");
        h.assertTrue(AlchemyPatterns.known(p).contains(id)&&AlchemyPatterns.favorites(p).contains(id)
            &&Assaying.balance(p)==before+gain,"Player data restores knowledge, favorite and wallet");
        menu=openTablet(p);
        menu.search("cupboard");
        int ring=AlchemyPatternMenu.GHOST_START;
        h.assertTrue(menu.getSlot(ring).getItem().is(sample.getItem()),"Saved cupboard is searchable");
        RateGate.forget(p.getUUID());
        menu.clicked(ring,0,ContainerInput.PICKUP,p);
        Assaying.setBalance(p,cost-1);menu.broadcastChanges();press(menu,p,1);
        h.assertTrue(menu.getSlot(1).getItem().isEmpty()&&Assaying.balance(p)==cost-1,"No free withdrawal");
        Assaying.setBalance(p,cost);menu.broadcastChanges();press(menu,p,1);
        h.assertTrue(ItemStack.isSameItemSameComponents(menu.getSlot(1).getItem(),sample)&&Assaying.balance(p)==0,
            "An exact payment restores the plain cupboard");
        p.closeContainer();h.succeed();
    }
    @GameTest(maxTicks=40) public void buildingAutomationPaysAndRejectsRestrictedOrFilledSamples(GameTestHelper h){
        var p=player(h);
        var sample=item("cider_cupboard");
        int price=Math.toIntExact(Assay.form(AlchemicalWorkshopBlockEntity.material(sample),1));
        var pos=new BlockPos(2,3,2);
        h.setBlock(pos,AlchemicalWorkshops.BLOCKS.get("condenser_mk1"));
        var machine=h.getBlockEntity(pos,AlchemicalWorkshopBlockEntity.class);
        machine.placedBy(p);
        int target=AlchemicalWorkshopBlockEntity.SAMPLE,output=AlchemicalWorkshopBlockEntity.OUTPUT_FIRST;
        var filled=sample.copy();
        filled.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND))));
        h.assertTrue(machine.canPlaceItem(target,sample)&&!machine.canPlaceItem(target,filled)
                &&!machine.canPlaceItem(target,item("chiselworks_array/quartz")),"Only the plain cupboard is a valid sample");
        machine.setItem(target,sample.copy());
        machine.setEssence(price-1);
        machine.pulse(p);
        h.assertTrue(machine.getItem(output).isEmpty()&&machine.essence()==price-1,"Short payment stays in the condenser");
        machine.setEssence(price);
        machine.pulse(p);
        h.assertTrue(ItemStack.isSameItemSameComponents(machine.getItem(output),sample)
                &&machine.getItem(output).getCount()==1&&machine.essence()==0,"Condenser charges exactly once");

        var gem=item("gem_of_eternal_density");
        gem.set(AlchemicalGear.ACTIVE,Unit.INSTANCE);
        gem.set(AlchemyAutomation.FILTER,List.of("minecraft:stone"));
        var chest=new SimpleContainer(2);
        chest.setItem(0,gem);
        Assaying.setBalance(p,price);
        gem.set(AlchemyPatterns.TARGET,"jugcraft:chiselworks_array/quartz");
        h.assertTrue(!AlchemyAutomation.convert(p,chest,gem,0,2)&&Assaying.balance(p)==price
                &&chest.getItem(1).isEmpty(),"A restricted conversion keeps the wallet intact");
        gem.set(AlchemyPatterns.TARGET,"jugcraft:cider_cupboard");
        h.assertTrue(AlchemyAutomation.convert(p,chest,gem,0,2)&&Assaying.balance(p)==0
                &&ItemStack.isSameItemSameComponents(chest.getItem(1),sample),"Gem buys a plain cupboard at the same price");
        h.succeed();
    }
    private static AlchemyPatternMenu openTablet(ServerPlayer p){
        p.openMenu(new SimpleMenuProvider((id,inv,who)->new AlchemyPatternMenu(id,inv),
                net.minecraft.network.chat.Component.literal("Tablet transfer test")));
        return (AlchemyPatternMenu)p.containerMenu;
    }
    @GameTest(maxTicks=30)public void delayedTabletActionsStayWithTheirOwnerAndSession(GameTestHelper h){
        var first=player(h);
        var second=player(h);
        var a=openTablet(first);
        var b=openTablet(second);
        a.getSlot(2).set(new ItemStack(Items.TORCH,4));
        b.getSlot(2).set(new ItemStack(Items.TORCH,4));
        var delayed=a.transfer(2);
        var other=b.transfer(2);
        long before=Assaying.balance(first);
        long otherBefore=Assaying.balance(second);
        a.transfer(second,delayed);
        h.assertTrue(a.getSlot(2).getItem().getCount()==4,"A different player cannot submit this menu's click");
        first.closeContainer();
        var reopened=openTablet(first);
        h.runAfterDelay(5,()->{
            reopened.transfer(first,delayed);
            b.transfer(second,other);
            h.assertTrue(reopened.getSlot(2).getItem().getCount()==4&&Assaying.balance(first)==before,
                    "A late click cannot spend the identical stack in a reopened tablet");
            h.assertTrue(!b.getSlot(2).hasItem()&&Assaying.balance(second)==otherBefore+36,
                    "Another player's live click still pays that player exactly once");
            first.closeContainer();
            second.closeContainer();
            h.succeed();
        });
    }
    @GameTest(maxTicks=20)public void stagedDissolveUsesOneClickAndRejectsChangedInput(GameTestHelper h){
        var p=player(h);var m=openTablet(p);
        m.getSlot(0).set(new ItemStack(Items.DIAMOND,2));m.broadcastChanges();
        var old=m.transfer(0);
        h.assertTrue(m.gain()==16384&&AlchemyPatterns.known(p).isEmpty(),"Preview gives the payout without learning");
        m.getSlot(0).getItem().shrink(1);m.transfer(p,old);
        h.assertTrue(m.receiptError()&&AlchemyPatterns.known(p).isEmpty()&&m.getSlot(0).getItem().getCount()==1,"Stale count rejected");
        var click=m.transfer(0);m.transfer(p,click);
        h.assertTrue(!m.receiptError()&&AlchemyPatterns.known(p).contains("minecraft:diamond")&&!m.getSlot(0).hasItem()&&Assaying.balance(p)==18192,"One click consumes and learns");
        m.transfer(p,click);
        h.assertTrue(m.receiptError()&&Assaying.balance(p)==18192,"No duplicate credit");
        p.closeContainer();h.succeed();
    }
    @GameTest(maxTicks=20)public void quickDissolveHandlesBurstAndPreservesStagedInput(GameTestHelper h){
        var p=player(h);var m=openTablet(p);
        m.getSlot(0).set(new ItemStack(Items.DIAMOND,2));
        for(int i=2;i<12;i++)m.getSlot(i).set(new ItemStack(i%2==0?Items.OAK_LOG:Items.OAK_PLANKS,4));
        var burst=java.util.stream.IntStream.range(2,12).mapToObj(i->m.transfer(i)).toList();
        for(var request:burst)m.transfer(p,request);
        h.assertTrue(m.receiptSerial()==10&&!m.receiptError()&&Assaying.balance(p)==10800,"Ten rapid stacks paid once each");
        h.assertTrue(AlchemyPatterns.known(p).containsAll(List.of("minecraft:oak_log","minecraft:oak_planks"))
                &&m.getSlot(0).getItem().getCount()==2&&m.gain()==16384,"Learned both patterns and preserved staged diamonds");
        for(int i=2;i<12;i++)h.assertTrue(!m.getSlot(i).hasItem(),"Each clicked stack left inventory");
        m.getSlot(2).set(new ItemStack(Items.STONE_SLAB));m.transfer(p,m.transfer(2));
        h.assertTrue(m.receiptError()&&m.getSlot(2).hasItem(),"Quick mode protects a zero-payout single slab");
        var bag=item("white_alchemical_bag");bag.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND))));
        m.getSlot(3).set(bag);m.transfer(p,m.transfer(3));
        h.assertTrue(m.receiptError()&&m.getSlot(3).getItem()==bag&&Assaying.balance(p)==10800,"Filled bag unchanged");
        Assaying.setBalance(p,Assay.MAX_BALANCE-1);m.getSlot(4).set(new ItemStack(Items.OAK_LOG));m.transfer(p,m.transfer(4));
        h.assertTrue(m.receiptError()&&m.getSlot(4).hasItem()&&Assaying.balance(p)==Assay.MAX_BALANCE-1,"Wallet overflow preserves input");
        p.closeContainer();h.succeed();
    }
    @GameTest(maxTicks=20)public void ringMergesThenFillsInventoryAndIgnoresStaleResults(GameTestHelper h){
        var p=player(h);AlchemyPatterns.learn(p,new ItemStack(Items.OAK_LOG));AlchemyPatterns.learn(p,new ItemStack(Items.SPRUCE_LOG));
        var m=openTablet(p);int ring=AlchemyPatternMenu.GHOST_START;
        m.search("oak_log");var old=m.transfer(ring);var pick=m.select(ring);m.search("spruce_log");
        m.transfer(p,pick);
        h.assertTrue(m.receiptError()&&m.selection().isEmpty(),"Stale selection must not choose the replacement");
        m.transfer(p,m.select(ring));
        h.assertTrue(m.selection().is(Items.SPRUCE_LOG),"Current entry can still be selected");
        m.transfer(p,old);
        h.assertTrue(m.receiptError()&&Assaying.balance(p)==10000&&p.getInventory().countItem(Items.SPRUCE_LOG)==0,"A stale result cannot buy the replacement");
        m.search("oak_log");m.getSlot(8).set(new ItemStack(Items.OAK_LOG,60));m.setCarried(new ItemStack(Items.DIAMOND));
        m.getSlot(1).set(new ItemStack(Items.GLASS));m.broadcastChanges();
        h.assertTrue(m.directCount(ring)==64&&m.directCost(ring)==2048,"Full direct stack ignores the ordinary output tray");
        var click=m.transfer(ring);m.transfer(p,click);
        h.assertTrue(m.getSlot(8).getItem().getCount()==64&&p.getInventory().countItem(Items.OAK_LOG)==124&&Assaying.balance(p)==7952,"Merge before opening another stack");
        h.assertTrue(m.getCarried().is(Items.DIAMOND)&&m.getSlot(1).getItem().is(Items.GLASS),"Cursor and output stay untouched");
        p.closeContainer();m.transfer(p,click);
        h.assertTrue(Assaying.balance(p)==7952,"Closed menu ignores delayed packets");h.succeed();
    }
    @GameTest(maxTicks=20)public void ringQuotesRespectFractionsStarsAndRemainingSpace(GameTestHelper h){
        var p=player(h);AlchemyPatterns.learn(p,new ItemStack(Items.STONE_SLAB));Assaying.setBalance(p,1);
        var star=item("klein_star_6");KleinStars.setStored(star,2);p.getInventory().setItem(0,star);
        var m=openTablet(p);int ring=AlchemyPatternMenu.GHOST_START;
        h.assertTrue(m.unitNumerator(ring)*2==m.unitDenominator(ring)&&m.directCount(ring)==6&&m.directCost(ring)==3,"Round once across the affordable batch");
        m.transfer(p,m.transfer(ring));
        h.assertTrue(p.getInventory().countItem(Items.STONE_SLAB)==6&&Assaying.balance(p)==0&&KleinStars.stored(star)==0,"Direct transfer paid from both sources");
        m.transfer(p,m.transfer(ring));h.assertTrue(m.receiptError()&&p.getInventory().countItem(Items.STONE_SLAB)==6,"No free fractional item");
        for(int i=2;i<ring;i++)m.getSlot(i).set(new ItemStack(Items.GLASS,64));
        m.getSlot(9).set(new ItemStack(Items.STONE_SLAB,61));Assaying.setBalance(p,100);m.broadcastChanges();
        h.assertTrue(m.directRoom(ring)==3&&m.directCount(ring)==3&&m.directCost(ring)==2,"Three spaces cost two essence");
        m.transfer(p,m.transfer(ring));m.transfer(p,m.transfer(ring));
        h.assertTrue(m.receiptError()&&m.directRoom(ring)==0&&Assaying.balance(p)==98&&p.getInventory().countItem(Items.STONE_SLAB)==64,"Full inventory rejects next click without debiting");
        p.closeContainer();h.succeed();
    }
    @GameTest(maxTicks=20)public void ringHonorsItemStackLimitsAndEyeOnlySelects(GameTestHelper h){
        var p=player(h);int ring=AlchemyPatternMenu.GHOST_START;
        for(var item:List.of(Items.OAK_BOAT,Items.OAK_SIGN,Items.OAK_LOG))AlchemyPatterns.learn(p,new ItemStack(item));
        var m=openTablet(p);
        for(var item:List.of(Items.OAK_BOAT,Items.OAK_SIGN)){
            var stack=new ItemStack(item);m.search(BuiltInRegistries.ITEM.getKey(item).toString());
            int limit=stack.getMaxStackSize();long before=Assaying.balance(p);
            h.assertTrue(m.directCount(ring)==limit,"Preview respects the item's own stack limit");
            m.transfer(p,m.transfer(ring));
            h.assertTrue(p.getInventory().countItem(item)==limit
                    &&before-Assaying.balance(p)==Assay.form(AlchemicalWorkshopBlockEntity.material(stack),limit),"Pay for one legal stack");
        }
        p.closeContainer();
        var eye=item("mercurial_eye");
        p.openMenu(new SimpleMenuProvider((id,inv,who)->new AlchemyPatternMenu(id,inv,()->true,eye),
                net.minecraft.network.chat.Component.literal("Eye transfer test")));
        var e=(AlchemyPatternMenu)p.containerMenu;
        e.search("minecraft:oak_log");long before=Assaying.balance(p);
        e.transfer(p,e.select(ring));e.transfer(p,e.transfer(ring));
        e.getSlot(2).set(new ItemStack(Items.DIAMOND));e.transfer(p,e.transfer(2));
        h.assertTrue(e.selection().is(Items.OAK_LOG)&&p.getInventory().countItem(Items.OAK_LOG)==0
                &&e.getSlot(2).hasItem()&&Assaying.balance(p)==before,"Eye can select but cannot buy or dissolve");
        p.closeContainer();h.succeed();
    }
    @GameTest(maxTicks=20)public void learnedBulkWithdrawalPaysWalletThenStars(GameTestHelper h){
        var p=player(h);var m=tablet(p);m.getSlot(0).set(new ItemStack(Items.OAK_PLANKS));press(m,p,0);
        Assaying.setBalance(p,4);var star=item("klein_star_6");KleinStars.setStored(star,155);p.getInventory().setItem(4,star);
        press(m,p,7);press(m,p,1);h.assertTrue(m.getSlot(1).getItem().getCount()==16&&Assaying.balance(p)==0&&KleinStars.stored(star)==31,"16 planks cost exactly 128 across wallet and star");
        m.getSlot(1).set(ItemStack.EMPTY);press(m,p,9);press(m,p,1);h.assertTrue(m.getSlot(1).getItem().getCount()==3&&KleinStars.stored(star)==7,"Max creates only affordable items");h.succeed();
    }
    @GameTest(maxTicks=20)public void learnedBulkFitsOutputWithoutSpillingOrOvercharging(GameTestHelper h){
        var p=player(h);var m=tablet(p);m.getSlot(0).set(new ItemStack(Items.OAK_PLANKS));press(m,p,0);m.getSlot(1).set(new ItemStack(Items.OAK_PLANKS,63));
        long before=AlchemyPower.available(p);press(m,p,8);press(m,p,1);h.assertTrue(m.getSlot(1).getItem().getCount()==64&&AlchemyPower.available(p)==before-8,"Only the one output space is purchased");
        press(m,p,1);h.assertTrue(AlchemyPower.available(p)==before-8,"Full output cannot debit again");h.succeed();
    }
    @GameTest(maxTicks=20)public void storedContentsAndChargeCannotBeDestroyedByDissolving(GameTestHelper h){
        var p=player(h);var m=tablet(p);var bag=item("white_alchemical_bag");bag.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND,64))));
        m.getSlot(0).set(bag);press(m,p,0);h.assertTrue(m.inputStatus()==2&&m.getSlot(0).getItem()==bag&&AlchemyPatterns.known(p).isEmpty(),"Filled bag retained with explicit reason");
        var star=item("klein_star_1");KleinStars.setStored(star,100);m.getSlot(0).set(star);press(m,p,0);h.assertTrue(!m.canDissolve()&&KleinStars.stored(star)==100,"Charged star never silently loses stored essence");h.succeed();
    }
    @GameTest(maxTicks=20)public void buildingDensityDefaultWorksAndRespectsReserve(GameTestHelper h){
        var p=player(h);Assaying.setBalance(p,1048);var gem=item("gem_of_eternal_density");gem.set(AlchemicalGear.ACTIVE,Unit.INSTANCE);gem.set(AlchemyAutomation.FILTER,List.of("minecraft:stone"));gem.set(AlchemyAutomation.RESERVE,1024);gem.set(AlchemyAutomation.BUDGET,4);
        var c=new SimpleContainer(4);c.setItem(0,gem);c.setItem(1,new ItemStack(Items.STONE,16));
        AlchemyAutomation.convert(p,c,gem,0,4);h.assertTrue(c.getItem(1).getCount()==12&&c.getItem(2).isEmpty(),"Only four inputs; reserve blocks early output");
        AlchemyAutomation.convert(p,c,gem,0,4);h.assertTrue(c.getItem(2).is(Items.OAK_LOG)&&Assaying.balance(p)==1024,"Default log output costs32 and preserves reserve");h.succeed();
    }
    @GameTest(maxTicks=20)public void densityCanSpendSavedEssenceWithoutNewInput(GameTestHelper h){
        var p=player(h);Assaying.setBalance(p,32);var gem=item("gem_of_eternal_density");gem.set(AlchemicalGear.ACTIVE,Unit.INSTANCE);gem.set(AlchemyAutomation.FILTER,List.of("minecraft:stone"));var c=new SimpleContainer(3);c.setItem(0,gem);
        h.assertTrue(AlchemyAutomation.convert(p,c,gem,0,3)&&c.getItem(1).is(Items.OAK_LOG)&&Assaying.balance(p)==0,"Saved essence is usable on subsequent pulses");h.succeed();
    }
    @GameTest(maxTicks=20)public void densityLegacyValuablesPauseAndPickerOnlyOffersSupplies(GameTestHelper h){
        var p=player(h);Assaying.setBalance(p,20000);var gem=item("gem_of_eternal_density");gem.set(AlchemicalGear.ACTIVE,Unit.INSTANCE);gem.set(AlchemyAutomation.FILTER,List.of("minecraft:stone"));
        var c=new SimpleContainer(4);c.setItem(0,gem);c.setItem(1,new ItemStack(Items.STONE,16));
        for(String target:List.of("minecraft:diamond","minecraft:gold_ingot","minecraft:iron_ingot","minecraft:diamond_block")){
            gem.set(AlchemyPatterns.TARGET,target);
            h.assertTrue(!AlchemyAutomation.convert(p,c,gem,0,4)&&Assaying.balance(p)==20000&&c.getItem(1).getCount()==16&&c.getItem(2).isEmpty(),"Valuable target does not consume feed or wallet: "+target);
            h.assertTrue(gem.get(AlchemyPatterns.TARGET).equals(target)&&gem.get(AlchemyAutomation.STATUS)==4,"Old target retained with blocked status");
        }
        p.getInventory().setItem(0,gem);var menu=new AlchemyAutomationMenu(1,p.getInventory(),gem,0);
        h.assertTrue(menu.target()==-1&&menu.outputPrice()==0&&menu.status()==4,"Menu honestly shows legacy target unavailable");
        for(int i=0;i<AlchemyAutomationMenu.TARGETS.size();i++){
            RateGate.forget(p.getUUID());menu.clickMenuButton(p,1);
            var selected=new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(gem.get(AlchemyPatterns.TARGET))));
            h.assertTrue(TabletOutputs.allowed(selected)&&menu.outputPrice()>0,"Picker only selects approved supplies");
        }
        gem.set(AlchemyPatterns.TARGET,"minecraft:oak_log");
        h.assertTrue(AlchemyAutomation.convert(p,c,gem,0,4)&&c.countItem(Items.OAK_LOG)==1&&Assaying.balance(p)==19984,"Owner can resume and reuse the emptied feed slot at the exact price");h.succeed();
    }
    @GameTest(maxTicks=20)public void storageConsolidationPreservesIdentityAndContents(GameTestHelper h){
        var p=player(h);var pos=new BlockPos(2,3,2);h.setBlock(pos,AlchemyStorage.BLOCKS.get("alchemical_chest"));var be=h.getBlockEntity(pos,AlchemyStorageBlockEntity.class);be.placedBy(p);
        be.setItem(0,new ItemStack(Items.COAL,30));be.setItem(7,new ItemStack(Items.COAL,40));var named=new ItemStack(Items.COAL,5);named.set(DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Keep"));be.setItem(8,named);
        var m=new AlchemyStorageMenu(1,p.getInventory(),be);press(m,p,1);h.assertTrue(be.getItem(0).getCount()==64&&be.getItem(1).getCount()==6&&be.getItem(2).has(DataComponents.CUSTOM_NAME)&&be.getItem(2).getCount()==5,"Consolidates exact identities only");m.removed(p);h.succeed();
    }
    @GameTest(maxTicks=20)public void offlineFactoryUsesOwnBufferAndStillHonorsClaims(GameTestHelper h){
        var p=player(h);var pos=new BlockPos(2,3,2);h.setBlock(pos,AlchemicalWorkshops.BLOCKS.get("condenser_mk1"));var be=h.getBlockEntity(pos,AlchemicalWorkshopBlockEntity.class);be.placedBy(p);be.setItem(1,new ItemStack(Items.OAK_LOG));be.setEssence(1024);
        h.getLevel().getServer().getPlayerList().remove(p);be.pulse(null);
        h.assertTrue(be.getItem(5).is(Items.OAK_LOG)&&be.essence()==992,"Offline loaded condenser spends only its saved buffer");
        try(var claims=TestClaims.open()){claims.block(be.getBlockPos(),UUID.randomUUID());be.pulse(null);h.assertTrue(be.essence()==992&&be.getItem(5).getCount()==1,"Offline actor cannot bypass current claims");}h.succeed();
    }
    @GameTest(maxTicks=20)public void offlineAuthorizationSurvivesSaveAndReload(GameTestHelper h){
        var p=player(h);var pos=new BlockPos(2,3,2);h.setBlock(pos,AlchemyMachines.BLOCKS.get("red_matter_furnace"));var be=h.getBlockEntity(pos,AlchemyMachinesBlockEntity.class);be.placedBy(p);be.setEssence(64);be.setItem(1,new ItemStack(Items.RAW_IRON));
        var saved=be.saveWithoutMetadata(h.getLevel().registryAccess());be.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess(),saved));
        h.getLevel().getServer().getPlayerList().remove(p);be.pulse(null);h.assertTrue(be.getItem(4).is(Items.IRON_INGOT)&&be.essence()==48,"Persisted authorized furnace works offline without touching a wallet");h.succeed();
    }
    @GameTest(maxTicks=20)public void eyeAreaIsBoundedAndMenuOwned(GameTestHelper h){
        var p=player(h);var eye=item("mercurial_eye");p.setItemInHand(InteractionHand.MAIN_HAND,eye);var m=new AlchemyPatternMenu(1,p.getInventory(),()->p.getMainHandItem()==eye,eye);
        press(m,p,10);h.assertTrue(m.area()==5,"3 to 5 area");press(m,p,10);h.assertTrue(m.area()==1,"5 wraps to 1");
        var other=player(h);press(m,other,10);h.assertTrue(m.area()==1,"Foreign player cannot change eye settings");h.succeed();
    }
    @GameTest(maxTicks=20)public void fractionalItemCanBeLearnedWithoutInventingEssence(GameTestHelper h){
        var p=player(h);var m=tablet(p);var slab=new ItemStack(Items.STONE_SLAB);var material=AlchemicalWorkshopBlockEntity.material(slab);
        h.assertTrue(Assay.dissolve(material,1)==0&&Assay.form(material,1)==1,"Half-essence slab retains rational value");
        m.getSlot(0).set(slab);long before=Assaying.balance(p);press(m,p,0);
        h.assertTrue(!m.getSlot(0).hasItem()&&AlchemyPatterns.known(p).contains("minecraft:stone_slab")&&Assaying.balance(p)==before,"Actual low-value input can teach without creating a free essence unit");
        press(m,p,7);press(m,p,1);h.assertTrue(m.getSlot(1).getItem().getCount()==16&&Assaying.balance(p)==before-8,"Bulk transaction rounds once, without surcharge");h.succeed();
    }
    @GameTest(maxTicks=20)public void upgradedGearKeepsItsValueButCannotBeCondensedAfterReload(GameTestHelper h){
        var p=player(h);var pos=new BlockPos(2,3,2);h.setBlock(pos,AlchemicalWorkshops.BLOCKS.get("condenser_mk2"));
        var be=h.getBlockEntity(pos,AlchemicalWorkshopBlockEntity.class);be.placedBy(p);var target=item("gem_chestplate");
        long price=Assay.form(AlchemicalWorkshopBlockEntity.material(target),1);
        h.assertTrue(price>262144&&price<be.capacity(),"Smithing-based Gem gear is valuable and fits the expanded Mk II buffer");
        be.setItem(1,target);be.setEssence((int)price);
        var saved=be.saveWithoutMetadata(h.getLevel().registryAccess());be.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,h.getLevel().registryAccess(),saved));
        be.pulse(p);h.assertTrue(be.getItem(5).isEmpty()&&be.essence()==price&&be.getItem(1).is(target.getItem())&&be.status()==AlchemicalWorkshopBlockEntity.INVALID_SAMPLE,"Reload retains valuable gear sample and its whole buffer without manufacturing equipment");h.succeed();
    }
    @GameTest(maxTicks=20)public void valuableKnowledgeSurvivesButAllTabletRoutesRefuseWithdrawal(GameTestHelper h){
        var p=player(h);Assaying.setBalance(p,1000000);
        for(var item:List.of(Items.DIAMOND,Items.DIAMOND_BLOCK,Items.DIAMOND_ORE,Items.IRON_INGOT,Items.GOLD_BLOCK,Items.NETHERITE_INGOT,Items.DIAMOND_SWORD,Items.ENCHANTED_GOLDEN_APPLE)){
            var stack=new ItemStack(item);AlchemyPatterns.learn(p,stack);AlchemyPatterns.favorite(p,BuiltInRegistries.ITEM.getKey(item).toString());
            var menu=tablet(p);menu.getSlot(0).set(stack);press(menu,p,0);press(menu,p,0);
            long saved=Assaying.balance(p);press(menu,p,1);
            h.assertTrue(!menu.canMake()&&menu.getSlot(1).getItem().isEmpty()&&Assaying.balance(p)==saved,"Learned valuable cannot be withdrawn: "+item);
            for(int n=0;n<AlchemyPatternMenu.PAGE_SIZE;n++)h.assertTrue(menu.getSlot(AlchemyPatternMenu.GHOST_START+n).getItem().isEmpty(),"Valuables hidden from learned menu");
            h.assertTrue(AlchemyPatterns.known(p).contains(BuiltInRegistries.ITEM.getKey(item).toString()),"Saved knowledge retained");
            var legacy=new TransmutationMenu(2,p.getInventory());legacy.getSlot(1).set(new ItemStack(item));press(legacy,p,1);
            h.assertTrue(!legacy.canForm()&&legacy.getSlot(2).getItem().isEmpty()&&!Assaying.form(p,new ItemStack(item))&&Assaying.balance(p)==saved,"Legacy menu and scale cannot bypass policy");
        }
        h.assertTrue(!AlchemyPatterns.building(new ItemStack(Items.DIAMOND_BLOCK)),"Building eye cannot select valuable storage blocks");h.succeed();
    }
    @GameTest(maxTicks=20)public void decorativeExpansionUsesPaidLearnedTransactions(GameTestHelper h){
        for(String id:List.of("aspen_planks","chiselworks_braid/oak_planks","stoneworks_andesite_bricks")){
            var p=fresh(h);var stack=item(id);var menu=tablet(p);
            h.assertTrue(!stack.isEmpty()&&stack.getItem() instanceof BlockItem&&TabletOutputs.allowed(stack),"Registered building output: "+id);
            menu.getSlot(0).set(stack.copy());press(menu,p,0);press(menu,p,0);
            long saved=Assaying.balance(p);long price=Assay.form(AlchemicalWorkshopBlockEntity.material(stack),1);
            press(menu,p,1);
            h.assertTrue(menu.getSlot(1).getItem().is(stack.getItem())&&Assaying.balance(p)==saved-price,"Learned decor spends its full existing value: "+id);
        }
        for(String id:List.of("steel_crate","condenser_mk1","klein_star_1"))
            h.assertFalse(TabletOutputs.allowed(item(id)),"Equipment and storage remain blocked: "+id);
        h.succeed();
    }
    @GameTest(maxTicks=20)public void convenienceCatalogueAllowsTorchesAndBuildingButNotUnknownContent(GameTestHelper h){
        var p=player(h);
        for(var item:List.of(Items.TORCH,Items.COBBLESTONE,Items.OAK_PLANKS,Items.GLASS,Items.STONE_BRICKS,Items.LADDER)){
            var menu=tablet(p);menu.getSlot(0).set(new ItemStack(item));press(menu,p,0);press(menu,p,0);
            long saved=Assaying.balance(p);long price=Assay.form(AlchemicalWorkshopBlockEntity.material(new ItemStack(item)),1);
            press(menu,p,1);h.assertTrue(menu.getSlot(1).getItem().is(item)&&Assaying.balance(p)==saved-price,"Permitted withdrawal costs its normal value: "+item);
        }
        h.assertFalse(TabletOutputs.allowed(item("klein_star_1")),"Modded equipment defaults to denied");h.succeed();
    }
    /** Decorative blocks, saplings, boats, containers, household appliances, work tables and game tables (docs/features/tablet-decorations.md) are made at their price; quartz and copper that turn back into materials or machines are not. */
    @GameTest(maxTicks=20)public void tabletMakesDecorationsButNotReversibleQuartzOrCopper(GameTestHelper h){
        var p=player(h);
        for(var stack:List.of(new ItemStack(Items.STONE_BRICK_WALL),new ItemStack(Items.QUARTZ_PILLAR),vanilla("oxidized_cut_copper"),new ItemStack(Items.OAK_SHELF),
                new ItemStack(Items.SEA_LANTERN),vanilla("white_concrete"),item("maple_planks"),item("household_oak_chair"),
                vanilla("oak_sapling"),vanilla("oak_boat"),vanilla("chest"),item("landscape_maple_boat"),item("household_oak_drawer"),item("household_light_fridge"),vanilla("smithing_table"),item("lampwright_bench"),item("blackjack_table"),item("jimta_charging_table"),item("black_iron_column"))){
            h.assertTrue(TabletOutputs.allowed(stack),"A decorative block is a tablet output: "+stack);
            var material=AlchemicalWorkshopBlockEntity.material(stack);
            h.assertTrue(material!=null&&!AlchemyValues.source(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()).startsWith("fallback"),
                    "and has a real price: "+stack);
            var menu=tablet(p);menu.getSlot(0).set(stack.copy());press(menu,p,0);press(menu,p,0);
            long saved=Assaying.balance(p);long price=Assay.form(material,1);
            press(menu,p,1);h.assertTrue(menu.getSlot(1).getItem().is(stack.getItem())&&Assaying.balance(p)==saved-price,"Made at its price: "+stack);
            menu.getSlot(1).set(ItemStack.EMPTY);
        }
        for(String id:List.of("quartz_block","quartz_slab","copper_block","copper_bulb","exposed_copper","waxed_copper_block")){
            ItemStack stack=vanilla(id);
            h.assertTrue(!stack.isEmpty()&&!TabletOutputs.allowed(stack),"Quartz and copper that turn back into materials or go into machines stay out: "+id);
        }
        h.succeed();
    }

}
