package fun.nightvisuals.render.effects.blockoverlay;

import com.mojang.blaze3d.systems.RenderSystem;
import fun.nightvisuals.module.visuals.BlockOverlay;
import fun.nightvisuals.render.shader.BlockOverlayShaderRenderer;
import net.minecraft.client.render.*;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.awt.Color;
import java.nio.FloatBuffer;

import static fun.nightvisuals.render.effects.blockoverlay.BlockOverlayUtils.*;

public class BlockOverlayModes {

    private int cachedVao = 0;
    private int cachedVbo = 0;

    public void drawTessBoxRaw(Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, int res, float offX, float offY, float offZ) {
        float sx = x1 - x0, sy = y1 - y0, sz = z1 - z0;
        int totalTris = 6 * res * res * 2;
        int totalVerts = totalTris * 3;
        float[] data = new float[totalVerts * 10];
        int idx = 0;

        for (int face = 0; face < 6; face++) {
            for (int i = 0; i < res; i++) {
                for (int j = 0; j < res; j++) {
                    float u0 = (float) i / res, u1 = (float) (i + 1) / res;
                    float v0 = (float) j / res, v1 = (float) (j + 1) / res;
                    float[] p00 = fp(face, x0, y0, z0, sx, sy, sz, u0, v0);
                    float[] p10 = fp(face, x0, y0, z0, sx, sy, sz, u1, v0);
                    float[] p11 = fp(face, x0, y0, z0, sx, sy, sz, u1, v1);
                    float[] p01 = fp(face, x0, y0, z0, sx, sy, sz, u0, v1);

                    for (float[] c : new float[][]{p00, p10, p11}) {
                        data[idx++] = c[0]; data[idx++] = c[1]; data[idx++] = c[2];
                        data[idx++] = c[0] + offX; data[idx++] = c[1] + offY; data[idx++] = c[2] + offZ;
                        data[idx++] = 1f; data[idx++] = 1f; data[idx++] = 1f; data[idx++] = 1f;
                    }
                    for (float[] c : new float[][]{p00, p11, p01}) {
                        data[idx++] = c[0]; data[idx++] = c[1]; data[idx++] = c[2];
                        data[idx++] = c[0] + offX; data[idx++] = c[1] + offY; data[idx++] = c[2] + offZ;
                        data[idx++] = 1f; data[idx++] = 1f; data[idx++] = 1f; data[idx++] = 1f;
                    }
                }
            }
        }

        if (cachedVao == 0) {
            cachedVao = GL30.glGenVertexArrays();
            cachedVbo = GL15.glGenBuffers();
        }

        int prevVao = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        int prevVbo = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);

        GL30.glBindVertexArray(cachedVao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, cachedVbo);

