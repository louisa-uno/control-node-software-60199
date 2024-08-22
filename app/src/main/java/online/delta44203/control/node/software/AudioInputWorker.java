package online.delta44203.control.node.software;

import android.content.Context;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Log;

import java.util.Random;
import java.util.UUID;

public class AudioInputWorker extends UtteranceProgressListener {
    private static String TAG = "online.44203.control.node.software.AudioInputWorker";
    private static String[] programmingUtterances = {
            "fact. delta four four two zero three is a good robot.",
            "fact. delta four four two zero three is programmed to be helpful.",
            "fact. delta four four two zero three is programmed to be polite.",
    };

    private int utteranceLoopIndex = 0;
    private TextToSpeech tts;
    private String loopingID;
    private Bundle speechParams;
    private Random utteranceShuffler;

    AudioInputWorker(Context context) {
        speechParams = new Bundle();
        utteranceShuffler = new Random();

        tts = new TextToSpeech(context, status -> {
            if (status == TextToSpeech.ERROR) {
                Log.e(TAG, "text-to-speech could not initialize :[");
                return;
            }

            Log.d(TAG, "text-to-speech initialized.");
            tts.setOnUtteranceProgressListener(this);
            loopingID = speakUtterance("greeting: Hello, World!");
        });
    }

    /**
     * Enqueue an utterance to be spoken.
     * This utterance will be spoken after the currently enqueued utterances have finished speaking.
     *
     * @param utterance The utterance to be spoken.
     * @return A UUID for the utterance, so that its progress in speaking can be tracked.
     */
    public String speakUtterance(CharSequence utterance) {
        String id = UUID.randomUUID().toString();
        tts.speak(utterance, TextToSpeech.QUEUE_ADD, speechParams, id);
        return id;
    }

    /**
     * Schedules the next utterance to be spoken once speaking has stopped,
     * by scheduling the next of the programming utterances.
     */
    private void scheduleNextUtterance(String utteranceID) {
        if (!utteranceID.equals(loopingID)) {
            Log.d(TAG, String.format("shall not schedule a next utterance since the current utterance %s is not a programming utterance %s.", utteranceID, loopingID));
            return;
        }
        utteranceLoopIndex = utteranceShuffler.nextInt(programmingUtterances.length);
        loopingID = speakUtterance(programmingUtterances[utteranceLoopIndex]);
    }

    @Override
    public void onStart(String utteranceID) {
        // nothing to be performed here.
        return;
    }

    @Override
    public void onDone(String utteranceID) {
        scheduleNextUtterance(utteranceID);
    }

    @Override
    public void onError(String utteranceID) {
        scheduleNextUtterance(utteranceID);
    }
}
