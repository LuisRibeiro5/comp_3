package shaders;

import static org.lwjgl.opengl.GL20.*;

public class LitEntityShader extends ShaderProgram {
    private static final String VERTEX_FILE = "shaders/entity.vert";
    private static final String FRAGMENT_FILE = "shaders/entity.frag";

    public LitEntityShader() {
        super(VERTEX_FILE, FRAGMENT_FILE);
    }

    @Override
    protected void bindAttributes() {
        super.bindAttribute(0, "position");
        super.bindAttribute(2, "normal");
        super.bindAttribute(3, "textuv");
    }

    public int loc(String name) {
        return glGetUniformLocation(programID, name);
    }
}