        FloatBuffer buf = org.lwjgl.BufferUtils.createFloatBuffer(data.length);
        buf.put(data).flip();
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, buf, GL15.GL_STREAM_DRAW);

        int stride = 40;
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, stride, 0);
        GL20.glEnableVertexAttribArray(1);
        GL20.glVertexAttribPointer(1, 3, GL11.GL_FLOAT, false, stride, 12);
        GL20.glEnableVertexAttribArray(2);
        GL20.glVertexAttribPointer(2, 4, GL11.GL_FLOAT, false, stride, 24);

        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, totalVerts);

        GL20.glDisableVertexAttribArray(0);
        GL20.glDisableVertexAttribArray(1);
        GL20.glDisableVertexAttribArray(2);
        GL30.glBindVertexArray(prevVao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, prevVbo);
    }

    private void applyShader(BlockOverlayShaderRenderer shaders, int prog, float time, Color c1, Color c2, float inten, float fill, float scale, float x0, float y0, float z0, float x1, float y1, float z1, float offX, float offY, float offZ, Matrix4f m) {
        RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL20.glUseProgram(prog);
        Matrix4f combinedMV = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(m);
        shaders.applyMatrices(prog, combinedMV, RenderSystem.getProjectionMatrix());
        shaders.applyOverlayUniforms(prog, time, c1, c2, inten, fill, scale, x0 + offX, y0 + offY, z0 + offZ, x1 + offX, y1 + offY, z1 + offZ);
    }

    public void renderPlasma(Tessellator ts, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float time, Color c1, Color c2, float inten, float fill, float outline, float scale, int prog, BlockOverlayShaderRenderer shaders, float offX, float offY, float offZ) {
        float r1 = c1.getRed()/255f, g1 = c1.getGreen()/255f, b1 = c1.getBlue()/255f;
        float r2 = c2.getRed()/255f, g2 = c2.getGreen()/255f, b2 = c2.getBlue()/255f;
        float bodyInten = Math.min(1.0f, inten * 1.7f);

        if (prog != 0 && fill > 0.01f) {
            applyShader(shaders, prog, time, c1, c2, bodyInten, fill, scale, x0, y0, z0, x1, y1, z1, offX, offY, offZ, m);
            drawTessBoxRaw(m, x0, y0, z0, x1, y1, z1, 8, offX, offY, offZ);
            GL20.glUseProgram(0);
        } else if (fill > 0.01f) {
            float sx = x1-x0, sy = y1-y0, sz = z1-z0;
            int res = 8;
            BufferBuilder b = ts.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
            for (int face = 0; face < 6; face++) {
                for (int i = 0; i < res; i++) {
                    for (int j = 0; j < res; j++) {
                        float u0 = (float)i/res, u1 = (float)(i+1)/res;
                        float v0 = (float)j/res, v1 = (float)(j+1)/res;
                        float[][] uvs = {{u0,v0},{u1,v0},{u1,v1},{u0,v1}};
                        for (float[] uv : uvs) {
                            float[] p = fp(face, x0, y0, z0, sx, sy, sz, uv[0], uv[1]);
                            float lx = (p[0]-x0)/sx, ly = (p[1]-y0)/sy, lz = (p[2]-z0)/sz;
                            float pl = cpuPlasma(lx*4*scale, ly*4*scale, lz*4*scale, time);
                            float t = smoothstep(0.15f, 0.85f, pl);
                            b.vertex(m, p[0], p[1], p[2]).color(r1+(r2-r1)*t, g1+(g2-g1)*t, b1+(b2-b1)*t, Math.min((0.18f+t*0.58f)*bodyInten*fill, 0.85f));
                        }
                    }
                }
            }
            BufferRenderer.drawWithGlobalProgram(b.end());
        }

        if (outline > 0.01f) {
            RenderSystem.enableBlend();
            float pl = BlockOverlay.outlineBlink.get() ? cpuPlasma((x0+x1)*0.5f*2f, (y0+y1)*0.5f*2f, (z0+z1)*0.5f*2f, time) : 0.5f;
            float bm = outlineBlinkMul(time);
            float er = r1+(r2-r1)*pl, eg = g1+(g2-g1)*pl, eb = b1+(b2-b1)*pl;
            drawGlowEdges(ts, m, x0, y0, z0, x1, y1, z1, er, eg, eb, outline*inten*bm, BlockOverlay.lineW.getFloat(), 2);
            RenderSystem.defaultBlendFunc();
        }
    }

    public void renderPlasma2(Tessellator ts, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float time, Color c1, Color c2, float inten, float fill, float outline, float scale, int prog, BlockOverlayShaderRenderer shaders, float offX, float offY, float offZ) {
        float r1 = c1.getRed()/255f, g1 = c1.getGreen()/255f, b1 = c1.getBlue()/255f;
        float r2 = c2.getRed()/255f, g2 = c2.getGreen()/255f, b2 = c2.getBlue()/255f;
        float bodyInten = Math.min(1.0f, inten * 1.75f);

        if (prog != 0 && fill > 0.01f) {
            applyShader(shaders, prog, time, c1, c2, bodyInten, fill, scale, x0, y0, z0, x1, y1, z1, offX, offY, offZ, m);
            drawTessBoxRaw(m, x0, y0, z0, x1, y1, z1, 8, offX, offY, offZ);
            GL20.glUseProgram(0);
        } else if (fill > 0.01f) {
            BufferBuilder b = ts.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
            drawFaces(b, m, x0, y0, z0, x1, y1, z1, r1, g1, b1, 0.45f*bodyInten*fill);
            BufferRenderer.drawWithGlobalProgram(b.end());
        }

        if (outline > 0.01f) {
            RenderSystem.enableBlend();
            float bm = outlineBlinkMul(time);
            float cm = outlineColorMix(time);
            float cr = r1+(r2-r1)*cm, cg = g1+(g2-g1)*cm, cb = b1+(b2-b1)*cm;
            drawGlowEdges(ts, m, x0, y0, z0, x1, y1, z1, cr, cg, cb, outline*inten*bm, BlockOverlay.lineW.getFloat(), 2);
            RenderSystem.defaultBlendFunc();
        }
    }

    public void renderPulse(Tessellator ts, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float time, Color c1, Color c2, float inten, float fill, float outline, float scale, int prog, BlockOverlayShaderRenderer shaders, float offX, float offY, float offZ) {
        float r1 = c1.getRed()/255f, g1 = c1.getGreen()/255f, b1 = c1.getBlue()/255f;
        float r2 = c2.getRed()/255f, g2 = c2.getGreen()/255f, b2 = c2.getBlue()/255f;
        float pulse = (float)(Math.sin(time*2.8)*0.5+0.5)*0.6f + (float)(Math.sin(time*4.1+1.2)*0.5+0.5)*0.4f;
        float pe = pulse * 0.03f;
        float px0=x0-pe, py0=y0-pe, pz0=z0-pe, px1=x1+pe, py1=y1+pe, pz1=z1+pe;

        if (prog != 0 && fill > 0.01f) {
            applyShader(shaders, prog, time, c1, c2, inten, fill, scale, x0, y0, z0, x1, y1, z1, offX, offY, offZ, m);
            drawTessBoxRaw(m, x0, y0, z0, x1, y1, z1, 8, offX, offY, offZ);
            GL20.glUseProgram(0);
        } else if (fill > 0.01f) {
            float cr = r1+(r2-r1)*pulse, cg = g1+(g2-g1)*pulse, cb = b1+(b2-b1)*pulse;
            BufferBuilder b = ts.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
            drawFaces(b, m, px0, py0, pz0, px1, py1, pz1, cr, cg, cb, Math.min((0.15f+pulse*0.25f)*inten*fill, 0.85f));
            BufferRenderer.drawWithGlobalProgram(b.end());
        }

        if (outline > 0.01f) {
            RenderSystem.enableBlend();
            float bm = outlineBlinkMul(time);
            float pmix = BlockOverlay.outlineBlink.get() ? pulse : 0.5f;
            float cr = r1+(r2-r1)*pmix, cg = g1+(g2-g1)*pmix, cb = b1+(b2-b1)*pmix;
            drawGlowEdges(ts, m, px0, py0, pz0, px1, py1, pz1, cr, cg, cb, (0.5f+pulse*0.5f)*inten*outline*bm, BlockOverlay.lineW.getFloat()+pulse*1.4f, 2);
            RenderSystem.defaultBlendFunc();
        }
    }

    public void renderNeon(Tessellator ts, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float time, Color c1, Color c2, float inten, float fill, float outline, float scale, int prog, BlockOverlayShaderRenderer shaders, float offX, float offY, float offZ) {
        float r1 = c1.getRed()/255f, g1 = c1.getGreen()/255f, b1 = c1.getBlue()/255f;
        float r2 = c2.getRed()/255f, g2 = c2.getGreen()/255f, b2 = c2.getBlue()/255f;

        if (prog != 0 && fill > 0.01f) {
            applyShader(shaders, prog, time, c1, c2, inten, fill, scale, x0, y0, z0, x1, y1, z1, offX, offY, offZ, m);
            drawTessBoxRaw(m, x0, y0, z0, x1, y1, z1, 8, offX, offY, offZ);
            GL20.glUseProgram(0);
        } else if (fill > 0.01f) {
            BufferBuilder b = ts.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
            drawFaces(b, m, x0, y0, z0, x1, y1, z1, 0, 0, 0, 0.2f*inten*fill);
            BufferRenderer.drawWithGlobalProgram(b.end());
        }

        if (outline > 0.01f) {
            RenderSystem.enableBlend();
            float bm = outlineBlinkMul(time);
            float[] ws = {BlockOverlay.lineW.getFloat()*5f, BlockOverlay.lineW.getFloat()*3f, BlockOverlay.lineW.getFloat()*1.5f, BlockOverlay.lineW.getFloat()};
            float[] as = {0.06f, 0.18f, 0.45f, 0.9f};
            for (int layer = 0; layer < 4; layer++) {
                drawSegEdges(ts, m, x0, y0, z0, x1, y1, z1, time, r1, g1, b1, r2, g2, b2, as[layer]*inten*outline*bm, ws[layer], 18);
            }
            RenderSystem.defaultBlendFunc();
        }
    }

    public void renderGalaxy(Tessellator ts, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float time, Color c1, Color c2, float inten, float fill, float outline, float scale, int prog, BlockOverlayShaderRenderer shaders, float offX, float offY, float offZ) {
        float r1 = c1.getRed()/255f, g1 = c1.getGreen()/255f, b1 = c1.getBlue()/255f;
        float r2 = c2.getRed()/255f, g2 = c2.getGreen()/255f, b2 = c2.getBlue()/255f;

        if (prog != 0 && fill > 0.01f) {
            applyShader(shaders, prog, time, c1, c2, inten, fill, scale, x0, y0, z0, x1, y1, z1, offX, offY, offZ, m);
            drawTessBoxRaw(m, x0, y0, z0, x1, y1, z1, 8, offX, offY, offZ);
            GL20.glUseProgram(0);
        } else if (fill > 0.01f) {
            BufferBuilder b = ts.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
            drawFaces(b, m, x0, y0, z0, x1, y1, z1, 0.01f, 0, 0.02f, 0.5f*inten*fill);
            BufferRenderer.drawWithGlobalProgram(b.end());
        }

        if (outline > 0.01f) {
            RenderSystem.enableBlend();
            float bm = outlineBlinkMul(time);
            RenderSystem.lineWidth(BlockOverlay.lineW.getFloat() * 0.5f);
            RenderSystem.setShader(net.minecraft.client.gl.ShaderProgramKeys.POSITION_COLOR);
            BufferBuilder b = ts.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
            float em = outlineColorMix(time);
            drawEdges(b, m, x0, y0, z0, x1, y1, z1, r1+(r2-r1)*em, g1+(g2-g1)*em, b1+(b2-b1)*em, (0.15f+0.2f)*inten*outline*bm);
            BufferRenderer.drawWithGlobalProgram(b.end());
        }
        RenderSystem.defaultBlendFunc();
    }

    public void renderWaves(Tessellator ts, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float time, Color c1, Color c2, float inten, float fill, float outline, float scale, int prog, BlockOverlayShaderRenderer shaders, float offX, float offY, float offZ) {
        float r1 = c1.getRed()/255f, g1 = c1.getGreen()/255f, b1 = c1.getBlue()/255f;
        float r2 = c2.getRed()/255f, g2 = c2.getGreen()/255f, b2 = c2.getBlue()/255f;
        float bodyInten = Math.min(1.0f, inten * 1.55f);

        if (prog != 0 && fill > 0.01f) {
            applyShader(shaders, prog, time, c1, c2, bodyInten, fill, scale, x0, y0, z0, x1, y1, z1, offX, offY, offZ, m);
            drawTessBoxRaw(m, x0, y0, z0, x1, y1, z1, 8, offX, offY, offZ);
            GL20.glUseProgram(0);
        } else if (fill > 0.01f) {
            BufferBuilder b = ts.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
            drawFaces(b, m, x0, y0, z0, x1, y1, z1, r1, g1, b1, 0.3f*bodyInten*fill);
            BufferRenderer.drawWithGlobalProgram(b.end());
        }

        if (outline > 0.01f) {
            float bm = outlineBlinkMul(time);
            float w = outlineColorMix(time);
            RenderSystem.enableBlend();
            drawGlowEdges(ts, m, x0, y0, z0, x1, y1, z1, r1+(r2-r1)*w, g1+(g2-g1)*w, b1+(b2-b1)*w, 0.5f*inten*outline*bm, BlockOverlay.lineW.getFloat(), 2);
            RenderSystem.defaultBlendFunc();
        }
    }

    public void renderStars(Tessellator ts, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float time, Color c1, Color c2, float inten, float fill, float outline, float scale, int prog, BlockOverlayShaderRenderer shaders, float offX, float offY, float offZ) {
        float r1 = c1.getRed()/255f, g1 = c1.getGreen()/255f, b1 = c1.getBlue()/255f;
        float r2 = c2.getRed()/255f, g2 = c2.getGreen()/255f, b2 = c2.getBlue()/255f;
        float sx = x1-x0, sy = y1-y0, sz = z1-z0;

        if (prog != 0 && fill > 0.01f) {
            applyShader(shaders, prog, time, c1, c2, inten, fill, scale, x0, y0, z0, x1, y1, z1, offX, offY, offZ, m);
            drawTessBoxRaw(m, x0, y0, z0, x1, y1, z1, 8, offX, offY, offZ);
            GL20.glUseProgram(0);
        } else if (fill > 0.01f) {
            BufferBuilder b = ts.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
            drawFaces(b, m, x0, y0, z0, x1, y1, z1, 0.01f, 0.005f, 0.03f, 0.4f*inten*fill);
            BufferRenderer.drawWithGlobalProgram(b.end());
        }

        float starInten = Math.max(0.7f, inten);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        RenderSystem.setShader(net.minecraft.client.gl.ShaderProgramKeys.POSITION_COLOR);

        BufferBuilder b = ts.begin(VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION_COLOR);
        for (int i = 0; i < 55; i++) {
            float seed = i * 137.5f + 42f;
            float h1 = hash(seed), h2 = hash2(seed), h3 = hash3(seed), h4 = hash(seed + 100);
            int face = (int)(h3 * 6) % 6;
            float rawU = h1 + time * (0.05f + h4 * 0.08f);
            float rawV = h2 + time * (0.05f + h4 * 0.08f) * 0.7f;
            float u = fract(rawU), v = fract(rawV);
            float edgeFade = Math.min(smoothstep(0.0f, 0.1f, u) * smoothstep(1.0f, 0.9f, u), smoothstep(0.0f, 0.1f, v) * smoothstep(1.0f, 0.9f, v));

            float px, py, pz;
            switch (face) {
                case 0 -> { px=x0; py=y0+u*sy; pz=z0+v*sz; }
                case 1 -> { px=x1; py=y0+u*sy; pz=z0+v*sz; }
                case 2 -> { px=x0+u*sx; py=y0; pz=z0+v*sz; }
                case 3 -> { px=x0+u*sx; py=y1; pz=z0+v*sz; }
                case 4 -> { px=x0+u*sx; py=y0+v*sy; pz=z0; }
                default -> { px=x0+u*sx; py=y0+v*sy; pz=z1; }
            }

            float tw = 0.72f + 0.28f * (float)Math.sin(time*1.5f + seed*0.8f);
            float al = tw * starInten * edgeFade * 1.15f;
            float mx = h4;
            float cr = r1*(1-mx)+r2*mx, cg = g1*(1-mx)+g2*mx, cb = b1*(1-mx)+b2*mx;
            if (al < 0.01f) continue;
            float starSize = 0.0028f + h1 * 0.0036f;
            addStarCircle(b, m, face, px, py, pz, starSize, cr, cg, cb, al);
        }
        BufferRenderer.drawWithGlobalProgram(b.end());

        if (outline > 0.01f) {
            float bm = outlineBlinkMul(time);
            float ea = 0.32f * inten * outline * bm;
            RenderSystem.lineWidth(BlockOverlay.lineW.getFloat() * 0.5f);
            RenderSystem.setShader(net.minecraft.client.gl.ShaderProgramKeys.POSITION_COLOR);
            b = ts.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
            drawEdges(b, m, x0, y0, z0, x1, y1, z1, r1*0.5f, g1*0.5f, b1*0.5f, ea);
            BufferRenderer.drawWithGlobalProgram(b.end());
        }
        RenderSystem.defaultBlendFunc();
    }

    public void release() {
        if (cachedVao != 0) { GL30.glDeleteVertexArrays(cachedVao); cachedVao = 0; }
        if (cachedVbo != 0) { GL15.glDeleteBuffers(cachedVbo); cachedVbo = 0; }
    }
}
