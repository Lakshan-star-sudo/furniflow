package com.furniflow.controller;

import com.furniflow.entity.QualityRework;
import com.furniflow.service.QualityReworkService;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/quality-reworks")
public class QualityReworkController {
    private final QualityReworkService service;
    public QualityReworkController(QualityReworkService service){this.service=service;}
    public record ReworkResponse(Long reworkId, Long stageId, Long failedCheckId,
        String status, String correctiveAction, String completionNotes,
        String completedBy, LocalDateTime createdAt, LocalDateTime completedAt) {}
    public record CompleteRequest(String completionNotes) {}
    private ReworkResponse response(QualityRework x){return new ReworkResponse(x.getReworkId(),
        x.getStage().getStageId(),x.getFailedCheck().getQualityCheckId(),x.getStatus(),
        x.getCorrectiveAction(),x.getCompletionNotes(),x.getCompletedBy(),x.getCreatedAt(),x.getCompletedAt());}
    @PostMapping("/recover-legacy-failures") public java.util.Map<String,Integer> recover() {
        return java.util.Map.of("created", service.recoverLegacyFailures());
    }
    @GetMapping public List<ReworkResponse> list(){return service.list().stream().map(this::response).toList();}
    @GetMapping("/stage/{id}") public List<ReworkResponse> byStage(@PathVariable Long id){return service.forStage(id).stream().map(this::response).toList();}
    @PostMapping("/{id}/complete") public ReworkResponse complete(@PathVariable Long id,@RequestBody CompleteRequest request){
        return response(service.complete(id, request.completionNotes()));
    }
}
