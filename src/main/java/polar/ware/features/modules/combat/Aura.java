package polar.ware.features.modules.combat;

import baritone.api.BaritoneAPI;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Blocks;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.CatEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ShulkerBulletEntity;
import net.minecraft.item.*;
import net.minecraft.network.packet.c2s.play.*;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.*;
import org.jetbrains.annotations.NotNull;
import polar.ware.PolarWare;
import polar.ware.core.Core;
import polar.ware.core.Managers;
import polar.ware.core.manager.client.ModuleManager;
import polar.ware.events.impl.EventSync;
import polar.ware.events.impl.PacketEvent;
import polar.ware.events.impl.PlayerUpdateEvent;
import polar.ware.gui.notification.Notification;
import polar.ware.injection.accesors.ILivingEntity;
import polar.ware.features.modules.Module;
import polar.ware.features.modules.client.HudEditor;
import polar.ware.setting.Setting;
import polar.ware.setting.impl.BooleanSettingGroup;
import polar.ware.setting.impl.SettingGroup;
import polar.ware.utility.Timer;
import polar.ware.utility.interfaces.IOtherClientPlayerEntity;
import polar.ware.utility.math.MathUtility;
import polar.ware.utility.player.InteractionUtility;
import polar.ware.utility.player.InventoryUtility;
import polar.ware.utility.player.PlayerUtility;
import polar.ware.utility.player.SearchInvResult;
import polar.ware.utility.render.Render2DEngine;
import polar.ware.utility.render.Render3DEngine;
import polar.ware.utility.render.animation.CaptureMark;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;

import static net.minecraft.util.UseAction.BLOCK;
import static polar.ware.features.modules.client.ClientSettings.isRu;
import static polar.ware.utility.math.MathUtility.random;

public class Aura extends Module {
    public final Setting<Float> attackRange = new Setting<>("Range", 3.0f, 1f, 6.0f);
    public final Setting<Float> wallRange = new Setting<>("ThroughWallsRange", 3.0f, 0f, 6.0f);
    public final Setting<Boolean> elytra = new Setting<>("ElytraOverride", false);
    public final Setting<Float> elytraAttackRange = new Setting<>("ElytraRange", 30f, 1f, 100f, v -> elytra.getValue());
    public final Setting<Float> elytraWallRange = new Setting<>("ElytraThroughWallsRange", 30f, 0f, 100f, v -> elytra.getValue());
    public final Setting<WallsBypass> wallsBypass = new Setting<>("WallsBypass", WallsBypass.Off, v -> getWallRange() > 0);
    public final Setting<Mode> rotationMode = new Setting<>("RotationMode", Mode.Track);
    public final Setting<Integer> interactTicks = new Setting<>("InteractTicks", 3, 1, 10, v -> rotationMode.getValue() == Mode.Interact);
    public final Setting<Integer> fov = new Setting<>("FOV", 180, 1, 180);
    public final Setting<Switch> switchMode = new Setting<>("AutoWeapon", Switch.None);
    public final Setting<Boolean> onlyWeapon = new Setting<>("OnlyWeapon", false, v -> switchMode.getValue() != Switch.Silent);
    public final Setting<BooleanSettingGroup> smartCrit = new Setting<>("SmartCrit", new BooleanSettingGroup(true));
    public final Setting<Boolean> onlySpace = new Setting<>("OnlyCrit", false).addToGroup(smartCrit);
    public final Setting<Boolean> autoJump = new Setting<>("AutoJump", false).addToGroup(smartCrit);
    public final Setting<Boolean> shieldBreaker = new Setting<>("ShieldBreaker", true);
    public final Setting<Boolean> pauseWhileEating = new Setting<>("PauseWhileEating", false);
    public final Setting<Boolean> tpsSync = new Setting<>("TPSSync", false);
    public final Setting<Boolean> clientLook = new Setting<>("ClientLook", false);
    public final Setting<Boolean> pauseBaritone = new Setting<>("PauseBaritone", false);
    public final Setting<BooleanSettingGroup> oldDelay = new Setting<>("OldDelay", new BooleanSettingGroup(false));
    public final Setting<Integer> minCPS = new Setting<>("MinCPS", 7, 1, 20).addToGroup(oldDelay);
    public final Setting<Integer> maxCPS = new Setting<>("MaxCPS", 12, 1, 20).addToGroup(oldDelay);

