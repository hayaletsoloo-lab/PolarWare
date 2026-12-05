package polar.ware.features.modules.movement;

import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ExplosionS2CPacket;
import polar.ware.core.manager.client.ModuleManager;
import polar.ware.events.impl.PacketEvent;
import polar.ware.events.impl.PlayerUpdateEvent;
import polar.ware.features.modules.Module;
import polar.ware.injection.accesors.IExplosionS2CPacket;
import polar.ware.injection.accesors.ISPacketEntityVelocity;
import polar.ware.setting.Setting;

public class Velocity extends Module {
    public final Setting<Mode> mode = new Setting<>("Mode", Mode.JumpReset);
    public final Setting<Float> horizontal = new Setting<>("Horizontal", 0f, 0f, 100f, v -> mode.getValue() == Mode.Custom);
    public final Setting<Float> vertical = new Setting<>("Vertical", 0f, 0f, 100f, v -> mode.getValue() == Mode.Custom);
    public final Setting<Boolean> onlyAura = new Setting<>("OnlyDuringAura", false);
    public final Setting<Float> jumpChance = new Setting<>("JumpChance", 0.65f, 0.1f, 1.0f, v -> mode.getValue() == Mode.JumpReset);

    private boolean shouldJump = false;
    private int jumpDelay = 0;

    public Velocity() {
        super("Velocity", Category.MOVEMENT);
    }

    @EventHandler
    public void onPacketReceive(PacketEvent.Receive e) {
        if (fullNullCheck()) return;
        if (onlyAura.getValue() && !ModuleManager.aura.isEnabled()) return;

        if (e.getPacket() instanceof EntityVelocityUpdateS2CPacket pac) {
            if (pac.getId() != mc.player.getId()) return;

            switch (mode.getValue()) {
                case JumpReset -> {
                    if (Math.random() <= jumpChance.getValue()) {
                        shouldJump = true;
                        jumpDelay = (int) (Math.random() * 3);
                        ((ISPacketEntityVelocity) pac).setMotionX((int) (pac.getVelocityX() * (0.1 + Math.random() * 0.2)));
                        ((ISPacketEntityVelocity) pac).setMotionZ((int) (pac.getVelocityZ() * (0.1 + Math.random() * 0.2)));
                    }
                }
                case Polar -> {
                    e.cancel();
                    double[] dir = polar.ware.utility.player.MovementUtility.forward(0.1);
                    mc.player.setVelocity(dir[0], mc.player.getVelocity().y, dir[1]);
                    sendPacket(new PlayerMoveC2SPacket.Full(mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getYaw() + (float)(Math.random() * 2 - 1), mc.player.getPitch(), mc.player.isOnGround()));
                }
                case Grim -> {
                    e.cancel();
                    mc.player.setVelocity(0, 0, 0);
                    sendPacket(new PlayerMoveC2SPacket.Full(mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getYaw(), mc.player.getPitch(), mc.player.isOnGround()));
                }
                case Vulcan -> {
                    ((ISPacketEntityVelocity) pac).setMotionX((int) (pac.getVelocityX() * 0.35));
                    ((ISPacketEntityVelocity) pac).setMotionY((int) (pac.getVelocityY() * 0.35));
                    ((ISPacketEntityVelocity) pac).setMotionZ((int) (pac.getVelocityZ() * 0.35));
                }
                case Intave -> {
                    ((ISPacketEntityVelocity) pac).setMotionX((int) (pac.getVelocityX() * 0.8));
                    ((ISPacketEntityVelocity) pac).setMotionY((int) (pac.getVelocityY() * 0.8));
                    ((ISPacketEntityVelocity) pac).setMotionZ((int) (pac.getVelocityZ() * 0.8));
                }
                case Custom -> {
                    ((ISPacketEntityVelocity) pac).setMotionX((int) (pac.getVelocityX() * (horizontal.getValue() / 100f)));
                    ((ISPacketEntityVelocity) pac).setMotionY((int) (pac.getVelocityY() * (vertical.getValue() / 100f)));
                    ((ISPacketEntityVelocity) pac).setMotionZ((int) (pac.getVelocityZ() * (horizontal.getValue() / 100f)));
                }
            }
        }

        if (e.getPacket() instanceof ExplosionS2CPacket explosion) {
            switch (mode.getValue()) {
                case JumpReset -> {
                    if (Math.random() <= jumpChance.getValue()) {
                        ((IExplosionS2CPacket) explosion).setMotionX((float) (((IExplosionS2CPacket) explosion).getMotionX() * 0.1));
                        ((IExplosionS2CPacket) explosion).setMotionZ((float) (((IExplosionS2CPacket) explosion).getMotionZ() * 0.1));
                        shouldJump = true;
                        jumpDelay = (int) (Math.random() * 3);
                    }
                }
                case Polar -> {
                    ((IExplosionS2CPacket) explosion).setMotionX((float) (((IExplosionS2CPacket) explosion).getMotionX() * 0.1));
                    ((IExplosionS2CPacket) explosion).setMotionZ((float) (((IExplosionS2CPacket) explosion).getMotionZ() * 0.1));
                }
                case Grim -> {
                    ((IExplosionS2CPacket) explosion).setMotionX(0);
                    ((IExplosionS2CPacket) explosion).setMotionY(0);
                    ((IExplosionS2CPacket) explosion).setMotionZ(0);
                }
                case Vulcan -> {
                    ((IExplosionS2CPacket) explosion).setMotionX((float) (((IExplosionS2CPacket) explosion).getMotionX() * 0.35));
                    ((IExplosionS2CPacket) explosion).setMotionY((float) (((IExplosionS2CPacket) explosion).getMotionY() * 0.35));
                    ((IExplosionS2CPacket) explosion).setMotionZ((float) (((IExplosionS2CPacket) explosion).getMotionZ() * 0.35));
                }
            }
        }
    }

    @EventHandler
    public void onUpdate(PlayerUpdateEvent e) {
        if (fullNullCheck()) return;

        if (shouldJump) {
            if (jumpDelay > 0) {
                jumpDelay--;
                return;
            }
            if (mc.player.isOnGround() && mc.player.hurtTime > 0) {
                if (!mc.options.jumpKey.isPressed()) {
                    mc.player.jump();
                }
                shouldJump = false;
            } else if (mc.player.hurtTime == 0) {
                shouldJump = false;
            }
        }
    }

    public enum Mode {
        JumpReset, Polar, Grim, Vulcan, Intave, Custom
    }
}
