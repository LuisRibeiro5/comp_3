package player;

import org.lwjgl.util.vector.Matrix4f;
import config.GameConfig;

/**
 * Camera em primeira pessoa (olhos do personagem).
 * Fornece vetores forward/right/up para o Ray Casting na GPU
 * e matrizes View/Projection exatamente sincronizadas para modelos 3D.
 */
public class Camera {
    public float x;
    public float y;
    public float z;
    public float yaw; // radianos no plano XZ

    public Camera(float x, float y, float z, float yaw) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
    }

    public float getForwardX() {
        return (float) Math.cos(yaw);
    }

    public float getForwardZ() {
        return (float) Math.sin(yaw);
    }

    public float getRightX() {
        return (float) -Math.sin(yaw);
    }

    public float getRightZ() {
        return (float) Math.cos(yaw);
    }

    public Matrix4f createViewMatrix() {
        float fx = getForwardX();
        float fz = getForwardZ();
        float rx = getRightX();
        float rz = getRightZ();

        Matrix4f m = new Matrix4f();
        m.setIdentity();

        // Row 0 = right
        m.m00 = rx;
        m.m10 = 0.0f;
        m.m20 = rz;
        m.m30 = -(rx * x + rz * z);

        // Row 1 = up (0, 1, 0)
        m.m01 = 0.0f;
        m.m11 = 1.0f;
        m.m21 = 0.0f;
        m.m31 = -y;

        // Row 2 = -forward
        m.m02 = -fx;
        m.m12 = 0.0f;
        m.m22 = -fz;
        m.m32 = (fx * x + fz * z);

        // Row 3 = (0, 0, 0, 1)
        m.m03 = 0.0f;
        m.m13 = 0.0f;
        m.m23 = 0.0f;
        m.m33 = 1.0f;
        return m;
    }

    public static Matrix4f createProjectionMatrix(float fovDegrees, float aspect, float near, float far) {
        float f = 1.0f / (float) Math.tan(Math.toRadians(fovDegrees) * 0.5);
        Matrix4f m = new Matrix4f();
        m.setZero();
        m.m00 = f / aspect;
        m.m11 = f;
        m.m22 = -(far + near) / (far - near);
        m.m23 = -1.0f;
        m.m32 = -(2.0f * far * near) / (far - near);
        return m;
    }

    public float getTanHalfFov() {
        return (float) Math.tan(Math.toRadians(GameConfig.FOV_DEGREES) * 0.5);
    }
}
