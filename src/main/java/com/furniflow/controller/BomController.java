package com.furniflow.controller;

import com.furniflow.service.BomService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/bom")
public class BomController {
    private final BomService service;
    public BomController(BomService service){this.service=service;}
    @GetMapping("/products/{id}")
    public List<BomService.BomLine> lines(@PathVariable Long id){return service.getBom(id);}
    @PutMapping("/products/{id}")
    public List<BomService.BomLine> replace(@PathVariable Long id,@RequestBody List<BomService.BomInput> lines){
        return service.replaceBom(id,lines);
    }
    @GetMapping("/products/{id}/requirements")
    public BomService.Requirements requirements(@PathVariable Long id,@RequestParam(defaultValue="1") int quantity){
        return service.requirements(id,quantity);
    }
    @GetMapping("/orders/{id}/requirements")
    public BomService.OrderRequirements orderRequirements(@PathVariable Long id){return service.orderRequirements(id);}
}
