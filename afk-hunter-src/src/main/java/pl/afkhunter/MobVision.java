package pl.afkhunter;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class MobVision {
    public static boolean enabled = false;

    // linie od celownika do mobow w promieniu 100 kratek
    public static void renderTracers(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!enabled || client.world == null || client.player == null || context.matrixStack() == null) return;

        Camera camera = context.camera();
        Vec3d cam = camera.getPos();
        Vec3d start = Vec3d.fromPolar(camera.getPitch(), camera.getYaw());
        float delta = context.tickCounter().getTickDelta(false);
        Matrix4f matrix = context.matrixStack().peek().getPositionMatrix();

        BufferBuilder buffer = null;
        for (Entity e : client.world.getEntities()) {
            if (!(e instanceof Monster) || !e.isAlive() || client.player.distanceTo(e) > 100) continue;
            if (buffer == null) {
                buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
            }
            Vec3d end = e.getLerpedPos(delta).add(0, e.getHeight() / 2, 0).subtract(cam);
            buffer.vertex(matrix, (float) start.x, (float) start.y, (float) start.z).color(1f, 0.2f, 0.2f, 1f);
            buffer.vertex(matrix, (float) end.x, (float) end.y, (float) end.z).color(1f, 0.2f, 0.2f, 1f);
        }
        if (buffer == null) return;

        RenderSystem.disableDepthTest();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        BufferRenderer.drawWithGlobalProgram(buffer.end());
        RenderSystem.enableDepthTest();
    }
}
