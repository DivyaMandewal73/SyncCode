package com.app.service;

import com.app.dto.AuthResponse;
import com.app.dto.ChangePasswordDTO;
import com.app.dto.LoginRequestDTO;
import com.app.dto.SignupRequestDTO;
import com.app.entity.User;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;

@Validated
public interface UserService {
    AuthResponse login(@Valid LoginRequestDTO request);
    User createUser(@Valid SignupRequestDTO request);
    User getCurrentUser();
    void changePassword(@Valid ChangePasswordDTO changePasswordDTO);
}