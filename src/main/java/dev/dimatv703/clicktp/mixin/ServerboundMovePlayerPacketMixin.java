package dev.dimatv703.clicktp.mixin;

import dev.dimatv703.clicktp.DerpModule;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerboundMovePlayerPacket.class)
public abstract class ServerboundMovePlayerPacketMixin {
    @Shadow @Final @Mutable protected float yRot;
    @Shadow @Final @Mutable protected float xRot;
    @Shadow @Final protected boolean hasRot;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void clicktp$spoofNormalMovementRotation(
            double x, double y, double z,
            float yRot, float xRot,
            boolean onGround, boolean horizontalCollision,
            boolean hasPos, boolean hasRot,
            CallbackInfo ci
    ) {
        if (this.hasRot && DerpModule.enabledForPackets) {
            this.yRot = DerpModule.spoofYaw;
            this.xRot = DerpModule.spoofPitch;
        }
    }
}
