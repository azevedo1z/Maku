// Computes the three horizontal chroma-bleed taps here so the fragment shader does no dependent
// texture reads (faster on weak GPUs).
attribute vec4 aPosition;
attribute vec4 aTexCoord;
uniform mat4 uTexMatrix;
varying vec2 vCenter;
varying vec2 vLeft;
varying vec2 vRight;

const vec4 CHROMA_STEP = vec4(CHROMA_BLEED_PX / BASE_WIDTH, 0.0, 0.0, 0.0);

void main() {
    gl_Position = aPosition;
    vCenter = (uTexMatrix * aTexCoord).xy;
    vLeft = (uTexMatrix * (aTexCoord - CHROMA_STEP)).xy;
    vRight = (uTexMatrix * (aTexCoord + CHROMA_STEP)).xy;
}
