package lighting;

public class PointLight {
    public float x, y, z;
    public float r, g, b;
    public float range;
    public float intensity;

    public PointLight(float x, float y, float z, float r, float g, float b, float range, float intensity) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.r = r;
        this.g = g;
        this.b = b;
        this.range = range;
        this.intensity = intensity;
    }
}
