#version 330

in vec4 vertexColor;

out vec4 fragColor;

void main() {
    // 独立于环境雾、昼夜光照与全局透明调制，柱身始终不透明。
    fragColor = vec4(vertexColor.rgb, 1.0);
}
