package model;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.lwjgl.BufferUtils;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

/**
 * Carregador e renderizador nativo de modelos binarios Quake 2 (.md2)
 * com suporte a interpolacao linear suave entre keyframes na GPU via VBO dinamico.
 */
public class Md2Model {
    private static final int MD2_IDENT = 844121161; // "IDP2"
    private static final int MD2_VERSION = 8;

    public int numFrames;
    public int numVertices;
    public int numTriangles;

    private float[][][] framePositions; // [frame][vertex][3]
    private float[][] texCoords;        // [tc][2]
    private int[][] triVertIdx;         // [tri][3]
    private int[][] triTexIdx;          // [tri][3]

    private int vaoId;
    private int vboPos;
    private int vboNorm;
    private int vboUv;
    private FloatBuffer posBuf;
    private FloatBuffer normBuf;

    public void load(String filepath) throws IOException {
        byte[] bytes = Files.readAllBytes(Paths.get(filepath));
        ByteBuffer bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);

        int ident = bb.getInt();
        int version = bb.getInt();
        if (ident != MD2_IDENT || version != MD2_VERSION) {
            throw new IOException("Arquivo MD2 invalido: " + filepath);
        }

        int skinWidth = bb.getInt();
        int skinHeight = bb.getInt();
        int frameSize = bb.getInt();
        int numSkins = bb.getInt();
        numVertices = bb.getInt();
        int numTexCoords = bb.getInt();
        numTriangles = bb.getInt();
        int numGlCommands = bb.getInt();
        numFrames = bb.getInt();

        int offsetSkins = bb.getInt();
        int offsetTexCoords = bb.getInt();
        int offsetTriangles = bb.getInt();
        int offsetFrames = bb.getInt();

        // Ler UVs
        texCoords = new float[numTexCoords][2];
        bb.position(offsetTexCoords);
        for (int i = 0; i < numTexCoords; i++) {
            short s = bb.getShort();
            short t = bb.getShort();
            texCoords[i][0] = (float) s / (float) skinWidth;
            texCoords[i][1] = (float) t / (float) skinHeight;
        }

        // Ler triangulos
        triVertIdx = new int[numTriangles][3];
        triTexIdx = new int[numTriangles][3];
        bb.position(offsetTriangles);
        for (int i = 0; i < numTriangles; i++) {
            triVertIdx[i][0] = bb.getShort() & 0xFFFF;
            triVertIdx[i][1] = bb.getShort() & 0xFFFF;
            triVertIdx[i][2] = bb.getShort() & 0xFFFF;
            triTexIdx[i][0] = bb.getShort() & 0xFFFF;
            triTexIdx[i][1] = bb.getShort() & 0xFFFF;
            triTexIdx[i][2] = bb.getShort() & 0xFFFF;
        }

        // Ler keyframes
        framePositions = new float[numFrames][numVertices][3];
        for (int f = 0; f < numFrames; f++) {
            bb.position(offsetFrames + f * frameSize);
            float sx = bb.getFloat();
            float sy = bb.getFloat();
            float sz = bb.getFloat();
            float tx = bb.getFloat();
            float ty = bb.getFloat();
            float tz = bb.getFloat();
            // Pular nome do frame (16 bytes)
            bb.position(bb.position() + 16);
            for (int v = 0; v < numVertices; v++) {
                int bx = bb.get() & 0xFF;
                int by = bb.get() & 0xFF;
                int bz = bb.get() & 0xFF;
                bb.get(); // normalIndex
                framePositions[f][v][0] = bx * sx + tx;
                framePositions[f][v][1] = by * sy + ty;
                framePositions[f][v][2] = bz * sz + tz;
            }
        }

