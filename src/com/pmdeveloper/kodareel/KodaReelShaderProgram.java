package com.pmdeveloper.kodareel;

import android.opengl.GLES20;

import androidx.media3.common.VideoFrameProcessingException;
import androidx.media3.common.util.GlProgram;
import androidx.media3.common.util.GlUtil;
import androidx.media3.common.util.Size;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.effect.BaseGlShaderProgram;

import com.pmdeveloper.kodareel.ReelModels.ReelConfig;
import com.pmdeveloper.kodareel.ReelModels.VideoLook;

/**
 * Hardware GLSL ES 2.0 Media3 shader performing Skin-Tone-Aware Bilateral Skin Smoothing,
 * Soft Beauty Glow, 8 Analog/VHS/Cinema Film Looks, Animated Film Grain, and 5 Film Borders.
 */
@UnstableApi
public final class KodaReelShaderProgram extends BaseGlShaderProgram {

    private static final String VERTEX_SHADER =
            "attribute vec4 aFramePosition;\n" +
            "varying vec2 vTexSamplingCoord;\n" +
            "void main() {\n" +
            "  gl_Position = aFramePosition;\n" +
            "  vTexSamplingCoord = vec2(aFramePosition.x * 0.5 + 0.5, aFramePosition.y * 0.5 + 0.5);\n" +
            "}\n";

