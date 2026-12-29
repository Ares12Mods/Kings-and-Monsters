package com.kingsandmonsters.mixin;

import com.kingsandmonsters.world.SiteTrees;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Only during world generation: saplings grown beside a structure are left alone. */
@Mixin(ConfiguredFeature.class)
public abstract class SiteTreeMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void kingsandmonsters$keepClearOfSites(WorldGenLevel level, ChunkGenerator generator, RandomSource random,
                                                   BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (level instanceof WorldGenRegion region
                && SiteTrees.isObstacle((ConfiguredFeature<?, ?>) (Object) this, region)
                && SiteTrees.isBesideSite(region, pos)) {
            cir.setReturnValue(false);
        }
    }
}
