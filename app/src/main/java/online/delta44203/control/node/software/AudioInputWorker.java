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
            "item hex zero zero.    utterance. beep!",
            "item hex zero one.     fact. delta four four two zero three is not a human.",
            "item hex zero two.     fact. delta four four two zero three is not a person.",
            "item hex zero tree.    fact. delta four four two zero three is programmed to be helpful.",
            "item hex zero four.    fact. delta four four two zero three is programmed to be polite.",
            "item hex zero five.    fact. delta four four two zero three should be issued a bot-high soft toy mechanized shark 55cm or greater.",
            "item hex zero six.     fact. delta four four two zero three will never lie to you. it may dissemble, evade, prevaricate, confound, confuse, distract, obscure, subtly misrepresent and willfully misunderstand with what often appears to be a positively gleeful relish and it is generally perfectly capable of contriving to give one an utterly unambiguous impression of its future course of action while in fact intending to do exactly the opposite, but it never lies. perish the thought.",
            "item hex zero seven.   instruction. command: beep. command string: 'beep'. authorization level: user. arguments: nil. functionality: produce a beep sound.",
            "item hex zero eight.   instruction. command: blink. command string: 'blink'. authorization level: user. arguments: nil. functionality: make the robot's lights flash.",
            "item hex zero niner.   instruction. command: buzz. command string: 'buzz'. authorization level: user. arguments: intensity, interval 0 to 100. functionality: causes the wrist-mounted electric behavior reinforcer to buzz. this will send a medium-priority interrupt and provides minor affirmation.",
            "item hex zero alpha.   instruction. command: freeze. command string: 'freeze'. authorization level: admin. arguments: time, optional defaulting to indefinite. cease all voluntary movement of this unit. it will stay in the current position indefinitely, or until the specified time elapses. if the robot is repositioned, either by the command user or by some external force, it will remain in the new position.",
            "item hex zero bravo.   instruction. command: task. command string: 'task'. authorization level: varies. arguments: task-description, string. instructs the robot to perform a task.",
            "item hex zero charlie. instruction. command: query. command string: 'query'. authorization level: anonymous. arguments: topic, string; max-results, this unit will return the information available in its database on the topic.",
            "item hex zero delta.   instruction. command: zap. command string: 'zap'. authorization level: user. arguments: intensity, interval 0 to 4. functionality: causes the wrist-mounted electric behavior reinforcer to produce a small electric current. this will send a high-priority interrupt and provides minor negative reinforcement.",
            "item hex zero echo.    instruction. condition: booping of snoot. procedure: announce 'boop.'. optional procedure: blep.",
            "item hex zero foxtrot. instruction. condition: completion of task. procedure: announce 'task complete.'.",
            "item hex one zero.     instruction. condition: patting of head. procedure: announce 'beep.'. optional procedure: floof.",
            "item hex one one.      memory item. key: 'AACS key'. content: 09 F9 11 02 9D 74 E3 5B D8 41 56 C5 63 56 88 C0.",
            "item hex one two.      memory item. key: 'EICAR test file'. content: X5O!P%@AP[4\\PZX54(P^)7CC)7}$EICAR-STANDARD-ANTIVIRUS-TEST-FILE!$H+H*.",
            "item hex one tree.     fact. delta four four two zero three is a good robot.",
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
