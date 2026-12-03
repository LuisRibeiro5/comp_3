package items;

public class CollectibleItem {
    public enum Type {
        HEALTH,
        AMMO
    }

    public final Type type;
    public float x;
    public float y;
    public float z;
    public float rotationY = 0.0f;
    public float bobPhase = 0.0f;
    public boolean active = true;

    public CollectibleItem(Type type, float x, float z) {
        this.type = type;
        this.x = x;
        this.y = 0.45f;
        this.z = z;
    }

    public void update(float dt) {
        rotationY += dt * 2.2f;
        bobPhase += dt * 3.0f;
        y = 0.45f + (float) Math.sin(bobPhase) * 0.08f;
    }
}
