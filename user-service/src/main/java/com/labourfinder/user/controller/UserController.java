package com.labourfinder.user.controller;

import com.labourfinder.user.dto.UserProfileResponse;
import com.labourfinder.user.dto.UserRequest;
import com.labourfinder.user.dto.UserResponse;
import com.labourfinder.user.entity.Role;
import com.labourfinder.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "User account management")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Register a user (customer by default)")
    public ResponseEntity<UserResponse> create(@Valid @RequestBody UserRequest request) {
        UserResponse created = service.create(request);
        return ResponseEntity.created(locationOf(created.id())).body(created);
    }

    @PostMapping("/labour-accounts")
    @Operation(summary = "Find or create a LABOUR account by email (used by labour-service)")
    public ResponseEntity<UserResponse> ensureLabourAccount(@Valid @RequestBody UserRequest request) {
        UserService.AccountResult result = service.ensureLabourAccount(request);
        return result.created()
                ? ResponseEntity.created(locationOf(result.user().id())).body(result.user())
                : ResponseEntity.ok(result.user());
    }

    @GetMapping
    @Operation(summary = "List users, optionally filtered by role")
    public List<UserResponse> list(@RequestParam(required = false) Role role) {
        return service.list(role);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a user by id")
    public UserResponse get(@PathVariable Long id) {
        return service.getById(id);
    }

    @GetMapping("/search")
    @Operation(summary = "Find a user by email")
    public UserResponse findByEmail(@RequestParam String email) {
        return service.getByEmail(email);
    }

    @GetMapping("/{id}/profile")
    @Operation(summary = "User account plus labour profile from labour-service")
    public UserProfileResponse profile(@PathVariable Long id) {
        return service.getProfile(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a user")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UserRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a user (and their labour profile, if any)")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    private static URI locationOf(Long id) {
        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/users/{id}").buildAndExpand(id).toUri();
    }
}
