package polar.ware.features.modules.combat;

import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.packet.s2c.play.EntityPositionS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityS2CPacket;
import polar.ware.core.Managers;
import polar.ware.events.impl.PacketEvent;
import polar.ware.features.modules.Module;
import polar.ware.setting.Setting;

public class Backtrack extends Module {
    public final Setting<Integer> delay = new Setting<>("Delay", 250, 50, 1000);

    public Backtrack() {
        super("Backtrack", Category.COMBAT);
    }

    @EventHandler
    public void onPacketReceive(PacketEvent.Receive e) {
        if (fullNullCheck()) return;
        if (e.getPacket() instanceof EntityPositionS2CPacket || e.getPacket() instanceof EntityS2CPacket) {
            e.cancel();
            Managers.ASYNC.run(() -> mc.executeSync(() -> {
                if (mc.getNetworkHandler() != null) {
                    if (e.getPacket() instanceof EntityPositionS2CPacket pac) {
                        pac.apply(mc.getNetworkHandler());
                    } else if (e.getPacket() instanceof EntityS2CPacket pac) {
                        pac.apply(mc.getNetworkHandler());
                    }
                }
            }), delay.getValue());
        }
    }
}
