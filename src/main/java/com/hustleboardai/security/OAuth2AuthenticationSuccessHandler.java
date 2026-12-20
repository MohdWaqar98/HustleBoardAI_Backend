package com.hustleboardai.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import com.hustleboardai.model.User;
import com.hustleboardai.service.JwtService;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2AuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private final JwtService jwtService;

    @Value("${app.oauth2.authorized-redirect-uri}")
    private String redirectUri;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                      HttpServletResponse response,
                                      Authentication authentication) throws IOException {
        
        log.info("OAuth2 authentication successful");
        log.info("Principal type: {}", authentication.getPrincipal().getClass().getName());
        User user = extractUserFromAuthentication(authentication);
        
        if (user == null) {
            log.error("Could not extract user from authentication");
            response.sendRedirect(redirectUri.replace("?auth=success", "?auth=error&message=UserExtractionFailed"));
            return;
        }
        String token = jwtService.generateToken(user.getEmail());
        String targetUrl = UriComponentsBuilder.fromUriString(redirectUri)
                .queryParam("token", token)
                .queryParam("email", user.getEmail())
                .queryParam("name", user.getName())
                .queryParam("provider", user.getProvider().toString())
                .build().toUriString();

        log.info("Redirecting to: {}", targetUrl);
        response.sendRedirect(targetUrl);
    }
    private User extractUserFromAuthentication(Authentication authentication) {
        Object principal = authentication.getPrincipal();
        
        if (principal instanceof CustomOidcUser) {
            log.info("Extracting user from CustomOidcUser (Google)");
            return ((CustomOidcUser) principal).getUser();
        }
        else if (principal instanceof CustomOAuth2User) {
            log.info("Extracting user from CustomOAuth2User (GitHub)");
            return ((CustomOAuth2User) principal).getUser();
        }
        else {
            log.error("Unknown principal type: {}", principal.getClass().getName());
            return null;
        }
    }
}