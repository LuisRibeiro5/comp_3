#version 330 core

uniform sampler2D tex;
uniform vec3 uTint;
uniform float uEmissive;

uniform vec3 uAmbient;
uniform vec3 uFlashPos;
uniform vec3 uFlashDir;
uniform float uFlashInnerCos;
uniform float uFlashOuterCos;
uniform float uFlashRange;
uniform float uFlashIntensity;
uniform vec3 uFlashColor;

const int MAX_LIGHTS = 32;
uniform int uNumLights;
uniform vec4 uLightPosRange[MAX_LIGHTS];
uniform vec4 uLightColorInt[MAX_LIGHTS];

in vec3 vWorldPos;
in vec3 vWorldNormal;
in vec2 vUv;

out vec4 out_Color;

void main() {
    vec4 texCol = texture(tex, vUv);
    if (texCol.a < 0.1) {
        discard;
    }

    vec3 albedo = texCol.rgb * uTint;
    vec3 N = normalize(vWorldNormal);
    vec3 totalLight = uAmbient + vec3(uEmissive);

    // Flashlight
    vec3 toFrag = vWorldPos - uFlashPos;
    float distF = length(toFrag);
    if (distF < uFlashRange && distF > 0.001) {
        vec3 L = -toFrag / distF;
        float theta = dot(normalize(toFrag), normalize(uFlashDir));
        float epsilon = max(uFlashInnerCos - uFlashOuterCos, 0.0001);
        float spot = clamp((theta - uFlashOuterCos) / epsilon, 0.0, 1.0);
        float atten = clamp(1.0 - distF / uFlashRange, 0.0, 1.0);
        atten = atten * atten;
        float diff = max(dot(N, L), 0.25);
        totalLight += uFlashColor * (uFlashIntensity * spot * atten * diff);
    }

    // Point lights
    for (int i = 0; i < uNumLights; i++) {
        vec3 lPos = uLightPosRange[i].xyz;
        float lRange = uLightPosRange[i].w;
        vec3 diffVec = lPos - vWorldPos;
        float d = length(diffVec);
        if (d < lRange && d > 0.001) {
            vec3 L = diffVec / d;
            float atten = clamp(1.0 - d / lRange, 0.0, 1.0);
            atten = atten * atten;
            float diff = max(dot(N, L), 0.25);
            totalLight += uLightColorInt[i].rgb * (uLightColorInt[i].a * atten * diff);
        }
    }

    out_Color = vec4(albedo * totalLight, texCol.a);
}
