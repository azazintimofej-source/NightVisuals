package fun.nightvisuals.render.shader;

import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL20;
import org.lwjgl.system.MemoryStack;

import java.io.InputStream;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class ShaderLoader {

    private final int programId;
    private final Map<String, Integer> uniformLocations = new ConcurrentHashMap<>();

    private static boolean initialized = false;

    public ShaderLoader(String shaderName) {
        this(shaderName, "vertex");
    }

    public void unbind() {
        GL20.glUseProgram(0);
    }

    public ShaderLoader(String shaderName, String vertexName) {
        int vertexId   = loadShader(Identifier.of("nightvisuals", "shaders/" + vertexName + ".vsh"), GL20.GL_VERTEX_SHADER);
        int fragmentId = loadShader(Identifier.of("nightvisuals", "shaders/" + shaderName + ".fsh"), GL20.GL_FRAGMENT_SHADER);

        int pid = GL20.glCreateProgram();
        if (vertexId   != 0) GL20.glAttachShader(pid, vertexId);
        if (fragmentId != 0) GL20.glAttachShader(pid, fragmentId);

        GL20.glLinkProgram(pid);
        boolean linked = GL20.glGetProgrami(pid, GL20.GL_LINK_STATUS) != 0;
        if (!linked) {
            System.err.println("[NV-Shader] LINK ERROR [" + shaderName + "]: "
                    + GL20.glGetProgramInfoLog(pid, 4096));
        }

        if (vertexId   != 0) { GL20.glDetachShader(pid, vertexId);   GL20.glDeleteShader(vertexId);   }
        if (fragmentId != 0) { GL20.glDetachShader(pid, fragmentId); GL20.glDeleteShader(fragmentId); }

        if (vertexId == 0 || fragmentId == 0 || !linked) {
            GL20.glDeleteProgram(pid);
            this.programId = 0;
        } else {
            this.programId = pid;
        }
    }

    public boolean isValid() { return programId != 0; }
    public int getProgramId() { return programId; }

    public void bind() {
        if (programId != 0) GL20.glUseProgram(programId);
    }

    public void setMatrix4(String name, Matrix4f matrix) {
        if (programId == 0) return;
        int loc = getLocation(name);
        if (loc == -1) return;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer buf = stack.mallocFloat(16);
            matrix.get(buf);
            GL20.glUniformMatrix4fv(loc, false, buf);
        }
    }

    public void setUniform(String name, float... args) {
        if (programId == 0) return;
        int loc = getLocation(name);
        if (loc == -1) return;
        switch (args.length) {
            case 1 -> GL20.glUniform1f(loc, args[0]);
            case 2 -> GL20.glUniform2f(loc, args[0], args[1]);
            case 3 -> GL20.glUniform3f(loc, args[0], args[1], args[2]);
            case 4 -> GL20.glUniform4f(loc, args[0], args[1], args[2], args[3]);
        }
    }

    public void setUniformInt(String name, int value) {
        if (programId == 0) return;
        int loc = getLocation(name);
        if (loc == -1) return;
        GL20.glUniform1i(loc, value);
    }

    private int getLocation(String name) {
        return uniformLocations.computeIfAbsent(name, n -> GL20.glGetUniformLocation(programId, n));
    }

    private int loadShader(Identifier id, int type) {
        try {
            Optional<Resource> resource = MinecraftClient.getInstance().getResourceManager().getResource(id);
            if (resource.isEmpty()) {
                System.err.println("[NV-Shader] Resource not found: " + id);
                return 0;
            }

            String source;
            try (InputStream is = resource.get().getInputStream()) {
                source = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }

            if (source.length() < 8192) {
                source = source + "\n" + " ".repeat(8192 - source.length());
            }

            int shaderId = GL20.glCreateShader(type);
            GL20.glShaderSource(shaderId, source);
            GL20.glCompileShader(shaderId);

            if (GL20.glGetShaderi(shaderId, GL20.GL_COMPILE_STATUS) == 0) {
                System.err.println("[NV-Shader] Compile error [" + id + "]: "
                        + GL20.glGetShaderInfoLog(shaderId, 4096));
                GL20.glDeleteShader(shaderId);
                return 0;
            }
            return shaderId;
        } catch (Exception e) {
            System.err.println("[NV-Shader] Failed to load: " + id);
            e.printStackTrace();
            return 0;
        }
    }

    public static void init() {
        if (initialized) return;
        initialized = true;

        ShaderRegistry.get("rect");
        ShaderRegistry.get("glow");
        ShaderRegistry.get("circle", "circle");
        ShaderRegistry.get("move/move", "move/move");
        ShaderRegistry.get("jump/jump", "jump/jump");
        ShaderRegistry.get("particles/particles", "particles/particles");

        String dir = "bloom/blockoverlay/";
        String vert = dir + "blockoverlay";
        ShaderRegistry.get(dir + "plasma",  vert);
        ShaderRegistry.get(dir + "plasma2", vert);
        ShaderRegistry.get(dir + "pulse",   vert);
        ShaderRegistry.get(dir + "neon",    vert);
        ShaderRegistry.get(dir + "galaxy",  vert);
        ShaderRegistry.get(dir + "waves",   vert);
        ShaderRegistry.get(dir + "stars",   vert);

        ShaderRegistry.get(dir + "blockoverlay_bloom_blur");
        ShaderRegistry.get(dir + "blockoverlay_bloom_composite");
        GL20.glUseProgram(0);

        System.out.println("[NV-Shader] All shaders initialized");
    }
}