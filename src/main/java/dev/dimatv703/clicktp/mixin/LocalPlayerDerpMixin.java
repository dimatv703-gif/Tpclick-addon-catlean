package dev.dimatv703.clicktp.mixin;

import dev.dimatv703.clicktp.DerpModule;
import dev.dimatv703.clicktp.AuraZModule;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerDerpMixin {
    // Match LiquidBounce's silent-rotation approach: alter vanilla getter results
    // both when sending movement and when vanilla updates its last-rotation state.
    // No extra movement packets are created and local camera/input are untouched.

    @Redirect(
        method = {"sendPosition", "tick"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getYRot()F"
        )
    )
    private float clicktp$spoofYaw(LocalPlayer player) {
        Float auraYaw = AuraZModule.packetYawOrNull();
        if (auraYaw != null) return auraYaw;
        return DerpModule.enabledForPackets ? DerpModule.spoofYaw : player.getYRot();
    }

    @Redirect(
        method = {"sendPosition", "tick"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getXRot()F"
        )
    )
    private float clicktp$spoofPitch(LocalPlayer player) {
        Float auraPitch = AuraZModule.packetPitchOrNull();
        if (auraPitch != null) return auraPitch;
        return DerpModule.enabledForPackets ? DerpModule.spoofPitch : player.getXRot();
    }

    @org.spongepowered.asm.mixin.injection.Inject(method = "sendPosition", at = @At("RETURN"))
    private void clicktp$attackAfterRotationPacket(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        AuraZModule.onMovementPacketSent();
    }
}
