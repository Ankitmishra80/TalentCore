package com.talentcore.service;

import com.talentcore.dto.*;
import com.talentcore.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

public interface UserService {
    UserResponse createUser(UserCreateRequest request);
    UserResponse updateUser(Long id, UserUpdateRequest request);
    UserResponse getUserById(Long id);
    UserResponse getUserByUsername(String username);
    PageResponse<UserResponse> getAllUsers(Long companyId, String search, Pageable pageable);
    void toggleUserStatus(Long id, boolean active);
    void resetPassword(Long id, String newPassword);
    void changePassword(String username, String oldPassword, String newPassword);
    void recordLogin(String username);
}