    public final Setting<ESP> esp = new Setting<>("ESP", ESP.PolarWare);
    public final Setting<SettingGroup> espGroup = new Setting<>("ESPSettings", new SettingGroup(false, 0), v -> esp.is(ESP.PolarWareV2));
    public final Setting<Integer> espLength = new Setting<>("ESPLength", 14, 1, 40, v -> esp.is(ESP.PolarWareV2)).addToGroup(espGroup);
    public final Setting<Integer> espFactor = new Setting<>("ESPFactor", 8, 1, 20, v -> esp.is(ESP.PolarWareV2)).addToGroup(espGroup);
    public final Setting<Float> espShaking = new Setting<>("ESPShaking", 1.8f, 1.5f, 10f, v -> esp.is(ESP.PolarWareV2)).addToGroup(espGroup);
    public final Setting<Float> espAmplitude = new Setting<>("ESPAmplitude", 3f, 0.1f, 8f, v -> esp.is(ESP.PolarWareV2)).addToGroup(espGroup);

    public final Setting<Sort> sort = new Setting<>("Sort", Sort.LowestDistance);
    public final Setting<Boolean> lockTarget = new Setting<>("LockTarget", true);
    public final Setting<Boolean> elytraTarget = new Setting<>("ElytraTarget", true);

    public final Setting<SettingGroup> advanced = new Setting<>("Advanced", new SettingGroup(false, 0));
    public final Setting<SprintMode> sprintMode = new Setting<>("SprintMode", SprintMode.Rage).addToGroup(advanced);
    public final Setting<Boolean> legitRotation = new Setting<>("LegitRotation", true).addToGroup(advanced);
    public final Setting<Float> spread = new Setting<>("Spread", 0.3f, 0f, 1f, v -> legitRotation.getValue()).addToGroup(advanced);
    
    public final Setting<Float> aimRange = new Setting<>("AimRange", 3.0f, 0f, 48.0f).addToGroup(advanced);
    public final Setting<Boolean> randomHitDelay = new Setting<>("RandomHitDelay", true).addToGroup(advanced);
    public final Setting<Boolean> pauseInInventory = new Setting<>("PauseInInventory", true).addToGroup(advanced);
    public final Setting<RayTrace> rayTrace = new Setting<>("RayTrace", RayTrace.OnlyTarget).addToGroup(advanced);
    public final Setting<Boolean> grimRayTrace = new Setting<>("GrimRayTrace", false).addToGroup(advanced);
    public final Setting<Boolean> unpressShield = new Setting<>("UnpressShield", true).addToGroup(advanced);
    public final Setting<Boolean> deathDisable = new Setting<>("DisableOnDeath", true).addToGroup(advanced);
    public final Setting<Boolean> tpDisable = new Setting<>("TPDisable", false).addToGroup(advanced);
    public final Setting<Boolean> pullDown = new Setting<>("FastFall", false).addToGroup(advanced);
    public final Setting<Boolean> onlyJumpBoost = new Setting<>("OnlyJumpBoost", false, v -> pullDown.getValue()).addToGroup(advanced);
    public final Setting<Float> pullValue = new Setting<>("PullValue", 3f, 0f, 20f, v -> pullDown.getValue()).addToGroup(advanced);
    public final Setting<AttackHand> attackHand = new Setting<>("AttackHand", AttackHand.MainHand).addToGroup(advanced);
    public final Setting<Resolver> resolver = new Setting<>("Resolver", Resolver.Advantage).addToGroup(advanced);
    public final Setting<Integer> backTicks = new Setting<>("BackTicks", 4, 1, 20, v -> resolver.is(Resolver.BackTrack)).addToGroup(advanced);
    public final Setting<Boolean> resolverVisualisation = new Setting<>("ResolverVisualisation", false, v -> !resolver.is(Resolver.Off)).addToGroup(advanced);
    public final Setting<AccelerateOnHit> accelerateOnHit = new Setting<>("AccelerateOnHit", AccelerateOnHit.Off).addToGroup(advanced);
    public final Setting<Integer> minYawStep = new Setting<>("MinYawStep", 45, 1, 180).addToGroup(advanced);
    public final Setting<Integer> maxYawStep = new Setting<>("MaxYawStep", 65, 1, 180).addToGroup(advanced);
    public final Setting<Float> aimedPitchStep = new Setting<>("AimedPitchStep", 1f, 0f, 90f).addToGroup(advanced);
    public final Setting<Float> maxPitchStep = new Setting<>("MaxPitchStep", 8f, 1f, 90f).addToGroup(advanced);
    public final Setting<Float> pitchAccelerate = new Setting<>("PitchAccelerate", 1.65f, 1f, 10f).addToGroup(advanced);
    public final Setting<Float> attackCooldown = new Setting<>("AttackCooldown", 0.9f, 0.5f, 1f).addToGroup(advanced);
    public final Setting<Float> attackBaseTime = new Setting<>("AttackBaseTime", 0.5f, 0f, 2f).addToGroup(advanced);
    public final Setting<Integer> attackTickLimit = new Setting<>("AttackTickLimit", 11, 0, 20).addToGroup(advanced);
    public final Setting<Float> critFallDistance = new Setting<>("CritFallDistance", 0.08f, 0f, 1f).addToGroup(advanced);

