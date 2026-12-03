package map;

import java.util.ArrayDeque;
import java.util.Queue;

/**
 * Busca em largura (BFS) na grade 2D para que os zumbis persigam o jogador
 * contornando paredes e corredores sem nunca atravessar obstaculos.
 */
public class Pathfinder {
    private static final int[] DX = { 1, -1, 0, 0 };
    private static final int[] DZ = { 0, 0, 1, -1 };

    public static float[] getNextWaypoint(GameMap map, float fromX, float fromZ, float targetX, float targetZ) {
        int sx = (int) Math.floor(fromX);
        int sz = (int) Math.floor(fromZ);
        int tx = (int) Math.floor(targetX);
        int tz = (int) Math.floor(targetZ);

        if (sx == tx && sz == tz) {
            return new float[] { targetX, targetZ };
        }

        int w = map.width;
        int h = map.height;
        boolean[][] visited = new boolean[h][w];
        int[][] parentX = new int[h][w];
        int[][] parentZ = new int[h][w];

        Queue<Integer> qx = new ArrayDeque<>();
        Queue<Integer> qz = new ArrayDeque<>();

        if (sx < 0 || sz < 0 || sx >= w || sz >= h) {
            return new float[] { targetX, targetZ };
        }

        visited[sz][sx] = true;
        parentX[sz][sx] = sx;
        parentZ[sz][sx] = sz;
        qx.add(sx);
        qz.add(sz);

        boolean found = false;
        while (!qx.isEmpty()) {
            int cx = qx.poll();
            int cz = qz.poll();
            if (cx == tx && cz == tz) {
                found = true;
                break;
            }
            for (int i = 0; i < 4; i++) {
                int nx = cx + DX[i];
                int nz = cz + DZ[i];
                if (nx >= 0 && nz >= 0 && nx < w && nz < h && !visited[nz][nx] && map.isWalkable(nx, nz)) {
                    visited[nz][nx] = true;
                    parentX[nz][nx] = cx;
                    parentZ[nz][nx] = cz;
                    qx.add(nx);
                    qz.add(nz);
                }
            }
        }

        if (!found) {
            return new float[] { fromX, fromZ };
        }

        int stepX = tx;
        int stepZ = tz;
        while (!(parentX[stepZ][stepX] == sx && parentZ[stepZ][stepX] == sz)) {
            int px = parentX[stepZ][stepX];
            int pz = parentZ[stepZ][stepX];
            stepX = px;
            stepZ = pz;
            if (stepX == sx && stepZ == sz) break;
        }
        return new float[] { stepX + 0.5f, stepZ + 0.5f };
    }
}
