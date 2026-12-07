package polar.ware.features.modules.client;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import polar.ware.core.Managers;
import polar.ware.core.manager.client.ModuleManager;
import polar.ware.events.impl.EventFixVelocity;
import polar.ware.events.impl.EventKeyboardInput;
import polar.ware.events.impl.EventPlayerJump;
import polar.ware.events.impl.EventPlayerTravel;
import polar.ware.features.modules.Module;
import polar.ware.features.modules.combat.Aura;
import polar.ware.setting.Setting;
import polar.ware.utility.player.AimDrift;

public class Rotations extends Module {
    public Rotations() {
        super("Rotations", Category.CLIENT);
    }

    private final Setting<MoveFix> moveFix = new Setting<>("MoveFix", MoveFix.Focused);
    public final Setting<Boolean> clientLook = new Setting<>("ClientLook", false);

    public enum MoveFix {
        Off, Focused, Free
    }

    public float fixRotation;
    private float prevYaw, prevPitch;

    private float getTargetYaw() {
        if (ModuleManager.aura != null && ModuleManager.aura.isEnabled() && ModuleManager.aura.target != null) {
            return AimDrift.yaw;
        }
        return fixRotation;
    }

    public void onJump(EventPlayerJump e) {
        if (Float.isNaN(getTargetYaw()) || moveFix.getValue() == MoveFix.Off || mc.player.isRiding())
            return;

        if (e.isPre()) {
            prevYaw = mc.player.getYaw();
            mc.player.setYaw(getTargetYaw());
        } else mc.player.setYaw(prevYaw);
    }

    public void onPlayerMove(EventFixVelocity event) {
        if (moveFix.getValue() == MoveFix.Free) {
            if (Float.isNaN(getTargetYaw()) || mc.player.isRiding())
                return;
            event.setVelocity(fix(getTargetYaw(), event.getMovementInput(), event.getSpeed()));
        }
    }

    public void modifyVelocity(EventPlayerTravel e) {
        if (ModuleManager.aura.isEnabled() && ModuleManager.aura.target != null && ModuleManager.aura.rotationMode.not(Aura.Mode.None)
                && ModuleManager.aura.elytraTarget.getValue() && Managers.PLAYER.ticksElytraFlying > 5) {
            if (e.isPre()) {
                prevYaw = mc.player.getYaw();
                prevPitch = mc.player.getPitch();

                mc.player.setYaw(getTargetYaw());
                mc.player.setPitch(AimDrift.pitch);
            } else {
                mc.player.setYaw(prevYaw);
                mc.player.setPitch(prevPitch);
            }
            return;
        }

        if (moveFix.getValue() == MoveFix.Focused && !Float.isNaN(getTargetYaw()) && !mc.player.isRiding()) {
            if (e.isPre()) {
                prevYaw = mc.player.getYaw();
                mc.player.setYaw(getTargetYaw());
            } else {
                mc.player.setYaw(prevYaw);
            }
        }
    }

    public void onKeyInput(EventKeyboardInput e) {
        if (moveFix.getValue() == MoveFix.Free) {
            if (Float.isNaN(getTargetYaw()) || mc.player.isRiding())
                return;

            float mF = mc.player.input.movementForward;
            float mS = mc.player.input.movementSideways;
            float delta = (mc.player.getYaw() - getTargetYaw()) * MathHelper.RADIANS_PER_DEGREE;
            float cos = MathHelper.cos(delta);
            float sin = MathHelper.sin(delta);
            mc.player.input.movementSideways = Math.round(mS * cos - mF * sin);
            mc.player.input.movementForward = Math.round(mF * cos + mS * sin);
        }
    }

    private Vec3d fix(float yaw, Vec3d movementInput, float speed) {
        double d = movementInput.lengthSquared();
        if (d < 1.0E-7)
            return Vec3d.ZERO;
        Vec3d vec3d = (d > 1.0 ? movementInput.normalize() : movementInput).multiply(speed);
        float f = MathHelper.sin(yaw * MathHelper.RADIANS_PER_DEGREE);
        float g = MathHelper.cos(yaw * MathHelper.RADIANS_PER_DEGREE);
        return new Vec3d(vec3d.x * (double) g - vec3d.z * (double) f, vec3d.y, vec3d.z * (double) g + vec3d.x * (double) f);
    }

    @Override
    public boolean isToggleable() {
        return false;
    }
}