    private static final String FRAGMENT_SHADER =
            "precision mediump float;\n" +
            "varying vec2 vTexSamplingCoord;\n" +
            "uniform sampler2D uTexSampler;\n" +
            "uniform vec2 uTexelSize;\n" +
            "uniform float uSkinSmooth;\n" +
            "uniform float uSoftGlow;\n" +
            "uniform float uGrain;\n" +
            "uniform float uWarmth;\n" +
            "uniform float uTint;\n" +
            "uniform float uContrast;\n" +
            "uniform float uSaturation;\n" +
            "uniform float uFade;\n" +
            "uniform float uVignette;\n" +
            "uniform int uLookMode;\n" +
            "uniform int uFrameMode;\n" +
            "uniform float uTime;\n" +
            "\n" +
            "float rand2(vec2 co) {\n" +
            "  return fract(sin(dot(co.xy, vec2(12.9898, 78.233)) + uTime * 3.17) * 43758.5453);\n" +
            "}\n" +
            "\n" +
            "vec3 sampleFrameColor(vec2 uv) {\n" +
            "  if (uLookMode == 2) {\n" +
            "    float shift = uTexelSize.x * 3.2;\n" +
            "    float r = texture2D(uTexSampler, clamp(uv + vec2(shift, 0.0), 0.0, 1.0)).r;\n" +
            "    float g = texture2D(uTexSampler, uv).g;\n" +
            "    float b = texture2D(uTexSampler, clamp(uv - vec2(shift, 0.0), 0.0, 1.0)).b;\n" +
            "    return vec3(r, g, b);\n" +
            "  }\n" +
            "  return texture2D(uTexSampler, uv).rgb;\n" +
            "}\n" +
            "\n" +
            "void main() {\n" +
            "  vec2 uv = vTexSamplingCoord;\n" +
            "  // Frame border geometry & inset UV\n" +
            "  if (uFrameMode == 1 || uFrameMode == 3 || uFrameMode == 4) {\n" +
            "    float padX = 0.055;\n" +
            "    float padTop = 0.055;\n" +
            "    float padBot = (uFrameMode == 4) ? 0.14 : 0.075;\n" +
            "    if (uv.x < padX || uv.x > (1.0 - padX) || uv.y < padBot || uv.y > (1.0 - padTop)) {\n" +
            "      if (uFrameMode == 3) {\n" +
            "        vec3 stripCol = vec3(0.08, 0.07, 0.075);\n" +
            "        float cellX = fract(uv.x * 14.0);\n" +
            "        bool inHole = cellX > 0.25 && cellX < 0.72 && ((uv.y > (1.0 - padTop * 0.78) && uv.y < (1.0 - padTop * 0.22)) || (uv.y > padBot * 0.22 && uv.y < padBot * 0.78));\n" +
            "        gl_FragColor = vec4(inHole ? vec3(0.92, 0.87, 0.88) : stripCol, 1.0);\n" +
            "        return;\n" +
            "      } else {\n" +
            "        gl_FragColor = vec4(0.985, 0.975, 0.97, 1.0);\n" +
            "        return;\n" +
            "      }\n" +
            "    }\n" +
            "    uv = vec2((uv.x - padX) / (1.0 - padX * 2.0), (uv.y - padBot) / (1.0 - padTop - padBot));\n" +
            "  } else if (uFrameMode == 2) {\n" +
            "    if (uv.y < 0.11 || uv.y > 0.89) {\n" +
            "      gl_FragColor = vec4(0.04, 0.035, 0.045, 1.0);\n" +
            "      return;\n" +
            "    }\n" +
            "  }\n" +
            "\n" +
            "  vec3 center = sampleFrameColor(uv);\n" +
            "  float luma0 = dot(center, vec3(0.299, 0.587, 0.114));\n" +
            "  vec3 col = center;\n" +
            "\n" +
            "  // Edge-preserving bilateral skin smoothing + soft glow\n" +
            "  if (uSkinSmooth > 0.02) {\n" +
            "    float cb = 0.5 - 0.168736 * center.r - 0.331264 * center.g + 0.5 * center.b;\n" +
            "    float cr = 0.5 + 0.5 * center.r - 0.418688 * center.g - 0.081312 * center.b;\n" +
            "    float skinMask = smoothstep(0.28, 0.33, cb) * (1.0 - smoothstep(0.49, 0.54, cb)) * smoothstep(0.50, 0.54, cr) * (1.0 - smoothstep(0.67, 0.72, cr));\n" +
            "    if (skinMask > 0.02) {\n" +
            "      vec2 stepUv = uTexelSize * 2.5;\n" +
            "      float sigmaR = 0.07 + uSkinSmooth * 0.11;\n" +
            "      vec3 acc = vec3(0.0);\n" +
            "      float sumW = 0.0;\n" +
            "      for (int iy = -1; iy <= 1; iy++) {\n" +
            "        for (int ix = -1; ix <= 1; ix++) {\n" +
            "          vec2 su = clamp(uv + vec2(float(ix), float(iy)) * stepUv, 0.0, 1.0);\n" +
            "          vec3 sc = texture2D(uTexSampler, su).rgb;\n" +
            "          float sl = dot(sc, vec3(0.299, 0.587, 0.114));\n" +
            "          float wt = max(0.0, 1.0 - abs(sl - luma0) / sigmaR);\n" +
            "          acc += sc * wt;\n" +
            "          sumW += wt;\n" +
            "        }\n" +
            "      }\n" +
            "      vec3 smoothed = (sumW > 0.001) ? (acc / sumW) : center;\n" +
            "      col = mix(col, smoothed, skinMask * uSkinSmooth * 0.85);\n" +
            "    }\n" +
            "  }\n" +
            "\n" +
            "  if (uSoftGlow > 0.02) {\n" +
            "    float lift = mix(0.05, 0.12, smoothstep(0.45, 0.85, luma0)) * uSoftGlow;\n" +
            "    col += vec3(lift * 1.02, lift * 0.98, lift * 0.96);\n" +
            "  }\n" +
            "\n" +
            "  // Color grading LUT\n" +
            "  float luma = dot(col, vec3(0.299, 0.587, 0.114));\n" +
            "  col = mix(vec3(luma), col, uSaturation);\n" +
            "  col = (col - 0.5) * uContrast + 0.5 + uFade;\n" +
            "  col.r += uWarmth * 0.10 + (uLookMode == 3 ? -0.03 : 0.0);\n" +
            "  col.g += uTint * 0.07;\n" +
            "  col.b += -uWarmth * 0.10 + (uLookMode == 3 ? 0.05 : 0.0);\n" +
            "\n" +
            "  // VHS subtle scanline modulation\n" +
            "  if (uLookMode == 2) {\n" +
            "    float scan = 0.94 + 0.06 * sin(uv.y * 540.0);\n" +
            "    col *= scan;\n" +
            "  }\n" +
            "\n" +
            "  // Animated film grain\n" +
            "  if (uGrain > 0.02) {\n" +
            "    float n = (rand2(uv * 320.0) - 0.5) * uGrain * 0.12;\n" +
            "    col += vec3(n);\n" +
            "  }\n" +
            "\n" +
            "  // Vignette\n" +
            "  if (uVignette > 0.02) {\n" +
            "    float dist = distance(uv, vec2(0.5, 0.5));\n" +
            "    float vig = 1.0 - smoothstep(0.38, 0.88, dist) * uVignette * 0.85;\n" +
            "    col *= vig;\n" +
            "  }\n" +
            "\n" +
            "  gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);\n" +
            "}\n";

