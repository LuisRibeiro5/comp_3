package lighting;

public class Torch {
    public final float x;
    public final float y;
    public final float z;
    public final float phaseOffset;

    public Torch(float x, float y, float z, float phaseOffset) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.phaseOffset = phaseOffset;
    }

    public float getFlickerIntensity(float time, float baseIntensity) {
        float flicker = (float) (Math.sin(time * 9.5 + phaseOffset) * 0.12 +
                                 Math.sin(time * 23.0 + phaseOffset * 2.1) * 0.06);
        return baseIntensity + flicker;
    }
}
