package dev.dimatv703.clicktp.mixin;

import dev.dimatv703.clicktp.DerpModule;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Entity.class)
public abstract class EntityDerpMovementMixin {
    /**
     * Match LiquidBounce's silent movement correction by calculating the
     * local player's movement vector against the yaw sent to the server.
     */
    @Redirect(
        method = "moveRelative",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;getInputVector(Lnet/minecraft/world/phys/Vec3;FF)Lnet/minecraft/world/phys/Vec3;"
        )
    )
    private Vec3 clicktp$correctDerpMovement(Vec3 input, float speed, float yaw) {
        float correctedYaw = (Object) this == Minecraft.getInstance().player
            && DerpModule.enabledForPackets
            ? DerpModule.spoofYaw
            : yaw;
        return EntityInputVectorInvoker.clicktp$invokeGetInputVector(input, speed, correctedYaw);
    }
}
