package com.labourfinder.user.service;

import com.labourfinder.user.client.LabourProfile;
import com.labourfinder.user.client.LabourServiceClient;
import com.labourfinder.user.dto.UserProfileResponse;
import com.labourfinder.user.dto.UserRequest;
import com.labourfinder.user.dto.UserResponse;
import com.labourfinder.user.entity.Role;
import com.labourfinder.user.entity.User;
import com.labourfinder.user.exception.DuplicateResourceException;
import com.labourfinder.user.exception.ResourceNotFoundException;
import com.labourfinder.user.exception.ServiceUnavailableException;
import com.labourfinder.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository repository;
    private final LabourServiceClient labourClient;

    public UserService(UserRepository repository, LabourServiceClient labourClient) {
        this.repository = repository;
        this.labourClient = labourClient;
    }

    /** Result of {@link #ensureLabourAccount}; {@code created} tells the controller whether to return 201 or 200. */
    public record AccountResult(UserResponse user, boolean created) {
    }

    @Transactional
    public UserResponse create(UserRequest request) {
        String email = normalizeEmail(request.email());
        if (repository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("A user with email " + email + " already exists");
        }
        User user = new User();
        apply(user, request, email);
        user.setRole(request.role() == null ? Role.CUSTOMER : request.role());
        return UserResponse.from(repository.save(user));
    }

    /**
     * Called by labour-service during labour registration. Finds the account by email or creates it,
     * and makes sure it carries the LABOUR role. Existing name/phone are left untouched.
     */
    @Transactional
    public AccountResult ensureLabourAccount(UserRequest request) {
        String email = normalizeEmail(request.email());
        return repository.findByEmailIgnoreCase(email)
                .map(existing -> {
                    existing.setRole(Role.LABOUR);
                    return new AccountResult(UserResponse.from(existing), false);
                })
                .orElseGet(() -> {
                    User user = new User();
                    apply(user, request, email);
                    user.setRole(Role.LABOUR);
                    return new AccountResult(UserResponse.from(repository.save(user)), true);
                });
    }

    public List<UserResponse> list(Role role) {
        List<User> users = role == null ? repository.findAll() : repository.findByRole(role);
        return users.stream().map(UserResponse::from).toList();
    }

    public UserResponse getById(Long id) {
        return UserResponse.from(find(id));
    }

    public UserResponse getByEmail(String email) {
        return repository.findByEmailIgnoreCase(normalizeEmail(email))
                .map(UserResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("No user with email " + email));
    }

    /** User account plus labour profile (fetched from labour-service) when the user is a labour. */
    public UserProfileResponse getProfile(Long id) {
        User user = find(id);
        if (user.getRole() != Role.LABOUR) {
            return new UserProfileResponse(UserResponse.from(user), null, true);
        }
        try {
            LabourProfile profile = labourClient.findByUserId(id).orElse(null);
            return new UserProfileResponse(UserResponse.from(user), profile, true);
        } catch (ServiceUnavailableException e) {
            // Degrade gracefully: the account itself is still useful without the labour details.
            return new UserProfileResponse(UserResponse.from(user), null, false);
        }
    }

    @Transactional
    public UserResponse update(Long id, UserRequest request) {
        User user = find(id);
        String email = normalizeEmail(request.email());
        if (!user.getEmail().equalsIgnoreCase(email) && repository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("A user with email " + email + " already exists");
        }
        apply(user, request, email);
        if (request.role() != null) {
            user.setRole(request.role());
        }
        return UserResponse.from(user);
    }

    /** Deletes the user; for LABOUR users the linked labour profile is removed first so no orphan remains. */
    @Transactional
    public void delete(Long id) {
        User user = find(id);
        if (user.getRole() == Role.LABOUR) {
            labourClient.deleteByUserId(id);
        }
        repository.delete(user);
    }

    private User find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User " + id + " not found"));
    }

    private static void apply(User user, UserRequest request, String email) {
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPhone(request.phone().trim());
        user.setCity(request.city() == null ? null : request.city().trim());
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }
}
