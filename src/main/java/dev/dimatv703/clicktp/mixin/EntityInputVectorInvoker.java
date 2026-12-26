package dev.dimatv703.clicktp.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Entity.class)
public interface EntityInputVectorInvoker {
    @Invoker("getInputVector")
    static Vec3 clicktp$invokeGetInputVector(Vec3 input, float speed, float yaw) {
        throw new AssertionError("Mixin invoker was not transformed");
    }
}
