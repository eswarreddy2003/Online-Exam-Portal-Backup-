package com.springboot.online_exam_portal.controller;

import com.springboot.online_exam_portal.dto.GoogleLoginRequest;
import com.springboot.online_exam_portal.dto.LoginRequest;
import com.springboot.online_exam_portal.dto.RegisterRequest;
import com.springboot.online_exam_portal.entity.User;
import com.springboot.online_exam_portal.security.JwtUtil;
import com.springboot.online_exam_portal.service.GoogleAuthService;
import com.springboot.online_exam_portal.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final JwtUtil jwtUtil;
    private final GoogleAuthService googleAuthService;

    public AuthController(UserService userService,
                          JwtUtil jwtUtil,
                          GoogleAuthService googleAuthService){
        this.userService = userService;
        this.jwtUtil = jwtUtil;
        this.googleAuthService = googleAuthService;
    }

    @PostMapping("/register")
    public User register(@Valid @RequestBody RegisterRequest request){
        return userService.register(request);
    }

    @PostMapping("/login")
    public String login(@Valid @RequestBody LoginRequest request){
        User user = userService.login(request.getEmail(), request.getPassword());
        return jwtUtil.generateToken(user.getEmail());
    }

    /** Sign in with Google. Verifies the ID token and returns a JWT. */
    @PostMapping("/google")
    public String googleLogin(@Valid @RequestBody GoogleLoginRequest request) {
        User user = googleAuthService.verifyAndProvision(request.getCredential());
        return jwtUtil.generateToken(user.getEmail());
    }
}
