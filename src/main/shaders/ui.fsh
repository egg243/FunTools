const float SDF_RANGE = 12.0;

float roundedBox(vec2 p, vec2 halfSize, float radius) {
    vec2 q = abs(p) - halfSize + radius;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
}

void main() {
    // Производные и выборка считаются до ветвления
    vec4 texel = texture(Sampler0, texCoord);
    vec2 texels = fwidth(texCoord) * vec2(textureSize(Sampler0, 0));
    float pixel = max(max(fwidth(localPos.x), fwidth(localPos.y)), 0.0001);
    float dist = roundedBox(localPos, shape.xy, shape.z);
    vec4 color = vertexColor;

    if (mode == 0) {
        color.a *= clamp(0.5 - dist / pixel, 0.0, 1.0);
    } else if (mode == 1) {
        float band = abs(dist + shape.w * 0.5) - shape.w * 0.5;
        color.a *= clamp(0.5 - band / pixel, 0.0, 1.0);
    } else if (mode == 2) {
        float fade = 1.0 - smoothstep(-shape.w, shape.w, dist);
        color.a *= fade * fade;
    } else if (mode == 3) {
        float range = max(SDF_RANGE / max(max(texels.x, texels.y), 0.0001), 1.0);
        color.a *= clamp((texel.r - 0.5) * range + 0.5, 0.0, 1.0);
    } else {
        color *= texel;
        color.a *= clamp(0.5 - dist / pixel, 0.0, 1.0);
    }

    if (color.a <= 0.0) {
        discard;
    }
    fragColor = color * ColorModulator;
}
