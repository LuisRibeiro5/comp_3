package map;

public class Room {
    public final int x;
    public final int z;
    public final int width;
    public final int height;

    public Room(int x, int z, int width, int height) {
        this.x = x;
        this.z = z;
        this.width = width;
        this.height = height;
    }

    public int centerX() {
        return x + width / 2;
    }

    public int centerZ() {
        return z + height / 2;
    }

    public boolean intersects(Room other, int padding) {
        return x - padding < other.x + other.width &&
               x + width + padding > other.x &&
               z - padding < other.z + other.height &&
               z + height + padding > other.z;
    }
}
