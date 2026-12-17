package com.furniflow;

import com.furniflow.dto.*;
import com.furniflow.entity.Role;
import com.furniflow.entity.User;
import com.furniflow.repository.UserRepository;
import com.furniflow.service.StaffManagementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StaffManagementServiceTests {
    @Mock UserRepository users;
    @Mock PasswordEncoder encoder;
    StaffManagementService service;
    @BeforeEach void setUp(){service=new StaffManagementService(users,encoder);}
    private User user(long id, String email, Role role){
        User u=new User();u.setUserId(id);u.setName("Test Staff");u.setEmail(email);u.setPassword("hash");u.setRole(role);u.setStatus("ACTIVE");return u;
    }
    @Test void createsEncodedAccountAndNormalizesEmail(){
        when(users.findByEmail("worker@example.com")).thenReturn(Optional.empty());
        when(encoder.encode("long-password")).thenReturn("safe-hash");
        when(users.saveAndFlush(any(User.class))).thenAnswer(c->{User u=c.getArgument(0);u.setUserId(2L);return u;});
        var created=service.create(new StaffCreateRequest(" Worker ","0700000000"," WORKER@EXAMPLE.COM ","long-password",Role.SALES_STAFF));
        assertEquals("worker@example.com",created.email());
        assertEquals("Worker",created.name());
        assertEquals("ACTIVE",created.status());
        verify(users).saveAndFlush(argThat(u->u.getPassword().equals("safe-hash")));
    }
    @Test void duplicateEmailRejected(){
        when(users.findByEmail("taken@example.com")).thenReturn(Optional.of(user(1,"taken@example.com",Role.ADMIN)));
        assertThrows(IllegalArgumentException.class,()->service.create(new StaffCreateRequest("X",null,"taken@example.com","long-password",Role.SALES_STAFF)));
        verify(users,never()).saveAndFlush(any());
    }
    @Test void adminCannotDeactivateSelf(){
        when(users.findById(1L)).thenReturn(Optional.of(user(1,"admin@example.com",Role.ADMIN)));
        assertThrows(IllegalArgumentException.class,()->service.status(1L,new StaffStatusRequest(false),"admin@example.com"));
        verify(users,never()).save(any());
    }
    @Test void lastActiveAdminCannotBeDemoted(){
        when(users.findById(1L)).thenReturn(Optional.of(user(1,"admin@example.com",Role.ADMIN)));
        when(users.countByRoleAndStatus(Role.ADMIN,"ACTIVE")).thenReturn(1L);
        assertThrows(IllegalArgumentException.class,()->service.role(1L,new StaffRoleRequest(Role.SALES_STAFF),"another@example.com"));
        verify(users,never()).save(any());
    }
    @Test void adminCannotDemoteSelfViaProfileUpdate(){
        when(users.findById(1L)).thenReturn(Optional.of(user(1,"admin@example.com",Role.ADMIN)));
        assertThrows(IllegalArgumentException.class,()->service.update(1L,new StaffUpdateRequest("Admin",null,"admin@example.com",Role.SALES_STAFF),"admin@example.com"));
        verify(users,never()).saveAndFlush(any());
    }
    @Test void deactivatingOtherStaffPersists(){
        when(users.findById(2L)).thenReturn(Optional.of(user(2,"worker@example.com",Role.SALES_STAFF)));
        when(users.save(any(User.class))).thenAnswer(c->c.getArgument(0));
        assertEquals("INACTIVE",service.status(2L,new StaffStatusRequest(false),"admin@example.com").status());
        verify(users).save(argThat(u->"INACTIVE".equals(u.getStatus())));
    }
}
