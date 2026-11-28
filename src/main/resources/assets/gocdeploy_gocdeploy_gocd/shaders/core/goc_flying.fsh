#version 330

#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

void main() {
    // 仅取原符文的透明轮廓，保留柔光和淡入淡出，不改变共享图集。
    float alpha = texture(Sampler0, texCoord0).a * vertexColor.a * ColorModulator.a;
    if (alpha < 0.001) {
        discard;
    }
    fragColor = vec4(vec3(1.0), alpha);
}
