package com.govy.base.controller;

import com.govy.base.service.Identity;
import com.govy.base.service.impl.SmsCodes;
import com.govy.base.service.impl.UserServiceImpl;
import com.govy.model.Requests.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

import static com.govy.common.BusinessException.require;

@RestController
@RequestMapping("/api")
public class SmsController {
    private final SmsCodes codes;
    private final UserServiceImpl users;
    private final Identity identity;

    public SmsController(SmsCodes codes, UserServiceImpl users, Identity identity) {
        this.codes = codes;
        this.users = users;
        this.identity = identity;
    }

    @GetMapping("/auth/sms")
    public Map<String, Boolean> available() {
        return Map.of("enabled", codes.enabled());
    }

    @PostMapping("/auth/sms/code")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, String> code(@Valid @RequestBody SmsRequest input) {
        codes.issue(input.phone(), input.purpose(), null);
        return Map.of("message", "若号码符合当前用途，验证码将通过短信发送");
    }

    @PostMapping("/auth/sms/login")
    public Map<String, Object> login(@Valid @RequestBody SmsLogin input) {
        return users.loginWithVerifiedPhone(verified(input.phone(), "LOGIN", input.code(), null), input.phone());
    }

    @PostMapping("/auth/sms/reset")
    public Map<String, String> reset(@Valid @RequestBody SmsReset input) {
        users.resetPassword(verified(input.phone(), "RESET", input.code(), null), input.phone(), input.newPassword());
        return Map.of("message", "密码已更新，请重新登录");
    }

    @PostMapping("/auth/sms/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> register(@Valid @RequestBody SmsRegister input) {
        verified(input.phone(), "REGISTER", input.code(), 0L);
        return users.registerWithVerifiedPhone(
                new Register(input.username(), input.password(), input.displayName()), input.phone());
    }

    @PostMapping("/me/sms/code")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, String> bindCode(@Valid @RequestBody SmsBindRequest input) {
        long id = identity.id();
        users.verifyPassword(id, input.currentPassword());
        codes.issue(input.phone(), "BIND", id);
        return Map.of("message", "验证码请求已受理，请在一分钟后重试发送");
    }

    @PutMapping("/me/sms/phone")
    public Map<String, String> bind(@Valid @RequestBody SmsBind input) {
        long id = identity.id();
        users.verifyPassword(id, input.currentPassword());
        verified(input.phone(), "BIND", input.code(), id);
        users.bindPhone(id, input.phone(), input.currentPassword());
        return Map.of("message", "手机号已绑定");
    }

    private long verified(String phone, String purpose, String code, Long id) {
        Long verified = codes.consume(phone, purpose, code, id);
        require(verified != null, 400, "验证码错误、已使用或已过期");
        return verified;
    }
}
