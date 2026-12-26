package net.vynt.mixin;

import net.minecraft.client.renderer.FogParameters;
import net.minecraft.client.renderer.FogRenderer;
import net.vynt.Sky;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public class FogMixin {
    @Inject(method = "computeFogColor", at = @At("RETURN"), cancellable = true)
    private static void hikary$color(CallbackInfoReturnable<Vector4f> info) {
        int c = Sky.color("fog");
        if (c != 0) {
            info.setReturnValue(new Vector4f((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 1));
        }
    }

    @Inject(method = "setupFog", at = @At("RETURN"), cancellable = true)
    private static void hikary$distance(CallbackInfoReturnable<FogParameters> info) {
        FogParameters f = info.getReturnValue();
        float d = Sky.distance();
        if (d < 1 && f != FogParameters.NO_FOG) {
            info.setReturnValue(new FogParameters(f.start() * d, f.end() * d, f.shape(), f.red(), f.green(), f.blue(), f.alpha()));
        }
    }
}
