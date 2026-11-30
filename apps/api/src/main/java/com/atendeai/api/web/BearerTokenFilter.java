package com.atendeai.api.web;

import com.atendeai.shared.AccessTokenReader;
import com.atendeai.shared.InvalidAccessToken;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public final class BearerTokenFilter extends OncePerRequestFilter {

  private final AccessTokenReader tokens;

  public BearerTokenFilter(AccessTokenReader tokens) {
    this.tokens = tokens;
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    String header = request.getHeader("Authorization");
    if (header != null && header.startsWith("Bearer ")) {
      String token = header.substring("Bearer ".length()).trim();
      try {
        AccessTokenReader.AuthenticatedOwner owner = tokens.read(token);
        UsernamePasswordAuthenticationToken authentication =
            new UsernamePasswordAuthenticationToken(owner, null, List.of());
        SecurityContextHolder.getContext().setAuthentication(authentication);
      } catch (InvalidAccessToken exception) {
        SecurityContextHolder.clearContext();
      }
    }
    try {
      chain.doFilter(request, response);
    } finally {
      SecurityContextHolder.clearContext();
    }
  }
}
