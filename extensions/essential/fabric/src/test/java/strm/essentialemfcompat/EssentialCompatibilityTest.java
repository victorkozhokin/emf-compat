package strm.essentialemfcompat;

import org.junit.jupiter.api.Test;
import strm.emfcompat.core.EMFCompatCore;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.*;

class EssentialCompatibilityTest {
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

    @Test
    void migrationPreservesExplicitValuesAndRunsOnlyOnce() {
        var options = new HashMap<String, Boolean>();
        assertFalse(EssentialEMFCompatClient.migrateEnabled(options));
        assertTrue(options.isEmpty());
        for (boolean old : new boolean[]{true, false}) {
            options.clear();
            options.put("essential.cosmetics", old);
            assertTrue(EssentialEMFCompatClient.migrateEnabled(options));
            assertEquals(old, options.get("essential.enabled"));
            options.put("essential.enabled", !old);
            assertFalse(EssentialEMFCompatClient.migrateEnabled(options));
            assertEquals(!old, options.get("essential.enabled"));
        }
    }

    @Test
    void detectsEitherMissingTargetAndIgnoresBridgeOverloads() throws IOException {
        var renderer = new ClassNode();
        var layer = new MethodNode();
        if (PlayerCosmetics.LIVE_PLAYER != null) {
            layer.name = "render";
            layer.desc = "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;"
                    + "ILnet/minecraft/client/player/AbstractClientPlayer;FFFFFF)V";
            renderer.methods.add(layer);
            assertNull(EssentialTargets.missing(renderer));
            layer.desc = layer.desc.replace("AbstractClientPlayer", "Entity");
            assertEquals("player layer submission", EssentialTargets.missing(renderer));
            return;
        }
        layer.name = "submit";
        layer.desc = "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;"
                + "ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V";
        renderer.methods.add(layer);
        var inner = new MethodNode();
        inner.name = "render";
        inner.desc = "()V";
        renderer.methods.add(inner);
        assertEquals("PlayerModel.setupAnim in render", EssentialTargets.missing(renderer));
        inner.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                "net/minecraft/client/model/player/PlayerModel", "setupAnim",
                "(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", false));
        assertNull(EssentialTargets.missing(renderer));
        layer.name = "render";
        assertNull(EssentialTargets.missing(renderer));
        layer.desc = layer.desc.replace("AvatarRenderState", "EntityRenderState");
        assertEquals("player layer submission", EssentialTargets.missing(renderer));
    }
}