    public final Setting<SettingGroup> targets = new Setting<>("Targets", new SettingGroup(false, 0));
    public final Setting<Boolean> Players = new Setting<>("Players", true).addToGroup(targets);
    public final Setting<Boolean> Mobs = new Setting<>("Mobs", true).addToGroup(targets);
    public final Setting<Boolean> Animals = new Setting<>("Animals", true).addToGroup(targets);
    public final Setting<Boolean> Villagers = new Setting<>("Villagers", true).addToGroup(targets);
    public final Setting<Boolean> Slimes = new Setting<>("Slimes", true).addToGroup(targets);
    public final Setting<Boolean> hostiles = new Setting<>("Hostiles", true).addToGroup(targets);
    public final Setting<Boolean> onlyAngry = new Setting<>("OnlyAngryHostiles", true, v -> hostiles.getValue()).addToGroup(targets);
    public final Setting<Boolean> Projectiles = new Setting<>("Projectiles", true).addToGroup(targets);
    public final Setting<Boolean> ignoreInvisible = new Setting<>("IgnoreInvisibleEntities", false).addToGroup(targets);
    public final Setting<Boolean> ignoreNamed = new Setting<>("IgnoreNamed", false).addToGroup(targets);
    public final Setting<Boolean> ignoreTeam = new Setting<>("IgnoreTeam", false).addToGroup(targets);
    public final Setting<Boolean> ignoreCreative = new Setting<>("IgnoreCreative", true).addToGroup(targets);
    public final Setting<Boolean> ignoreNaked = new Setting<>("IgnoreNaked", false).addToGroup(targets);
    public final Setting<Boolean> ignoreShield = new Setting<>("AttackShieldingEntities", true).addToGroup(targets);

    public static Entity target;
    private Entity lastTarget = null;

    public float rotationYaw;
    public float rotationPitch;
    public float pitchAcceleration = 1f;

    private int hitTicks;
    private int trackticks;
    private boolean lookingAtHitbox;

    private int shieldBreakerPendingSlot = -1;
    private int shieldBreakerRestoreSlot = -1;
    private int shieldBreakerDelayTick = 0;

    private final Timer delayTimer = new Timer();
    private final Timer pauseTimer = new Timer();
    private final Random randomGen = new Random();

    private final float[] px = new float[4];
    private final float[] py = new float[4];
    private final float[] pz = new float[4];
    private float t;
    private float step = 0.08f;
    private final float VERTICAL_CENTER = 0.68f;

    public Box resolvedBox;
    static boolean wasTargeted = false;

    public Aura() {
        super("Aura", Category.COMBAT);
    }

private float getRange() {
    return elytra.getValue() && mc.player.isFallFlying() ? elytraAttackRange.getValue() : attackRange.getValue();
}

private float getWallRange() {
    return elytra.getValue() && mc.player != null && mc.player.isFallFlying() ? elytraWallRange.getValue() : wallRange.getValue();
}

public void auraLogic() {
    if (!haveWeapon()) {
        target = null;
        return;
    }

    handleKill();
    updateTarget();

    if (target == null) {
        return;
    }

    if (!mc.options.jumpKey.isPressed() && mc.player.isOnGround() && autoJump.getValue() && smartCrit.getValue().isEnabled()) {
        if (target != null && isInRange(target) && getAttackCooldown() > 0.85f) {
            mc.player.jump();
        }
    }

    boolean isCritting = autoCrit();
    boolean readyForAttack;

    if (grimRayTrace.getValue()) {
        readyForAttack = isCritting && (lookingAtHitbox || skipRayTraceCheck());
        calcRotations(isCritting);
    } else {
        calcRotations(isCritting);
        readyForAttack = isCritting && (lookingAtHitbox || skipRayTraceCheck());
    }

    if (readyForAttack) {
        if (shieldBreaker(false))
            return;

        boolean[] playerState = preAttack();
        if (!(target instanceof PlayerEntity pl) || !(pl.isUsingItem() && pl.getOffHandStack().getItem() == Items.SHIELD) || ignoreShield.getValue())
            attack();

        postAttack(playerState[0], playerState[1]);
    }
}

private boolean haveWeapon() {
    Item handItem = mc.player.getMainHandStack().getItem();
    if (onlyWeapon.getValue()) {
        if (switchMode.getValue() == Switch.None) {
            return handItem instanceof SwordItem || handItem instanceof AxeItem || handItem instanceof TridentItem;
        } else {
            return (InventoryUtility.getSwordHotBar().found() || InventoryUtility.getAxeHotBar().found());
        }
    }
    return true;
}

private boolean skipRayTraceCheck() {
    return rayTrace.getValue() == RayTrace.OFF || (interactTicks.getValue() <= 1 || mc.world.getBlockCollisions(mc.player, mc.player.getBoundingBox().expand(-0.25, 0.0, -0.25).offset(0.0, 1, 0.0)).iterator().hasNext());
}

public void attack() {
    int prevSlot = switchMethod();
    
    PolarWare.TICK_TIMER = 1.15f;
    mc.interactionManager.attackEntity(mc.player, target);
    PolarWare.TICK_TIMER = 1.0f;
    
    swingHand();
    hitTicks = getHitTicks();
    if (prevSlot != -1)
        InventoryUtility.switchTo(prevSlot);
}

private boolean @NotNull [] preAttack() {
    boolean blocking = mc.player.isUsingItem() && mc.player.getActiveItem().getItem().getUseAction(mc.player.getActiveItem()) == BLOCK;
    if (blocking && unpressShield.getValue())
        sendPacket(new PlayerActionC2SPacket(PlayerActionC2SPacket.Action.RELEASE_USE_ITEM, BlockPos.ORIGIN, Direction.DOWN));

    boolean sprintStop = false;
    boolean canStartSprint = mc.player.input.movementForward > 0
            && !mc.player.hasStatusEffect(StatusEffects.BLINDNESS)
            && !mc.player.isFallFlying()
            && !mc.player.isUsingItem()
            && !mc.player.horizontalCollision
            && mc.player.getHungerManager().getFoodLevel() > 6
            && !mc.player.isSneaking();

    if (sprintMode.getValue() == SprintMode.Rage && mc.player.isSprinting()) {
        mc.player.networkHandler.sendPacket(new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.STOP_SPRINTING));
        mc.player.setSprinting(false);
        sprintStop = true;
    }

