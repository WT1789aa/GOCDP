#version 330

#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

void main() {
    // 只取现有符印的透明轮廓，避免纹理原色污染红、绿、紫等小阵配色。
    float alpha = texture(Sampler0, texCoord0).a * vertexColor.a * ColorModulator.a;
    if (alpha < 0.001) {
        discard;
    }
    fragColor = vec4(vertexColor.rgb * ColorModulator.rgb, alpha);
}
