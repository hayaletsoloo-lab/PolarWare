package polar.ware.injection;

import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import polar.ware.core.Managers;
import polar.ware.features.modules.combat.Aura;
import polar.ware.utility.player.AimDrift;

@Mixin(Aura.class)
public abstract class MixinAura {

    @Inject(method = "calcRotations", at = @At("HEAD"), cancellable = true, remap = false)
    private void onCalcRotations(boolean ready, CallbackInfo ci) {
        Aura aura = (Aura) (Object) this;
        
        if (aura.target instanceof LivingEntity livingTarget) {
            AimDrift.update(
                livingTarget, 
                aura.spread.getValue(), 
                aura.maxYawStep.getValue(), 
                aura.maxPitchStep.getValue(), 
                ready
            );
            
            aura.rotationYaw = AimDrift.yaw;
            aura.rotationPitch = AimDrift.pitch;
            
            aura.lookingAtHitbox = Managers.PLAYER.checkRtx(
                aura.rotationYaw, 
                aura.rotationPitch, 
                aura.getRange(), 
                aura.getWallRange(), 
                aura.rayTrace.getValue()
            );
            
            ci.cancel();
        }
    }
}
