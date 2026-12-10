package com.mycompany.iwish_client;

import java.net.URL;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.effect.BoxBlur;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.util.Duration;

/**
 * Wires the "Your gift is on its way" pop-up (giftBought.fxml) and plays the
 * short video the buyers left for the wish list owner.
 */
public class GiftVideoPopup {

    // Put a sample video here to test: src/main/resources/com/mycompany/iwish_client/videos/gift.mp4
    private static final String SAMPLE_VIDEO = "videos/gift.mp4";

    private final StackPane overlay;   // the dark layer + card (from giftBought.fxml)
    private final Node content;        // the screen behind it (this is the part we blur)

    private final MediaView mediaView;
    private final Node videoPlaceholder;
    private final Button playButton;
    private final ProgressBar videoProgress;
    private final Label videoTimeLabel;

    private MediaPlayer player;

    public GiftVideoPopup(StackPane overlay, Node content) {
        this.overlay = overlay;
        this.content = content;

        mediaView = (MediaView) overlay.lookup("#giftMediaView");
        videoPlaceholder = overlay.lookup("#videoPlaceholder");
        playButton = (Button) overlay.lookup("#playButton");
        videoProgress = (ProgressBar) overlay.lookup("#videoProgress");
        videoTimeLabel = (Label) overlay.lookup("#videoTimeLabel");

        Button closeButton = (Button) overlay.lookup("#closeVideoButton");
        Button sayThanksButton = (Button) overlay.lookup("#sayThanksButton");
        closeButton.setOnAction(e -> hide());
        sayThanksButton.setOnAction(e -> sayThanks());
        playButton.setOnAction(e -> togglePlay());
        mediaView.setOnMouseClicked(e -> togglePlay());

        overlay.setVisible(false);
    }

    /** Opens the pop-up with the sample video (if there is one in the resources). */
    public void show() {
        URL sample = App.class.getResource(SAMPLE_VIDEO);
        show(sample == null ? null : sample.toExternalForm());
    }

    /**
     * Opens the pop-up with a video.
     * @param videoUrl e.g. "file:/C:/iwish/videos/123.mp4" (from the server), or null for no video
     */
    public void show(String videoUrl) {
        stopVideo();
        videoProgress.setProgress(0);
        videoTimeLabel.setText("0:00");
        videoPlaceholder.setVisible(true);

        if (videoUrl != null) {
            try {
                // use a local variable in the lambdas: "player" becomes null when the pop-up closes
                MediaPlayer p = new MediaPlayer(new Media(videoUrl));
                player = p;
                mediaView.setMediaPlayer(p);
                p.currentTimeProperty().addListener((obs, old, now) -> updateProgress(p, now));
                p.setOnEndOfMedia(() -> {
                    p.stop();
                    videoPlaceholder.setVisible(true);
                });
            } catch (Exception ex) {
                // bad file / unsupported format: keep the placeholder
                System.out.println("Could not load the gift video: " + ex.getMessage());
                player = null;
            }
        }

        content.setEffect(new BoxBlur(8, 8, 3));
        overlay.setVisible(true);
    }

    public void hide() {
        stopVideo();
        overlay.setVisible(false);
        content.setEffect(null);
    }

    private void togglePlay() {
        if (player == null) {
            System.out.println("No video for this gift yet");
            return;
        }
        if (player.getStatus() == MediaPlayer.Status.PLAYING) {
            player.pause();
            videoPlaceholder.setVisible(true);
        } else {
            player.play();
            videoPlaceholder.setVisible(false);
        }
    }

    private void updateProgress(MediaPlayer p, Duration now) {
        Duration total = p.getTotalDuration();
        if (total != null && total.toMillis() > 0) {
            videoProgress.setProgress(now.toMillis() / total.toMillis());
        }
        int seconds = (int) now.toSeconds();
        videoTimeLabel.setText(seconds / 60 + ":" + String.format("%02d", seconds % 60));
    }

    private void stopVideo() {
        if (player != null) {
            player.stop();
            player.dispose();
            player = null;
        }
        mediaView.setMediaPlayer(null);
    }

    private void sayThanks() {
        // TODO: open the chat with the buyers. For now just close the pop-up.
        hide();
        try {
            App.setRoot("chats");
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }
}
