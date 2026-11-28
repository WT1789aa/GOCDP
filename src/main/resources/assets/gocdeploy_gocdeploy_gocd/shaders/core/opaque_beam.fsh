#version 150

in vec3 beamColor;
out vec4 fragColor;

void main() {
    // 独立于环境雾、昼夜光照与全局透明调制，柱身始终不透明。
    fragColor = vec4(beamColor, 1.0);
}
