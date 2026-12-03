package shaders;

import static org.lwjgl.opengl.GL20.*;

public class RayCastShader extends ShaderProgram {
    private static final String VERTEX_FILE = "shaders/raycast.vert";
    private static final String FRAGMENT_FILE = "shaders/raycast.frag";

    public RayCastShader() {
        super(VERTEX_FILE, FRAGMENT_FILE);
    }

    @Override
    protected void bindAttributes() {
        super.bindAttribute(0, "aPos");
    }

    public int loc(String name) {
        return glGetUniformLocation(programID, name);
    }
}
