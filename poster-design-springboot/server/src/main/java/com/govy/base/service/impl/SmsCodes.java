package com.govy.base.service.impl;

import com.govy.base.mapper.Database;
import com.govy.base.service.SmsGateway;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.*;

import static com.govy.common.BusinessException.require;

@Service
public class SmsCodes {
    private static final Logger log = LoggerFactory.getLogger(SmsCodes.class);
    private static final SecureRandom random = new SecureRandom();
    private final Database db;
    private final PasswordEncoder passwords;
    private final ObjectProvider<SmsGateway> gateway;
    private final ExecutorService sends = new ThreadPoolExecutor(2, 2, 30, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(20), task -> {
                Thread worker = new Thread(task, "sms-delivery");
                worker.setDaemon(true);
                return worker;
            });
    private long minute;
    private int requests;

    public SmsCodes(Database db, PasswordEncoder passwords, ObjectProvider<SmsGateway> gateway) {
        this.db = db;
        this.passwords = passwords;
        this.gateway = gateway;
    }

    public boolean enabled() {
        return gateway.getIfAvailable() != null;
    }

    @Transactional
    public void issue(String phone, String purpose, Long bindingUser) {
        SmsGateway sender = gateway.getIfAvailable();
        require(sender != null, 503, "当前未启用短信验证");
        require(budgetAvailable(), 429, "请求较多，请稍后再试");
        db.exec("DELETE FROM sms_challenges WHERE issued_at < NOW()-INTERVAL 1 DAY LIMIT 100");
        db.exec("""
            INSERT INTO sms_challenges(phone,purpose,issued_at,expires_at)
            VALUES(#{phone},#{purpose},NOW()-INTERVAL 1 DAY,NOW())
            ON DUPLICATE KEY UPDATE phone=#{phone}
            """, "phone", phone, "purpose", purpose);
        var current = db.one("""
            SELECT TIMESTAMPDIFF(SECOND,issued_at,NOW()) elapsed
            FROM sms_challenges WHERE phone=#{phone} FOR UPDATE
            """, "phone", phone);
        if (Database.id(current, "elapsed") < 60) return;

        Long target = bindingUser;
        if ("REGISTER".equals(purpose)) {
            if (db.count("SELECT COUNT(*) FROM verified_phones WHERE phone=#{phone}", "phone", phone) == 0) target = 0L;
        } else if (target == null) {
            var user = db.one("""
                SELECT v.user_id FROM verified_phones v JOIN users u ON u.id=v.user_id
                WHERE v.phone=#{phone} AND u.enabled=1
                """, "phone", phone);
            if (user != null) target = Database.id(user, "user_id");
        }
        String code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        String hash = passwords.encode(code);
        db.exec("""
            UPDATE sms_challenges SET purpose=#{purpose},user_id=#{uid},code_hash=#{hash},attempts=0,used=0,
                   issued_at=NOW(),expires_at=NOW()+INTERVAL 5 MINUTE WHERE phone=#{phone}
            """, "purpose", purpose, "uid", target, "hash", hash, "phone", phone);
        if (target != null) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() {
                    try {
                        sends.execute(() -> {
                            try { sender.sendCode(phone, code); }
                            catch (Exception failure) { log.warn("短信服务商发送失败: {}", failure.getClass().getSimpleName()); }
                        });
                    } catch (RejectedExecutionException ignored) {
                        log.warn("短信发送队列已满");
                    }
                }
            });
        }
    }

    @Transactional
    public Long consume(String phone, String purpose, String code, Long bindingUser) {
        require(enabled(), 503, "当前未启用短信验证");
        var row = db.one("""
            SELECT user_id,code_hash FROM sms_challenges
            WHERE phone=#{phone} AND purpose=#{purpose} AND used=0 AND attempts<5 AND expires_at>NOW()
            FOR UPDATE
            """, "phone", phone, "purpose", purpose);
        if (row == null || row.get("user_id") == null) return null;
        long target = Database.id(row, "user_id");
        if (bindingUser != null && !Objects.equals(bindingUser, target)) return null;
        if (!passwords.matches(code, (String) row.get("code_hash"))) {
            db.exec("UPDATE sms_challenges SET attempts=attempts+1 WHERE phone=#{phone}", "phone", phone);
            return null;
        }
        db.exec("UPDATE sms_challenges SET used=1 WHERE phone=#{phone}", "phone", phone);
        return target;
    }

    private synchronized boolean budgetAvailable() {
        long now = System.currentTimeMillis() / 60_000;
        if (now != minute) {
            minute = now;
            requests = 0;
        }
        return ++requests <= 30;
    }

    @PreDestroy
    void stop() {
        sends.shutdownNow();
    }
}
