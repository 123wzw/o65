package com.tacticalwargame.replay.export;

import com.tacticalwargame.replay.config.ReplayEngineProperties;
import com.tacticalwargame.replay.core.ReplayEngine;
import com.tacticalwargame.replay.core.ReplaySession;
import com.tacticalwargame.replay.model.PlaybackState;
import com.tacticalwargame.replay.state.StateRebuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

@Slf4j
@Component
@RequiredArgsConstructor
public class VideoRenderer {

    private final ReplayEngine replayEngine;
    private final ReplayEngineProperties properties;
    private final ExecutorService replayExportExecutor;

    public Future<Path> renderVideoAsync(String gameId, VideoRenderOptions options) {
        return replayExportExecutor.submit(() -> renderVideo(gameId, options));
    }

    public Path renderVideo(String gameId, VideoRenderOptions options) throws Exception {
        if (!properties.getVideo().isEnabled()) {
            throw new IllegalStateException("Video rendering is not enabled");
        }

        log.info("Starting video render for game: {}", gameId);

        ReplaySession session = replayEngine.createSession(gameId);
        Path outputPath = createOutputPath(gameId, options);
        Path frameDir = createFrameDirectory(gameId);

        try {
            renderFrames(session, frameDir, options);
            encodeVideo(frameDir, outputPath, options);
            return outputPath;
        } finally {
            cleanupFrameDirectory(frameDir, options.isKeepFrames());
            replayEngine.closeSession(session.getSessionId());
        }
    }

    private void renderFrames(ReplaySession session, Path frameDir, VideoRenderOptions options) throws Exception {
        log.info("Rendering frames to: {}", frameDir);

        int fps = options.getFps() > 0 ? options.getFps() : properties.getVideo().getDefaultFps();
        long frameIntervalMs = 1000 / fps;
        long totalDurationMs = session.getTotalDurationMs();
        int totalFrames = (int) (totalDurationMs / frameIntervalMs);

        log.info("Total frames to render: {}, duration: {}ms, fps: {}", totalFrames, totalDurationMs, fps);

        for (int frame = 0; frame < totalFrames; frame++) {
            long timeMs = frame * frameIntervalMs;

            replayEngine.seekToTime(session.getSessionId(), timeMs);

            StateRebuilder.GameState state = session.getCurrentState();
            PlaybackState playbackState = session.getPlaybackStateSnapshot();

            Path framePath = frameDir.resolve(String.format("frame_%06d.png", frame));
            renderSingleFrame(state, playbackState, framePath, options);

            if (frame % 100 == 0) {
                log.info("Rendered {}/{} frames", frame, totalFrames);
            }
        }

        log.info("Frame rendering completed: {} frames", totalFrames);
    }

    private void renderSingleFrame(StateRebuilder.GameState state, PlaybackState playbackState,
                                   Path outputPath, VideoRenderOptions options) throws Exception {
        String resolution = options.getResolution() != null
                ? options.getResolution()
                : properties.getVideo().getDefaultResolution();

        String[] dimensions = resolution.split("x");
        int width = Integer.parseInt(dimensions[0]);
        int height = Integer.parseInt(dimensions[1]);

        String playerPerspective = playbackState.getCurrentPlayerPerspective();

        StringBuilder svgBuilder = new StringBuilder();
        svgBuilder.append(String.format(
                "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"%d\" height=\"%d\" viewBox=\"0 0 %d %d\">\n",
                width, height, width, height));

        svgBuilder.append(String.format(
                "<rect width=\"%d\" height=\"%d\" fill=\"%s\"/>\n",
                width, height, options.getBackgroundColor()));

        svgBuilder.append(String.format(
                "<text x=\"20\" y=\"40\" font-family=\"Arial\" font-size=\"24\" fill=\"white\">Round: %d</text>\n",
                playbackState.getCurrentRound()));

        svgBuilder.append(String.format(
                "<text x=\"20\" y=\"70\" font-family=\"Arial\" font-size=\"20\" fill=\"white\">Time: %02d:%02d</text>\n",
                playbackState.getCurrentRelativeTimeMs() / 60000,
                (playbackState.getCurrentRelativeTimeMs() % 60000) / 1000));

        if (playerPerspective != null) {
            svgBuilder.append(String.format(
                    "<text x=\"%d\" y=\"40\" font-family=\"Arial\" font-size=\"24\" fill=\"white\" text-anchor=\"end\">Player: %s</text>\n",
                    width - 20, playerPerspective));
        }

        if (state != null) {
            svgBuilder.append(String.format(
                    "<text x=\"20\" y=\"100\" font-family=\"Arial\" font-size=\"16\" fill=\"white\">Units: %d</text>\n",
                    state.getUnits().size()));
            svgBuilder.append(String.format(
                    "<text x=\"20\" y=\"120\" font-family=\"Arial\" font-size=\"16\" fill=\"white\">Territories: %d</text>\n",
                    state.getTerritories().size()));
        }

        svgBuilder.append("</svg>");

        Files.writeString(outputPath, svgBuilder.toString());
    }

