package fluid;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.client.CloudStatus;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import java.util.*;

public class Cheats {
    static final class Module {
        final String name, category; boolean on; float anim, hover;
        Module(String n, String c) { name = n; category = c; }
    }
    static final List<Module> MODULES = new ArrayList<>();
    static Module add(String n, String c) { Module m = new Module(n, c); MODULES.add(m); return m; }
    static final Module AURA = add("Kill Aura", "Combat"), FLY = add("Fly", "Movement"),
        SPEED = add("Speed", "Movement"), JUMP = add("Jump Boost", "Movement"),
        NOFALL = add("No Fall", "Player"), HASTE = add("Fast Mine", "Player"),
        BRIGHT = add("Fullbright", "Visual"), ESP = add("Mob ESP", "Visual"), TRIGGER = add("TriggerBot", "Combat"),
        TOTEM = add("Auto Totem", "Combat"), SPRINT = add("Auto Sprint", "Movement"),
        STEP = add("Step", "Movement"), REACH = add("Reach", "Player"), FPS = add("FPS Booster", "Client"),
        INSTA = add("Insta Kill", "Combat"), STRONG = add("Strength", "Combat"),
        NODELAY = add("No Attack Delay", "Combat"), GOD = add("God Mode", "Player"),
        NODARK = add("Anti Darkness", "Visual");
    static final Module SLOW = add("Slow Mobs", "Combat");
    static final Module WEAK = add("Weaken Mobs", "Combat");
    static final Module FIRE = add("Fire Aura", "Combat");
    static final Module NOKB = add("No Knockback", "Combat");
    static final Module BREATH = add("Water Breathing", "Movement");
    static final Module FEATHER = add("Slow Falling", "Movement");
    static final Module DOLPHIN = add("Fast Swim", "Movement");
    static final Module LAVA = add("Fire Immunity", "Player");
    static final Module HEAL = add("Auto Heal", "Player");
    static final Module FOOD = add("No Hunger", "Player");
    static final Module MAGNET = add("Item Magnet", "Player");
    static final Module XP = add("XP Farm", "Player");
    static final Module REPAIR = add("Auto Repair", "Player");
    static final Module DAY = add("Always Day", "World");
    static final Module SUN = add("Clear Weather", "World");
    static final Module CIRCLES = add("Jump Circles", "Visual"), TRAIL = add("Trail", "Visual"),
        TARGET = add("Target Ring", "Visual"), ITEMS = add("Item ESP", "Visual"),
        AURORA = add("Aura Orbit", "Visual"), COORDS = add("Coords HUD", "Visual");
    private boolean wasGround;
    private int ticks;
    private Runnable restore;
    private boolean wasFlying;

    void init() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private static void ring(Minecraft mc, ParticleOptions type, Entity at, double radius, double height, double speed) {
        for (int i = 0; i < 36; i++) {
            double a = Math.PI * 2 * i / 36, cos = Math.cos(a), sin = Math.sin(a);
            mc.level.addParticle(type, at.getX() + cos * radius, at.getY() + height, at.getZ() + sin * radius,
                cos * speed, 0, sin * speed);
        }
    }

    private void visuals(Minecraft mc) {
        var p = mc.player;
        ticks++;
        if (CIRCLES.on && wasGround && !p.onGround() && p.getDeltaMovement().y > 0)
            ring(mc, ParticleTypes.END_ROD, p, 0.4, 0.05 - p.getDeltaMovement().y, 0.12);
        wasGround = p.onGround();
        if (TRAIL.on && p.getDeltaMovement().horizontalDistanceSqr() > 0.001)
            mc.level.addParticle(ParticleTypes.END_ROD, p.getX(), p.getY() + 0.15, p.getZ(), 0, 0.01, 0);
        if (AURORA.on) {
            double a = ticks * 0.25;
            mc.level.addParticle(ParticleTypes.WITCH, p.getX() + Math.cos(a), p.getY() + 1 + Math.sin(a / 2) * 0.6,
                p.getZ() + Math.sin(a), 0, 0, 0);
        }
        if (ticks % 4 == 0) for (Entity e : mc.level.entitiesForRendering()) {
            if (TARGET.on && e instanceof Enemy && p.distanceTo(e) < 8)
                ring(mc, ParticleTypes.WITCH, e, e.getBbWidth(), 0.1, 0);
            if (ITEMS.on && e instanceof ItemEntity && p.distanceTo(e) < 32)
                mc.level.addParticle(ParticleTypes.END_ROD, e.getX(), e.getY() + 0.8, e.getZ(), 0, 0.08, 0);
        }
        if (COORDS.on) p.displayClientMessage(Component.literal(
            "XYZ " + p.blockPosition().toShortString() + "  |  " + mc.getFps() + " FPS"), true);
    }

    private static <T> void boost(java.util.List<Runnable> saved, OptionInstance<T> option, T value) {
        T old = option.get();
        saved.add(() -> option.set(old));
        option.set(value);
    }

