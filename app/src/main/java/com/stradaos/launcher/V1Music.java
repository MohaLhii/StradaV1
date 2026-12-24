package com.stradaos.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.AudioManager;
import android.media.MediaMetadataRetriever;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * StradaV1 / LAHLAHI’s Track: reproductor interno de música del USB (o de la memoria de la pantalla).
 * Busca canciones por carpetas, las toca con MediaPlayer y avisa a la pantalla de inicio para el globo del reproductor
 * (carátula, título, artista, anterior / play / siguiente).
 */
final class V1Music {
    interface Listener { void onMusic(); }   // siempre en el hilo principal

    private static final String[] EXT = {".mp3", ".flac", ".m4a", ".aac", ".ogg", ".wav", ".opus", ".wma"};

    private final Context ctx;
    private final Handler main = new Handler(Looper.getMainLooper());
    private Listener listener;
    private MediaPlayer mp;
    private List<File> queue = new ArrayList<File>();
    private int idx = -1;
    String title = "", artist = "";
    Bitmap cover;
    boolean playing;

    V1Music(Context c) { ctx = c.getApplicationContext(); }

    void setListener(Listener l) { listener = l; }

    boolean hasTrack() { return idx >= 0 && idx < queue.size(); }

    File current() { return hasTrack() ? queue.get(idx) : null; }
    /** Parte de la canción que ha sonado, 0…1. */
    float progress() { try { return mp != null && mp.getDuration() > 0 ? mp.getCurrentPosition() / (float) mp.getDuration() : 0; } catch (Throwable e) { return 0; } }
    long durMs() { try { return mp != null ? Math.max(0, mp.getDuration()) : 0; } catch (Throwable e) { return 0; } }
    void seek(float f) { try { if (mp != null) mp.seekTo((int) (f * mp.getDuration())); } catch (Throwable ignored) { } }

    // ───────────────────────── búsqueda ─────────────────────────

    /** Carpetas con música («carpeta» → canciones ordenadas), buscando en los USB, la tarjeta y la memoria. */
    static Map<File, List<File>> scan() {
        List<File> roots = new ArrayList<File>();
        for (String base : new String[]{"/storage", "/mnt/media_rw", "/mnt/usb_storage", "/mnt"}) {
            File[] fs = new File(base).listFiles();
            if (fs == null) continue;
            for (File f : fs) {
                String n = f.getName();
                if (n.equals("self") || n.equals("emulated") || n.equals("sdcard") || n.equals("secure") || n.equals("asec")
                    || n.equals("obb") || n.equals("runtime") || n.equals("user") || n.equals("vendor") || n.equals("media_rw")
                    || n.equals("expand") || n.equals("appfuse") || n.equals("product") || n.equals("pass_through")) continue;
                if (f.isDirectory() && f.canRead() && !roots.contains(f)) roots.add(f);
            }
        }
        roots.add(new File("/storage/emulated/0/Music"));
        roots.add(new File("/storage/emulated/0/Download"));
        Map<File, List<File>> out = new LinkedHashMap<File, List<File>>();
        for (File r : roots) walk(r, 0, out);
        for (List<File> l : out.values()) sortByName(l);
        return out;
    }

    private static void walk(File dir, int depth, Map<File, List<File>> out) {
        if (depth > 7 || out.size() > 400) return;
        File[] fs = dir.listFiles();
        if (fs == null) return;
        for (File f : fs) {
            String n = f.getName();
            if (n.startsWith(".") || n.equals("Android") || n.equals("LOST.DIR")) continue;
            if (f.isDirectory()) walk(f, depth + 1, out);
            else if (isAudio(n)) {
                List<File> l = out.get(dir);
                if (l == null) { l = new ArrayList<File>(); out.put(dir, l); }
                l.add(f);
            }
        }
    }

    static boolean isAudio(String n) {
        String l = n.toLowerCase(Locale.ROOT);
        for (String e : EXT) if (l.endsWith(e)) return true;
        return false;
    }

    private static void sortByName(List<File> l) {
        Collections.sort(l, new Comparator<File>() { public int compare(File a, File b) { return a.getName().compareToIgnoreCase(b.getName()); } });
    }

    // ───────────────────────── reproducción ─────────────────────────

