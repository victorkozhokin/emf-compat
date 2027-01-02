package strm.essentialemfcompat;

import com.mojang.blaze3d.vertex.VertexConsumer;

/** Ignore all channels unless a recorder overrides them. */
class EmptyVertices implements VertexConsumer {
    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        return this;
    }

    @Override
    public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        return this;
    }

    @Override
    public VertexConsumer setColor(int argb) {
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        return this;
    }

    // Added after 26.2. Older VertexConsumer interfaces do not declare this channel.
    public VertexConsumer setUv3(float u, float v) {
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        return this;
    }

    // Absent on 1.21.1.
    public VertexConsumer setLineWidth(float width) {
        return this;
    }
}
