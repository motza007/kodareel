package com.pmdeveloper.kodareel;

import android.content.Context;

import androidx.media3.common.VideoFrameProcessingException;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.effect.GlEffect;
import androidx.media3.effect.GlShaderProgram;

import com.pmdeveloper.kodareel.ReelModels.ReelConfig;

@UnstableApi
public final class KodaReelGlEffect implements GlEffect {

    private final ReelConfig config;

    public KodaReelGlEffect(ReelConfig config) {
        this.config = config;
    }

    @Override
    public GlShaderProgram toGlShaderProgram(Context context, boolean useHdr) throws VideoFrameProcessingException {
        return new KodaReelShaderProgram(useHdr, config);
    }
}
