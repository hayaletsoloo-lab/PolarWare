package polar.ware.injection;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import polar.ware.core.manager.client.ModuleManager;

@Mixin(ClientPlayerInteractionManager.class)
public class MixinAttack {

    @Inject(method = "attackEntity", at = @At("HEAD"), cancellable = true)
    private void onAttackEntity(PlayerEntity player, Entity target, CallbackInfo ci) {
        if (ModuleManager.aura == null || !ModuleManager.aura.isEnabled()) return;
        if (ModuleManager.aura.target == null || ModuleManager.aura.target != target) return;

        if (ModuleManager.aura.shieldBreaker.getValue() && target instanceof PlayerEntity targetPlayer) {
            if (targetPlayer.isUsingItem() && (targetPlayer.getOffHandStack().getItem() == Items.SHIELD || targetPlayer.getMainHandStack().getItem() == Items.SHIELD)) {
                
                int axeSlot = findAxeSlot(player);
                if (axeSlot != -1) {
                    int currentSlot = player.getInventory().selectedSlot;
                    MinecraftClient mc = MinecraftClient.getInstance();
                    
                    if (mc.getNetworkHandler() != null) {
                        if (axeSlot != currentSlot) {
                            mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(axeSlot));
                            mc.getNetworkHandler().sendPacket(PlayerInteractEntityC2SPacket.attack(target, player.isSneaking()));
                            player.swingHand(Hand.MAIN_HAND);
                            mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(currentSlot));
                        } else {
                            mc.getNetworkHandler().sendPacket(PlayerInteractEntityC2SPacket.attack(target, player.isSneaking()));
                            player.swingHand(Hand.MAIN_HAND);
                        }
                    }
                    ci.cancel();
                }
            }
        }
    }

    private int findAxeSlot(PlayerEntity player) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty() && stack.getItem() instanceof AxeItem) {
                return i;
            }
        }
        return -1;
    }
}
