package dev.probablyekho.pbcore.mixin;

import dev.probablyekho.pbcore.Config;
import net.minecraft.world.level.block.Block;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.violetmoon.quark.content.world.gen.ObsidianSpikeGenerator;

@Mixin(ObsidianSpikeGenerator.class)
public class ObsidianSpikeGeneratorMixin {
    @Redirect(method = "placeSpikeAt", at = @At(value = "FIELD", target = "Lnet/minecraft/world/level/block/Blocks;OBSIDIAN:Lnet/minecraft/world/level/block/Block;", opcode = Opcodes.GETSTATIC))
    private static Block spikeObsidianReplacement() {
        return Config.getSpikeObsidian().getBlock();
    }
}
