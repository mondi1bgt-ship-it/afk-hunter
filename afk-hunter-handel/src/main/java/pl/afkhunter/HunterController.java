package pl.afkhunter;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.EnderChestBlockEntity;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.*;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;

import java.util.List;

public class HunterController {
    public boolean enabled = false;
    public boolean allHostiles = true;
    public boolean targetZombie = true, targetSkeleton = true, targetSpider = true, targetCreeper = true;
    public boolean autoEat = true, collectDrops = true;
    public double range = 16.0;
    public int kills = 0;
    public String status = "Wyłączony";
    private LivingEntity target;
    private Entity itemTarget;
    private int attackDelay = 0;
    private int foodSlot = -1;
    private boolean eating = false;
    private boolean controlling = false;
    private LivingEntity lastHit;
    private boolean hasAim = false;
    private BlockPos chestPos;
    private Vec3d homePos;
    private boolean returning = false;
    private final Trader trader = new Trader(this);
    private int depositSlot, wait, travelTicks, openTicks;
    private float aimYaw, aimPitch;
    private long lastFrame = 0;

    // wywolywane co klatke: plynnie obraca glowe w strone celu
    public void smoothLook(MinecraftClient client) {
        long now = System.nanoTime();
        float dt = Math.min((now - lastFrame) / 1_000_000_000f, 0.05f);
        lastFrame = now;
        ClientPlayerEntity player = client.player;
        if (!enabled || !hasAim || player == null || client.currentScreen != null) return;

        float part = 1f - (float) Math.exp(-8f * dt);  // mniejsza liczba = wolniej
        float max = 270f * dt;                         // maks. stopni na sekunde
        float yawStep = MathHelper.clamp(MathHelper.wrapDegrees(aimYaw - player.getYaw()) * part, -max, max);
        float pitchStep = MathHelper.clamp((aimPitch - player.getPitch()) * part, -max, max);
        player.setYaw(player.getYaw() + yawStep);
        player.setPitch(player.getPitch() + pitchStep);
        player.setHeadYaw(player.getYaw());
    }

