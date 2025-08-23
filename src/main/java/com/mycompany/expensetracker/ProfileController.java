package com.mycompany.expensetracker;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@Controller
@RequestMapping("/profile")
public class ProfileController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @GetMapping
    public String showProfile(Model model, Principal principal) {
        User user = userRepository.findByUsername(principal.getName());
        model.addAttribute("user", user);
        return "profile";
    }

    @PostMapping
    public String updateProfile(@ModelAttribute User formUser, Principal principal, Model model) {
        User user = userRepository.findByUsername(principal.getName());

        if (!user.getUsername().equals(formUser.getUsername()) &&
                userRepository.existsByUsername(formUser.getUsername())) {
            model.addAttribute("error", "Username already in use.");
            model.addAttribute("user", user);
            return "profile";
        }

        if (!user.getEmail().equals(formUser.getEmail()) &&
                userRepository.existsByEmail(formUser.getEmail())) {
            model.addAttribute("error", "Email already in use.");
            model.addAttribute("user", user);
            return "profile";
        }

        user.setUsername(formUser.getUsername());
        user.setEmail(formUser.getEmail());
        userRepository.save(user);

        model.addAttribute("success", "Profile updated successfully.");
        model.addAttribute("user", user);
        return "profile";
    }

    @GetMapping("/change-password")
    public String changePasswordForm() {
        return "change-password";
    }

    @PostMapping("/change-password")
    public String changePassword(@RequestParam String oldPassword,
                                 @RequestParam String newPassword,
                                 Principal principal, Model model) {
        User user = userRepository.findByUsername(principal.getName());

        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            model.addAttribute("error", "Current password is incorrect.");
            return "change-password";
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        model.addAttribute("success", "Password changed successfully.");
        return "change-password";
    }
}