    private final AudioManager.OnAudioFocusChangeListener focus = new AudioManager.OnAudioFocusChangeListener() {
        public void onAudioFocusChange(int c) {
            if (c == AudioManager.AUDIOFOCUS_LOSS) pause();
            else if (c == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) { if (playing) { pause(); resumeOnGain = true; } }
            else if (c == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) { if (mp != null) mp.setVolume(0.3f, 0.3f); }
            else if (c == AudioManager.AUDIOFOCUS_GAIN) {
                if (mp != null) mp.setVolume(1f, 1f);
                if (resumeOnGain) { resumeOnGain = false; play(); }
            }
        }
    };
    private boolean resumeOnGain;

    void playQueue(List<File> q, int i) {
        queue = new ArrayList<File>(q);
        load(i, true);
    }

    private void load(int i, boolean start) {
        if (queue.isEmpty()) return;
        idx = (i % queue.size() + queue.size()) % queue.size();
        File f = queue.get(idx);
        release();
        readTags(f);
        try {
            mp = new MediaPlayer();
            mp.setAudioStreamType(AudioManager.STREAM_MUSIC);
            mp.setDataSource(f.getAbsolutePath());
            mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() { public void onCompletion(MediaPlayer p) { next(); } });
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener() { public boolean onError(MediaPlayer p, int w, int e) {
                main.postDelayed(new Runnable() { public void run() { next(); } }, 400); return true; } });
            mp.prepare();
            if (start) play(); else { playing = false; tell(); }
        } catch (Throwable e) {
            Guard.log("Música: " + e);
            playing = false;
            tell();
        }
    }

    private void readTags(File f) {
        String n = f.getName();
        int dot = n.lastIndexOf('.');
        title = dot > 0 ? n.substring(0, dot) : n;
        artist = f.getParentFile() != null ? f.getParentFile().getName() : "";
        cover = null;
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(f.getAbsolutePath());
            String t = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE);
            String a = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST);
            if (t != null && t.trim().length() > 0) title = t.trim();
            if (a != null && a.trim().length() > 0) artist = a.trim();
            byte[] pic = r.getEmbeddedPicture();
            if (pic != null) {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inSampleSize = 2;
                cover = BitmapFactory.decodeByteArray(pic, 0, pic.length, o);
            }
        } catch (Throwable ignored) {
        } finally { try { r.release(); } catch (Throwable ignored) { } }
        if (cover == null && f.getParentFile() != null) {   // carátula de la carpeta (cover.jpg, folder.jpg…)
            for (String c : new String[]{"cover.jpg", "folder.jpg", "Cover.jpg", "Folder.jpg", "cover.png", "front.jpg", "AlbumArt.jpg"}) {
                File cf = new File(f.getParentFile(), c);
                if (cf.exists()) {
                    BitmapFactory.Options o = new BitmapFactory.Options();
                    o.inSampleSize = 2;
                    cover = BitmapFactory.decodeFile(cf.getAbsolutePath(), o);
                    if (cover != null) break;
                }
            }
        }
    }

    void play() {
        if (mp == null) { if (hasTrack()) load(idx, true); return; }
        try {
            AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
            am.requestAudioFocus(focus, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
            mp.start();
            playing = true;
        } catch (Throwable e) { playing = false; }
        tell();
    }

    void pause() {
        try { if (mp != null && mp.isPlaying()) mp.pause(); } catch (Throwable ignored) { }
        playing = false;
        tell();
    }

    void toggle() { if (playing) pause(); else play(); }

    void next() { if (hasTrack()) load(idx + 1, true); }

    /** Anterior: si la canción va por más de 4 s, vuelve a empezarla. */
    void prev() {
        if (!hasTrack()) return;
        try { if (mp != null && mp.getCurrentPosition() > 4000) { mp.seekTo(0); return; } } catch (Throwable ignored) { }
        load(idx - 1, true);
    }

    void stop() {
        release();
        playing = false;
        try { ((AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE)).abandonAudioFocus(focus); } catch (Throwable ignored) { }
        tell();
    }

    private void release() {
        if (mp != null) { try { mp.release(); } catch (Throwable ignored) { } mp = null; }
    }

    private void tell() {
        main.post(new Runnable() { public void run() { if (listener != null) try { listener.onMusic(); } catch (Throwable ignored) { } } });
    }
}
