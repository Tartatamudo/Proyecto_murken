package com.murken.erp.shared.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public static final String SESSION_USER_ATTR = "MURKEN_AUTH_USER";

    private final AuthProperties authProperties;

    public AuthController(AuthProperties authProperties) {
        this.authProperties = authProperties;
    }

    public record LoginRequest(String username, String password) {}

    public record AuthStatusResponse(boolean authEnabled, boolean authenticated, String username) {}

    @GetMapping("/me")
    public AuthStatusResponse me(HttpServletRequest request) {
        if (!authProperties.enabled()) {
            return new AuthStatusResponse(false, true, authProperties.username());
        }
        HttpSession session = request.getSession(false);
        Object user = session != null ? session.getAttribute(SESSION_USER_ATTR) : null;
        boolean authenticated = user instanceof String s && !s.isBlank();
        return new AuthStatusResponse(true, authenticated, authenticated ? (String) user : null);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest body, HttpServletRequest request) {
        if (!authProperties.enabled()) {
            return ResponseEntity.ok(new AuthStatusResponse(false, true, authProperties.username()));
        }

        String reqUser = body != null && body.username() != null ? body.username().trim() : "";
        String reqPass = body != null && body.password() != null ? body.password() : "";

        boolean userMatches = constantTimeEquals(reqUser, authProperties.username());
        boolean passMatches = constantTimeEquals(reqPass, authProperties.password());

        if (!userMatches || !passMatches) {
            ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario o contraseña incorrectos"
            );
            problem.setTitle("Acceso denegado");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(problem);
        }

        HttpSession oldSession = request.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }
        HttpSession session = request.getSession(true);
        session.setAttribute(SESSION_USER_ATTR, authProperties.username());

        return ResponseEntity.ok(new AuthStatusResponse(true, true, authProperties.username()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.noContent().build();
    }

    private static boolean constantTimeEquals(String a, String b) {
        byte[] bytesA = a.getBytes(StandardCharsets.UTF_8);
        byte[] bytesB = b.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(bytesA, bytesB);
    }
}
