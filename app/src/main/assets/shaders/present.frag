// Viewfinder only: draws the 4:3 image with rounded corners and a thin black edge inside the
// noisy gray surround, like the reference frames.
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif

#include "common.glsl"

uniform sampler2D uImage;
uniform vec4 uViewport;
uniform float uSeed;

// Width, in screen pixels, of the soft transition at the image and edge borders.
const float AA_PIXELS = 1.0;

void main() {
    vec2 halfSize = uViewport.zw * 0.5;
    vec2 p = gl_FragCoord.xy - (uViewport.xy + halfSize);

    // Signed distance to the rounded rectangle: negative inside the image.
    float radius = CORNER_RADIUS * uViewport.w;
    vec2 q = abs(p) - (halfSize - radius);
    float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
    float edge = EDGE_WIDTH * uViewport.w;

    vec3 image = texture2D(uImage, (p + halfSize) / uViewport.zw).rgb;
    float noise = hash12(floor(gl_FragCoord.xy / SURROUND_GRAIN_PX) + uSeed * SEED_SCALE) - 0.5;
    vec3 surround = vec3(SURROUND_GRAY + noise * SURROUND_NOISE);

    vec3 color = mix(image, vec3(0.0), smoothstep(-AA_PIXELS, 0.0, d));
    color = mix(color, surround, smoothstep(edge - AA_PIXELS, edge, d));
    gl_FragColor = vec4(color, 1.0);
}