    return new boolean[]{blocking, sprintStop && canStartSprint};
}

public void postAttack(boolean block, boolean canStartSprint) {
    if (sprintMode.getValue() == SprintMode.Rage && canStartSprint) {
        mc.player.networkHandler.sendPacket(new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.START_SPRINTING));
        mc.player.setSprinting(true);
    }

    if (block && unpressShield.getValue())
        sendSequencedPacket(id -> new PlayerInteractItemC2SPacket(Hand.OFF_HAND, id, rotationYaw, rotationPitch));
}

public void resolvePlayers() {
    if (resolver.not(Resolver.Off))
        for (PlayerEntity player : mc.world.getPlayers())
            if (player instanceof OtherClientPlayerEntity)
                ((IOtherClientPlayerEntity) player).resolve(resolver.getValue());
}

public void restorePlayers() {
    if (resolver.not(Resolver.Off))
        for (PlayerEntity player : mc.world.getPlayers())
            if (player instanceof OtherClientPlayerEntity)
                ((IOtherClientPlayerEntity) player).releaseResolver();
}

public void handleKill() {
    if (target instanceof LivingEntity && (((LivingEntity) target).getHealth() <= 0 || ((LivingEntity) target).isDead()))
        Managers.NOTIFICATION.publicity("Aura", isRu() ? "Цель успешно нейтрализована!" : "Target successfully neutralized!", 3, Notification.Type.SUCCESS);
}

private int switchMethod() {
    int prevSlot = -1;
    SearchInvResult swordResult = InventoryUtility.getSwordHotBar();
    if (swordResult.found() && switchMode.getValue() != Switch.None) {
        if (switchMode.getValue() == Switch.Silent)
            prevSlot = mc.player.getInventory().selectedSlot;
        swordResult.switchTo();
    }
    return prevSlot;
}

private int getHitTicks() {
    if (oldDelay.getValue().isEnabled()) {
        return 1 + (int)(20f / random(minCPS.getValue(), maxCPS.getValue()));
    }
    int base = shouldRandomizeDelay() ? (int) MathUtility.random(11, 13) : attackTickLimit.getValue();
    int variance = (int)(random(-2f, 2f));
    return Math.max(1, base + variance);
}

@EventHandler
public void onUpdate(PlayerUpdateEvent e) {
    if (!pauseTimer.passedMs(1000))
        return;

    if (mc.player.isUsingItem() && pauseWhileEating.getValue())
        return;
    if(pauseBaritone.getValue() && PolarWare.baritone){
        boolean isTargeted = (target != null);
        if (isTargeted && !wasTargeted) {
            BaritoneAPI.getProvider().getPrimaryBaritone().getCommandManager().execute("pause");
            wasTargeted = true;
        } else if (!isTargeted && wasTargeted) {
            BaritoneAPI.getProvider().getPrimaryBaritone().getCommandManager().execute("resume");
            wasTargeted = false;
        }
    }

    resolvePlayers();
    auraLogic();
    restorePlayers();
    hitTicks--;
}

