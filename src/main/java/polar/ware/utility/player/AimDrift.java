package polar.ware.utility.player;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import java.util.Random;

public class AimDrift {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private static final Random random = new Random();

    private static final int MIN_SEGMENT = 10;
    private static final int MAX_SEGMENT = 24;
    private static final float VERTICAL_CENTRE = 0.68f;
    private static final float SWING_TIGHTEN = 0.2f;

    private static final float[] px = new float[4];
    private static final float[] py = new float[4];
    private static final float[] pz = new float[4];

    private static float t = 0f;
    private static float step = 0.08f;
    private static int segmentTicks = 0;
    private static LivingEntity lastTarget = null;

    public static float yaw = 0f;
    public static float pitch = 0f;

    public static void reset() {
        for (int i = 0; i < 4; i++) {
            px[i] = (float) (random.nextGaussian() * 0.15f);
            py[i] = (float) (random.nextGaussian() * 0.15f);
            pz[i] = (float) (random.nextGaussian() * 0.15f);
        }
        t = 0f;
        step = 0.08f;
        segmentTicks = MIN_SEGMENT + random.nextInt(MAX_SEGMENT - MIN_SEGMENT);
        lastTarget = null;
        if (mc.player != null) {
            yaw = mc.player.getYaw();
            pitch = mc.player.getPitch();
        }
    }

    public static void update(LivingEntity target, float spread, float maxYawStep, float maxPitchStep, boolean ready) {
        if (mc.player == null || target == null) return;

        if (target != lastTarget) {
            reset();
            lastTarget = target;
        }

        t += step;
        if (t >= 1.0f) {
            t = 0f;
            step = 0.05f + (random.nextFloat() * 0.05f);
            for (int i = 0; i < 4; i++) {
                px[i] = (float) (random.nextGaussian() * spread);
                py[i] = (float) (random.nextGaussian() * spread);
                pz[i] = (float) (random.nextGaussian() * spread);
            }
        }

        if (segmentTicks-- <= 0) {
            segmentTicks = MIN_SEGMENT + random.nextInt(MAX_SEGMENT - MIN_SEGMENT);
            t = 0f;
            step = 0.05f + (random.nextFloat() * 0.05f);
        }

        Vec3d basePos = new Vec3d(target.getX(), target.getY() + (target.getHeight() * VERTICAL_CENTRE), target.getZ());

        float currentSpread = spread;
        if (mc.player.getAttackCooldownProgress(0.5f) > 0.85f || ready) {
            currentSpread *= SWING_TIGHTEN;
        }

        float[] currentOffsets = new float[3];
        for (int i = 0; i < 3; i++) {
            currentOffsets[i] = MathHelper.lerp(t, i == 0 ? px[0] : i == 1 ? py[0] : pz[0], i == 0 ? px[1] : i == 1 ? py[1] : pz[1]);
        }

        double finalX = basePos.x + (currentOffsets[0] * currentSpread);
        double finalY = basePos.y + (currentOffsets[1] * currentSpread);
        double finalZ = basePos.z + (currentOffsets[2] * currentSpread);

        Vec3d eye = mc.player.getEyePos();
        double dx = finalX - eye.x;
        double dy = finalY - eye.y;
        double dz = finalZ - eye.z;

        float targetYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
        float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));

        float yawDiff = MathHelper.wrapDegrees(targetYaw - yaw);
        float pitchDiff = targetPitch - pitch;

        float yawStep = MathHelper.clamp(yawDiff, -maxYawStep, maxYawStep);
        float pitchStep = MathHelper.clamp(pitchDiff, -maxPitchStep, maxPitchStep);

        yaw += yawStep;
        pitch = MathHelper.clamp(pitch + pitchStep, -90.0f, 90.0f);

        double sens = mc.options.getMouseSensitivity().getValue();
        double f = sens * 0.6 + 0.2;
        double gcdFix = Math.pow(f, 3.0) * (8.0 / 3.0);

        yaw = (float) (yaw - (yaw - MathHelper.wrapDegrees(targetYaw)) % gcdFix);
        pitch = (float) (pitch - (pitch - targetPitch) % gcdFix);
        
        fixMovement(yaw);
    }

    private static void fixMovement(float fixYaw) {
        if (mc.player == null) return;
        
        float delta = fixYaw - mc.player.getYaw();
        if (delta == 0) return;
        
        float forward = mc.player.input.movementForward;
        float strafe = mc.player.input.movementSideways;
        
        if (forward == 0 && strafe == 0) return;
        
        float angle = (float) Math.toRadians(delta);
        float cos = MathHelper.cos(angle);
        float sin = MathHelper.sin(angle);
        
        float newForward = forward * cos - strafe * sin;
        float newStrafe = forward * sin + strafe * cos;
        
        mc.player.input.movementForward = newForward;
        mc.player.input.movementSideways = newStrafe;
    }
}
