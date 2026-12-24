package com.stradaos.launcher;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;

import com.k2fsa.sherpa.onnx.GeneratedAudio;
import com.k2fsa.sherpa.onnx.GenerationConfig;
import com.k2fsa.sherpa.onnx.OfflineRecognizer;
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig;
import com.k2fsa.sherpa.onnx.OfflineStream;
import com.k2fsa.sherpa.onnx.OfflineTts;
import com.k2fsa.sherpa.onnx.OfflineTtsConfig;
import com.k2fsa.sherpa.onnx.OfflineTtsSupertonicModelConfig;

import java.io.File;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * LAHLAHI’s Track: voz natural y dictado, dentro de la pantalla y sin internet (sherpa-onnx, Apache-2.0).
 * Voz: Supertonic 2. Dictado: Fast Conformer en español de NVIDIA (CC-BY-4.0). Las frases de la ruta se preparan antes de
 * que toquen, así que aunque la pantalla sea lenta la voz sale a tiempo; si alguna no llega, habla la voz de Android.
 */
final class V1Voz {
    private V1Voz() { }
    static final String[] NAMES = {"N1 · mujer", "N2 · mujer", "N3 · mujer", "N4 · mujer", "N5 · mujer", "N6 · hombre", "N7 · hombre", "N8 · hombre", "N9 · hombre", "N10 · hombre"};
    static volatile float speed = 0;            // segundos de cálculo por segundo de voz, medidos aquí
    static volatile String state = "";

    private static File dir(Context c) { return new File(MapDownload.folder(c), "voz"); }
    static boolean has(Context c) { return new File(dir(c), "tts/vector_estimator.int8.onnx").length() > 1000000 && new File(dir(c), "tts/voice.bin").exists(); }
    static boolean hasAsr(Context c) { return new File(dir(c), "asr/model.int8.onnx").length() > 1000000; }
    static int voice(Context c) { return Math.max(0, Math.min(9, c.getSharedPreferences("launcher", 0).getInt("v1_voz", 0))); }

    // ───────────────────────── voz ─────────────────────────
    private static OfflineTts tts;
    private static HandlerThread th; private static Handler h;
    private static final Handler ui = new Handler(Looper.getMainLooper());
    private static final Map<String, short[]> cache = new LinkedHashMap<String, short[]>(16, 0.75f, true) { protected boolean removeEldestEntry(Map.Entry<String, short[]> e) { return size() > 16; } };
    private static int rate = 44100;
    private static volatile int turn;           // sube con cada frase: lo que estuviera sonando se calla
    private static volatile AudioTrack track;
    private static synchronized Handler hand() { if (h == null) { th = new HandlerThread("v1voz", android.os.Process.THREAD_PRIORITY_AUDIO); th.start(); h = new Handler(th.getLooper()); } return h; }

