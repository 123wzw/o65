package com.tacticalwargame.replay.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Data
@Configuration
@ConfigurationProperties(prefix = "replay")
public class ReplayEngineProperties {

    private Engine engine = new Engine();
    private Websocket websocket = new Websocket();
    private Export export = new Export();
    private Video video = new Video();

    @Data
    public static class Engine {
        private int maxSessions = 100;
        private int sessionTimeoutMinutes = 30;
        private double defaultSpeed = 1.0;
        private double minSpeed = 0.25;
        private double maxSpeed = 8.0;
        private int snapshotIntervalEvents = 100;
        private int pageSize = 500;
        private int eventCacheSize = 10000;
        private boolean enableReversePlayback = true;
        private List<String> keyEventTypes;
    }

    @Data
    public static class Websocket {
        private String endpoint = "/ws/replay";
        private int heartbeatInterval = 30000;
    }

    @Data
    public static class Export {
        private String tempDirectory = "/tmp/replay-exports";
        private String maxExportSize = "500MB";
    }

    @Data
    public static class Video {
        private boolean enabled = false;
        private String ffmpegPath = "/usr/bin/ffmpeg";
        private int defaultFps = 30;
        private String defaultResolution = "1920x1080";
    }
}
