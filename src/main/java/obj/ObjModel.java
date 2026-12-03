package obj;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;

import org.lwjgl.BufferUtils;
import model.Model;

public class ObjModel extends Model {
    public ArrayList<Vector3f> v;
    public ArrayList<Vector3f> vn;
    public ArrayList<Vector2f> vt;
    public ArrayList<Face3D> f;
    public ArrayList<GrupoFaces> g;
    public ConcurrentHashMap<String, GrupoFaces> gname;

    private int vaoId = 0;
    private int vbo_vertex_handle = 0;
    private int vbo_normal_handle = 0;
    private int vbo_textcood_handle = 0;
    private int nvertex = 0;

    public ObjModel() {
        v = new ArrayList<>();
        vn = new ArrayList<>();
        vt = new ArrayList<>();
        f = new ArrayList<>();
        g = new ArrayList<>();
        gname = new ConcurrentHashMap<>();
    }

    public void loadObj(String file) {
        try (InputStream in = new FileInputStream(file);
             BufferedReader dados = new BufferedReader(new InputStreamReader(in))) {
            String str;
            while ((str = dados.readLine()) != null) {
                str = str.trim();
                if (str.isEmpty() || str.startsWith("#")) continue;
                if (str.startsWith("v ")) decodeVertice(str);
                else if (str.startsWith("vn ")) decodeVerticeNormal(str);
                else if (str.startsWith("vt ")) decodeTextureMapping(str);
                else if (str.startsWith("f ")) decodeFace(str);
                else if (str.startsWith("g ")) decodeGrupo(str);
            }
            if (!g.isEmpty()) {
                g.get(g.size() - 1).ffinal = f.size() - 1;
            }
        } catch (IOException e) {
            System.err.println("[ObjModel] Erro ao carregar OBJ: " + file);
            e.printStackTrace();
        }
    }

    private void decodeVertice(String str) {
        String[] s = str.split("\\s+");
        if (s.length >= 4) {
            Vector3f vec = new Vector3f();
            vec.x = Float.parseFloat(s[1]);
            vec.y = Float.parseFloat(s[2]);
            vec.z = Float.parseFloat(s[3]);
            v.add(vec);
        }
    }

    private void decodeVerticeNormal(String str) {
        String[] s = str.split("\\s+");
        if (s.length >= 4) {
            Vector3f vec = new Vector3f();
            vec.x = Float.parseFloat(s[1]);
            vec.y = Float.parseFloat(s[2]);
            vec.z = Float.parseFloat(s[3]);
            vn.add(vec);
        }
    }

    private void decodeTextureMapping(String str) {
        String[] s = str.split("\\s+");
        if (s.length >= 3) {
            Vector2f vec = new Vector2f();
            vec.x = Float.parseFloat(s[1]);
            vec.y = Float.parseFloat(s[2]);
            vt.add(vec);
        }
    }

    private void decodeFace(String str) {
        String[] s = str.split("\\s+");
        Face3D face = new Face3D();
        int index = 0;
        for (int i = 1; i < s.length && index < 4; i++) {
            String[] parts = s[i].split("/");
            int vi = parts.length > 0 && !parts[0].isEmpty() ? Integer.parseInt(parts[0]) : 1;
            int ti = parts.length > 1 && !parts[1].isEmpty() ? Integer.parseInt(parts[1]) : 1;
            int ni = parts.length > 2 && !parts[2].isEmpty() ? Integer.parseInt(parts[2]) : 1;
            face.v[index] = vi;
            face.t[index] = ti;
            face.n[index] = ni;
            index++;
        }
        face.nvertices = (byte) index;
        f.add(face);
    }

    private void decodeGrupo(String str) {
        String[] s = str.split("\\s+");
        String nome = s.length >= 2 ? s[1] : "group";
        GrupoFaces gp = new GrupoFaces();
        gp.nome = nome;
        gp.finicial = f.size();
        if (!g.isEmpty()) {
            g.get(g.size() - 1).ffinal = f.size() - 1;
        }
        g.add(gp);
        gname.put(nome, gp);
    }

