package polar.ware.features.modules.movement;

import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import polar.ware.events.impl.PlayerUpdateEvent;
import polar.ware.features.modules.Module;
import polar.ware.setting.Setting;

public class VClip extends Module {
    public final Setting<Float> distance = new Setting<>("Distance", 5.0f, 1.0f, 50.0f);

    public VClip() {
        super("VClip", Category.MOVEMENT);
    }

    @EventHandler
    public void onUpdate(PlayerUpdateEvent e) {
        if (fullNullCheck()) return;
        if (mc.options.jumpKey.isPressed() && mc.options.sneakKey.isPressed()) {
            sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(mc.player.getX(), mc.player.getY() + distance.getValue(), mc.player.getZ(), false));
            sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(mc.player.getX(), mc.player.getY() + distance.getValue(), mc.player.getZ(), true));
            mc.player.setPosition(mc.player.getX(), mc.player.getY() + distance.getValue(), mc.player.getZ());
        }
    }
}
