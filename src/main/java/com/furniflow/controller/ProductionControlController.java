package com.furniflow.controller;
import com.furniflow.service.*;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/production/control")
public class ProductionControlController {
    private final ProductionRoutingService routes;private final ProductionControlService control;
    public ProductionControlController(ProductionRoutingService routes,ProductionControlService control){this.routes=routes;this.control=control;}
    public record RoutingInput(List<String> operations){}
    public record ProgressInput(String action,String notes){}
    @GetMapping("/routing/{productId}") public ProductionRoutingService.Routing routing(@PathVariable Long productId){return routes.get(productId);}
    @PutMapping("/routing/{productId}") public ProductionRoutingService.Routing save(@PathVariable Long productId,@RequestBody RoutingInput input){return routes.save(productId,input.operations());}
    @PostMapping("/operations/{stageId}") public ProductionControlService.Progress progress(@PathVariable Long stageId,@RequestBody ProgressInput input){return control.progress(stageId,input.action(),input.notes());}
}
