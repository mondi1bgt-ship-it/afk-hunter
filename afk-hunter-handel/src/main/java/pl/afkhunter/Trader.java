package pl.afkhunter;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.*;

public class Trader {
    private static final int[] OFFERS = {10, 12, 14};   // zielona, niebieska, zlota
    private static final int INTERVAL = 20 * 60 * 10;   // co 10 minut

    private enum State { IDLE, TO_NPC, TO_EC }

    private final HunterController bot;
    private State state = State.IDLE;
    private UUID npc;
    private Vec3d npcStand, ecStand;
    private BlockPos ec;
    private int timer, wait, offer, clicks, travel, opening, slot;
    private Map<String, Integer> before;
    private final Set<String> goldKeys = new HashSet<>();

    Trader(HunterController bot) { this.bot = bot; }

    boolean hasNpc() { return npc != null; }

    void reset() { state = State.IDLE; }

    // N: zapamietuje NPC, na ktorego patrzysz
    boolean setNpc(MinecraftClient client) {
        if (client.player != null && client.crosshairTarget instanceof EntityHitResult hit) {
            npc = hit.getEntity().getUuid();
            npcStand = client.player.getPos();
            return true;
        }
        return false;
    }

    void setEnderChest(BlockPos pos, Vec3d stand) { ec = pos; ecStand = stand; }

    void start() { go(State.TO_NPC); timer = 0; }

    private void go(State next) {
        state = next;
        travel = opening = clicks = offer = wait = 0;
        slot = -1;
        before = null;
    }

    // chodzenie i otwieranie; true = handel w toku
    boolean tick(MinecraftClient client) {
        if (npc == null) return false;
        if (state == State.IDLE) {
            if (++timer < INTERVAL) return false;
            start();
        }
        ClientPlayerEntity player = client.player;
        Vec3d stand = state == State.TO_NPC ? npcStand : ecStand;
        client.options.sprintKey.setPressed(false);

        double dx = stand.x - player.getX(), dz = stand.z - player.getZ();
        if (dx * dx + dz * dz > 1.5) {
            bot.status = state == State.TO_NPC ? "Ide do NPC" : "Ide do ender chesta";
            bot.aimAt(player, new Vec3d(stand.x, player.getEyeY(), stand.z));
            client.options.forwardKey.setPressed(bot.isAimed(player, 45f));
            client.options.jumpKey.setPressed(player.horizontalCollision || player.isTouchingWater());
            if (++travel > 20 * 60) fail(client, "Nie moge dojsc do celu");
            return true;
        }
        client.options.forwardKey.setPressed(false);
        client.options.jumpKey.setPressed(false);

        if (state == State.TO_NPC) {
            Entity seller = null;
            for (Entity e : client.world.getEntities()) if (e.getUuid().equals(npc)) seller = e;
            if (seller == null) { fail(client, "Nie widze NPC, ustaw go jeszcze raz (N)"); return true; }
            bot.aimAt(player, seller.getBoundingBox().getCenter());
            if (bot.isAimed(player, 10f) && opening % 20 == 10) {
                client.interactionManager.interactEntityAtLocation(player, seller, new EntityHitResult(seller), Hand.MAIN_HAND);
                client.interactionManager.interactEntity(player, seller, Hand.MAIN_HAND);
            }
        } else {
            Vec3d center = Vec3d.ofCenter(ec);
            bot.aimAt(player, center);
            if (bot.isAimed(player, 10f) && opening % 20 == 10) {
                client.interactionManager.interactBlock(player, Hand.MAIN_HAND,
                        new BlockHitResult(center, Direction.UP, ec, false));
            }
        }
        if (++opening > 100) fail(client, "Nie moge otworzyc okna");
        return true;
    }

    // obsluga otwartego okna; true = to okno nalezy do bota
    boolean screenTick(MinecraftClient client) {
        if (state == State.IDLE || !(client.currentScreen instanceof HandledScreen<?> screen)
                || !(screen.getScreenHandler() instanceof GenericContainerScreenHandler handler)) return false;
        boolean shop = screen.getTitle().getString().contains("Sklep");
        if (shop != (state == State.TO_NPC)) return false;
        opening = 0;
        if (wait-- > 0) return true;
        wait = 10;
        if (shop) trade(client, handler); else store(client, handler);
        return true;
    }

    private void trade(MinecraftClient client, GenericContainerScreenHandler handler) {
        bot.status = "Wymieniam";
        if (before != null) {
            Map<String, Integer> now = snapshot(client.player);
            if (now.equals(before)) {
                offer++;                                   // nic sie nie zmienilo: za malo przedmiotow
            } else if (offer == 2) {
                now.forEach((key, count) -> {
                    if (count > before.getOrDefault(key, 0)) goldKeys.add(key);
                });
            }
        }
        if (offer >= OFFERS.length || ++clicks > 100) {
            client.player.closeHandledScreen();
            if (ec != null && !goldKeys.isEmpty()) go(State.TO_EC);
            else state = State.IDLE;
            return;
        }
        before = snapshot(client.player);
        client.interactionManager.clickSlot(handler.syncId, OFFERS[offer], 0, SlotActionType.PICKUP, client.player);
    }

    private void store(MinecraftClient client, GenericContainerScreenHandler handler) {
        bot.status = "Odkladam zlote skrzynki";
        if (slot < 0) slot = handler.getRows() * 9;
        while (slot < handler.slots.size()) {
            int i = slot++;
            ItemStack stack = handler.getSlot(i).getStack();
            if (stack.isEmpty() || !goldKeys.contains(key(stack))) continue;
            client.interactionManager.clickSlot(handler.syncId, i, 0, SlotActionType.QUICK_MOVE, client.player);
            return;
        }
        client.player.closeHandledScreen();
        state = State.IDLE;
    }

    private static String key(ItemStack stack) {
        return stack.getItem() + "|" + stack.getName().getString();
    }

    private static Map<String, Integer> snapshot(ClientPlayerEntity player) {
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty()) map.merge(key(stack), stack.getCount(), Integer::sum);
        }
        return map;
    }

    private void fail(MinecraftClient client, String why) {
        bot.say(client, why + ", zatrzymuje bota");
        bot.stop(client);
    }
}