@EventHandler
public void onSync(EventSync e) {
    if (!pauseTimer.passedMs(1000))
        return;

    if (mc.player.isUsingItem() && pauseWhileEating.getValue())
        return;

    if (!haveWeapon())
        return;

    if (target != null) {
        mc.player.setYaw(rotationYaw);
        mc.player.setPitch(rotationPitch);
    } else {
        rotationYaw = mc.player.getYaw();
        rotationPitch = mc.player.getPitch();
    }

    if (oldDelay.getValue().isEnabled() && minCPS.getValue() > maxCPS.getValue())
        minCPS.setValue(maxCPS.getValue());

    if (target != null && pullDown.getValue() && (mc.player.hasStatusEffect(StatusEffects.JUMP_BOOST) || !onlyJumpBoost.getValue())) {
        if (mc.player.getVelocity().y < 0) {
            mc.player.setVelocity(mc.player.getVelocity().x, mc.player.getVelocity().y - 0.002, mc.player.getVelocity().z);
        }
    }
}

@EventHandler
public void onPacketSend(PacketEvent.@NotNull Send e) {
    if (e.getPacket() instanceof PlayerInteractEntityC2SPacket pie && Criticals.getInteractType(pie) != Criticals.InteractType.ATTACK && target != null)
        e.cancel();
}

@EventHandler
public void onPacketReceive(PacketEvent.@NotNull Receive e) {
    if (e.getPacket() instanceof EntityStatusS2CPacket status)
        if (status.getStatus() == 30 && status.getEntity(mc.world) != null && target != null && status.getEntity(mc.world) == target)
            Managers.NOTIFICATION.publicity("Aura", isRu() ? ("Успешно сломали щит игроку " + target.getName().getString()) : ("Succesfully destroyed " + target.getName().getString() + "'s shield"), 2, Notification.Type.SUCCESS);

    if (e.getPacket() instanceof PlayerPositionLookS2CPacket && tpDisable.getValue())
        disable(isRu() ? "Отключаю из-за телепортации!" : "Disabling due to tp!");

    if (e.getPacket() instanceof EntityStatusS2CPacket pac && pac.getStatus() == 3 && pac.getEntity(mc.world) == mc.player && deathDisable.getValue())
        disable(isRu() ? "Отключаю из-за смерти!" : "Disabling due to death!");
}

@Override
public void onEnable() {
    target = null;
    lastTarget = null;
    lookingAtHitbox = false;
    rotationYaw = mc.player.getYaw();
    rotationPitch = mc.player.getPitch();
    delayTimer.reset();
    shieldBreakerPendingSlot = -1;
    shieldBreakerRestoreSlot = -1;
    shieldBreakerDelayTick = 0;
    resetSpread();
}

