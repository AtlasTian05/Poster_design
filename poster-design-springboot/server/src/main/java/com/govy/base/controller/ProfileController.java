package com.govy.base.controller;

import com.govy.base.service.Identity;
import com.govy.base.service.impl.UserServiceImpl;
import com.govy.model.Requests.PasswordChange;
import com.govy.model.Requests.ProfileUpdate;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/me")
public class ProfileController {
    private final Identity identity;
    private final UserServiceImpl users;

    public ProfileController(Identity identity, UserServiceImpl users) {
        this.identity = identity;
        this.users = users;
    }

    @GetMapping("/profile")
    public Map<String, Object> profile() {
        return users.profileDetails(identity.id());
    }

    @PutMapping("/profile")
    public Map<String, Object> update(@RequestBody @Valid ProfileUpdate input) {
        return users.updateProfile(identity.id(), input);
    }

    @PutMapping("/password")
    public Map<String, String> password(@RequestBody @Valid PasswordChange input) {
        users.changePassword(identity.id(), input);
        return Map.of("message", "密码已更新，请重新登录");
    }
}
