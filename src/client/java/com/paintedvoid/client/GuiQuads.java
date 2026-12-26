package com.paintedvoid.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.paintedvoid.client.mixin.DrawContextAccessor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.renderer.RenderPipelines;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2fc;
import org.joml.Vector2f;

/**
 * Coloured free-form quads for the 3D preview. Menus are no longer drawn straight away: the points
 * are collected here, then handed to the game as one element which it draws later.
 */
final class GuiQuads implements GuiElementRenderState {
    private record Point(float x, float y, int color) {}

    private final List<Point> points = new ArrayList<>();
    private final Matrix3x2fc pose;
    private float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;

    GuiQuads(Matrix3x2fc pose) {
        this.pose = pose;
    }

    void add(float[] p, int color) {
        Vector2f v = pose.transformPosition(p[0], p[1], new Vector2f());
        points.add(new Point(v.x, v.y, color));
        minX = Math.min(minX, v.x);
        minY = Math.min(minY, v.y);
        maxX = Math.max(maxX, v.x);
        maxY = Math.max(maxY, v.y);
    }

    void submit(GuiGraphics ctx) {
        if (!points.isEmpty()) ((DrawContextAccessor) ctx).paintedvoid$getGuiRenderState().submitGuiElement(this);
    }

    @Override
    public void buildVertices(VertexConsumer consumer) {
        for (Point p : points) consumer.addVertex(p.x, p.y, 0).setColor(p.color);
    }

    @Override
    public RenderPipeline pipeline() {
        return RenderPipelines.GUI;
    }

    @Override
    public TextureSetup textureSetup() {
        return TextureSetup.noTexture();
    }

    @Override
    public @Nullable ScreenRectangle scissorArea() {
        return null;
    }

    @Override
    public ScreenRectangle bounds() {
        int x = (int) Math.floor(minX), y = (int) Math.floor(minY);
        return new ScreenRectangle(x, y, (int) Math.ceil(maxX) - x, (int) Math.ceil(maxY) - y);
    }
}
