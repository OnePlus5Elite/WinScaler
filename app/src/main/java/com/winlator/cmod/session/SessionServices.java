package com.winlator.cmod.session;

import android.content.Context;
import com.winlator.cmod.midi.MidiHandler;
import com.winlator.cmod.midi.MidiManager;

import java.io.File;
import java.io.InputStream;
import java.util.function.Consumer;

import cn.sherlock.com.sun.media.sound.SF2Soundbank;

/** Services attached to a game session. */
public final class SessionServices {
    private SessionServices() {}

    /**
     * MIDI: the container's sound font ("" = none), loaded in the background; [started] gets the
     * running MIDI handler (the session stops it at exit).
     */
    public static void loadMidi(Context context, String soundFont, Consumer<MidiHandler> started) {
        if (soundFont == null || soundFont.isEmpty()) return;
        try {
            boolean builtIn = soundFont.equals(MidiManager.DEFAULT_SF2_FILE);
            final InputStream in = builtIn ? context.getAssets().open(MidiManager.SF2_ASSETS_DIR + "/" + soundFont) : null;
            MidiManager.OnMidiLoadedCallback callback = new MidiManager.OnMidiLoadedCallback() {
                @Override
                public void onSuccess(SF2Soundbank soundbank) {
                    MidiHandler handler = new MidiHandler();
                    handler.setSoundBank(soundbank);
                    handler.start();
                    started.accept(handler);
                }

                @Override
                public void onFailed(Exception e) {
                    if (in != null) try { in.close(); } catch (Exception ignored) {}
                }
            };
            if (builtIn) MidiManager.load(in, callback);
            else MidiManager.load(new File(MidiManager.getSoundFontDir(context), soundFont), callback);
        } catch (Exception ignored) {
        }
    }
}
