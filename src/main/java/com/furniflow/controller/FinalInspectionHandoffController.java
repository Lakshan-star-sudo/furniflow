package com.furniflow.controller;
import com.furniflow.service.FinalInspectionHandoffService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/production/final-inspection")
public class FinalInspectionHandoffController {
    private final FinalInspectionHandoffService service;
    public FinalInspectionHandoffController(FinalInspectionHandoffService service) { this.service=service; }
    @PostMapping("/prepare/{id}") public List<Long> prepare(@PathVariable Long id) { return service.prepare(id); }
}
