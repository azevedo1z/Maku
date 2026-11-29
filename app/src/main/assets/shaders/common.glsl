// Shared fragment code, spliced in by ShaderLibrary wherever a shader has #include "common.glsl".
// Include it after the precision statement.

const vec3 LUMA = vec3(0.299, 0.587, 0.114);

// Binomial 5-tap weights (1 4 6 4 1) / 16.
const float TAP_OUTER = 0.0625;
const float TAP_INNER = 0.25;
const float TAP_CENTER = 0.375;

vec3 binomial5(vec3 a, vec3 b, vec3 c, vec3 d, vec3 e) {
    return (a + e) * TAP_OUTER + (b + d) * TAP_INNER + c * TAP_CENTER;
}

// Spreads a [0, 1) per-frame seed across the hash input so consecutive frames get unrelated noise.
const float SEED_SCALE = 1000.0;

// Sine-free hash (stable on low-precision GPUs). Returns [0, 1).
float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}
