package com.furniflow.service;

import com.furniflow.dto.*;
import com.furniflow.entity.Role;
import com.furniflow.entity.User;
import com.furniflow.exception.ResourceNotFoundException;
import com.furniflow.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Locale;

@Service
public class StaffManagementService {
    private final UserRepository users;
    private final PasswordEncoder passwords;
    public StaffManagementService(UserRepository users, PasswordEncoder passwords) {
        this.users = users;
        this.passwords = passwords;
    }
    private String email(String input) {return input.trim().toLowerCase(Locale.ROOT);}
    private User user(Long id) {return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("Staff account not found"));}
    private UserResponse response(User u) {return new UserResponse(u.getUserId(), u.getName(), u.getPhone(), u.getEmail(), u.getRole(), u.getStatus());}
    @Transactional(readOnly=true)
    public List<UserResponse> all() {return users.findAll().stream().sorted((a,b)->a.getUserId().compareTo(b.getUserId())).map(this::response).toList();}
    @Transactional(readOnly=true)
    public UserResponse one(Long id) {return response(user(id));}
    @Transactional
    public UserResponse create(StaffCreateRequest req) {
        String mail = email(req.email());
        if(users.findByEmail(mail).isPresent()) throw new IllegalArgumentException("Email is already registered");
        User u = new User();
        u.setName(req.name().trim());u.setPhone(req.phone()==null?null:req.phone().trim());
        u.setEmail(mail);u.setPassword(passwords.encode(req.password()));u.setRole(req.role());u.setStatus("ACTIVE");
        try {return response(users.saveAndFlush(u));}
        catch(DataIntegrityViolationException e) {throw new IllegalArgumentException("Email is already registered");}
    }
    @Transactional
    public UserResponse update(Long id, StaffUpdateRequest req, String actorEmail) {
        User u = user(id);String mail=email(req.email());
        if(u.getEmail().equalsIgnoreCase(actorEmail) && !u.getEmail().equalsIgnoreCase(mail))
            throw new IllegalArgumentException("You cannot change your own sign-in email in this session");
        if(u.getRole()==Role.ADMIN && req.role()!=Role.ADMIN) {
            if(u.getEmail().equalsIgnoreCase(actorEmail)) throw new IllegalArgumentException("You cannot remove your own administrator access");
            if("ACTIVE".equals(u.getStatus()) && users.countByRoleAndStatus(Role.ADMIN,"ACTIVE")<=1)
                throw new IllegalArgumentException("At least one active administrator must remain");
        }
        users.findByEmail(mail).ifPresent(found->{if(!found.getUserId().equals(id))throw new IllegalArgumentException("Email is already registered");});
        u.setName(req.name().trim());u.setPhone(req.phone()==null?null:req.phone().trim());u.setEmail(mail);u.setRole(req.role());
        try {return response(users.saveAndFlush(u));}
        catch(DataIntegrityViolationException e) {throw new IllegalArgumentException("Email is already registered");}
    }
    @Transactional
    public UserResponse role(Long id, StaffRoleRequest req, String actorEmail) {
        User u=user(id);
        if(email(u.getEmail()).equalsIgnoreCase(actorEmail) && req.role()!=Role.ADMIN) throw new IllegalArgumentException("You cannot remove your own administrator access");
        if(u.getRole()==Role.ADMIN && req.role()!=Role.ADMIN && "ACTIVE".equals(u.getStatus()) && users.countByRoleAndStatus(Role.ADMIN,"ACTIVE")<=1)
            throw new IllegalArgumentException("At least one active administrator must remain");
        u.setRole(req.role());return response(users.save(u));
    }
    @Transactional
    public UserResponse status(Long id, StaffStatusRequest req, String actorEmail) {
        User u=user(id);boolean deactivating=!req.active();
        if(deactivating && email(u.getEmail()).equalsIgnoreCase(actorEmail)) throw new IllegalArgumentException("You cannot deactivate your own account");
        if(deactivating && u.getRole()==Role.ADMIN && "ACTIVE".equals(u.getStatus()) && users.countByRoleAndStatus(Role.ADMIN,"ACTIVE")<=1)
            throw new IllegalArgumentException("At least one active administrator must remain");
        u.setStatus(req.active()?"ACTIVE":"INACTIVE");return response(users.save(u));
    }
}
