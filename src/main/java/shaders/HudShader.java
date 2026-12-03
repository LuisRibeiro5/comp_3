package shaders;

import static org.lwjgl.opengl.GL20.*;

public class HudShader extends ShaderProgram {
    private static final String VERTEX_FILE = "shaders/hud.vert";
    private static final String FRAGMENT_FILE = "shaders/hud.frag";

    public HudShader() {
        super(VERTEX_FILE, FRAGMENT_FILE);
    }

    @Override
    protected void bindAttributes() {
        super.bindAttribute(0, "aPos");
        super.bindAttribute(1, "aUv");
    }

    public int loc(String name) {
        return glGetUniformLocation(programID, name);
    }
}
