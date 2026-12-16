package com.furniflow.controller;
import com.furniflow.service.BusinessReportService;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/reports")
public class BusinessReportController {
    private final BusinessReportService service;
    public BusinessReportController(BusinessReportService service){this.service=service;}
    @GetMapping("/{type}")
    public BusinessReportService.Report get(@PathVariable("type") String type,
           @RequestParam(name="from",required=false) String from,
           @RequestParam(name="to",required=false) String to){return service.get(type,from,to);}
}
