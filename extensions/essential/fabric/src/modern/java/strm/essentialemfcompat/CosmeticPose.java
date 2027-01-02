package strm.essentialemfcompat;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;

import java.util.List;

/** Scratch storage for one Essential cosmetics renderer. No player or model references survive a draw. */
public final class CosmeticPose {
    private float[] values = new float[0];
    private boolean[] flags = new boolean[0];
    private boolean inUse;

    /** Restore the same parts that Model.resetPose walks, even if a nested render or setup fails. */
    public void runKeepingPose(PlayerModel model, Runnable setupAnim) {
        if (inUse) {
            new CosmeticPose().runKeepingPose(model, setupAnim);
            return;
        }
        List<ModelPart> parts = model.allParts();
        int count = parts.size();
        if (values.length < count * 9) {
            values = new float[count * 9];
            flags = new boolean[count * 2];
        }
        for (int i = 0; i < count; i++) {
            ModelPart part = parts.get(i);
            int v = i * 9;
            values[v] = part.x;
            values[v + 1] = part.y;
            values[v + 2] = part.z;
            values[v + 3] = part.xRot;
            values[v + 4] = part.yRot;
            values[v + 5] = part.zRot;
            values[v + 6] = part.xScale;
            values[v + 7] = part.yScale;
            values[v + 8] = part.zScale;
            flags[i * 2] = part.visible;
            flags[i * 2 + 1] = part.skipDraw;
        }

        inUse = true;
        try {
            setupAnim.run();
        } finally {
            inUse = false;
            for (int i = 0; i < count; i++) {
                ModelPart part = parts.get(i);
                int v = i * 9;
                part.x = values[v];
                part.y = values[v + 1];
                part.z = values[v + 2];
                part.xRot = values[v + 3];
                part.yRot = values[v + 4];
                part.zRot = values[v + 5];
                part.xScale = values[v + 6];
                part.yScale = values[v + 7];
                part.zScale = values[v + 8];
                part.visible = flags[i * 2];
                part.skipDraw = flags[i * 2 + 1];
            }
        }
    }
}
