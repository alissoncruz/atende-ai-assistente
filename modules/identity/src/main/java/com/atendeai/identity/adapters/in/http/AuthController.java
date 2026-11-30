package com.atendeai.identity.adapters.in.http;

import com.atendeai.identity.application.port.in.AbrirNegocio;
import com.atendeai.identity.application.port.in.Entrar;
import com.atendeai.identity.domain.EmailAlreadyUsed;
import com.atendeai.identity.domain.InvalidCredentials;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestController
public class AuthController {

  public static final String SIGNUP = "/api/signup";
  public static final String LOGIN = "/api/login";

  private final AbrirNegocio abrirNegocio;
  private final Entrar entrar;

  public AuthController(AbrirNegocio abrirNegocio, Entrar entrar) {
    this.abrirNegocio = abrirNegocio;
    this.entrar = entrar;
  }

  @PostMapping(SIGNUP)
  public ResponseEntity<SignupResponse> signup(@RequestBody(required = false) SignupRequest request) {
    if (request == null) {
      throw new IllegalArgumentException("pedido ausente");
    }
    AbrirNegocio.Recibo receipt = abrirNegocio.abrir(request.name(), request.email(), request.password());
    return ResponseEntity.status(201).body(new SignupResponse(receipt.userId(), receipt.tenantId().value()));
  }

  @PostMapping(LOGIN)
  public LoginResponse login(@RequestBody(required = false) LoginRequest request) {
    if (request == null) {
      throw new InvalidCredentials();
    }
    Entrar.Acesso access = entrar.entrar(request.email(), request.password());
    return new LoginResponse(
        access.token(), "Bearer", access.expiresInSeconds(), access.userId(), access.tenantId().value());
  }

  public static final class SignupRequest {
    private String name;
    private String email;
    private String password;

    public String name() {
      return name;
    }

    public String email() {
      return email;
    }

    public String password() {
      return password;
    }

    public void setName(String name) {
      this.name = name;
    }

    public void setEmail(String email) {
      this.email = email;
    }

    public void setPassword(String password) {
      this.password = password;
    }

    @Override
    public String toString() {
      return "SignupRequest";
    }
  }

  public record SignupResponse(UUID userId, UUID tenantId) {}

  public static final class LoginRequest {
    private String email;
    private String password;

    public String email() {
      return email;
    }

    public String password() {
      return password;
    }

    public void setEmail(String email) {
      this.email = email;
    }

    public void setPassword(String password) {
      this.password = password;
    }

    @Override
    public String toString() {
      return "LoginRequest";
    }
  }

  public static final class LoginResponse {
    private final String accessToken;
    private final String tokenType;
    private final long expiresIn;
    private final UUID userId;
    private final UUID tenantId;

    public LoginResponse(String accessToken, String tokenType, long expiresIn, UUID userId, UUID tenantId) {
      this.accessToken = accessToken;
      this.tokenType = tokenType;
      this.expiresIn = expiresIn;
      this.userId = userId;
      this.tenantId = tenantId;
    }

    public String getAccessToken() {
      return accessToken;
    }

    public String getTokenType() {
      return tokenType;
    }

    public long getExpiresIn() {
      return expiresIn;
    }

    public UUID getUserId() {
      return userId;
    }

    public UUID getTenantId() {
      return tenantId;
    }

    @Override
    public String toString() {
      return "LoginResponse";
    }
  }

  @RestControllerAdvice(assignableTypes = AuthController.class)
  static class Errors {

    @ExceptionHandler(EmailAlreadyUsed.class)
    ResponseEntity<Map<String, String>> used() {
      return ResponseEntity.status(409).body(Map.of("error", "e-mail ja usado"));
    }

    @ExceptionHandler(InvalidCredentials.class)
    ResponseEntity<Map<String, String>> rejected() {
      return ResponseEntity.status(401).body(Map.of("error", "credenciais invalidas"));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, String>> invalid(IllegalArgumentException exception) {
      String message = exception.getMessage() == null ? "pedido invalido" : exception.getMessage();
      return ResponseEntity.badRequest().body(Map.of("error", message));
    }
  }
}