    private static OfflineTts engine(Context c) {
        if (tts != null) return tts;
        String d = new File(dir(c), "tts").getAbsolutePath() + "/";
        OfflineTtsSupertonicModelConfig m = new OfflineTtsSupertonicModelConfig();
        m.setDurationPredictor(d + "duration_predictor.int8.onnx"); m.setTextEncoder(d + "text_encoder.int8.onnx"); m.setVectorEstimator(d + "vector_estimator.int8.onnx"); m.setVocoder(d + "vocoder.int8.onnx");
        m.setTtsJson(d + "tts.json"); m.setUnicodeIndexer(d + "unicode_indexer.bin"); m.setVoiceStyle(d + "voice.bin");
        OfflineTtsConfig k = new OfflineTtsConfig(); k.getModel().setSupertonic(m); k.getModel().setNumThreads(Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors() / 2)));
        tts = new OfflineTts(null, k); rate = tts.sampleRate(); return tts;
    }
    private static String key(Context c, String t) { return voice(c) + "|" + t; }
    private static short[] make(Context c, String text) {
        String k = key(c, text); short[] r; synchronized (cache) { r = cache.get(k); } if (r != null) return r;
        GenerationConfig g = new GenerationConfig(); g.setSid(voice(c)); g.setSpeed(1.05f); g.setNumSteps(5); HashMap<String, String> x = new HashMap<String, String>(); x.put("lang", "es"); g.setExtra(x);
        long t0 = SystemClock.elapsedRealtime(); OfflineTts e = engine(c); long t1 = SystemClock.elapsedRealtime();
        GeneratedAudio a = e.generateWithConfig(say(text), g); float[] f = a.getSamples(); if (f == null || f.length < 2000) return null;
        float sec = f.length / (float) rate; speed = (SystemClock.elapsedRealtime() - t1) / 1000f / sec; state = String.format(java.util.Locale.ROOT, "arranque %d ms, %.1f s de voz en %.1f s", t1 - t0, sec, speed * sec); android.util.Log.i("LHTrack", "voz: " + state + " · " + text);
        float top = 0.05f; for (float v : f) top = Math.max(top, Math.abs(v)); float q = Math.min(4f, 0.92f / top);
        int lead = rate / 12; r = new short[f.length + lead]; for (int i = 0; i < f.length; i++) r[i + lead] = (short) (f[i] * q * 32767);
        synchronized (cache) { cache.put(k, r); } return r;
    }

    /** Dice el texto. Devuelve false si no está el paquete (entonces habla la voz de Android). */
    static boolean speak(final Context ctx, final String text) {
        final Context c = ctx.getApplicationContext(); if (!has(c)) return false;
        final int me = ++turn; hush();
        boolean ready; synchronized (cache) { ready = cache.containsKey(key(c, text)); }
        // si en esta pantalla prepararla ahora tardaría más de 4 s, mejor la de Android a tiempo
        if (!ready && speed > 0 && speed * text.length() / 14f > 4f) { prepare(c, text); return false; }
        hand().postAtFrontOfQueue(new Runnable() { public void run() {
            try { short[] a = make(c, text); if (a != null && me == turn) play(c, a, me); else if (a == null) sys(c, text); }
            catch (Throwable e) { state = "error: " + e; Guard.log("Voz: " + e); sys(c, text); }
        } });
        return true;
    }
    private static void sys(final Context c, final String t) { ui.post(new Runnable() { public void run() { Nav.speakSystem(c, t); } }); }
    static void prepare(final Context ctx, final String... texts) {
        final Context c = ctx.getApplicationContext(); if (!has(c)) return;
        for (final String t : texts) hand().post(new Runnable() { public void run() { try { make(c, t); } catch (Throwable e) { state = "error: " + e; } } });
    }
    private static void hush() { AudioTrack t = track; if (t != null) try { t.pause(); t.flush(); } catch (Throwable ignored) { } }
    @SuppressWarnings("deprecation") private static void play(final Context c, short[] a, int me) {
        final int ms = a.length * 1000 / rate; ui.post(new Runnable() { public void run() { Nav.requestNavFocus(c, ms + 600); } });
        SystemClock.sleep(120);   // lo que tarda la música en bajar
        int min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
        AudioTrack t = new AudioTrack(AudioManager.STREAM_MUSIC, rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(min, rate / 2), AudioTrack.MODE_STREAM); track = t;
        try {
            t.play(); int o = 0; while (o < a.length && me == turn) { int n = t.write(a, o, Math.min(rate / 10, a.length - o)); if (n <= 0) break; o += n; }
            if (me == turn) { t.stop(); long end = SystemClock.elapsedRealtime() + 700; while (me == turn && t.getPlaybackHeadPosition() < a.length && SystemClock.elapsedRealtime() < end) SystemClock.sleep(30); }
        } finally { track = null; try { t.release(); } catch (Throwable ignored) { } }
        if (me == turn) ui.post(new Runnable() { public void run() { Nav.abandonNavFocus(); } });
    }
    static void release() {
        turn++; hush();
        hand().post(new Runnable() { public void run() { if (tts != null) { try { tts.release(); } catch (Throwable ignored) { } tts = null; } synchronized (cache) { cache.clear(); } } });
        synchronized (V1Voz.class) { asrFree(); }
    }

    // ── cómo se dice ──
    private static final Pattern ROAD = Pattern.compile("\\b(AP|A|N|CV|CM|CN|C|E|M|MU|EX|LR|GR|SE|CA|CO|MA|AL|J|H|B|T|L|GI|TV|TP|BV|NA|GC|TF|LZ|FV|TE|CS|V)[- ]?(\\d{1,4})\\b");
    private static final HashMap<Character, String> LET = new HashMap<Character, String>();
    static { String[] l = "a be ce de e efe ge hache i jota ka ele eme ene o pe cu erre ese te u uve uve·doble equis i·griega zeta".split(" "); for (int i = 0; i < 26; i++) LET.put((char) ('A' + i), l[i].replace('·', ' ')); }
    static String say(String t) {
        t = t.replace("C/", "calle ").replace("Avda.", "avenida").replace("Av.", "avenida").replace("Ctra.", "carretera").replace("Pza.", "plaza").replace("Pl.", "plaza").replace("Sta.", "Santa").replace("Dr.", "doctor").replace("Pº", "paseo");
        Matcher m = ROAD.matcher(t); StringBuffer b = new StringBuffer();
        while (m.find()) { StringBuilder s = new StringBuilder(); for (char ch : m.group(1).toCharArray()) s.append(LET.get(ch)).append(' '); s.append(number(Integer.parseInt(m.group(2)))); m.appendReplacement(b, Matcher.quoteReplacement(s.toString())); }
        m.appendTail(b); t = b.toString();
        m = Pattern.compile("\\d{1,6}").matcher(t); b = new StringBuffer(); while (m.find()) m.appendReplacement(b, number(Integer.parseInt(m.group()))); m.appendTail(b);
        t = b.toString().replace(" / ", ", ").replace("·", ","); return t.endsWith(".") || t.endsWith("?") || t.endsWith("!") ? t : t + ".";
    }
    private static final String[] U = "cero uno dos tres cuatro cinco seis siete ocho nueve diez once doce trece catorce quince dieciséis diecisiete dieciocho diecinueve veinte veintiuno veintidós veintitrés veinticuatro veinticinco veintiséis veintisiete veintiocho veintinueve".split(" ");
    private static final String[] D = "x x x treinta cuarenta cincuenta sesenta setenta ochenta noventa".split(" "), C = "x ciento doscientos trescientos cuatrocientos quinientos seiscientos setecientos ochocientos novecientos".split(" ");
    static String number(int n) {
        if (n < 30) return U[n]; if (n < 100) return D[n / 10] + (n % 10 > 0 ? " y " + U[n % 10] : ""); if (n == 100) return "cien";
        if (n < 1000) return C[n / 100] + (n % 100 > 0 ? " " + number(n % 100) : ""); String k = n / 1000 == 1 ? "mil" : number(n / 1000).replaceAll("uno$", "ún") + " mil"; return k + (n % 1000 > 0 ? " " + number(n % 1000) : "");
    }

    // ───────────────────────── dictado ─────────────────────────
    interface Ear { void level(float v); void thinking(); void text(String t); void fail(String why); }
    private static OfflineRecognizer asr; private static volatile boolean listening, cut;
    private static OfflineRecognizer ears(Context c) {
        if (asr != null) return asr;
        String d = new File(dir(c), "asr").getAbsolutePath() + "/"; OfflineRecognizerConfig k = new OfflineRecognizerConfig();
        k.getModelConfig().getNemo().setModel(d + "model.int8.onnx"); k.getModelConfig().setTokens(d + "tokens.txt"); k.getModelConfig().setNumThreads(Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors() / 2)));
        return asr = new OfflineRecognizer(null, k);
    }
    private static void asrFree() { if (asr != null && !listening) { try { asr.release(); } catch (Throwable ignored) { } asr = null; } }
    private static final Runnable FREE = new Runnable() { public void run() { synchronized (V1Voz.class) { asrFree(); } } };
    static void enough() { cut = true; }

    /** Escucha hasta que te callas (o 9 s) y devuelve lo que has dicho. wav: solo pruebas. */
    static void listen(final Context ctx, final String wav, final Ear e) {
        if (listening) return; listening = true; cut = false; turn++; hush(); ui.removeCallbacks(FREE);
        final Context c = ctx.getApplicationContext();
        new Thread(new Runnable() { public void run() {
            float[] buf = new float[16000 * 10]; int n = 0; String err = null, txt = "";
            try {
                Thread pre = new Thread(new Runnable() { public void run() { try { synchronized (V1Voz.class) { ears(c); } } catch (Throwable ignored) { } } }); pre.start();   // se carga mientras hablas
                if (wav != null) n = readWav(wav, buf);
                else {
                    int min = AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
                    AudioRecord r = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, 16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(min, 16000));
                    if (r.getState() != AudioRecord.STATE_INITIALIZED) { r.release(); throw new IllegalStateException("El micrófono está ocupado"); }
                    try {
                        r.startRecording(); short[] s = new short[800]; float floor = 0.004f; int voiced = 0, quiet = 0, zero = 0;
                        while (!cut && n + s.length < 16000 * 9) {
                            int g = r.read(s, 0, s.length); if (g <= 0) throw new IllegalStateException("El micrófono no responde");
                            double q = 0; for (int i = 0; i < g; i++) { float v = s[i] / 32768f; buf[n++] = v; q += v * v; } float rms = (float) Math.sqrt(q / g); if (rms == 0) zero++;
                            final float lv = Math.min(1, rms * 9); ui.post(new Runnable() { public void run() { e.level(lv); } });
                            boolean on = rms > Math.max(0.010f, floor * 3f); if (!on) floor = floor * 0.95f + rms * 0.05f;
                            if (on) { voiced++; quiet = 0; } else quiet++;
                            if (voiced >= 5 && quiet >= 22) break;            // 1,1 s callado después de hablar
                            if (voiced < 5 && quiet > 110) break;             // no ha dicho nada
                        }
                        if (voiced < 5) throw new IllegalStateException(zero > 40 ? "El micrófono no da sonido. Si estás en CarPlay, puede que lo tenga él" : "No te he oído");
                    } finally { try { r.stop(); } catch (Throwable ignored) { } r.release(); }
                }
                ui.post(new Runnable() { public void run() { e.thinking(); } });
                float top = 0.02f; for (int i = 0; i < n; i++) top = Math.max(top, Math.abs(buf[i])); float k = Math.min(8, 0.7f / top); float[] x = new float[n + 6400]; for (int i = 0; i < n; i++) x[i + 3200] = buf[i] * k;
                pre.join(); OfflineRecognizer a; synchronized (V1Voz.class) { a = ears(c); }
                OfflineStream st = a.createStream(); st.acceptWaveform(x, 16000); a.decode(st); long t1 = SystemClock.elapsedRealtime(); txt = a.getResult(st).getText(); st.release(); android.util.Log.i("LHTrack", "oído: " + txt);
            } catch (Throwable x) { err = x instanceof IllegalStateException || x instanceof SecurityException ? x instanceof SecurityException ? "Falta el permiso del micrófono" : x.getMessage() : "No he podido escuchar (" + x.getClass().getSimpleName() + ")"; }
            listening = false; ui.postDelayed(FREE, 60000);
            final String fe = err, ft = txt == null ? "" : txt.replaceAll("[.¿?¡!]+", " ").trim();
            ui.post(new Runnable() { public void run() { if (fe != null) e.fail(fe); else if (ft.length() < 2) e.fail("No te he entendido"); else e.text(ft); } });
        } }, "v1oido").start();
    }
    private static int readWav(String f, float[] o) throws Exception { java.io.DataInputStream d = new java.io.DataInputStream(new java.io.BufferedInputStream(new java.io.FileInputStream(f))); try { d.skipBytes(44); int n = 0; while (n < o.length) { int a = d.read(), b = d.read(); if (b < 0) break; o[n++] = (short) (a | b << 8) / 32768f; } return n; } finally { d.close(); } }
}
