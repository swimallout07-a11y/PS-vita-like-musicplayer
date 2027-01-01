package com.swimallout.vitaplayer

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle

/** 水の背景: 水底に落ちる光の網 (コースティクス)、差し込む光の筋、水面のきらめき。Android 13 以上。 */
private const val AQUA_AGSL = """
uniform float2 res;
uniform float time;
uniform float3 cDeep;
uniform float3 cMid;
uniform float3 cShallow;
uniform float scroll;

float hash(float2 p) {
    float3 p3 = fract(float3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}
float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + float2(1.0, 0.0)), f.x),
               mix(hash(i + float2(0.0, 1.0)), hash(i + float2(1.0, 1.0)), f.x), f.y);
}
float2 hash2(float2 p) {
    float3 p3 = fract(float3(p.xyx) * float3(0.1031, 0.1030, 0.0973));
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.xx + p3.yz) * p3.zy);
}

// 動くボロノイの境目 = 水底に落ちる光の網 (コースティクス)
float web(float2 p, float t) {
    float2 ip = floor(p);
    float2 fp = fract(p);
    float f1 = 8.0;
    float f2 = 8.0;
    for (int j = -1; j <= 1; j++) {
        for (int i = -1; i <= 1; i++) {
            float2 g = float2(float(i), float(j));
            float2 h = hash2(ip + g);
            float2 o = 0.5 + 0.42 * sin(t * (0.55 + h.yx * 0.7) + 6.2831 * h);
            float d = length(g + o - fp);
            if (d < f1) { f2 = f1; f1 = d; } else if (d < f2) { f2 = d; }
        }
    }
    float e = f2 - f1;
    return pow(1.0 - smoothstep(0.0, 0.13, e), 1.6);
}

float caustic(float2 p, float t) {
    float2 w = float2(noise(p * 0.5 + float2(t * 0.10, 0.0)), noise(p * 0.5 + float2(5.2, -t * 0.09))) * 2.0 - 1.0;
    float2 q = p + w * 0.55;
    float a = web(q, t);
    float b = web(q * 1.7 + 4.3, t * 1.3 + 2.0);
    return a * (0.45 + 0.55 * b) + b * 0.30;
}

// 水面の小さなきらめき (ときどき瞬く光の点)
float glints(float2 uv, float aspect, float t) {
    float2 g = float2(uv.x * aspect, uv.y) * 38.0;
    float2 ip = floor(g);
    float2 fp = fract(g);
    float2 h = hash2(ip);
    float on = step(0.80, h.x);
    float2 pos = 0.2 + 0.6 * hash2(ip + 7.7);
    float d = length(fp - pos);
    float tw = pow(max(0.0, sin(t * (1.2 + h.y * 2.0) + h.x * 40.0)), 6.0);
    return on * tw * pow(max(0.0, 1.0 - d / 0.33), 2.5);
}

half4 main(float2 fc) {
    float2 uv = fc / res;
    float aspect = res.x / res.y;
    // 奥 (上) から手前 (下) へ。上は深く、下は浅くて明るい
    float depth = uv.y;
    float3 col = mix(cDeep, cMid, smoothstep(0.0, 0.55, depth));
    col = mix(col, cShallow, smoothstep(0.45, 1.05, depth));

    // 水面のゆらぎ: 光が屈折して底の模様が揺れる
    float2 p = float2(uv.x * aspect, uv.y + scroll * 0.0006) * 6.2;
    float2 sway = float2(noise(p * 0.6 + time * 0.12), noise(p * 0.6 + 9.0 - time * 0.10)) - 0.5;
    p += sway * 0.55;
    float cs = caustic(p, time);
    // 浅いところほどはっきり、深いところは淡く
    float shallow = smoothstep(0.08, 0.95, depth);
    col += mix(cShallow, float3(1.0), 0.6) * cs * (0.05 + 0.32 * shallow);

    // 上から差す光の筋
    float ray = 0.0;
    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float x = uv.x * aspect + uv.y * (0.55 + 0.12 * fi) - (0.35 + 0.55 * fi) - sin(time * 0.10 + fi * 2.1) * 0.10;
        ray += exp(-pow(abs(fract(x * 0.62 + fi * 0.27) - 0.5) * 7.0, 2.0)) * (0.55 - 0.12 * fi);
    }
    col += mix(cShallow, float3(1.0), 0.6) * ray * 0.075 * (1.0 - smoothstep(0.0, 0.85, depth));

    // 水面のきらめき
    col += float3(1.0) * glints(uv, aspect, time) * 0.9 * smoothstep(0.05, 0.6, depth);

    // 端の暗がり (奥行き) と、帯状の縞が出ないための細かいノイズ
    float2 c = uv - 0.5;
    col *= 1.0 - dot(c, c) * 0.55;
    col += (hash(fc + time) - 0.5) * 0.012;
    return half4(half3(col), 1.0);
}

"""

