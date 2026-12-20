package com.govy.base.service;

public interface SmsGateway {
    void sendCode(String phone, String code) throws Exception;
}