    private void putVertex(FloatBuffer vb, FloatBuffer nb, FloatBuffer tb, Face3D face, int idx) {
        Vector3f pos = v.get(face.v[idx] - 1);
        vb.put(pos.x).put(pos.y).put(pos.z);

        if (!vn.isEmpty() && face.n[idx] - 1 >= 0 && face.n[idx] - 1 < vn.size()) {
            Vector3f norm = vn.get(face.n[idx] - 1);
            nb.put(norm.x).put(norm.y).put(norm.z);
        } else {
            nb.put(0f).put(1f).put(0f);
        }

        if (!vt.isEmpty() && face.t[idx] - 1 >= 0 && face.t[idx] - 1 < vt.size()) {
            Vector2f uv = vt.get(face.t[idx] - 1);
            tb.put(uv.x).put(uv.y);
        } else {
            tb.put(0f).put(0f);
        }
    }

    @Override
    public void load() {
        nvertex = 0;
        for (Face3D face : f) {
            if (face.nvertices == 3) nvertex += 3;
            else if (face.nvertices == 4) nvertex += 6;
        }

        FloatBuffer vertex_data = BufferUtils.createFloatBuffer(3 * nvertex);
        FloatBuffer normal_data = BufferUtils.createFloatBuffer(3 * nvertex);
        FloatBuffer textcoord_data = BufferUtils.createFloatBuffer(2 * nvertex);

        for (Face3D face : f) {
            if (face.nvertices == 3) {
                putVertex(vertex_data, normal_data, textcoord_data, face, 0);
                putVertex(vertex_data, normal_data, textcoord_data, face, 1);
                putVertex(vertex_data, normal_data, textcoord_data, face, 2);
            } else if (face.nvertices == 4) {
                putVertex(vertex_data, normal_data, textcoord_data, face, 0);
                putVertex(vertex_data, normal_data, textcoord_data, face, 1);
                putVertex(vertex_data, normal_data, textcoord_data, face, 2);
                putVertex(vertex_data, normal_data, textcoord_data, face, 0);
                putVertex(vertex_data, normal_data, textcoord_data, face, 2);
                putVertex(vertex_data, normal_data, textcoord_data, face, 3);
            }
        }
        vertex_data.flip();
        normal_data.flip();
        textcoord_data.flip();

        vaoId = glGenVertexArrays();
        glBindVertexArray(vaoId);

        vbo_vertex_handle = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vbo_vertex_handle);
        glBufferData(GL_ARRAY_BUFFER, vertex_data, GL_STATIC_DRAW);
        glVertexAttribPointer(0, 3, GL_FLOAT, false, 0, 0);
        glEnableVertexAttribArray(0);

        vbo_normal_handle = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vbo_normal_handle);
        glBufferData(GL_ARRAY_BUFFER, normal_data, GL_STATIC_DRAW);
        glVertexAttribPointer(2, 3, GL_FLOAT, false, 0, 0);
        glEnableVertexAttribArray(2);

        vbo_textcood_handle = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vbo_textcood_handle);
        glBufferData(GL_ARRAY_BUFFER, textcoord_data, GL_STATIC_DRAW);
        glVertexAttribPointer(3, 2, GL_FLOAT, false, 0, 0);
        glEnableVertexAttribArray(3);

        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindVertexArray(0);
    }

    @Override
    public void draw() {
        glBindVertexArray(vaoId);
        glDrawArrays(GL_TRIANGLES, 0, nvertex);
        glBindVertexArray(0);
    }

    public void cleanUp() {
        if (vbo_vertex_handle != 0) glDeleteBuffers(vbo_vertex_handle);
        if (vbo_normal_handle != 0) glDeleteBuffers(vbo_normal_handle);
        if (vbo_textcood_handle != 0) glDeleteBuffers(vbo_textcood_handle);
        if (vaoId != 0) glDeleteVertexArrays(vaoId);
    }
}
