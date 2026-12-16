package com.furniflow.controller;

import com.furniflow.dto.*;
import com.furniflow.service.StaffManagementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/users")
public class StaffManagementController {
    private final StaffManagementService service;
    public StaffManagementController(StaffManagementService service) {this.service=service;}
    @GetMapping public List<UserResponse> list() {return service.all();}
    @GetMapping("/{id}") public UserResponse get(@PathVariable Long id) {return service.one(id);}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public UserResponse create(@Valid @RequestBody StaffCreateRequest request) {return service.create(request);}
    @PutMapping("/{id}") public UserResponse update(@PathVariable Long id,@Valid @RequestBody StaffUpdateRequest request,Authentication auth) {return service.update(id,request,auth.getName());}
    @PatchMapping("/{id}/role") public UserResponse role(@PathVariable Long id,@Valid @RequestBody StaffRoleRequest request,Authentication auth) {return service.role(id,request,auth.getName());}
    @PatchMapping("/{id}/status") public UserResponse status(@PathVariable Long id,@Valid @RequestBody StaffStatusRequest request,Authentication auth) {return service.status(id,request,auth.getName());}
}