        initBuffers();
        System.out.println("[Md2Model] Carregado: " + filepath + " (" + numFrames + " frames, " + numTriangles + " triangulos)");
    }

    private void initBuffers() {
        int totalVerts = numTriangles * 3;
        posBuf = BufferUtils.createFloatBuffer(totalVerts * 3);
        normBuf = BufferUtils.createFloatBuffer(totalVerts * 3);
        FloatBuffer uvBuf = BufferUtils.createFloatBuffer(totalVerts * 2);

        for (int i = 0; i < numTriangles; i++) {
            for (int k = 0; k < 3; k++) {
                int ti = triTexIdx[i][k];
                uvBuf.put(texCoords[ti][0]).put(texCoords[ti][1]);
            }
        }
        uvBuf.flip();

        vaoId = glGenVertexArrays();
        glBindVertexArray(vaoId);

        vboPos = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vboPos);
        glBufferData(GL_ARRAY_BUFFER, (long) totalVerts * 3 * Float.BYTES, GL_DYNAMIC_DRAW);
        glVertexAttribPointer(0, 3, GL_FLOAT, false, 0, 0);
        glEnableVertexAttribArray(0);

        vboNorm = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vboNorm);
        glBufferData(GL_ARRAY_BUFFER, (long) totalVerts * 3 * Float.BYTES, GL_DYNAMIC_DRAW);
        glVertexAttribPointer(2, 3, GL_FLOAT, false, 0, 0);
        glEnableVertexAttribArray(2);

        vboUv = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vboUv);
        glBufferData(GL_ARRAY_BUFFER, uvBuf, GL_STATIC_DRAW);
        glVertexAttribPointer(3, 2, GL_FLOAT, false, 0, 0);
        glEnableVertexAttribArray(3);

        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindVertexArray(0);
    }

    /**
     * Renderiza o modelo MD2 interpolando linearmente entre frameA e frameB pelo fator alpha [0..1].
     */
    public void drawInterpolated(int frameA, int frameB, float alpha) {
        int fa = Math.max(0, Math.min(numFrames - 1, frameA));
        int fb = Math.max(0, Math.min(numFrames - 1, frameB));
        float t = Math.max(0.0f, Math.min(1.0f, alpha));
        float invT = 1.0f - t;

        posBuf.clear();
        normBuf.clear();

        float[][] pA = framePositions[fa];
        float[][] pB = framePositions[fb];

        for (int i = 0; i < numTriangles; i++) {
            int i0 = triVertIdx[i][0];
            int i1 = triVertIdx[i][1];
            int i2 = triVertIdx[i][2];

            float x0 = pA[i0][0] * invT + pB[i0][0] * t;
            float y0 = pA[i0][1] * invT + pB[i0][1] * t;
            float z0 = pA[i0][2] * invT + pB[i0][2] * t;

            float x1 = pA[i1][0] * invT + pB[i1][0] * t;
            float y1 = pA[i1][1] * invT + pB[i1][1] * t;
            float z1 = pA[i1][2] * invT + pB[i1][2] * t;

            float x2 = pA[i2][0] * invT + pB[i2][0] * t;
            float y2 = pA[i2][1] * invT + pB[i2][1] * t;
            float z2 = pA[i2][2] * invT + pB[i2][2] * t;

            posBuf.put(x0).put(y0).put(z0);
            posBuf.put(x1).put(y1).put(z1);
            posBuf.put(x2).put(y2).put(z2);

            // Normal da face para iluminacao dinamica
            float ux = x1 - x0, uy = y1 - y0, uz = z1 - z0;
            float vx = x2 - x0, vy = y2 - y0, vz = z2 - z0;
            float nx = uy * vz - uz * vy;
            float ny = uz * vx - ux * vz;
            float nz = ux * vy - uy * vx;
            float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (len > 1e-5f) {
                nx /= len; ny /= len; nz /= len;
            } else {
                nx = 0; ny = 1; nz = 0;
            }
            normBuf.put(nx).put(ny).put(nz);
            normBuf.put(nx).put(ny).put(nz);
            normBuf.put(nx).put(ny).put(nz);
        }
        posBuf.flip();
        normBuf.flip();

        glBindVertexArray(vaoId);
        glBindBuffer(GL_ARRAY_BUFFER, vboPos);
        glBufferSubData(GL_ARRAY_BUFFER, 0, posBuf);
        glBindBuffer(GL_ARRAY_BUFFER, vboNorm);
        glBufferSubData(GL_ARRAY_BUFFER, 0, normBuf);
        glDrawArrays(GL_TRIANGLES, 0, numTriangles * 3);
        glBindVertexArray(0);
    }

    public void cleanUp() {
        if (vboPos != 0) glDeleteBuffers(vboPos);
        if (vboNorm != 0) glDeleteBuffers(vboNorm);
        if (vboUv != 0) glDeleteBuffers(vboUv);
        if (vaoId != 0) glDeleteVertexArrays(vaoId);
    }
}
