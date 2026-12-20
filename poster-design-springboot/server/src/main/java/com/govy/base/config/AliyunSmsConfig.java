package com.govy.base.config;

import com.aliyun.dysmsapi20170525.Client;
import com.aliyun.dysmsapi20170525.models.SendSmsRequest;
import com.aliyun.teaopenapi.models.Config;
import com.aliyun.teautil.models.RuntimeOptions;
import com.govy.base.service.SmsGateway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "app.sms.enabled", havingValue = "true")
public class AliyunSmsConfig {
    @Bean
    SmsGateway aliyunSms(@Value("${ALIBABA_CLOUD_ACCESS_KEY_ID:}") String accessId,
                         @Value("${ALIBABA_CLOUD_ACCESS_KEY_SECRET:}") String accessSecret,
                         @Value("${APP_SMS_SIGN_NAME:}") String sign,
                         @Value("${APP_SMS_TEMPLATE_CODE:}") String template) throws Exception {
        if (accessId.isBlank() || accessSecret.isBlank() || sign.isBlank() || template.isBlank()) {
            throw new IllegalStateException("启用短信需要配置访问凭据、短信签名和模板编号");
        }
        Client client = new Client(new Config().setAccessKeyId(accessId).setAccessKeySecret(accessSecret)
                .setEndpoint("dysmsapi.aliyuncs.com"));
        return (phone, code) -> {
            var request = new SendSmsRequest().setPhoneNumbers(phone).setSignName(sign)
                    .setTemplateCode(template).setTemplateParam("{\"code\":\"" + code + "\"}");
            var response = client.sendSmsWithOptions(request,
                    new RuntimeOptions().setConnectTimeout(3000).setReadTimeout(5000).setAutoretry(false));
            if (response.getBody() == null || !"OK".equals(response.getBody().getCode())) {
                throw new IllegalStateException("短信服务商未接受请求");
            }
        };
    }
}
