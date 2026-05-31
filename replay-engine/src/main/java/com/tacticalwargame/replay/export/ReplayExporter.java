package com.tacticalwargame.replay.export;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.tacticalwargame.replay.config.ReplayEngineProperties;
import com.tacticalwargame.replay.model.*;
import com.tacticalwargame.replay.repository.ReplayRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.zip.GZIPOutputStream;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReplayExporter {

    private final ReplayRepository replayRepository;
    private final ObjectMapper objectMapper;
    private final ReplayEngineProperties properties;
    private final ExecutorService replayExportExecutor;

    public Future<Path> exportToJsonAsync(String gameId, ExportOptions options) {
        return replayExportExecutor.submit(() -> exportToJson(gameId, options));
    }

    public Path exportToJson(String gameId, ExportOptions options) throws IOException {
        log.info("Exporting replay {} to JSON", gameId);

        ReplayMetadata metadata = replayRepository.findMetadataByGameId(gameId)
                .orElseThrow(() -> new IllegalArgumentException("Replay not found: " + gameId));

        List<ReplayEvent> events = getFilteredEvents(gameId, options);
        List<ReplayIndex> indices = replayRepository.findIndicesByGameId(gameId);
        List<ReplayStateSnapshot> snapshots = options.isIncludeSnapshots()
                ? replayRepository.findSnapshotsByGameId(gameId)
                : Collections.emptyList();

        ReplayExportData exportData = new ReplayExportData();
        exportData.setMetadata(metadata);
        exportData.setEvents(events);
        exportData.setIndices(indices);
        exportData.setSnapshots(snapshots);
        exportData.setExportOptions(options);
        exportData.setExportedAt(LocalDateTime.now());

        Path outputPath = createOutputFile(gameId, "json", options.isCompress());

        if (options.isCompress()) {
            try (GZIPOutputStream gzipOut = new GZIPOutputStream(
                    new FileOutputStream(outputPath.toFile()));
                 OutputStreamWriter writer = new OutputStreamWriter(gzipOut, StandardCharsets.UTF_8)) {
                objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
                objectMapper.writeValue(writer, exportData);
            }
        } else {
            try (FileOutputStream fos = new FileOutputStream(outputPath.toFile());
                 OutputStreamWriter writer = new OutputStreamWriter(fos, StandardCharsets.UTF_8)) {
                objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
                objectMapper.writeValue(writer, exportData);
            }
        }

        log.info("Replay {} exported to {}", gameId, outputPath);
        return outputPath;
    }

    public Future<Path> exportEventsToCsvAsync(String gameId, ExportOptions options) {
        return replayExportExecutor.submit(() -> exportEventsToCsv(gameId, options));
    }

    public Path exportEventsToCsv(String gameId, ExportOptions options) throws IOException {
        log.info("Exporting events for replay {} to CSV", gameId);

        List<ReplayEvent> events = getFilteredEvents(gameId, options);

        Path outputPath = createOutputFile(gameId, "csv", options.isCompress());

        try (BufferedWriter writer = Files.newBufferedWriter(outputPath, StandardCharsets.UTF_8)) {
            writer.write("event_id,event_type,event_timestamp,relative_time_ms,round_number,player_id,event_sequence,is_key_event,description\n");

            for (ReplayEvent event : events) {
                String line = String.format("%s,%s,%s,%d,%d,%s,%d,%s,%s\n",
                        escapeCsv(event.getEventId()),
                        escapeCsv(event.getEventType()),
                        escapeCsv(event.getEventTimestamp().toString()),
                        event.getRelativeTimeMs(),
                        event.getRoundNumber(),
                        escapeCsv(event.getPlayerId()),
                        event.getEventSequence(),
                        event.getIsKeyEvent(),
                        escapeCsv(event.getKeyEventDescription()));
                writer.write(line);
            }
        }

        log.info("Events for replay {} exported to {}", gameId, outputPath);
        return outputPath;
    }

    public Future<Path> exportMetadataToJsonAsync(String gameId) {
        return replayExportExecutor.submit(() -> exportMetadataToJson(gameId));
    }

    public Path exportMetadataToJson(String gameId) throws IOException {
        log.info("Exporting metadata for replay {}", gameId);

        ReplayMetadata metadata = replayRepository.findMetadataByGameId(gameId)
                .orElseThrow(() -> new IllegalArgumentException("Replay not found: " + gameId));

        Path outputPath = createOutputFile(gameId, "metadata.json", false);

        try (FileOutputStream fos = new FileOutputStream(outputPath.toFile());
             OutputStreamWriter writer = new OutputStreamWriter(fos, StandardCharsets.UTF_8)) {
            objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
            objectMapper.writeValue(writer, metadata);
        }

        return outputPath;
    }

    public ExportSummary getExportSummary(String gameId) {
        ReplayMetadata metadata = replayRepository.findMetadataByGameId(gameId)
                .orElseThrow(() -> new IllegalArgumentException("Replay not found: " + gameId));

        long eventCount = replayRepository.countEventsByGameId(gameId);
        int snapshotCount = replayRepository.findSnapshotsByGameId(gameId).size();
        int keyEventCount = replayRepository.findKeyEventsByGameId(gameId).size();

        ExportSummary summary = new ExportSummary();
        summary.setGameId(gameId);
        summary.setGameName(metadata.getGameName());
        summary.setEventCount(eventCount);
        summary.setSnapshotCount(snapshotCount);
        summary.setKeyEventCount(keyEventCount);
        summary.setDurationSeconds(metadata.getDurationSeconds());
        summary.setTotalRounds(metadata.getTotalRounds());

        long estimatedJsonSize = estimateJsonSize(eventCount, snapshotCount);
        summary.setEstimatedJsonSizeBytes(estimatedJsonSize);
        summary.setEstimatedCompressedSizeBytes((long) (estimatedJsonSize * 0.3));

        return summary;
    }

    private List<ReplayEvent> getFilteredEvents(String gameId, ExportOptions options) {
        List<ReplayEvent> events = replayRepository.findEventsByGameId(gameId);

        if (options.getFilter() != null) {
            events = options.getFilter().filterEvents(events, options.getFilter());
        }

        if (options.getFromSequence() != null || options.getToSequence() != null) {
            int from = options.getFromSequence() != null ? options.getFromSequence() : 0;
            int to = options.getToSequence() != null ? options.getToSequence() : events.size() - 1;
            events = events.subList(Math.max(0, from), Math.min(events.size(), to + 1));
        }

        return events;
    }

    private Path createOutputFile(String gameId, String extension, boolean compress) throws IOException {
        String tempDir = properties.getExport().getTempDirectory();
        Files.createDirectories(Paths.get(tempDir));

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String fileName = String.format("replay_%s_%s.%s%s",
                gameId, timestamp, extension, compress ? ".gz" : "");

        return Paths.get(tempDir, fileName);
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private long estimateJsonSize(long eventCount, int snapshotCount) {
        long averageEventSize = 500;
        long averageSnapshotSize = 5000;
        long metadataSize = 2000;
        return metadataSize + (eventCount * averageEventSize) + (snapshotCount * averageSnapshotSize);
    }

    @Data
    public static class ExportOptions {
        private ReplayEventFilter filter;
        private Integer fromSequence;
        private Integer toSequence;
        private boolean includeSnapshots = false;
        private boolean compress = true;
        private String format = "JSON";
    }

    @Data
    public static class ReplayExportData {
        private ReplayMetadata metadata;
        private List<ReplayEvent> events;
        private List<ReplayIndex> indices;
        private List<ReplayStateSnapshot> snapshots;
        private ExportOptions exportOptions;
        private LocalDateTime exportedAt;
        private String exportVersion = "1.0";
    }

    @Data
    public static class ExportSummary {
        private String gameId;
        private String gameName;
        private long eventCount;
        private int snapshotCount;
        private int keyEventCount;
        private long durationSeconds;
        private int totalRounds;
        private long estimatedJsonSizeBytes;
        private long estimatedCompressedSizeBytes;
    }
}
