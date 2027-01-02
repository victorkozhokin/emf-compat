package strm.essentialemfcompat;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.spongepowered.asm.util.Annotations;

import java.io.IOException;
import java.util.List;

/** Check the optional targets once, without loading the renderer or hard-coding intermediary names. */
final class EssentialTargets {
    static String missing() throws IOException {
        return missing(read("/gg/essential/cosmetics/EssentialModelRenderer.class", 0));
    }

    /** The hook that finds the wings (ModelInstanceMixin). */
    static boolean wingHookMissing() throws IOException {
        return read("/gg/essential/model/ModelInstance.class", ClassReader.SKIP_CODE).methods.stream()
                .noneMatch(m -> m.name.equals("render"))
                || (PlayerCosmetics.LIVE_PLAYER != null && read("/gg/essential/model/BedrockModel.class",
                        ClassReader.SKIP_CODE).methods.stream().noneMatch(m -> m.name.equals("render$render")));
    }

    /** The hook that tells the parts of the wings apart (BoneMixin). */
    static boolean boneHookMissing() throws IOException {
        return read("/gg/essential/model/Bone.class", ClassReader.SKIP_CODE).methods.stream()
                .noneMatch(m -> m.name.matches("render(-[\\w-]+)?"));
    }

    static String missing(ClassNode renderer) throws IOException {
        // Read the packaged annotations so that Loom's remapped selectors are checked too.
        var mixin = read("mixin/EssentialModelRendererMixin.class", ClassReader.SKIP_CODE);
        for (var handler : mixin.methods) {
            var wrap = Annotations.getVisible(handler, WrapMethod.class);
            if (wrap != null) {
                List<String> selectors = Annotations.getValue(wrap, "method");
                if (renderer.methods.stream().noneMatch(m -> selectors.contains(m.name + m.desc))) {
                    return "player layer submission";
                }
            }
            var operation = Annotations.getVisible(handler, WrapOperation.class);
            if (operation != null) {
                List<String> methods = Annotations.getValue(operation, "method");
                List<AnnotationNode> points = Annotations.getValue(operation, "at");
                String target = Annotations.getValue(points.get(0), "target");
                if (!calls(renderer, methods, target)) return "PlayerModel.setupAnim in render";
            }
        }
        return null;
    }

    private static boolean calls(ClassNode renderer, List<String> methods, String target) {
        for (var method : renderer.methods) {
            if (!methods.contains(method.name)) continue;
            for (var insn : method.instructions) {
                if (insn instanceof MethodInsnNode call
                        && target.equals("L" + call.owner + ";" + call.name + call.desc)) return true;
            }
        }
        return false;
    }

    private static ClassNode read(String path, int flags) throws IOException {
        try (var in = EssentialTargets.class.getResourceAsStream(path)) {
            if (in == null) throw new IOException("Missing " + path);
            var node = new ClassNode();
            new ClassReader(in).accept(node, flags | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return node;
        }
    }
}
