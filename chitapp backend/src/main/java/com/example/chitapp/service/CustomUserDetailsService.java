package com.example.chitapp.service;

import com.example.chitapp.entity.User;
import com.example.chitapp.repository.UserRepository;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

import java.util.Collections;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // ✅ FIXED: Use normalized email consistently
        String email = username.trim().toLowerCase();
        User user = userRepository.findByEmail(email)  // ← FIXED: was username
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + email));

        // ✅ PERFECT: Blocks soft-deleted users (NO CHANGE NEEDED)
        if (Boolean.FALSE.equals(user.getActive()) ||
                Boolean.TRUE.equals(user.getDeleted()) ||
                Boolean.FALSE.equals(user.getEnabled())) {
            throw new DisabledException("User account is disabled or deleted");
        }

        String springRole = "ROLE_" + user.getRole().name();

        return new org.springframework.security.core.userdetails.User(
                user.getEmail(),
                user.getPasswordHash(),
                Collections.singleton(new SimpleGrantedAuthority(springRole))
        );
    }
}
