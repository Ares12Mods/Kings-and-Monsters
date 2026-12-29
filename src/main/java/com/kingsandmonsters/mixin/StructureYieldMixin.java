package com.kingsandmonsters.mixin;

import com.kingsandmonsters.compat.wildscapes.WildscapesStructureCompat;
import com.kingsandmonsters.world.OgreSiteSpacing;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps Wildscapes' villages out of our structures, and our Ogre sites away from each other. */
@Mixin(ChunkGenerator.class)
public abstract class StructureYieldMixin {
    /** The state of the chunk this worker is placing starts for; the placement method is not given it. */
    @Unique
    private static final ThreadLocal<ChunkGeneratorStructureState> kingsandmonsters$STATE = new ThreadLocal<>();

    @Inject(method = "createStructures", at = @At("HEAD"))
    private void kingsandmonsters$rememberState(RegistryAccess registryAccess, ChunkGeneratorStructureState state,
                                                StructureManager structureManager, ChunkAccess chunk,
                                                StructureTemplateManager templates, CallbackInfo ci) {
        kingsandmonsters$STATE.set(state);
    }

    @Inject(method = "tryGenerateStructure", at = @At("HEAD"), cancellable = true)
    private void kingsandmonsters$yield(StructureSet.StructureSelectionEntry entry, StructureManager structureManager,
                                        RegistryAccess registryAccess, RandomState random,
                                        StructureTemplateManager templates, long seed, ChunkAccess chunk,
                                        ChunkPos pos, SectionPos section,
                                        CallbackInfoReturnable<Boolean> cir) {
        ChunkGeneratorStructureState state = kingsandmonsters$STATE.get();
        if (state != null && (WildscapesStructureCompat.shouldYield((ChunkGenerator) (Object) this, state,
                registryAccess, templates, chunk, entry.structure(), pos)
                || OgreSiteSpacing.shouldYield((ChunkGenerator) (Object) this, state, registryAccess, random,
                templates, seed, chunk, entry.structure(), pos))) {
            cir.setReturnValue(false);
        }
    }
}
