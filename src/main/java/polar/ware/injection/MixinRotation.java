package polar.ware.injection;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import polar.ware.core.manager.client.ModuleManager;
import polar.ware.utility.player.AimDrift;

@Mixin(ClientPlayerEntity.class)
public class MixinRotation {

    @Inject(method = "sendMovementPackets", at = @At("HEAD"))
    private void onSendMovementPackets(CallbackInfo ci) {
        if (ModuleManager.aura != null && ModuleManager.aura.isEnabled() && ModuleManager.aura.target instanceof LivingEntity target) {
            
            boolean ready = ModuleManager.aura.getAttackCooldown() > 0.85f;
            
            AimDrift.update(
                target, 
                ModuleManager.aura.spread.getValue(), 
                ModuleManager.aura.maxYawStep.getValue(), 
                ModuleManager.aura.maxPitchStep.getValue(), 
                ready
            );
            
            ClientPlayerEntity player = (ClientPlayerEntity) (Object) this;
            player.setYaw(AimDrift.yaw);
            player.setPitch(AimDrift.pitch);
        }
    }
}