private boolean autoCrit() {
    if (hitTicks > 0) return false;
    if (pauseInInventory.getValue() && Managers.PLAYER.inInventory) return false;

    boolean restrict = mc.player.hasStatusEffect(StatusEffects.BLINDNESS)
            || mc.player.hasStatusEffect(StatusEffects.LEVITATION)
            || mc.player.hasStatusEffect(StatusEffects.SLOW_FALLING)
            || mc.player.isInLava()
            || mc.player.inPowderSnow
            || mc.player.isClimbing()
            || mc.player.hasVehicle()
            || mc.player.getAbilities().flying
            || (mc.player.isTouchingWater() && !mc.options.jumpKey.isPressed())
            || Managers.PLAYER.isInWeb();

    if (System.currentTimeMillis() < 0L || (!(mc.player.getMainHandStack().isOf(Items.MACE)) && getAttackCooldown() < attackCooldown.getValue() && !oldDelay.getValue().isEnabled())) {
        return false;
    }

    boolean needSpace = onlySpace.getValue() && mc.player.isOnGround() && !mc.options.jumpKey.isPressed();

    if (smartCrit.getValue().isEnabled() && !restrict) {
        return needSpace || (!mc.player.isOnGround() && mc.player.fallDistance > 0.0f);
    }
    return true;
}

    private boolean shieldBreaker(boolean instant) {
        if (shieldBreakerPendingSlot != -1) {
            if (shieldBreakerDelayTick-- <= 0) {
                sendPacket(new UpdateSelectedSlotC2SPacket(shieldBreakerRestoreSlot));
                shieldBreakerPendingSlot = -1;
                shieldBreakerRestoreSlot = -1;
            }
            return true;
        }

        int axeSlot = InventoryUtility.getAxe().slot();
        if (axeSlot == -1) return false;
        if (!shieldBreaker.getValue()) return false;
        if (!(target instanceof PlayerEntity)) return false;
        if (!((PlayerEntity) target).isUsingItem() && !instant) return false;
        if (((PlayerEntity) target).getOffHandStack().getItem() != Items.SHIELD
                && ((PlayerEntity) target).getMainHandStack().getItem() != Items.SHIELD)
            return false;

        int currentSlot = mc.player.getInventory().selectedSlot;

        if (axeSlot >= 9) {
            mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, axeSlot, currentSlot, SlotActionType.SWAP, mc.player);
            mc.interactionManager.attackEntity(mc.player, target);
            swingHand();
            mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, axeSlot, currentSlot, SlotActionType.SWAP, mc.player);
        } else {
            sendPacket(new UpdateSelectedSlotC2SPacket(axeSlot));
            mc.interactionManager.attackEntity(mc.player, target);
            swingHand();
            
            shieldBreakerPendingSlot = axeSlot;
            shieldBreakerRestoreSlot = currentSlot;
            shieldBreakerDelayTick = (int) random(1, 2);
        }

        hitTicks = (int) random(9, 12);
        return true;
    }

    private void swingHand() {
        switch (attackHand.getValue()) {
            case OffHand -> mc.player.swingHand(Hand.OFF_HAND);
            case MainHand -> mc.player.swingHand(Hand.MAIN_HAND);
        }
    }

    public boolean isAboveWater() {
        return mc.player.isSubmergedInWater() || mc.world.getBlockState(BlockPos.ofFloored(mc.player.getPos().add(0, -0.4, 0))).getBlock() == Blocks.WATER;
    }

    public float getAttackCooldownProgressPerTick() {
        return (float) (1.0 / mc.player.getAttributeValue(EntityAttributes.GENERIC_ATTACK_SPEED) * (20.0 * PolarWare.TICK_TIMER * (tpsSync.getValue() ? Managers.SERVER.getTPSFactor() : 1f)));
    }

    public float getAttackCooldown() {
        return MathHelper.clamp(((float) ((ILivingEntity) mc.player).getLastAttackedTicks() + attackBaseTime.getValue()) / getAttackCooldownProgressPerTick(), 0.0F, 1.0F);
    }

    private void updateTarget() {
        Entity candidat = findTarget();
        if (target == null) {
            target = candidat;
            return;
        }
        if (sort.getValue() == Sort.FOV || !lockTarget.getValue()) target = candidat;
        if (candidat instanceof ProjectileEntity) target = candidat;
        if (skipEntity(target)) target = null;
    }

    private void resetSpread() {
        for (int i = 0; i < 4; i++) {
            px[i] = (float) (randomGen.nextGaussian() * 0.15f);
            py[i] = (float) (randomGen.nextGaussian() * 0.15f);
            pz[i] = (float) (randomGen.nextGaussian() * 0.15f);
        }
        t = 0f;
    }

    private void calcRotations(boolean ready) {
        if (target == null) return;
        
        if (target != lastTarget) {
            resetSpread();
            lastTarget = target;
        }

        if (ready) {
            trackticks = (mc.world.getBlockCollisions(mc.player, mc.player.getBoundingBox().expand(-0.25, 0.0, -0.25).offset(0.0, 1, 0.0)).iterator().hasNext() ? 1 : 3);
        } else if (trackticks > 0) {
            trackticks--;
        }

        Vec3d basePos = new Vec3d(target.getX(), target.getY() + (target.getHeight() * VERTICAL_CENTER), target.getZ());

        if (!legitRotation.getValue()) {
            Vec3d eye = mc.player.getEyePos();
            double dx = basePos.x - eye.x;
            double dy = basePos.y - eye.y;
            double dz = basePos.z - eye.z;
            rotationYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
            rotationPitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
            return;
        }

        t += step;
        if (t >= 1.0f) {
            t = 0f;
            step = 0.05f + (randomGen.nextFloat() * 0.05f); 
            for (int i = 0; i < 4; i++) {
                px[i] = (float) (randomGen.nextGaussian() * 0.15f);
                py[i] = (float) (randomGen.nextGaussian() * 0.15f);
                pz[i] = (float) (randomGen.nextGaussian() * 0.15f);
            }
        }

        float currentSpread = spread.getValue();
        float cooldown = mc.player.getAttackCooldownProgress(0.5f);
        
        if (cooldown > 0.85f || ready) {
            currentSpread *= 0.2f; 
        }

        float[] currentOffsets = new float[3];
        for (int i = 0; i < 3; i++) {
            currentOffsets[i] = MathHelper.lerp(t, px[i], px[i+1]);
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

        float yawDiff = MathHelper.wrapDegrees(targetYaw - rotationYaw);
        float pitchDiff = targetPitch - rotationPitch;

        float yawStep = MathHelper.clamp(yawDiff, -maxYawStep.getValue(), maxYawStep.getValue());
        float pitchStep = MathHelper.clamp(pitchDiff, -maxPitchStep.getValue(), maxPitchStep.getValue());

        rotationYaw += yawStep;
        rotationPitch = MathHelper.clamp(rotationPitch + pitchStep, -90.0f, 90.0f);

        double sens = mc.options.getMouseSensitivity().getValue();
        double f = sens * 0.6 + 0.2;
        double gcdFix = Math.pow(f, 3.0) * (8.0 / 3.0);
        
        rotationYaw = (float) (rotationYaw - (rotationYaw - MathHelper.wrapDegrees(targetYaw)) % gcdFix);
        rotationPitch = (float) (rotationPitch - (rotationPitch - targetPitch) % gcdFix);

        if (!ModuleManager.rotations.equals(this)) {
            ModuleManager.rotations.fixRotation = rotationYaw;
        }
        
        lookingAtHitbox = Managers.PLAYER.checkRtx(rotationYaw, rotationPitch, getRange(), getWallRange(), rayTrace.getValue());
    }

    public void onRender3D(MatrixStack stack) {
        if (!haveWeapon() || target == null) return;
        if ((resolver.is(Resolver.BackTrack) || resolverVisualisation.getValue()) && resolvedBox != null)
            Render3DEngine.OUTLINE_QUEUE.add(new Render3DEngine.OutlineAction(resolvedBox, HudEditor.getColor(0), 1));

        switch (esp.getValue()) {
            case CelkaPasta -> Render3DEngine.drawOldTargetEsp(stack, target);
            case NurikZapen -> CaptureMark.render(target);
            case PolarWareV2 -> Render3DEngine.renderGhosts(espLength.getValue(), espFactor.getValue(), espShaking.getValue(), espAmplitude.getValue(), target);
            case PolarWare -> Render3DEngine.drawTargetEsp(stack, target);
        }

        if (clientLook.getValue()) {
            mc.player.setYaw((float) Render2DEngine.interpolate(mc.player.prevYaw, rotationYaw, Render3DEngine.getTickDelta()));
            mc.player.setPitch((float) Render2DEngine.interpolate(mc.player.prevPitch, rotationPitch, Render3DEngine.getTickDelta()));
        }
    }

    @Override
    public void onDisable() {
        target = null;
        lastTarget = null;
    }

    public float getSquaredRotateDistance() {
        float dst = getRange();
        dst += aimRange.getValue();
        if ((mc.player.isFallFlying() || ModuleManager.elytraPlus.isEnabled()) && target != null) dst += 4f;
        if (ModuleManager.strafe.isEnabled()) dst += 4f;
        if (elytra.getValue() && mc.player != null && mc.player.isFallFlying()) dst = Math.max(dst, elytraAttackRange.getValue());
        return dst * dst;
    }

    public boolean isInRange(Entity target) {
        if (PlayerUtility.squaredDistanceFromEyes(target.getPos().add(0, target.getEyeHeight(target.getPose()), 0)) > getSquaredRotateDistance() + 4) return false;
        float[] rotation;
        float halfBox = (float) (target.getBoundingBox().getLengthX() / 2f);
        for (float x1 = -halfBox; x1 <= halfBox; x1 += 0.15f) {
            for (float z1 = -halfBox; z1 <= halfBox; z1 += 0.15f) {
                for (float y1 = 0.05f; y1 <= target.getBoundingBox().getLengthY(); y1 += 0.25f) {
                    if (PlayerUtility.squaredDistanceFromEyes(new Vec3d(target.getX() + x1, target.getY() + y1, target.getZ() + z1)) > getSquaredRotateDistance()) continue;
                    rotation = Managers.PLAYER.calcAngle(new Vec3d(target.getX() + x1, target.getY() + y1, target.getZ() + z1));
                    if (Managers.PLAYER.checkRtx(rotation[0], rotation[1], (float) Math.sqrt(getSquaredRotateDistance()), getWallRange(), rayTrace.getValue())) return true;
                }
            }
        }
        return false;
    }

    public Entity findTarget() {
        List<LivingEntity> first_stage = new CopyOnWriteArrayList<>();
        for (Entity ent : mc.world.getEntities()) {
            if ((ent instanceof ShulkerBulletEntity || ent instanceof FireballEntity) && ent.isAlive() && isInRange(ent) && Projectiles.getValue()) return ent;
            if (skipEntity(ent) || !(ent instanceof LivingEntity)) continue;
            first_stage.add((LivingEntity) ent);
        }

        return switch (sort.getValue()) {
            case LowestDistance -> first_stage.stream().min(Comparator.comparing(e -> (mc.player.squaredDistanceTo(e.getPos())))).orElse(null);
            case HighestDistance -> first_stage.stream().max(Comparator.comparing(e -> (mc.player.squaredDistanceTo(e.getPos())))).orElse(null);
            case FOV -> first_stage.stream().min(Comparator.comparing(this::getFOVAngle)).orElse(null);
            case LowestHealth -> first_stage.stream().min(Comparator.comparing(e -> (e.getHealth() + e.getAbsorptionAmount()))).orElse(null);
            case HighestHealth -> first_stage.stream().max(Comparator.comparing(e -> (e.getHealth() + e.getAbsorptionAmount()))).orElse(null);
            case LowestDurability -> first_stage.stream().min(Comparator.comparing(e -> {
                float v = 0;
                for (ItemStack armor : e.getArmorItems())
                    if (armor != null && !armor.getItem().equals(Items.AIR))
                        v += ((armor.getMaxDamage() - armor.getDamage()) / (float) armor.getMaxDamage());
                return v;
            })).orElse(null);
            case HighestDurability -> first_stage.stream().max(Comparator.comparing(e -> {
                float v = 0;
                for (ItemStack armor : e.getArmorItems())
                    if (armor != null && !armor.getItem().equals(Items.AIR))
                        v += ((armor.getMaxDamage() - armor.getDamage()) / (float) armor.getMaxDamage());
                return v;
            })).orElse(null);
        };
    }

    private boolean skipEntity(Entity entity) {
        if (isBullet(entity)) return false;
        if (!(entity instanceof LivingEntity ent)) return true;
        if (ent.isDead() || !entity.isAlive()) return true;
        if (entity instanceof ArmorStandEntity) return true;
        if (entity instanceof CatEntity) return true;
        if (skipNotSelected(entity)) return true;
        if (!InteractionUtility.isVecInFOV(ent.getPos(), fov.getValue())) return true;

        if (entity instanceof PlayerEntity player) {
            if (ModuleManager.antiBot.isEnabled() && AntiBot.bots.contains(entity)) return true;
            if (player == mc.player || Managers.FRIEND.isFriend(player)) return true;
            if (player.isCreative() && ignoreCreative.getValue()) return true;
            if (player.getArmor() == 0 && ignoreNaked.getValue()) return true;
            if (player.isInvisible() && ignoreInvisible.getValue()) return true;
            if (player.getTeamColorValue() == mc.player.getTeamColorValue() && ignoreTeam.getValue() && mc.player.getTeamColorValue() != 16777215) return true;
        }

        return !isInRange(entity) || (entity.hasCustomName() && ignoreNamed.getValue());
    }

    private boolean isBullet(Entity entity) {
        return (entity instanceof ShulkerBulletEntity || entity instanceof FireballEntity) && entity.isAlive() && PlayerUtility.squaredDistanceFromEyes(entity.getPos()) < getSquaredRotateDistance() && Projectiles.getValue();
    }

    private boolean skipNotSelected(Entity entity) {
        if (entity instanceof SlimeEntity && !Slimes.getValue()) return true;
        if (entity instanceof HostileEntity he) {
            if (!hostiles.getValue()) return true;
            if (onlyAngry.getValue()) return !he.isAngryAt(mc.player);
        }
        if (entity instanceof PlayerEntity && !Players.getValue()) return true;
        if (entity instanceof VillagerEntity && !Villagers.getValue()) return true;
        if (entity instanceof MobEntity && !Mobs.getValue()) return true;
        return entity instanceof AnimalEntity && !Animals.getValue();
    }

    private float getFOVAngle(@NotNull LivingEntity e) {
        double difX = e.getX() - mc.player.getX();
        double difZ = e.getZ() - mc.player.getZ();
        float yaw = (float) MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(difZ, difX)) - 90.0);
        return Math.abs(yaw - MathHelper.wrapDegrees(mc.player.getYaw()));
    }

    public void pause() {
        pauseTimer.reset();
    }

    private boolean shouldRandomizeDelay() {
        return randomHitDelay.getValue() && (mc.player.isOnGround() || mc.player.fallDistance < 0.12f || mc.player.isSwimming() || mc.player.isFallFlying());
    }

    private boolean shouldRandomizeFallDistance() {
        return randomHitDelay.getValue() && !shouldRandomizeDelay();
    }

    public enum SprintMode {
        Rage, Legit, None
    }

    public enum RayTrace { OFF, OnlyTarget, AllEntities }
    public enum Sort { LowestDistance, HighestDistance, LowestHealth, HighestHealth, LowestDurability, HighestDurability, FOV }
    public enum Switch { Normal, None, Silent }
    public enum Resolver { Off, Advantage, Predictive, BackTrack }
    public enum Mode { Interact, Track, Grim, None }
    public enum AttackHand { MainHand, OffHand, None }
    public enum ESP { Off, PolarWare, NurikZapen, CelkaPasta, PolarWareV2 }
    public enum AccelerateOnHit { Off, Yaw, Pitch, Both }
    public enum WallsBypass { Off, V1, V2 }
}


public static class Position {
    private double x, y, z;
    private int ticks;

    public Position(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public boolean shouldRemove() {
        return ticks++ > ModuleManager.aura.backTicks.getValue();
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

            public double getZ() {
            return z;
        }
    }
}
