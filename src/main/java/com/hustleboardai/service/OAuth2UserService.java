package com.hustleboardai.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import com.hustleboardai.model.Provider;
import com.hustleboardai.model.User;
import com.hustleboardai.repository.UserRepository;
import com.hustleboardai.security.CustomOAuth2User;
import com.hustleboardai.security.CustomOidcUser;

import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class OAuth2UserService extends DefaultOAuth2UserService {

    private final UserRepository userRepository;
    private final OidcUserService oidcUserService = new OidcUserService();

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        log.info("Loading user for provider: {}", userRequest.getClientRegistration().getRegistrationId());
        
        if (userRequest instanceof OidcUserRequest) {
            return loadOidcUser((OidcUserRequest) userRequest);
        }
        OAuth2User oauth2User = super.loadUser(userRequest);
        String registrationId = userRequest.getClientRegistration().getRegistrationId();
        Map<String, Object> attributes = oauth2User.getAttributes();
        
        User user = processOAuth2User(registrationId, attributes);
        return new CustomOAuth2User(oauth2User, user);
    }

    public OidcUser loadOidcUser(OidcUserRequest userRequest) throws OAuth2AuthenticationException {
        log.info("Loading OIDC user for provider: {}", userRequest.getClientRegistration().getRegistrationId());
        OidcUser oidcUser = oidcUserService.loadUser(userRequest);
        String registrationId = userRequest.getClientRegistration().getRegistrationId();
        Map<String, Object> attributes = oidcUser.getAttributes();
        
        User user = processOAuth2User(registrationId, attributes);
        return new CustomOidcUser(oidcUser, user);
    }

    private User processOAuth2User(String registrationId, Map<String, Object> attributes) {
        String email = null;
        String name = null;
        String providerId = null;
        Provider provider = null;

        if ("google".equals(registrationId)) {
            email = (String) attributes.get("email");
            name = (String) attributes.get("name");
            providerId = (String) attributes.get("sub");
            provider = Provider.GOOGLE;
            log.info("Google user - email: {}, providerId: {}", email, providerId);
        }
        else if ("github".equals(registrationId)) {
            email = (String) attributes.get("email");
            name = (String) attributes.get("name");
            if (email == null) {
                email = (String) attributes.get("login") + "@users.noreply.github.com";
            }
            if (name == null || name.trim().isEmpty()) {
                name = (String) attributes.get("login");
            }
            providerId = String.valueOf(attributes.get("id"));
            provider = Provider.GITHUB;
        }

        if (email == null || provider == null) {
            throw new OAuth2AuthenticationException("Email not found from OAuth2 provider");
        }

        if (providerId == null) {
            throw new OAuth2AuthenticationException("Provider ID not found from OAuth2 provider");
        }
        User user = userRepository.findByProviderAndProviderId(provider, providerId).orElse(null);
        if (user == null) {
            User existingUser = userRepository.findByEmail(email).orElse(null);
            if (existingUser != null) {
                throw new OAuth2AuthenticationException(
                    "User already exists with email: " + email + ". Please login with " + existingUser.getProvider()
                );
            }
            user = new User();
            user.setEmail(email);
            user.setName(name);
            user.setProvider(provider);
            user.setProviderId(providerId);
            user.setCreatedAt(LocalDateTime.now());
            user.setUpdatedAt(LocalDateTime.now());
            user.setEnabled(true);
            user = userRepository.save(user);
            
            log.info("Created new user: {}", user.getEmail());
        } else {
            if (!name.equals(user.getName())) {
                user.setName(name);
                user.setUpdatedAt(LocalDateTime.now());
                user = userRepository.save(user);
            }
            log.info("Updated existing user: {}", user.getEmail());
        }

        return user;
    }
}