package polar.ware.features.modules.movement;

import meteordevelopment.orbit.EventHandler;
import polar.ware.PolarWare;
import polar.ware.events.impl.PlayerUpdateEvent;
import polar.ware.features.modules.Module;
import polar.ware.setting.Setting;

public class TickShift extends Module {
    public final Setting<Float> speed = new Setting<>("Speed", 2.0f, 1.1f, 5.0f);
    public final Setting<Integer> burstTicks = new Setting<>("BurstTicks", 5, 1, 20);
    private int ticks = 0;
    private boolean shifting = false;

    public TickShift() {
        super("TickShift", Category.MOVEMENT);
    }

    @EventHandler
    public void onUpdate(PlayerUpdateEvent e) {
        if (fullNullCheck()) return;
        
        if (mc.options.forwardKey.isPressed() && !shifting && mc.player.isOnGround()) {
            shifting = true;
            ticks = burstTicks.getValue();
        }

        if (shifting) {
            PolarWare.TICK_TIMER = speed.getValue();
            if (--ticks <= 0) {
                shifting = false;
                PolarWare.TICK_TIMER = 1.0f;
            }
        } else {
            PolarWare.TICK_TIMER = 1.0f;
        }
    }

    @Override
    public void onDisable() {
        PolarWare.TICK_TIMER = 1.0f;
    }
}
