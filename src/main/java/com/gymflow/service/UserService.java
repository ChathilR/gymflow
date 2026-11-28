package com.gymflow.service;

import com.gymflow.model.AppUser;
import com.gymflow.repository.AppUserRepository;
import com.gymflow.web.form.UserForm;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Staff accounts and Spring Security user lookup. */
@Service
@Transactional
public class UserService implements UserDetailsService {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(AppUserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
        return User.withUsername(user.getUsername())
                .password(user.getPassword())
                .roles(user.getRole().name())
                .disabled(!user.isEnabled())
                .build();
    }

    @Transactional(readOnly = true)
    public List<AppUser> all() {
        return userRepository.findAllByOrderByUsernameAsc();
    }

    @Transactional(readOnly = true)
    public AppUser getByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("User was not found"));
    }

    public AppUser create(UserForm form) {
        String username = form.getUsername().trim().toLowerCase();
        if (userRepository.existsByUsername(username)) {
            throw new BusinessException("Username \"" + username + "\" is already taken");
        }
        AppUser user = new AppUser(username, passwordEncoder.encode(form.getPassword()),
                form.getFullName().trim(), form.getRole());
        return userRepository.save(user);
    }

    public void toggleEnabled(Long id, String currentUsername) {
        AppUser user = get(id);
        if (user.getUsername().equals(currentUsername)) {
            throw new BusinessException("You cannot disable your own account");
        }
        user.setEnabled(!user.isEnabled());
    }

    public void resetPassword(Long id, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new BusinessException("Password must be at least 6 characters");
        }
        get(id).setPassword(passwordEncoder.encode(newPassword));
    }

    public void changeOwnPassword(String username, String currentPassword, String newPassword) {
        AppUser user = getByUsername(username);
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new BusinessException("Current password is incorrect");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new BusinessException("New password must be at least 6 characters");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
    }

    private AppUser get(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User #" + id + " was not found"));
    }
}