    // J: zapamietuje skrzynke, na ktora patrzysz, i miejsce, w ktorym stoisz
    public void setChest(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        if (client.crosshairTarget instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            BlockEntity be = client.world.getBlockEntity(hit.getBlockPos());
            if (be instanceof EnderChestBlockEntity) {
                trader.setEnderChest(hit.getBlockPos(), client.player.getPos());
                say(client, "Zapisano ender chest");
                return;
            }
            if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity) {
                chestPos = hit.getBlockPos();
                homePos = client.player.getPos();
                say(client, "Zapisano skrzynke i punkt powrotu");
                return;
            }
        }
        say(client, "Popatrz na skrzynke lub beczke i nacisnij jeszcze raz");
    }

    // N: NPC ze sklepem
    public void setNpc(MinecraftClient client) {
        say(client, trader.setNpc(client) ? "Zapisano NPC" : "Popatrz na NPC i nacisnij N");
    }

    // L: wroc teraz
    public void returnNow(MinecraftClient client) {
        if (trader.hasNpc()) {
            trader.start();
            enabled = true;
            return;
        }
        if (chestPos == null) {
            say(client, "Najpierw ustaw skrzynke (J)");
            return;
        }
        startReturn();
        enabled = true;
    }

    private void startReturn() {
        returning = true;
        depositSlot = -1;
        travelTicks = 0;
        openTicks = 0;
    }

    void say(MinecraftClient client, String text) {
        if (client.player != null) client.player.sendMessage(Text.literal("AFK Hunter: " + text), false);
    }

    private boolean goHome(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (trader.hasNpc()) return false;
        if (!returning && chestPos != null && player.getInventory().getEmptySlot() == -1) startReturn();
        if (!returning) return false;

        client.options.sprintKey.setPressed(false);
        double dx = homePos.x - player.getX(), dz = homePos.z - player.getZ();
        if (dx * dx + dz * dz > 1.5) {
            status = "Wracam do skrzynki";
            if (++travelTicks > 20 * 60) {
                say(client, "Nie moge dojsc do skrzynki, zatrzymuje bota");
                stop(client);
                return true;
            }
            aimAt(player, new Vec3d(homePos.x, player.getEyeY(), homePos.z));
            client.options.forwardKey.setPressed(isAimed(player, 45f));
            client.options.jumpKey.setPressed(player.horizontalCollision || player.isTouchingWater());
            return true;
        }

        client.options.forwardKey.setPressed(false);
        client.options.jumpKey.setPressed(false);
        status = "Otwieram skrzynke";
        Vec3d center = Vec3d.ofCenter(chestPos);
        aimAt(player, center);
        if (isAimed(player, 10f) && openTicks % 20 == 10) {
            client.interactionManager.interactBlock(player, Hand.MAIN_HAND,
                    new BlockHitResult(center, Direction.UP, chestPos, false));
        }
        if (++openTicks > 100) {
            say(client, "Nie moge otworzyc skrzynki, zatrzymuje bota");
            stop(client);
        }
        return true;
    }

    private void deposit(MinecraftClient client, GenericContainerScreenHandler handler) {
        status = "Odkladam przedmioty";
        if (wait > 0) { wait--; return; }
        wait = 3;
        if (depositSlot < 0) depositSlot = handler.getRows() * 9; // pierwszy slot gracza
        while (depositSlot < handler.slots.size()) {
            int slot = depositSlot++;
            ItemStack stack = handler.getSlot(slot).getStack();
            // zostaja: jedzenie, miecze, narzedzia i zbroja
            if (stack.isEmpty() || stack.get(DataComponentTypes.FOOD) != null
                    || stack.getItem() instanceof SwordItem || stack.isDamageable()) continue;
            client.interactionManager.clickSlot(handler.syncId, slot, 0, SlotActionType.QUICK_MOVE, client.player);
            return;
        }
        client.player.closeHandledScreen();
        returning = false;
        if (client.player.getInventory().getEmptySlot() == -1) {
            say(client, "Ekwipunek dalej pelny (skrzynka pelna?), zatrzymuje bota");
            stop(client);
        }
    }

    void aimAt(ClientPlayerEntity player, Vec3d pos) {
        Vec3d d = pos.subtract(player.getEyePos());
        aimYaw = (float) (MathHelper.atan2(d.z, d.x) * (180.0 / Math.PI)) - 90.0F;
        aimPitch = (float) -(MathHelper.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * (180.0 / Math.PI));
        hasAim = true;
    }

    public void tick(MinecraftClient client) {
        hasAim = false;
        if (client.player == null || client.world == null || client.interactionManager == null) {
            releaseMovement(client);
            status = "Brak świata";
            return;
        }
        if (lastHit != null && (lastHit.isDead() || lastHit.isRemoved())) {
            if (lastHit.isDead()) kills++;
            lastHit = null;
        }
        if (enabled && returning && client.player != null && client.currentScreen instanceof HandledScreen<?> screen
                && screen.getScreenHandler() instanceof GenericContainerScreenHandler handler) {
            deposit(client, handler);
            return;
        }
        if (enabled && client.player != null && trader.screenTick(client)) return;
        if (!enabled || client.currentScreen != null) {
            // puszczamy klawisze tylko raz, zeby nie blokowac gracza
            if (controlling) releaseMovement(client);
            if (!enabled) status = "Wyłączony";
            return;
        }
        controlling = true;

        ClientPlayerEntity player = client.player;
        if (autoEat && player.getHungerManager().getFoodLevel() <= 14 && eatIfPossible(client)) {
            client.options.forwardKey.setPressed(false);
            client.options.sprintKey.setPressed(false);
            client.options.jumpKey.setPressed(false);
            status = "Jedzenie";
            return;
        }
        if (eating) releaseMovement(client);
        if (trader.tick(client)) return;
        if (goHome(client)) return;
        if (attackDelay > 0) attackDelay--;

        target = findTarget(client, player);
        if (target != null) {
            itemTarget = null;
            status = "Cel: " + target.getName().getString();
            approachAndAttack(client, player, target);
            return;
        }

        if (collectDrops) {
            itemTarget = findItem(client, player);
            if (itemTarget != null) {
                status = "Zbieranie dropu";
                moveToward(player, itemTarget);
                return;
            }
        }
        releaseMovement(client);
        status = "Szukam mobów";
    }

    private LivingEntity findTarget(MinecraftClient client, ClientPlayerEntity player) {
        Box area = player.getBoundingBox().expand(range);
        List<LivingEntity> candidates = client.world.getEntitiesByClass(
                LivingEntity.class, area,
                e -> e.isAlive() && e != player && isSelected(e)
        );
        return candidates.stream()
                .filter(e -> MobVision.enabled || client.world.raycast(new net.minecraft.world.RaycastContext(
                        player.getEyePos(), e.getEyePos(),
                        net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                        net.minecraft.world.RaycastContext.FluidHandling.NONE, player
                )).getType() == net.minecraft.util.hit.HitResult.Type.MISS
                        || player.squaredDistanceTo(e) < 9.0)
                .min((a, b) -> Double.compare(player.squaredDistanceTo(a), player.squaredDistanceTo(b)))
                .orElse(null);
    }

    private boolean isSelected(LivingEntity e) {
        if (e instanceof EndermanEntity || e instanceof ZombifiedPiglinEntity) return false;
        if (allHostiles) return e instanceof Monster;
        return (targetZombie && e instanceof ZombieEntity)
                || (targetSkeleton && e instanceof AbstractSkeletonEntity)
                || (targetSpider && e instanceof SpiderEntity)
                || (targetCreeper && e instanceof CreeperEntity);
    }

    private Entity findItem(MinecraftClient client, ClientPlayerEntity player) {
        return client.world.getEntitiesByClass(ItemEntity.class, player.getBoundingBox().expand(8),
                        e -> e.isAlive() && !e.getStack().isEmpty())
                .stream().min((a, b) -> Double.compare(player.squaredDistanceTo(a), player.squaredDistanceTo(b)))
                .orElse(null);
    }

    private void approachAndAttack(MinecraftClient client, ClientPlayerEntity player, LivingEntity mob) {
        double distance = player.distanceTo(mob);
        face(player, mob);
        if (distance > 3.0) {
            moveToward(player, mob);
        } else {
            releaseMovement(client);
            if (attackDelay == 0 && player.canSee(mob) && isAimed(player, 20f) && player.getAttackCooldownProgress(0.5F) >= 0.9F) {
                client.interactionManager.attackEntity(player, mob);
                player.swingHand(Hand.MAIN_HAND);
                attackDelay = 10;
                lastHit = mob;
            }
        }
    }

    private void moveToward(ClientPlayerEntity player, Entity entity) {
        face(player, entity);
        MinecraftClient client = MinecraftClient.getInstance();
        client.options.forwardKey.setPressed(isAimed(player, 60f));
        client.options.sprintKey.setPressed(player.getHungerManager().getFoodLevel() > 6);
        client.options.jumpKey.setPressed(!player.isOnGround() || player.horizontalCollision);
    }

    private void face(ClientPlayerEntity player, Entity entity) {
        double dx = entity.getX() - player.getX();
        double dz = entity.getZ() - player.getZ();
        aimYaw = (float)(MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        double dy = entity.getBoundingBox().getCenter().y - player.getEyeY();
        aimPitch = (float) -(MathHelper.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * (180.0 / Math.PI));
        hasAim = true;
    }

    // czy glowa jest juz skierowana mniej wiecej na cel
    boolean isAimed(ClientPlayerEntity player, float limit) {
        return Math.abs(MathHelper.wrapDegrees(aimYaw - player.getYaw())) < limit;
    }

    private boolean eatIfPossible(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player.isUsingItem()) return true;
        for (int i = 0; i < 9; i++) {
            Item item = player.getInventory().getStack(i).getItem();
            if (isFood(item)) {
                if (foodSlot < 0) foodSlot = player.getInventory().selectedSlot;
                player.getInventory().selectedSlot = i;
                client.options.useKey.setPressed(true);
                eating = true;
                return true;
            }
        }
        status = "Brak jedzenia na pasku";
        return false;
    }

    private boolean isFood(Item item) {
        return item == Items.COOKED_BEEF || item == Items.COOKED_PORKCHOP
                || item == Items.COOKED_MUTTON || item == Items.COOKED_CHICKEN
                || item == Items.COOKED_RABBIT || item == Items.BREAD
                || item == Items.BAKED_POTATO || item == Items.COOKED_COD
                || item == Items.COOKED_SALMON || item == Items.GOLDEN_CARROT
                || item == Items.APPLE || item == Items.GOLDEN_APPLE;
    }

    private void releaseMovement(MinecraftClient client) {
        controlling = false;
        eating = false;
        client.options.forwardKey.setPressed(false);
        client.options.backKey.setPressed(false);
        client.options.leftKey.setPressed(false);
        client.options.rightKey.setPressed(false);
        client.options.jumpKey.setPressed(false);
        client.options.sprintKey.setPressed(false);
        client.options.useKey.setPressed(false);
        if (client.player != null) {
            if (foodSlot >= 0) {
                client.player.getInventory().selectedSlot = foodSlot;
                foodSlot = -1;
            }
        }
    }

    public void stop(MinecraftClient client) {
        returning = false;
        trader.reset();
        enabled = false;
        releaseMovement(client);
        target = null;
        itemTarget = null;
    }
}
