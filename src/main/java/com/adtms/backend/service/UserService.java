package com.adtms.backend.service;

import com.adtms.backend.dto.UserRequest;
import com.adtms.backend.entity.Role;
import com.adtms.backend.entity.RoleName;
import com.adtms.backend.entity.User;
import com.adtms.backend.exception.BadRequestException;
import com.adtms.backend.exception.ResourceNotFoundException;
import com.adtms.backend.repository.RoleRepository;
import com.adtms.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    public User createUser(UserRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BadRequestException("Username is already taken");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email is already in use");
        }
        if (request.getPassword() == null || request.getPassword().isBlank()) {
            throw new BadRequestException("Password is required for new users");
        }

        RoleName roleName = parseRoleName(request.getRole());
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + roleName));

        Set<Role> roles = new HashSet<>();
        roles.add(role);

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .status(request.getStatus().toUpperCase())
                .roles(roles)
                .build();

        return userRepository.save(user);
    }

    public User updateUser(Long id, UserRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));

        // Check if email changed and is taken
        if (!user.getEmail().equalsIgnoreCase(request.getEmail()) && userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email is already in use");
        }

        user.setEmail(request.getEmail());
        user.setStatus(request.getStatus().toUpperCase());

        RoleName roleName = parseRoleName(request.getRole());
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + roleName));

        Set<Role> roles = new HashSet<>();
        roles.add(role);
        user.setRoles(roles);

        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }

        return userRepository.save(user);
    }

    public void deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            throw new ResourceNotFoundException("User not found with id: " + id);
        }
        userRepository.deleteById(id);
    }

    private RoleName parseRoleName(String roleStr) {
        try {
            String cleanRole = roleStr.toUpperCase();
            if (!cleanRole.startsWith("ROLE_")) {
                cleanRole = "ROLE_" + cleanRole;
            }
            return RoleName.valueOf(cleanRole);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid role: " + roleStr + ". Allowed roles: ADMIN, MANAGER, STAFF");
        }
    }
}
