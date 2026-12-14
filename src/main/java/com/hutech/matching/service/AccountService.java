package com.hutech.matching.service;

import com.hutech.matching.model.AppUser;
import com.hutech.matching.repository.UserRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService implements UserDetailsService {

    private final UserRepository userRepository;

    public AccountService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        AppUser account = userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new UsernameNotFoundException("Can not find User " + username));
        String roleName = account.getRole() == null ? "USER" : account.getRole().getName();
        return User.withUsername(account.getUsername())
                .password(account.getPassword())
                .authorities("ROLE_" + roleName)
                .disabled(!account.isEnabled())
                .build();
    }
}
