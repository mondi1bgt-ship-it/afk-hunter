package pl.afkhunter.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.Monster;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.afkhunter.MobVision;

@Mixin(MinecraftClient.class)
public class OutlineMixin {
    @Inject(method = "hasOutline", at = @At("HEAD"), cancellable = true)
    private void afkHunterOutline(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (MobVision.enabled && entity instanceof Monster) cir.setReturnValue(true);
    }
}
