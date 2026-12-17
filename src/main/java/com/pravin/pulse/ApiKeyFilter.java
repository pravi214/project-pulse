package com.pravin.pulse;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

// Only people who know APP_KEY can use /api, so strangers cannot use your free quota
@Component
public class ApiKeyFilter extends OncePerRequestFilter {
  @Value("${app.key}")
  private String key;

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    return !request.getRequestURI().startsWith("/api/");
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                  FilterChain chain) throws ServletException, IOException {
    if (key.equals(request.getHeader("X-APP-KEY"))) {
      chain.doFilter(request, response);
    } else {
      response.sendError(401);
    }
  }
}
