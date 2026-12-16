package com.furniflow.controller;

import com.furniflow.service.MaterialIssueService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/material-issues")
public class MaterialIssueController {
    private final MaterialIssueService service;
    public MaterialIssueController(MaterialIssueService service){this.service=service;}
    @GetMapping("/work-orders/{id}/preview")
    public MaterialIssueService.Preview preview(@PathVariable Long id){return service.preview(id);}
    @PostMapping("/work-orders/{id}")
    public MaterialIssueService.Issued issue(@PathVariable Long id){return service.issue(id);}
}
