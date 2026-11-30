package game;

import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MetaMessage;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.MidiEvent;
import javax.sound.midi.MidiUnavailableException;
import javax.sound.midi.Sequence;
import javax.sound.midi.Sequencer;
import javax.sound.midi.ShortMessage;
import javax.sound.midi.Track;

/** A short looping tune built note by note with Java's built-in MIDI synthesizer. */
public final class BackgroundMusic implements AutoCloseable {
    private Sequencer sequencer;

    public BackgroundMusic() {
        try {
            sequencer = MidiSystem.getSequencer();
            if (sequencer == null) return;
            sequencer.open();
            sequencer.setSequence(createTune());
            sequencer.setLoopCount(Sequencer.LOOP_CONTINUOUSLY);
        } catch (MidiUnavailableException | InvalidMidiDataException e) {
            close();
        }
    }

    public void start() {
        if (sequencer != null && !sequencer.isRunning()) sequencer.start();
    }

    public void toggle() {
        if (sequencer == null) return;
        if (sequencer.isRunning()) sequencer.stop();
        else sequencer.start();
    }

    public boolean isEnabled() {
        return sequencer != null && sequencer.isRunning();
    }

    @Override
    public void close() {
        if (sequencer != null) {
            sequencer.stop();
            sequencer.close();
            sequencer = null;
        }
    }

    private Sequence createTune() throws InvalidMidiDataException {
        Sequence sequence = new Sequence(Sequence.PPQ, 24);
        Track track = sequence.createTrack();
        setTempo(track, 128);

        setProgram(track, 0, 1);
        setProgram(track, 1, 13);
        setProgram(track, 2, 28);
        setVolume(track, 0, 72);
        setVolume(track, 1, 54);
        setVolume(track, 2, 60);

        int[] melody = {
            67, 0, 71, 74, 76, 74, 71, 67,
            69, 0, 74, 76, 79, 76, 74, 69,
            71, 0, 74, 76, 78, 76, 74, 71,
            67, 71, 74, 76, 79, 76, 74, 71
        };
        for (int i = 0; i < melody.length; i++) {
            if (melody[i] > 0) addNote(track, 0, melody[i], 74, i * 12L, 10);
        }

        int[] harmony = { 55, 0, 59, 0, 62, 0, 67, 0, 55, 0, 59, 0, 62, 0, 67, 0 };
        for (int i = 0; i < harmony.length; i++) {
            if (harmony[i] > 0) addNote(track, 1, harmony[i], 44, i * 24L, 16);
        }

        int[] bass = { 43, 43, 45, 48, 43, 43, 45, 50, 41, 41, 43, 46, 41, 41, 43, 48 };
        for (int i = 0; i < bass.length; i++) {
            addNote(track, 2, bass[i], 42, i * 24L, 18);
        }

        int[] drums = { 36, 0, 36, 0, 42, 0, 38, 0, 36, 0, 36, 0, 42, 0, 38, 0 };
        for (int i = 0; i < drums.length; i++) {
            if (drums[i] > 0) addDrum(track, drums[i], 52, i * 24L, 8);
        }
        return sequence;
    }

    private void setTempo(Track track, int beatsPerMinute) throws InvalidMidiDataException {
        int microsPerBeat = 60_000_000 / beatsPerMinute;
        byte[] tempo = {
            (byte) (microsPerBeat >>> 16),
            (byte) (microsPerBeat >>> 8),
            (byte) microsPerBeat
        };
        MetaMessage message = new MetaMessage();
        message.setMessage(0x51, tempo, tempo.length);
        track.add(new MidiEvent(message, 0));
    }

    private void addDrum(Track track, int pitch, int velocity, long start, long duration)
            throws InvalidMidiDataException {
        addNote(track, 9, pitch, velocity, start, duration);
    }

    private void setProgram(Track track, int channel, int program) throws InvalidMidiDataException {
        ShortMessage message = new ShortMessage();
        message.setMessage(ShortMessage.PROGRAM_CHANGE, channel, program, 0);
        track.add(new MidiEvent(message, 0));
    }

    private void setVolume(Track track, int channel, int volume) throws InvalidMidiDataException {
        ShortMessage message = new ShortMessage();
        message.setMessage(ShortMessage.CONTROL_CHANGE, channel, 7, volume);
        track.add(new MidiEvent(message, 0));
    }

    private void addNote(Track track, int channel, int pitch, int velocity, long start, long duration)
            throws InvalidMidiDataException {
        ShortMessage on = new ShortMessage();
        on.setMessage(ShortMessage.NOTE_ON, channel, pitch, velocity);
        track.add(new MidiEvent(on, start));
        ShortMessage off = new ShortMessage();
        off.setMessage(ShortMessage.NOTE_OFF, channel, pitch, 0);
        track.add(new MidiEvent(off, start + duration));
    }
}
