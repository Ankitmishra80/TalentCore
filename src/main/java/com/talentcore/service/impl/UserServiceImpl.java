package com.talentcore.service.impl;

import com.talentcore.dto.response.PageResponse;
import com.talentcore.dto.UserCreateRequest;
import com.talentcore.dto.UserResponse;
import com.talentcore.dto.UserUpdateRequest;
import com.talentcore.entity.Company;
import com.talentcore.entity.Employee;
import com.talentcore.entity.Role;
import com.talentcore.entity.User;
import com.talentcore.exception.BadRequestException;
import com.talentcore.exception.ResourceNotFoundException;
import com.talentcore.repository.CompanyRepository;
import com.talentcore.repository.EmployeeRepository;
import com.talentcore.repository.RoleRepository;
import com.talentcore.repository.UserRepository;
import com.talentcore.service.AuditLogService;
import com.talentcore.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final EmployeeRepository employeeRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    @Override
    @Transactional
    public UserResponse createUser(UserCreateRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BadRequestException("Username already exists: " + request.getUsername());
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email already exists: " + request.getEmail());
        }

        Company company = companyRepository.findById(request.getCompanyId())
                .orElseThrow(() -> new ResourceNotFoundException("Company not found: " + request.getCompanyId()));

        Set<Role> roles = new HashSet<>();
        if (request.getRoleIds() != null && !request.getRoleIds().isEmpty()) {
            roles.addAll(roleRepository.findAllById(request.getRoleIds()));
        } else {
            roleRepository.findByName("ROLE_EMPLOYEE").ifPresent(roles::add);
        }

        User user = User.builder()
                .company(company)
                .username(request.getUsername().trim())
                .email(request.getEmail().trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName().trim())
                .isActive(true)
                .accountStatus("ACTIVE")
                .employeeId(request.getEmployeeId())
                .roles(roles)
                .build();

        User saved = userRepository.save(user);

        // Link with employee if employeeId provided
        if (request.getEmployeeId() != null) {
            employeeRepository.findById(request.getEmployeeId()).ifPresent(emp -> {
                emp.setUser(saved);
                employeeRepository.save(emp);
            });
        }

        auditLogService.logAction(company.getId(), saved.getId(), saved.getUsername(), "CREATE", "USER",
                saved.getId().toString(), null, null, "Created user account: " + saved.getUsername());

        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public UserResponse updateUser(Long id, UserUpdateRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));

        if (!user.getEmail().equalsIgnoreCase(request.getEmail()) && userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email already taken: " + request.getEmail());
        }

        user.setEmail(request.getEmail().trim().toLowerCase());
        user.setFullName(request.getFullName().trim());
        if (request.getAccountStatus() != null) {
            user.setAccountStatus(request.getAccountStatus());
        }
        if (request.getIsActive() != null) {
            user.setIsActive(request.getIsActive());
        }
        if (request.getEmployeeId() != null) {
            user.setEmployeeId(request.getEmployeeId());
            employeeRepository.findById(request.getEmployeeId()).ifPresent(emp -> {
                emp.setUser(user);
                employeeRepository.save(emp);
            });
        }

        if (request.getRoleIds() != null) {
            Set<Role> roles = new HashSet<>(roleRepository.findAllById(request.getRoleIds()));
            user.setRoles(roles);
        }

        User updated = userRepository.save(user);
        auditLogService.logAction(user.getCompany().getId(), user.getId(), user.getUsername(), "UPDATE", "USER",
                user.getId().toString(), null, null, "Updated user profile: " + user.getUsername());

        return mapToResponse(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        return userRepository.findById(id).map(this::mapToResponse)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUserByUsername(String username) {
        return userRepository.findByUsername(username).map(this::mapToResponse)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> getAllUsers(Long companyId, String search, Pageable pageable) {
        Page<User> page;
        if (companyId != null) {
            page = userRepository.findByCompanyId(companyId, pageable);
        } else {
            page = userRepository.findAll(pageable);
        }

        return PageResponse.<UserResponse>builder()
                .content(page.getContent().stream().map(this::mapToResponse).toList())
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .first(page.isFirst())
                .last(page.isLast())
                .build();
    }

    @Override
    @Transactional
    public void toggleUserStatus(Long id, boolean active) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        user.setIsActive(active);
        user.setAccountStatus(active ? "ACTIVE" : "DEACTIVATED");
        userRepository.save(user);

        auditLogService.logAction(user.getCompany().getId(), user.getId(), user.getUsername(),
                active ? "ACTIVATE" : "DEACTIVATE", "USER", user.getId().toString(), null, null, "Changed active status to " + active);
    }

    @Override
    @Transactional
    public void resetPassword(Long id, String newPassword) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        auditLogService.logAction(user.getCompany().getId(), user.getId(), user.getUsername(),
                "RESET_PASSWORD", "USER", user.getId().toString(), null, null, "Password reset by admin");
    }

    @Override
    @Transactional
    public void changePassword(String username, String oldPassword, String newPassword) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw new BadRequestException("Current password does not match");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        auditLogService.logAction(user.getCompany().getId(), user.getId(), user.getUsername(),
                "CHANGE_PASSWORD", "USER", user.getId().toString(), null, null, "User changed password");
    }

    @Override
    @Transactional
    public void recordLogin(String username) {
        userRepository.findByUsername(username).ifPresent(u -> {
            u.setLastLoginAt(LocalDateTime.now());
            userRepository.save(u);
            auditLogService.logAction(u.getCompany().getId(), u.getId(), u.getUsername(), "LOGIN", "AUTH",
                    u.getId().toString(), null, null, "User logged in");
        });
    }

    private UserResponse mapToResponse(User u) {
        String empCode = null;
        String empName = null;
        if (u.getEmployeeId() != null) {
            Employee emp = employeeRepository.findById(u.getEmployeeId()).orElse(null);
            if (emp != null) {
                empCode = emp.getEmployeeCode();
                empName = emp.getFirstName() + " " + emp.getLastName();
            }
        }

        return UserResponse.builder()
                .id(u.getId())
                .companyId(u.getCompany().getId())
                .companyName(u.getCompany().getName())
                .employeeId(u.getEmployeeId())
                .employeeName(empName)
                .employeeCode(empCode)
                .username(u.getUsername())
                .email(u.getEmail())
                .fullName(u.getFullName())
                .isActive(u.getIsActive())
                .accountStatus(u.getAccountStatus())
                .lastLoginAt(u.getLastLoginAt())
                .roles(u.getRoles().stream().map(Role::getName).collect(Collectors.toSet()))
                .createdAt(u.getCreatedAt())
                .build();
    }
}
