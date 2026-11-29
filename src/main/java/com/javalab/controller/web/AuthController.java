package com.javalab.controller.web;

import com.javalab.config.DemoProperties;
import com.javalab.dto.request.RegisterRequest;
import com.javalab.exception.BusinessValidationException;
import com.javalab.exception.DuplicateResourceException;
import com.javalab.security.CurrentUserService;
import com.javalab.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    private final AuthService authService;
    private final CurrentUserService currentUserService;
    private final DemoProperties demoProperties;

    public AuthController(
            AuthService authService,
            CurrentUserService currentUserService,
            DemoProperties demoProperties) {
        this.authService = authService;
        this.currentUserService = currentUserService;
        this.demoProperties = demoProperties;
    }

    @GetMapping("/login")
    public String loginPage(
            @RequestParam(required = false) String error,
            @RequestParam(required = false) String logout,
            @RequestParam(required = false) String registered,
            Model model) {
        if (currentUserService.findCurrentUserId().isPresent()) {
            return "redirect:/dashboard";
        }
        model.addAttribute("loginError", error != null);
        model.addAttribute("loggedOut", logout != null);
        model.addAttribute("justRegistered", registered != null);
        model.addAttribute("demoConfigured", demoProperties.isConfigured());
        model.addAttribute("demoEmail", demoProperties.getEmail());
        model.addAttribute("demoPassword", demoProperties.getPassword());
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        if (currentUserService.findCurrentUserId().isPresent()) {
            return "redirect:/dashboard";
        }
        model.addAttribute("form", new RegisterRequest());
        return "auth/register";
    }

    @PostMapping("/register")
    public String submitRegistration(
            @Valid @ModelAttribute("form") RegisterRequest form,
            BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return "auth/register";
        }
        try {
            authService.register(form);
            return "redirect:/login?registered=true";
        } catch (BusinessValidationException ex) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch", ex.getMessage());
            return "auth/register";
        } catch (DuplicateResourceException ex) {
            bindingResult.rejectValue("email", "email.duplicate", ex.getMessage());
            return "auth/register";
        }
    }
}
