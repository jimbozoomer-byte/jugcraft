package io.github.jimbozoomer.jugcraft.test;

import io.github.jimbozoomer.jugcraft.town.TownState;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelResource;

/** Imports the requested November harbour records only into a newly created, closed test world. */
final class HarbourWalkthroughWorlds {
    private HarbourWalkthroughWorlds() {}
    static TestSingleplayerContext reviewWorld(ClientGameTestContext context,String reference) {
        if(reference==null)return blankWorld(context);
        return harbourSave(context,Path.of(reference),false).open();
    }

    private static TestSingleplayerContext blankWorld(ClientGameTestContext context) {
        return context.worldBuilder().adjustSettings(c->{
            c.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
            c.setWorldType(new WorldCreationUiState.WorldTypeEntry(c.getSettings().worldgenLoadContext()
                .lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)));
        }).create();
    }

    static TestWorldSave furnishedSave(ClientGameTestContext c, Path source) {
        var dimension=Path.of("dimensions/minecraft/overworld");
        var save=harbourSave(c,source.resolve(dimension).resolve("region"),false);
        var target=save.getSaveDirectory();
        try {
            for(String region:List.of("r.2.0.mca","r.2.1.mca")) {
                var entities=dimension.resolve("entities").resolve(region);
                if(Files.isRegularFile(source.resolve(entities))) {
                    Files.createDirectories(target.resolve(entities).getParent());
                    Files.copy(source.resolve(entities),target.resolve(entities));
                }
            }
            var data=dimension.resolve("data/jugcraft");
            for(String name:List.of("town.dat","land.dat","server_utilities.dat","jugs.dat")) {
                Files.createDirectories(target.resolve(data));
                Files.copy(source.resolve(data).resolve(name),target.resolve(data).resolve(name),StandardCopyOption.REPLACE_EXISTING);
            }
            var install=Path.of("data/jugcraft-western-district/status.json");
            Files.createDirectories(target.resolve(install).getParent());
            Files.copy(source.resolve(install),target.resolve(install));
        } catch(java.io.IOException e) {throw new AssertionError("Cannot prepare copied waterfront",e);}

        return save;
    }

    static TestWorldSave harbourSave(ClientGameTestContext context,Path regionDirectory,boolean includeTownRecords) {
        final TestWorldSave save;
        final Path target;
        // Always create a new test-owned world. Never open the supplied directory as a save.
        try(var blank=blankWorld(context)) {
            save=blank.getWorldSave();
            target=blank.getServer().computeOnServer(s->s.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize());
            blank.getServer().runOnServer(s->TownState.get(s).place(new BlockPos(2000,100,2000)));
        }
        try {
            Path source=regionDirectory.toRealPath();
            Path regions=target.resolve("dimensions/minecraft/overworld/region");
            if(!Files.isDirectory(regions))throw new AssertionError("Unexpected disposable world dimension layout");
            for(String name:new String[]{"r.2.0.mca","r.2.1.mca"}) {
                Path destination=regions.resolve(name);
                if(Files.exists(destination))throw new AssertionError("Reference must only populate absent test regions");
                Files.copy(source.resolve(name),destination);
            }
            if (includeTownRecords) {
                var data=regions.resolveSibling("data").resolve("jugcraft");
                Files.createDirectories(data);
                for (String name : List.of("town.dat","land.dat","server_utilities.dat"))
                    Files.copy(source.resolveSibling(name),data.resolve(name),StandardCopyOption.REPLACE_EXISTING);
            }
        } catch(IOException e) {throw new AssertionError(e);}
        return save;
    }
}
