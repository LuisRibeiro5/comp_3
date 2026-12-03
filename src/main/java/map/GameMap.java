package map;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import org.lwjgl.BufferUtils;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE;
import static org.lwjgl.opengl.GL30.GL_R8;

/**
 * Representa a grade 2D da secao atual e sua textura OpenGL para Ray Casting na GPU.
 * Valores da celula:
 *   0 = espaco vazio navegavel
 *   1 = parede tijolo
 *   2 = parede pedra
 *   3 = parede metal
 *   4 = porta de saida (fundo branco)
 */
public class GameMap {
    public static final int CELL_EMPTY = 0;
    public static final int CELL_WALL_BRICK = 1;
    public static final int CELL_WALL_STONE = 2;
    public static final int CELL_WALL_METAL = 3;
    public static final int CELL_EXIT_DOOR = 4;

    public final int width;
    public final int height;
    private final int[][] grid;
    public final List<Room> rooms = new ArrayList<>();

    public float spawnX;
    public float spawnZ;
    public int exitCellX;
    public int exitCellZ;
    public float exitWorldX;
    public float exitWorldZ;

    private int mapTextureId = 0;

    public GameMap(int width, int height) {
        this.width = width;
        this.height = height;
        this.grid = new int[height][width];
        for (int z = 0; z < height; z++) {
            for (int x = 0; x < width; x++) {
                grid[z][x] = CELL_WALL_STONE;
            }
        }
    }

    public int getCell(int x, int z) {
        if (x < 0 || z < 0 || x >= width || z >= height) {
            return CELL_WALL_STONE;
        }
        return grid[z][x];
    }

    public void setCell(int x, int z, int value) {
        if (x >= 0 && z >= 0 && x < width && z < height) {
            grid[z][x] = value;
        }
    }

    public boolean isSolid(int x, int z) {
        return getCell(x, z) != CELL_EMPTY;
    }

    public boolean isWalkable(int x, int z) {
        return getCell(x, z) == CELL_EMPTY;
    }

    public void uploadToGpu() {
        if (mapTextureId != 0) {
            glDeleteTextures(mapTextureId);
            mapTextureId = 0;
        }
        ByteBuffer buf = BufferUtils.createByteBuffer(width * height);
        for (int z = 0; z < height; z++) {
            for (int x = 0; x < width; x++) {
                buf.put((byte) (grid[z][x] & 0xFF));
            }
        }
        buf.flip();

        mapTextureId = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, mapTextureId);
        glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_R8, width, height, 0, GL_RED, GL_UNSIGNED_BYTE, buf);
        glBindTexture(GL_TEXTURE_2D, 0);
    }

    public int getMapTextureId() {
        return mapTextureId;
    }

    /**
     * Libera explicitamente os recursos de GPU e memoria da secao anterior.
     */
    public void destroy() {
        if (mapTextureId != 0) {
            glDeleteTextures(mapTextureId);
            mapTextureId = 0;
        }
        rooms.clear();
    }
}
