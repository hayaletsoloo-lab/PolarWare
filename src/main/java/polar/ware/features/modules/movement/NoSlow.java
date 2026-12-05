package polar.ware.features.modules.movement;

import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import polar.ware.events.impl.PlayerUpdateEvent;
import polar.ware.features.modules.Module;
import polar.ware.setting.Setting;

public class NoSlow extends Module {
    public final Setting<Boolean> food = new Setting<>("Food", true);
    public final Setting<Boolean> block = new Setting<>("Shield", true);

    public NoSlow() {
        super("NoSlow", Category.MOVEMENT);
    }

    @EventHandler
    public void onUpdate(PlayerUpdateEvent e) {
        if (nullCheck()) return;
        if (mc.player.isUsingItem()) {
            if (food.getValue() && (mc.player.getActiveHand() == net.minecraft.util.Hand.MAIN_HAND || mc.player.getActiveHand() == net.minecraft.util.Hand.OFF_HAND)) {
                if (mc.player.getActiveItem().getItem().isFood()) {
                    mc.player.setVelocity(mc.player.getVelocity().x * 1.2, mc.player.getVelocity().y, mc.player.getVelocity().z * 1.2);
                }
            }
            if (block.getValue() && mc.player.isBlocking()) {
                sendPacket(new PlayerMoveC2SPacket.Full(mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.player.getYaw(), mc.player.getPitch(), mc.player.isOnGround()));
            }
        }
    }
}
