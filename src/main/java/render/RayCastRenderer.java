package render;

import java.nio.FloatBuffer;
import org.lwjgl.BufferUtils;
import config.GameConfig;
import lighting.LightManager;
import map.GameMap;
import player.Camera;
import shaders.RayCastShader;
import util.TextureLoader;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

/**
 * Renderiza o cenario 3D inteiro (paredes texturizadas, chao, teto e porta de saida branca)
 * na GPU utilizando Ray Casting (DDA) a partir da grade 2D do mapa.
 */
public class RayCastRenderer {
    private RayCastShader shader;
    private int vaoId;
    private int vboId;

    private int texWall1;
    private int texWall2;
    private int texWall3;
    private int texExit;
    private int texFloor;
    private int texCeiling;

    public void init() {
        shader = new RayCastShader();

        float[] quad = {
            -1.0f, -1.0f,
             1.0f, -1.0f,
             1.0f,  1.0f,
            -1.0f, -1.0f,
             1.0f,  1.0f,
            -1.0f,  1.0f
        };
        FloatBuffer fb = BufferUtils.createFloatBuffer(quad.length);
        fb.put(quad).flip();

        vaoId = glGenVertexArrays();
        glBindVertexArray(vaoId);
        vboId = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vboId);
        glBufferData(GL_ARRAY_BUFFER, fb, GL_STATIC_DRAW);
        glVertexAttribPointer(0, 2, GL_FLOAT, false, 0, 0);
        glEnableVertexAttribArray(0);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindVertexArray(0);

        texWall1 = TextureLoader.loadTexture_from_image("assets/textures/wall_brick.png", true);
        texWall2 = TextureLoader.loadTexture_from_image("assets/textures/wall_stone.png", true);
        texWall3 = TextureLoader.loadTexture_from_image("assets/textures/wall_metal.png", true);
        texExit = TextureLoader.loadTexture_from_image("assets/textures/exit_door.png", false);
        texFloor = TextureLoader.loadTexture_from_image("assets/textures/floor.png", true);
        texCeiling = TextureLoader.loadTexture_from_image("assets/textures/ceiling.png", true);
    }

    public void render(GameMap map, Camera cam, LightManager lights, float aspect) {
        shader.start();

        // Bind map grid texture (unit 0)
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, map.getMapTextureId());
        glUniform1i(shader.loc("uMapTex"), 0);
        glUniform1i(shader.loc("uMapWidth"), map.width);
        glUniform1i(shader.loc("uMapHeight"), map.height);
        glUniform1f(shader.loc("uWallHeight"), GameConfig.WALL_HEIGHT);

        // Bind scenario textures (units 1..6)
        bindTex(1, texWall1, "uTexWall1");
        bindTex(2, texWall2, "uTexWall2");
        bindTex(3, texWall3, "uTexWall3");
        bindTex(4, texExit, "uTexExit");
        bindTex(5, texFloor, "uTexFloor");
        bindTex(6, texCeiling, "uTexCeiling");

        // Camera uniforms
        glUniform3f(shader.loc("uCamPos"), cam.x, cam.y, cam.z);
        glUniform3f(shader.loc("uCamForward"), cam.getForwardX(), 0.0f, cam.getForwardZ());
        glUniform3f(shader.loc("uCamRight"), cam.getRightX(), 0.0f, cam.getRightZ());
        glUniform3f(shader.loc("uCamUp"), 0.0f, 1.0f, 0.0f);
        glUniform1f(shader.loc("uTanHalfFov"), cam.getTanHalfFov());
        glUniform1f(shader.loc("uAspect"), aspect);
        glUniform1f(shader.loc("uNear"), GameConfig.Z_NEAR);
        glUniform1f(shader.loc("uFar"), GameConfig.Z_FAR);

        // Dynamic lights
        lights.uploadToShader(shader.programID, cam);

        glBindVertexArray(vaoId);
        glDrawArrays(GL_TRIANGLES, 0, 6);
        glBindVertexArray(0);

        shader.stop();
    }

    private void bindTex(int unit, int texId, String uniformName) {
        glActiveTexture(GL_TEXTURE0 + unit);
        glBindTexture(GL_TEXTURE_2D, texId);
        glUniform1i(shader.loc(uniformName), unit);
    }

    public void cleanUp() {
        shader.cleanUp();
        glDeleteBuffers(vboId);
        glDeleteVertexArrays(vaoId);
        glDeleteTextures(texWall1);
        glDeleteTextures(texWall2);
        glDeleteTextures(texWall3);
        glDeleteTextures(texExit);
        glDeleteTextures(texFloor);
        glDeleteTextures(texCeiling);
    }
}
