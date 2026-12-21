package strm.essentialemfcompat;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import org.junit.jupiter.api.Test;
import strm.emfcompat.core.EMFCompatCore;

import static org.junit.jupiter.api.Assertions.*;

class CosmeticPoseTest {
    @Test
    void nestedSetupAndFailureRestoreTheRightPose() {
        var pose = new CosmeticPose();
        for (boolean slim : new boolean[]{false, true}) {
            var mesh = PlayerModel.createMesh(CubeDeformation.NONE, slim);
            var model = new PlayerModel(LayerDefinition.create(mesh, 64, 64).bakeRoot(), slim);
            var parts = model.allParts();
            for (int i = 0; i < parts.size(); i++) set(parts.get(i), i);

            var failure = new IllegalStateException("test");
            var thrown = assertThrows(IllegalStateException.class, () -> pose.runKeepingPose(model, () -> {
                for (var part : parts) set(part, 100);
                pose.runKeepingPose(model, model::resetPose);
                for (var part : parts) check(part, 100);
                throw failure;
            }));
            assertSame(failure, thrown);
            for (int i = 0; i < parts.size(); i++) check(parts.get(i), i);
            pose.runKeepingPose(model, model::resetPose);
            for (int i = 0; i < parts.size(); i++) check(parts.get(i), i);
        }
    }

    @Test
    void globalSwitchGatesCosmeticsWithoutChangingTheStoredSetting() {
        boolean previous = EMFCompatCore.isCompatEnabled();
        try {
            EMFCompatCore.setCompatEnabled(false);
            assertFalse(EssentialEMFCompatClient.cosmeticsFollowEmf());
            EMFCompatCore.setCompatEnabled(true);
            assertTrue(EssentialEMFCompatClient.cosmeticsFollowEmf());
        } finally {
            EMFCompatCore.setCompatEnabled(previous);
        }
    }

    private static void set(ModelPart p, int i) {
        p.x = i;
        p.y = i + 1;
        p.z = i + 2;
        p.xRot = i + 3;
        p.yRot = i + 4;
        p.zRot = i + 5;
        p.xScale = i + 6;
        p.yScale = i + 7;
        p.zScale = i + 8;
        p.visible = i % 2 == 0;
        p.skipDraw = i % 3 == 0;
    }

    private static void check(ModelPart p, int i) {
        assertArrayEquals(new float[]{i, i+1, i+2, i+3, i+4, i+5, i+6, i+7, i+8},
                new float[]{p.x, p.y, p.z, p.xRot, p.yRot, p.zRot, p.xScale, p.yScale, p.zScale});
        assertEquals(i % 2 == 0, p.visible);
        assertEquals(i % 3 == 0, p.skipDraw);
    }
}
