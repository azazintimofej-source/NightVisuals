package fun.nightvisuals.render.shader;

import java.util.HashMap;
import java.util.Map;

public final class ShaderRegistry {

    private ShaderRegistry() {}

    private static final Map<String, ShaderLoader> cache = new HashMap<>();

    public static ShaderLoader get(String fragmentName) {
        return get(fragmentName, "vertex");
    }

    public static ShaderLoader get(String fragmentName, String vertexName) {
        String key = fragmentName + "|" + vertexName;
        ShaderLoader shader = cache.get(key);
        if (shader == null) {
            shader = new ShaderLoader(fragmentName, vertexName);
            cache.put(key, shader);
            if (!shader.isValid()) {
                System.err.println("[NV-Shader] Failed to load: " + fragmentName);
            } else {
                System.out.println("[NV-Shader] Loaded: " + fragmentName);
            }
        }
        return shader;
    }

    public static void reload() {
        System.out.println("[NV-Shader] Reloading " + cache.size() + " shaders...");
        cache.clear();
    }

    public static boolean isValid(String name) {
        ShaderLoader shader = cache.get(name + "|vertex");
        return shader != null && shader.isValid();
    }
}