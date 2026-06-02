package net.arm.client.render;

import net.arm.client.ArmEventClient;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

public class WorldMarkerRenderer {

    private static final double MAX_RENDER_DISTANCE = 5.0;
    private static final double MIN_RENDER_DISTANCE = 4.0;
    private static final double FADE_START_DISTANCE = 5.0;

    public static void render(WorldRenderContext context, java.util.List<ArmEventClient.Marker> markers) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;

        MatrixStack matrices = context.matrixStack();
        TextRenderer textRenderer = client.textRenderer;

        float cameraYaw = client.gameRenderer.getCamera().getYaw();
        float cameraPitch = client.gameRenderer.getCamera().getPitch();

        double camX = context.camera().getPos().x;
        double camY = context.camera().getPos().y;
        double camZ = context.camera().getPos().z;

        for (ArmEventClient.Marker marker : markers) {
            double mx, my, mz;
            try {
                mx = Double.parseDouble(marker.x);
                my = Double.parseDouble(marker.y);
                mz = Double.parseDouble(marker.z);
            } catch (NumberFormatException e) {
                continue;
            }

            double dx = mx - camX;
            double dy = (my + 1.5) - camY;
            double dz = mz - camZ;

            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

            if (distance < MIN_RENDER_DISTANCE) continue;

            float alpha = 1.0f;
            if (distance < FADE_START_DISTANCE) {
                alpha = (float) ((distance - MIN_RENDER_DISTANCE) / (FADE_START_DISTANCE - MIN_RENDER_DISTANCE));
            }
            int alphaBits = ((int) (alpha * 255)) << 24;

            double renderX = dx;
            double renderY = dy;
            double renderZ = dz;

            float scale = (float) (0.01f * (distance * 0.11f + 2.5f));

            if (distance > MAX_RENDER_DISTANCE) {
                renderX = (dx / distance) * MAX_RENDER_DISTANCE;
                renderY = (dy / distance) * MAX_RENDER_DISTANCE;
                renderZ = (dz / distance) * MAX_RENDER_DISTANCE;

                scale = scale * (float)(MAX_RENDER_DISTANCE / distance);
            }

            if (scale > 0.5f) scale = 0.5f;

            scale *= ArmEventClient.config.markerScale;

            String nameText = marker.name;
            String distText = String.format("%.1fм", distance);

            int markerColor = (marker.color & 0x00FFFFFF) | alphaBits;
            int textColor = (0xFFFFFF & 0x00FFFFFF) | alphaBits;

            matrices.push();

            matrices.translate(renderX, renderY, renderZ);

            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-cameraYaw));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(cameraPitch));

            matrices.scale(-scale, -scale, scale);

            Matrix4f posMatrix = matrices.peek().getPositionMatrix();

            textRenderer.draw(
                    nameText,
                    -textRenderer.getWidth(nameText) / 2f,
                    -10,
                    markerColor,
                    false,
                    posMatrix,
                    context.consumers(),
                    TextRenderer.TextLayerType.POLYGON_OFFSET,
                    0,
                    15728880
            );

            textRenderer.draw(
                    distText,
                    -textRenderer.getWidth(distText) / 2f,
                    0,
                    textColor,
                    false,
                    posMatrix,
                    context.consumers(),
                    TextRenderer.TextLayerType.POLYGON_OFFSET,
                    0,
                    15728880
            );

            matrices.pop();
        }
    }
}