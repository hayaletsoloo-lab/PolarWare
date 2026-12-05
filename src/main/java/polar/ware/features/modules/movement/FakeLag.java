package polar.ware.features.modules.movement;

import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import polar.ware.events.impl.PacketEvent;
import polar.ware.features.modules.Module;
import polar.ware.setting.Setting;

public class FakeLag extends Module {
    public final Setting<Integer> lagTime = new Setting<>("LagTime", 500, 100, 2000);
    private boolean lagging = false;

    public FakeLag() {
        super("FakeLag", Category.MOVEMENT);
    }

    @EventHandler
    public void onPacketSend(PacketEvent.Send e) {
        if (fullNullCheck()) return;
        if (e.getPacket() instanceof PlayerMoveC2SPacket && lagging) {
            e.cancel();
        }
    }

    @EventHandler
    public void onUpdate(polar.ware.events.impl.PlayerUpdateEvent e) {
        if (fullNullCheck()) return;
        if (mc.player.hurtTime == 9 && !lagging) {
            lagging = true;
            new Thread(() -> {
                try { Thread.sleep(lagTime.getValue()); } catch (InterruptedException ignored) {}
                lagging = false;
            }).start();
        }
    }
}
