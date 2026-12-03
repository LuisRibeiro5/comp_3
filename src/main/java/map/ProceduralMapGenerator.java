package map;

import java.util.Random;
import config.GameConfig;

/**
 * Gerador procedural de fases compostas por salas de dimensoes variadas
 * conectadas por corredores navegaveis, ponto inicial e porta de saida branca.
 */
public class ProceduralMapGenerator {

    public static GameMap generate(int sectionIndex, long seed) {
        Random rng = new Random(seed);
        int size = Math.min(48, GameConfig.BASE_MAP_SIZE + (sectionIndex - 1) * 2);
        GameMap map = new GameMap(size, size);

        int targetRooms = Math.min(14, GameConfig.MIN_ROOMS + sectionIndex + rng.nextInt(3));
        int attempts = 0;

        while (map.rooms.size() < targetRooms && attempts < 220) {
            attempts++;
            int rw = GameConfig.MIN_ROOM_SIZE + rng.nextInt(GameConfig.MAX_ROOM_SIZE - GameConfig.MIN_ROOM_SIZE + 1);
            int rh = GameConfig.MIN_ROOM_SIZE + rng.nextInt(GameConfig.MAX_ROOM_SIZE - GameConfig.MIN_ROOM_SIZE + 1);
            int rx = 2 + rng.nextInt(size - rw - 4);
            int rz = 2 + rng.nextInt(size - rh - 4);

            Room candidate = new Room(rx, rz, rw, rh);
            boolean overlaps = false;
            for (Room r : map.rooms) {
                if (candidate.intersects(r, 2)) {
                    overlaps = true;
                    break;
                }
            }
            if (!overlaps) {
                carveRoom(map, candidate, rng);
                if (!map.rooms.isEmpty()) {
                    Room prev = map.rooms.get(map.rooms.size() - 1);
                    carveCorridor(map, prev.centerX(), prev.centerZ(), candidate.centerX(), candidate.centerZ(), rng);
                }
                map.rooms.add(candidate);
            }
        }

        // Garantir ao menos 2 salas
        if (map.rooms.size() < 2) {
            Room r1 = new Room(3, 3, 5, 5);
            Room r2 = new Room(size - 9, size - 9, 5, 5);
            carveRoom(map, r1, rng);
            carveRoom(map, r2, rng);
            carveCorridor(map, r1.centerX(), r1.centerZ(), r2.centerX(), r2.centerZ(), rng);
            map.rooms.add(r1);
            map.rooms.add(r2);
        }

        // Conexoes extras para criar loops interessantes no layout
        if (map.rooms.size() >= 4) {
            Room a = map.rooms.get(0);
            Room b = map.rooms.get(map.rooms.size() / 2);
            carveCorridor(map, a.centerX(), a.centerZ(), b.centerX(), b.centerZ(), rng);
        }

        // Definir ponto inicial do jogador no centro da primeira sala
        Room startRoom = map.rooms.get(0);
        map.spawnX = startRoom.centerX() + 0.5f;
        map.spawnZ = startRoom.centerZ() + 0.5f;

        // Escolher a sala mais distante da sala inicial para a porta de saida
        Room farthest = map.rooms.get(map.rooms.size() - 1);
        double bestDist = -1;
        for (int i = 1; i < map.rooms.size(); i++) {
            Room r = map.rooms.get(i);
            double d = Math.hypot(r.centerX() - startRoom.centerX(), r.centerZ() - startRoom.centerZ());
            if (d > bestDist) {
                bestDist = d;
                farthest = r;
            }
        }

        placeExitDoor(map, farthest);
        map.uploadToGpu();
        return map;
    }

    private static void carveRoom(GameMap map, Room room, Random rng) {
        int wallType = 1 + rng.nextInt(3); // 1=brick, 2=stone, 3=metal
        // Pintar paredes ao redor da sala com estilo proprio
        for (int z = room.z - 1; z <= room.z + room.height; z++) {
            for (int x = room.x - 1; x <= room.x + room.width; x++) {
                if (map.getCell(x, z) != GameMap.CELL_EMPTY) {
                    map.setCell(x, z, wallType);
                }
            }
        }
        // Escavar interior
        for (int z = room.z; z < room.z + room.height; z++) {
            for (int x = room.x; x < room.x + room.width; x++) {
                map.setCell(x, z, GameMap.CELL_EMPTY);
            }
        }
    }

    private static void carveCorridor(GameMap map, int x1, int z1, int x2, int z2, Random rng) {
        int wallType = GameConfig.MIN_ROOMS > 0 ? (1 + rng.nextInt(3)) : GameMap.CELL_WALL_BRICK;
        if (rng.nextBoolean()) {
            carveHorizontal(map, x1, x2, z1, wallType);
            carveVertical(map, z1, z2, x2, wallType);
        } else {
            carveVertical(map, z1, z2, x1, wallType);
            carveHorizontal(map, x1, x2, z2, wallType);
        }
    }

    private static void carveHorizontal(GameMap map, int x1, int x2, int z, int wallType) {
        int minX = Math.min(x1, x2);
        int maxX = Math.max(x1, x2);
        for (int x = minX; x <= maxX; x++) {
            map.setCell(x, z, GameMap.CELL_EMPTY);
            if (z + 1 < map.height - 1) map.setCell(x, z + 1, GameMap.CELL_EMPTY);
            if (map.getCell(x, z - 1) != GameMap.CELL_EMPTY) map.setCell(x, z - 1, wallType);
            if (map.getCell(x, z + 2) != GameMap.CELL_EMPTY) map.setCell(x, z + 2, wallType);
        }
    }

    private static void carveVertical(GameMap map, int z1, int z2, int x, int wallType) {
        int minZ = Math.min(z1, z2);
        int maxZ = Math.max(z1, z2);
        for (int z = minZ; z <= maxZ; z++) {
            map.setCell(x, z, GameMap.CELL_EMPTY);
            if (x + 1 < map.width - 1) map.setCell(x + 1, z, GameMap.CELL_EMPTY);
            if (map.getCell(x - 1, z) != GameMap.CELL_EMPTY) map.setCell(x - 1, z, wallType);
            if (map.getCell(x + 2, z) != GameMap.CELL_EMPTY) map.setCell(x + 2, z, wallType);
        }
    }

    private static void placeExitDoor(GameMap map, Room room) {
        // Procura uma celula de parede adjacente ao interior da sala mais distante
        int cx = room.centerX();
        int cz = room.z - 1;
        if (map.isSolid(cx, cz) && map.isWalkable(cx, room.z)) {
            setExit(map, cx, cz);
            return;
        }
        cz = room.z + room.height;
        if (map.isSolid(cx, cz) && map.isWalkable(cx, room.z + room.height - 1)) {
            setExit(map, cx, cz);
            return;
        }
        int lx = room.x - 1;
        int lz = room.centerZ();
        if (map.isSolid(lx, lz) && map.isWalkable(room.x, lz)) {
            setExit(map, lx, lz);
            return;
        }
        int rx = room.x + room.width;
        setExit(map, rx, lz);
    }

    private static void setExit(GameMap map, int ex, int ez) {
        map.setCell(ex, ez, GameMap.CELL_EXIT_DOOR);
        map.exitCellX = ex;
        map.exitCellZ = ez;
        map.exitWorldX = ex + 0.5f;
        map.exitWorldZ = ez + 0.5f;
    }
}
