#version 330 core

uniform sampler2D uTex;
uniform int uUseTex;
uniform vec4 uColor;

in vec2 vUv;
out vec4 out_Color;

void main() {
    if (uUseTex == 1) {
        vec4 t = texture(uTex, vUv);
        out_Color = t * uColor;
    } else {
        out_Color = uColor;
    }
}
