package net.vynt.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.vynt.Sky;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.class)
public class LevelMixin {
    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void hikary$sky(CallbackInfoReturnable<Integer> info) {
        int color = Sky.color("sky");
        if (color != 0) info.setReturnValue(0xFF000000 | color);
    }
}
