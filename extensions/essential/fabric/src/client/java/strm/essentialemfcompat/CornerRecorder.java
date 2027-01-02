package strm.essentialemfcompat;

import com.mojang.blaze3d.vertex.VertexConsumer;

import java.util.Arrays;

/** Takes the place of the game's vertex buffer and keeps the positions only. */
final class CornerRecorder extends EmptyVertices {
    float[] xyz = new float[3 * 512];
    int count;

    void clear() {
        count = 0;
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        int at = count * 3;
        if (at + 3 > xyz.length) xyz = Arrays.copyOf(xyz, xyz.length * 2);
        xyz[at] = x;
        xyz[at + 1] = y;
        xyz[at + 2] = z;
        count++;
        return this;
    }
}
