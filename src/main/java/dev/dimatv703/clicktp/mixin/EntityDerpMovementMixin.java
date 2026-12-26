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
     * Match LiquidBounce's SILENT movement correction:
     * calculate the local player's movement vector using the spoofed server yaw.
     * This keeps movement input and the rotation sent by LocalPlayer in sync.
     */
    @Redirect(
        method = "moveRelative",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;getInputVector(Lnet/minecraft/world/phys/Vec3;FF)Lnet/minecraft/world/phys/Vec3;"
        )
    )
    private Vec3 clicktp$correctDerpMovement(Vec3 input, float speed, float yaw) {
        if ((Object) this == Minecraft.getInstance().player && DerpModule.enabledForPackets) {
            return Entity.getInputVector(input, speed, DerpModule.spoofYaw);
        }
        return Entity.getInputVector(input, speed, yaw);
    }
}