    private void tick(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        // Cheats run in singleplayer only, never on servers or LAN-published worlds
        if (mc.player == null || server == null || server.isPublished()) return;

        var player = mc.player;
        if (FLY.on) { player.getAbilities().mayfly = true; wasFlying = true; }
        else if (wasFlying) {
            boolean keep = player.isCreative() || player.isSpectator();
            player.getAbilities().mayfly = keep;
            if (!keep) player.getAbilities().flying = false;
            wasFlying = false;
        }

        if (AURA.on && mc.screen == null && player.getAttackStrengthScale(0) >= 1) {
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e instanceof Enemy && e instanceof LivingEntity l && l.isAlive() && player.distanceTo(e) < (REACH.on ? 6 : 4)) {
                    mc.gameMode.attack(player, e);
                    player.swing(InteractionHand.MAIN_HAND);
                    break;
                }
            }
        }

        if (SPRINT.on && player.zza > 0 && !player.horizontalCollision) player.setSprinting(true);

        if (TRIGGER.on && mc.screen == null && player.getAttackStrengthScale(0) >= 1
                && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Enemy) {
            mc.gameMode.attack(player, hit.getEntity());
            player.swing(InteractionHand.MAIN_HAND);
        }

        var o = mc.options;
        if (FPS.on && restore == null) {
            var saved = new java.util.ArrayList<Runnable>();
            boost(saved, o.renderDistance(), 6);
            boost(saved, o.simulationDistance(), 5);
            boost(saved, o.entityDistanceScaling(), 0.5);
            boost(saved, o.biomeBlendRadius(), 0);
            boost(saved, o.entityShadows(), false);
            boost(saved, o.ambientOcclusion(), false);
            boost(saved, o.enableVsync(), false);
            boost(saved, o.framerateLimit(), 260);
            boost(saved, o.cloudStatus(), CloudStatus.OFF);
            restore = () -> saved.forEach(Runnable::run);
        } else if (!FPS.on && restore != null) { restore.run(); restore = null; }

        visuals(mc);
        UUID id = player.getUUID();
        server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp == null) return;
            sp.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(STEP.on ? 1.1 : 0.6);
            sp.getAttribute(Attributes.BLOCK_INTERACTION_RANGE).setBaseValue(REACH.on ? 12 : 4.5);
            sp.getAttribute(Attributes.ENTITY_INTERACTION_RANGE).setBaseValue(REACH.on ? 6 : 3);
            if (TOTEM.on && sp.getOffhandItem().isEmpty()) {
                var inv = sp.getInventory();
                for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(Items.TOTEM_OF_UNDYING)) {
                    sp.setItemInHand(InteractionHand.OFF_HAND, inv.getItem(i).split(1));
                    break;
                }
            }
            sp.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(INSTA.on ? 2000 : 1);
            sp.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(NODELAY.on ? 1024 : 4);
            if (STRONG.on) sp.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 40, 9, false, false));
            if (GOD.on) {
                sp.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 40, 4, false, false));
                sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 4, false, false));
            }
            if (NODARK.on) sp.removeEffect(MobEffects.DARKNESS);
            sp.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(NOKB.on ? 1 : 0);
            if (BREATH.on) sp.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 40, 0, false, false));
            if (FEATHER.on) sp.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false));
            if (DOLPHIN.on) sp.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 40, 0, false, false));
            if (LAVA.on) sp.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 40, 0, false, false));
            if (HEAL.on && sp.isAlive()) sp.setHealth(sp.getMaxHealth());
            if (FOOD.on) { sp.getFoodData().setFoodLevel(20); sp.getFoodData().setSaturation(20); }
            if (XP.on) sp.giveExperiencePoints(5);
            if (REPAIR.on) for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
                var stack = sp.getInventory().getItem(i);
                if (stack.isDamaged()) stack.setDamageValue(0);
            }
            if (MAGNET.on) for (ItemEntity item : sp.level().getEntitiesOfClass(ItemEntity.class, sp.getBoundingBox().inflate(12)))
                item.setPos(sp.getX(), sp.getY(), sp.getZ());
            if (SLOW.on || WEAK.on || FIRE.on) for (LivingEntity l : sp.level().getEntitiesOfClass(LivingEntity.class,
                    sp.getBoundingBox().inflate(16), x -> x instanceof Enemy)) {
                if (SLOW.on) l.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 4));
                if (WEAK.on) l.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 4));
                if (FIRE.on) l.setRemainingFireTicks(60);
            }
            if (DAY.on) server.overworld().setDayTime(6000);
            if (SUN.on) server.overworld().setWeatherParameters(6000, 0, false, false);
            if (NOFALL.on || FLY.on) sp.resetFallDistance();
            if (SPEED.on) sp.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, 3, false, false));
            if (JUMP.on) sp.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 40, 2, false, false));
            if (HASTE.on) sp.addEffect(new MobEffectInstance(MobEffects.HASTE, 40, 3, false, false));
            if (BRIGHT.on) sp.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false));
            if (ESP.on) for (LivingEntity l : sp.level().getEntitiesOfClass(LivingEntity.class,
                    sp.getBoundingBox().inflate(48), x -> x instanceof Enemy))
                l.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false));
        });
    }
}
