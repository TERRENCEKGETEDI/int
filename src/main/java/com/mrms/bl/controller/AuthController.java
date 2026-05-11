package com.mrms.bl.controller;

import com.mrms.bl.dto.AuthDto.*;
import com.mrms.bl.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.view.RedirectView;

import java.util.Map;

// @RestController tells Spring to return raw JSON (or perform redirects) rather than looking for templates directly
@RestController
@RequestMapping("/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    @Autowired
    private AuthService authService;

    // POST /auth/register -> Handles the HTML form submission
    @PostMapping("/register")
    public RedirectView registerUser(@ModelAttribute RegisterRequest request) {
        try {
            authService.register(request);
            // Redirect to the login page on successful registration
            return new RedirectView("/login");
        } catch (Exception e) {
            // Redirect back to the register page if something fails (e.g., email already exists)
            return new RedirectView("/register?error");
        }
    }

    // POST /auth/login -> Handles the HTML form submission
    @PostMapping("/login")
    public RedirectView loginUser(@ModelAttribute LoginRequest request, HttpServletResponse response) {
        try {
            // 1. Authenticate
            LoginResponse loginResponse = authService.login(request);

            // 2. Cookie Setup
            Cookie jwtCookie = new Cookie("jwt", loginResponse.getToken());
            jwtCookie.setPath("/");
            jwtCookie.setHttpOnly(true);
            jwtCookie.setMaxAge(24 * 60 * 60);
            response.addCookie(jwtCookie);

            // 3. Drill down into the UserResponse to get the role
            // This is where the fix happens:
            String role = loginResponse.getUser().getRole().toLowerCase();

            String redirectUrl;
            switch (role) {
                case "admin":
                    redirectUrl = "/admin/dashboard";
                    break;
                case "finance":
                    redirectUrl = "/finance/dashboard";
                    break;
                case "supervisor":
                    redirectUrl = "/supervisor/dashboard";
                    break;
                case "provider":
                    redirectUrl = "/provider/dashboard";
                    break;
                case "resident":
                default:
                    redirectUrl = "/resident/dashboard";
                    break;
            }

            return new RedirectView(redirectUrl);

        } catch (Exception e) {
            // Log the error for your own debugging
            System.out.println("Login Error: " + e.getMessage());
            return new RedirectView("/login?error");
        }
    }

    // GET /auth/logout -> Clears the cookie and redirects
    @GetMapping("/logout")
    public RedirectView logout(HttpServletResponse response) {
        Cookie cookie = new Cookie("jwt", null);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(0); // Delete the cookie immediately
        response.addCookie(cookie);

        // Send the user back to the login page
        return new RedirectView("/login?logout");
    }

    // GET /auth/me -> Kept as a raw JSON response for Postman/API testing
    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(@RequestAttribute("userId") Integer userId) {
        try {
            UserResponse response = authService.getCurrentUser(userId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Server error"));
        }
    }
}