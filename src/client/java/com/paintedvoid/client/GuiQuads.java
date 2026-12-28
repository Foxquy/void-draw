package com.paintedvoid.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.paintedvoid.client.mixin.DrawContextAccessor;
import java.util.Arrays;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

/**
 * Lots of coloured shapes at once, for the 3D views and the flat canvas. Menus are no longer drawn straight away:
 * the points are collected here, then handed to the game as one element which it draws later. (Handing it every
 * pixel separately gets very slow, because it compares each new element with all the ones before it.) Anything
 * outside the given rectangle is cut off, so you can zoom in without the block covering the rest of the menu.
 */
final class GuiQuads implements GuiElementRenderState {
    private final Matrix3x2f pose;
    private final ScreenRectangle clip;
    private float[] points = new float[8 * 256]; // x, y of the four corners of each shape
    private int[] colors = new int[256];
    private int count;
    private float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;

    GuiQuads(GuiGraphicsExtractor ctx, int x, int y, int width, int height) {
        pose = new Matrix3x2f(ctx.pose());
        clip = new ScreenRectangle(x, y, width, height).transformAxisAligned(pose);
    }

    /** Four corners, going round either way. (The game skips shapes that go round clockwise, so those are turned over.) */
    void quad(float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy, int color) {
        if (count == colors.length) {
            points = Arrays.copyOf(points, points.length * 2);
            colors = Arrays.copyOf(colors, colors.length * 2);
        }
        boolean clockwise = (cx - ax) * (dy - by) - (cy - ay) * (dx - bx) > 0;
        int i = count * 8;
        put(i, ax, ay);
        put(i + 2, clockwise ? dx : bx, clockwise ? dy : by);
        put(i + 4, cx, cy);
        put(i + 6, clockwise ? bx : dx, clockwise ? by : dy);
        colors[count++] = color;
    }

    void rect(int x1, int y1, int x2, int y2, int color) {
        quad(x1, y1, x1, y2, x2, y2, x2, y1, color);
    }

    private void put(int i, float x, float y) {
        Vector2f v = pose.transformPosition(x, y, new Vector2f());
        points[i] = v.x;
        points[i + 1] = v.y;
        minX = Math.min(minX, v.x);
        minY = Math.min(minY, v.y);
        maxX = Math.max(maxX, v.x);
        maxY = Math.max(maxY, v.y);
    }

    void submit(GuiGraphicsExtractor ctx) {
        if (count > 0) ((DrawContextAccessor) ctx).paintedvoid$getGuiRenderState().addGuiElement(this);
    }

    @Override
    public void buildVertices(VertexConsumer consumer) {
        for (int i = 0; i < count * 4; i++) consumer.addVertex(points[i * 2], points[i * 2 + 1], 0).setColor(colors[i / 4]);
    }

    @Override
    public GuiPipeline pipeline() {
        return GuiPipeline.DEFAULT;
    }

    @Override
    public TextureSetup textureSetup() {
        return TextureSetup.noTexture();
    }

    @Override
    public ScreenRectangle scissorArea() {
        return clip;
    }

    /** The part of the screen this covers. The game uses it to work out what's on top of what. */
    @Override
    public @Nullable ScreenRectangle bounds() {
        int x = (int) Math.floor(minX), y = (int) Math.floor(minY);
        return new ScreenRectangle(x, y, (int) Math.ceil(maxX) - x, (int) Math.ceil(maxY) - y).intersection(clip);
    }
}
