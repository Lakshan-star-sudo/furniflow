package com.furniflow.controller;

import com.furniflow.dto.UserResponse;
import com.furniflow.entity.Role;
import com.furniflow.repository.UserRepository;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/staff")
public class ActiveDriverController {
  private final UserRepository users;
  public ActiveDriverController(UserRepository users){this.users=users;}
  @GetMapping("/active-drivers")
  public List<UserResponse> drivers(){
    return users.findAll().stream()
        .filter(u->u.getRole()==Role.DELIVERY_DRIVER && "ACTIVE".equals(u.getStatus()))
        .map(u->new UserResponse(u.getUserId(),u.getName(),u.getPhone(),
                u.getEmail(),u.getRole(),u.getStatus())).toList();
  }
}