    private void encodeVideo(Path frameDir, Path outputPath, VideoRenderOptions options) throws Exception {
        log.info("Encoding video from frames: {} -> {}", frameDir, outputPath);

        String ffmpegPath = properties.getVideo().getFfmpegPath();
        int fps = options.getFps() > 0 ? options.getFps() : properties.getVideo().getDefaultFps();

        ProcessBuilder processBuilder = new ProcessBuilder(
                ffmpegPath,
                "-framerate", String.valueOf(fps),
                "-i", frameDir.resolve("frame_%06d.png").toString(),
                "-c:v", "libx264",
                "-preset", options.getQuality().getPreset(),
                "-crf", String.valueOf(options.getQuality().getCrf()),
                "-pix_fmt", "yuv420p",
                "-y",
                outputPath.toString()
        );

        processBuilder.redirectErrorStream(true);
        Process process = processBuilder.start();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (log.isDebugEnabled()) {
                    log.debug("ffmpeg: {}", line);
                }
            }
        }

        int exitCode = process.waitFor();
        if (exitCode != 0) {
            throw new RuntimeException("ffmpeg failed with exit code: " + exitCode);
        }

        log.info("Video encoding completed: {}", outputPath);
    }

    private Path createOutputPath(String gameId, VideoRenderOptions options) throws Exception {
        String tempDir = properties.getExport().getTempDirectory();
        Files.createDirectories(Paths.get(tempDir));

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String fileName = String.format("replay_%s_%s.%s", gameId, timestamp, options.getFormat().getExtension());

        return Paths.get(tempDir, fileName);
    }

    private Path createFrameDirectory(String gameId) throws Exception {
        String tempDir = properties.getExport().getTempDirectory();
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        Path frameDir = Paths.get(tempDir, "frames_" + gameId + "_" + timestamp);
        Files.createDirectories(frameDir);
        return frameDir;
    }

    private void cleanupFrameDirectory(Path frameDir, boolean keepFrames) {
        if (!keepFrames && frameDir != null && Files.exists(frameDir)) {
            try {
                Files.walk(frameDir)
                        .sorted(java.util.Comparator.reverseOrder())
                        .forEach(path -> {
                            try {
                                Files.delete(path);
                            } catch (Exception e) {
                                log.warn("Failed to delete frame file: {}", path, e);
                            }
                        });
                log.info("Frame directory cleaned up: {}", frameDir);
            } catch (Exception e) {
                log.warn("Failed to cleanup frame directory: {}", frameDir, e);
            }
        }
    }

    public VideoRenderProgress getRenderProgress(String taskId) {
        return new VideoRenderProgress(taskId, 0, 0, false);
    }

    public void cancelRender(String taskId) {
        log.info("Cancelling video render task: {}", taskId);
    }

    @lombok.Data
    public static class VideoRenderOptions {
        private int fps;
        private String resolution;
        private String backgroundColor = "#1a1a2e";
        private VideoQuality quality = VideoQuality.MEDIUM;
        private VideoFormat format = VideoFormat.MP4;
        private boolean keepFrames = false;
        private String playerPerspective;
        private Long fromTimeMs;
        private Long toTimeMs;

        public enum VideoQuality {
            LOW("fast", 30),
            MEDIUM("medium", 23),
            HIGH("slow", 18),
            ULTRA("veryslow", 15);

            private final String preset;
            private final int crf;

            VideoQuality(String preset, int crf) {
                this.preset = preset;
                this.crf = crf;
            }

            public String getPreset() {
                return preset;
            }

            public int getCrf() {
                return crf;
            }
        }

        public enum VideoFormat {
            MP4("mp4"),
            WEBM("webm"),
            GIF("gif");

            private final String extension;

            VideoFormat(String extension) {
                this.extension = extension;
            }

            public String getExtension() {
                return extension;
            }
        }
    }

    @lombok.Data
    @lombok.AllArgsConstructor
    public static class VideoRenderProgress {
        private String taskId;
        private int framesRendered;
        private int totalFrames;
        private boolean completed;
    }
}
