package dev.dimatv703.clicktp.mixin;

import dev.dimatv703.clicktp.DerpModule;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerDerpMixin {
    // Change only arguments passed by vanilla sendPosition(); never send packets ourselves.
    @ModifyArgs(
        method = "sendPosition",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/game/ServerboundMovePlayerPacket$PosRot;<init>(DDDFFZZ)V"
        )
    )
    private void clicktp$spoofPositionRotation(Args args) {
        if (DerpModule.enabledForPackets) {
            args.set(3, DerpModule.spoofYaw);
            args.set(4, DerpModule.spoofPitch);
        }
    }

    @ModifyArgs(
        method = "sendPosition",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/game/ServerboundMovePlayerPacket$Rot;<init>(FFZZ)V"
        )
    )
    private void clicktp$spoofRotationOnly(Args args) {
        if (DerpModule.enabledForPackets) {
            args.set(0, DerpModule.spoofYaw);
            args.set(1, DerpModule.spoofPitch);
        }
    }
}
