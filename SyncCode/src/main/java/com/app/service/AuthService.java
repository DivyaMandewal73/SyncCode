package com.app.service;

import com.app.dto.*;
import com.app.entity.User;

public interface AuthService {
    void requestSignupOtp(String email);
    AuthResponse verifySignupOtp(String email, String otp, SignupRequestDTO request);
    void requestForgotPasswordOtp(String email);
    void resetPassword(ResetPasswordDTO dto);
}