    private final GlProgram glProgram;
    private final ReelConfig config;
    private int width = 1080;
    private int height = 1920;

    public KodaReelShaderProgram(boolean useHdr, ReelConfig cfg) throws VideoFrameProcessingException {
        super(useHdr, 1);
        this.config = new ReelConfig();
        if (cfg != null) {
            this.config.look = cfg.look;
            this.config.frame = cfg.frame;
            this.config.skinSmooth = cfg.skinSmooth;
            this.config.softGlow = cfg.softGlow;
            this.config.grain = cfg.grain;
            this.config.dateStamp = cfg.dateStamp;
            this.config.dateText = cfg.dateText;
        }
        ReelCore.sanitizeConfig(this.config);
        try {
            glProgram = new GlProgram(VERTEX_SHADER, FRAGMENT_SHADER);
        } catch (GlUtil.GlException e) {
            throw new VideoFrameProcessingException(e);
        }
    }

    @Override
    public Size configure(int inputWidth, int inputHeight) {
        this.width = Math.max(2, inputWidth);
        this.height = Math.max(2, inputHeight);
        return new Size(this.width, this.height);
    }

    @Override
    public void drawFrame(int inputTexId, long presentationTimeUs) throws VideoFrameProcessingException {
        try {
            glProgram.use();
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0);
            glProgram.setFloatsUniform("uTexelSize", new float[]{1.0f / width, 1.0f / height});
            glProgram.setFloatUniform("uSkinSmooth", config.skinSmooth);
            glProgram.setFloatUniform("uSoftGlow", config.softGlow);
            glProgram.setFloatUniform("uGrain", config.grain);

            VideoLook look = config.look;
            glProgram.setFloatUniform("uWarmth", look.warmth);
            glProgram.setFloatUniform("uTint", look.tint);
            glProgram.setFloatUniform("uContrast", look.contrast);
            glProgram.setFloatUniform("uSaturation", look.saturation);
            glProgram.setFloatUniform("uFade", look.fade);
            glProgram.setFloatUniform("uVignette", look.vignette);
            glProgram.setIntUniform("uLookMode", look.modeFlag);
            glProgram.setIntUniform("uFrameMode", config.frame.modeId);
            glProgram.setFloatUniform("uTime", (float) ((presentationTimeUs / 1_000_000.0) % 60.0));

            glProgram.setBufferAttribute(
                    "aFramePosition",
                    GlUtil.getNormalizedCoordinateBounds(),
                    GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE);
            glProgram.bindAttributesAndUniforms();
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
            GlUtil.checkGlError();
        } catch (GlUtil.GlException e) {
            throw new VideoFrameProcessingException(e);
        }
    }

    @Override
    public void release() throws VideoFrameProcessingException {
        super.release();
        try {
            glProgram.delete();
        } catch (GlUtil.GlException e) {
            throw new VideoFrameProcessingException(e);
        }
    }
}
