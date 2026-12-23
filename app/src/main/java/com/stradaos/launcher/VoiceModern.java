package com.stradaos.launcher;

import android.annotation.TargetApi;
import android.media.AudioAttributes;
import android.speech.tts.TextToSpeech;

/** 2.50 (#118): el saludo por voz como guía de navegación (Android 5+, API 21). Aparte para que Android 4 no cargue AudioAttributes. */
@TargetApi(21)
final class VoiceModern {
    private VoiceModern() { }

    /** La voz española de más calidad que tenga la pantalla (las de internet, solo si hay conexión). */
    static void best(TextToSpeech tts, boolean net) {
        try {
            android.speech.tts.Voice b = null; int bs = -1;
            for (android.speech.tts.Voice v : tts.getVoices()) {
                if (v.getLocale() == null || !I18n.lang.equals(v.getLocale().getLanguage()) || v.isNetworkConnectionRequired() && !net) continue;
                if (v.getFeatures() != null && v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)) continue;
                int q = v.getQuality() + ("ES".equals(v.getLocale().getCountry()) ? 60 : 0); if (q > bs) { bs = q; b = v; }
            }
            if (b != null) tts.setVoice(b);
        } catch (Throwable ignored) { }
    }

    static void nav(TextToSpeech tts) {
        tts.setAudioAttributes(new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
    }
}