@Composable
fun AquaBackground() {
    if (Build.VERSION.SDK_INT < 33) {
        Box(Modifier.fillMaxSize().background(Theme.brush()))
        return
    }
    val shader = remember { android.graphics.RuntimeShader(AQUA_AGSL) }
    val t = remember { mutableFloatStateOf(0f) }
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        // 画面が消えている間・アプリが裏にいる間は動かさない (省電力)
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var last = withFrameNanos { it }
            while (true) {
                val n = withFrameNanos { it }
                val minStep = if (UiSettings.smoothGlow) 0L else 30_000_000L
                if (n - last >= minStep) {
                    t.floatValue += (n - last) / 1e9f * 0.8f
                    last = n
                }
            }
        }
    }
    val (deep, mid, shallow) = Theme.aqua()
    Canvas(Modifier.fillMaxSize()) {
        shader.setFloatUniform("res", size.width, size.height)
        shader.setFloatUniform("time", t.floatValue)
        shader.setFloatUniform("scroll", 0f)
        shader.setFloatUniform("cDeep", deep.red, deep.green, deep.blue)
        shader.setFloatUniform("cMid", mid.red, mid.green, mid.blue)
        shader.setFloatUniform("cShallow", shallow.red, shallow.green, shallow.blue)
        drawRect(ShaderBrush(shader))
    }
}

/**
 * 水に浮かぶガラスのカード。外側にやわらかい影、面はうっすら白く、ふちに光を走らせる。
 * lit が大きいほど明るい (再生中の行や押したとき)。
 */
fun Modifier.aquaGlass(corner: Dp, lit: Float = 0f): Modifier = drawBehind {
    val r = corner.toPx()
    val cr = CornerRadius(r, r)
    val w = size.width
    val h = size.height
    val card = Path().apply { addRoundRect(RoundRect(0f, 0f, w, h, cr)) }
    clipPath(card, ClipOp.Difference) {
        for (i in 1..6) {
            val g = i * 2.0.dp.toPx()
            drawRoundRect(
                Color(0xFF00101A).copy(alpha = 0.06f),
                topLeft = Offset(-g, 3.dp.toPx() - g), size = androidx.compose.ui.geometry.Size(w + 2 * g, h + 2 * g),
                cornerRadius = CornerRadius(r + g, r + g),
            )
        }
    }
    drawRoundRect(
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.20f + 0.22f * lit), Color.White.copy(alpha = 0.07f + 0.18f * lit))),
        cornerRadius = cr,
    )
    drawRoundRect(
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.60f), Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.26f))),
        topLeft = Offset(0.6.dp.toPx(), 0.6.dp.toPx()), size = androidx.compose.ui.geometry.Size(w - 1.2.dp.toPx(), h - 1.2.dp.toPx()),
        cornerRadius = cr, style = Stroke(1.2.dp.toPx()),
    )
}
