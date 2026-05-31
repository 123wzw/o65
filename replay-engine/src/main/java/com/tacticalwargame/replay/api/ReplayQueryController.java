package com.tacticalwargame.replay.api;

import com.tacticalwargame.replay.export.ReplayExporter;
import com.tacticalwargame.replay.export.VideoRenderer;
import com.tacticalwargame.replay.model.*;
import com.tacticalwargame.replay.repository.ReplayIndexService;
import com.tacticalwargame.replay.repository.ReplayMetadataService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Future;

@Slf4j
@RestController
@RequestMapping("/api/replays")
@RequiredArgsConstructor
public class ReplayQueryController {

    private final ReplayMetadataService metadataService;
    private final ReplayIndexService indexService;
    private final ReplayExporter replayExporter;
    private final VideoRenderer videoRenderer;

    @GetMapping("/{gameId}")
    public ResponseEntity<ReplayMetadata> getReplayMetadata(@PathVariable String gameId) {
        return metadataService.getMetadata(gameId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/exists/{gameId}")
    public ResponseEntity<Boolean> checkReplayExists(@PathVariable String gameId) {
        return ResponseEntity.ok(metadataService.exists(gameId));
    }

    @PostMapping("/search")
    public ResponseEntity<Page<ReplayMetadata>> searchReplays(@RequestBody ReplaySearchRequest request) {
        Page<ReplayMetadata> results = metadataService.searchReplays(request);
        return ResponseEntity.ok(results);
    }

    @GetMapping("/player/{playerId}")
    public ResponseEntity<List<ReplayMetadata>> getReplaysByPlayer(@PathVariable String playerId) {
        List<ReplayMetadata> replays = metadataService.getReplaysByPlayer(playerId);
        return ResponseEntity.ok(replays);
    }

    @GetMapping("/{gameId}/indices")
    public ResponseEntity<List<ReplayIndex>> getReplayIndices(@PathVariable String gameId) {
        if (!metadataService.exists(gameId)) {
            return ResponseEntity.notFound().build();
        }
        List<ReplayIndex> indices = indexService.getIndices(gameId);
        return ResponseEntity.ok(indices);
    }

    @GetMapping("/{gameId}/key-events")
    public ResponseEntity<List<KeyEventMarker>> getKeyEvents(@PathVariable String gameId) {
        if (!metadataService.exists(gameId)) {
            return ResponseEntity.notFound().build();
        }
        List<KeyEventMarker> keyEvents = indexService.getKeyEventMarkers(gameId);
        return ResponseEntity.ok(keyEvents);
    }

    @GetMapping("/{gameId}/event-counts")
    public ResponseEntity<Map<String, Long>> getEventCountsByType(@PathVariable String gameId) {
        if (!metadataService.exists(gameId)) {
            return ResponseEntity.notFound().build();
        }
        Map<String, Long> counts = metadataService.getEventCountByType(gameId);
        return ResponseEntity.ok(counts);
    }

    @GetMapping("/{gameId}/info")
    public ResponseEntity<Map<String, Object>> getReplayInfo(@PathVariable String gameId) {
        return metadataService.getMetadata(gameId)
                .map(metadata -> {
                    Map<String, Object> info = new java.util.HashMap<>();
                    info.put("metadata", metadata);
                    info.put("totalEvents", metadataService.getTotalEventCount(gameId));
                    info.put("totalRounds", metadataService.getTotalRounds(gameId));
                    info.put("totalDurationMs", metadataService.getTotalDuration(gameId));
                    info.put("eventTypes", indexService.getEventTypes(gameId));
                    info.put("playerIds", indexService.getPlayerIds(gameId));
                    return ResponseEntity.ok(info);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{gameId}/indices/by-round")
    public ResponseEntity<Map<Integer, List<ReplayIndex>>> getIndicesByRound(@PathVariable String gameId) {
        if (!metadataService.exists(gameId)) {
            return ResponseEntity.notFound().build();
        }
        Map<Integer, List<ReplayIndex>> indices = indexService.getIndicesByRound(gameId);
        return ResponseEntity.ok(indices);
    }

    @GetMapping("/{gameId}/indices/by-type")
    public ResponseEntity<Map<String, List<ReplayIndex>>> getIndicesByType(@PathVariable String gameId) {
        if (!metadataService.exists(gameId)) {
            return ResponseEntity.notFound().build();
        }
        Map<String, List<ReplayIndex>> indices = indexService.getIndicesByType(gameId);
        return ResponseEntity.ok(indices);
    }

    @GetMapping("/{gameId}/indices/by-player")
    public ResponseEntity<Map<String, List<ReplayIndex>>> getIndicesByPlayer(@PathVariable String gameId) {
        if (!metadataService.exists(gameId)) {
            return ResponseEntity.notFound().build();
        }
        Map<String, List<ReplayIndex>> indices = indexService.getIndicesByPlayer(gameId);
        return ResponseEntity.ok(indices);
    }

    @PostMapping("/{gameId}/export/json")
    public ResponseEntity<Resource> exportToJson(@PathVariable String gameId,
                                                 @RequestBody(required = false) ReplayExporter.ExportOptions options) throws IOException {
        if (options == null) {
            options = new ReplayExporter.ExportOptions();
        }

        Path outputPath = replayExporter.exportToJson(gameId, options);

        String fileName = outputPath.getFileName().toString();
        Resource resource = new FileSystemResource(outputPath);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .contentType(MediaType.APPLICATION_JSON)
                .contentLength(resource.contentLength())
                .body(resource);
    }

    @PostMapping("/{gameId}/export/csv")
    public ResponseEntity<Resource> exportEventsToCsv(@PathVariable String gameId,
                                                      @RequestBody(required = false) ReplayExporter.ExportOptions options) throws IOException {
        if (options == null) {
            options = new ReplayExporter.ExportOptions();
        }

        Path outputPath = replayExporter.exportEventsToCsv(gameId, options);

        String fileName = outputPath.getFileName().toString();
        Resource resource = new FileSystemResource(outputPath);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .contentLength(resource.contentLength())
                .body(resource);
    }

    @GetMapping("/{gameId}/export/summary")
    public ResponseEntity<ReplayExporter.ExportSummary> getExportSummary(@PathVariable String gameId) {
        if (!metadataService.exists(gameId)) {
            return ResponseEntity.notFound().build();
        }
        ReplayExporter.ExportSummary summary = replayExporter.getExportSummary(gameId);
        return ResponseEntity.ok(summary);
    }

    @PostMapping("/{gameId}/export/video")
    public ResponseEntity<Map<String, String>> exportToVideo(@PathVariable String gameId,
                                                              @RequestBody(required = false) VideoRenderer.VideoRenderOptions options) throws Exception {
        if (options == null) {
            options = new VideoRenderer.VideoRenderOptions();
        }

        Future<Path> future = videoRenderer.renderVideoAsync(gameId, options);
        String taskId = java.util.UUID.randomUUID().toString();

        return ResponseEntity.accepted()
                .body(Map.of(
                        "taskId", taskId,
                        "message", "Video render started",
                        "gameId", gameId
                ));
    }

    @PostMapping
    public ResponseEntity<ReplayMetadata> createReplayMetadata(@RequestBody ReplayMetadata metadata) {
        ReplayMetadata saved = metadataService.createMetadata(metadata);
        return ResponseEntity.ok(saved);
    }

    @PutMapping
    public ResponseEntity<ReplayMetadata> updateReplayMetadata(@RequestBody ReplayMetadata metadata) {
        if (!metadataService.exists(metadata.getGameId())) {
            return ResponseEntity.notFound().build();
        }
        ReplayMetadata saved = metadataService.updateMetadata(metadata);
        return ResponseEntity.ok(saved);
    }

    @DeleteMapping("/{gameId}")
    public ResponseEntity<Void> deleteReplay(@PathVariable String gameId) {
        if (!metadataService.exists(gameId)) {
            return ResponseEntity.notFound().build();
        }
        metadataService.deleteMetadata(gameId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{gameId}/mark-completed")
    public ResponseEntity<Void> markAsCompleted(@PathVariable String gameId) {
        if (!metadataService.exists(gameId)) {
            return ResponseEntity.notFound().build();
        }
        metadataService.markAsCompleted(gameId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{gameId}/key-events/{eventId}")
    public ResponseEntity<Void> markKeyEvent(@PathVariable String gameId,
                                              @PathVariable String eventId,
                                              @RequestParam(required = false) String description) {
        if (!metadataService.exists(gameId)) {
            return ResponseEntity.notFound().build();
        }
        indexService.markKeyEvent(gameId, eventId, description);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{gameId}/key-events/{eventId}")
    public ResponseEntity<Void> unmarkKeyEvent(@PathVariable String gameId,
                                                @PathVariable String eventId) {
        if (!metadataService.exists(gameId)) {
            return ResponseEntity.notFound().build();
        }
        indexService.unmarkKeyEvent(gameId, eventId);
        return ResponseEntity.noContent().build();
    }
}
