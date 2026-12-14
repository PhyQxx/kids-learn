package com.kidslearn.api.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;

import com.kidslearn.common.exception.BusinessException;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@ExtendWith(OutputCaptureExtension.class)
class SmsVerificationServiceTest {

    @Test
    void normalizesPhoneAndRejectsInvalidValues() {
        assertEquals("13800000000", SmsVerificationService.normalizePhone("138 0000 0000"));
        assertThrows(BusinessException.class, () -> SmsVerificationService.normalizePhone("123"));
    }

    @Test
    void productionDoesNotPretendSuccessWithoutGatewayAndPepper(CapturedOutput output) {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.setIfAbsent(any(), any(), anyLong(), any(TimeUnit.class))).thenReturn(true);
        when(values.increment(any())).thenReturn(1L);
        Environment environment = mock(Environment.class);
        when(environment.getActiveProfiles()).thenReturn(new String[] { "prod" });
        SmsVerificationService service = new SmsVerificationService(
            redis, environment, "dev-only-change-me", "", "", "246810", 5, 60, 10, 20, 5, 30);

        assertThrows(BusinessException.class, () ->
            service.send("13800000000", SmsVerificationService.Purpose.REGISTER, "127.0.0.1"));
        assertTrue(output.getAll().contains("outcome=failed stage=gateway_config"));
    }

    @Test
    void logsAllPurposesInDevWithoutClaimingDeliveryOrLeakingSecrets(CapturedOutput output) {
        var redis = mock(StringRedisTemplate.class, RETURNS_DEEP_STUBS);
        when(redis.opsForValue().setIfAbsent(any(), any(), anyLong(), any(TimeUnit.class))).thenReturn(true);
        when(redis.opsForValue().increment(any())).thenReturn(1L);
        var service = service(redis, "dev", "");

        for (var purpose : SmsVerificationService.Purpose.values()) {
            var response = service.send("13812345678", purpose, "192.0.2.18");
            assertTrue(output.getAll().contains("requestId=" + response.get("requestId")
                + " purpose=" + purpose + " phone=138****5678 mode=simulation outcome=simulated_not_sent"));
        }
        for (String sensitive : new String[] { "13812345678", "192.0.2.18", "975132", "gateway-test-secret" }) {
            assertFalse(output.getAll().contains(sensitive));
        }
    }

    @Test
    void logsInvalidPhoneAndCooldownWithoutTryingTheGateway(CapturedOutput output) {
        var redis = mock(StringRedisTemplate.class, RETURNS_DEEP_STUBS);
        when(redis.opsForValue().setIfAbsent(any(), any(), anyLong(), any(TimeUnit.class))).thenReturn(false);
        var service = service(redis, "prod", "");
        assertThrows(BusinessException.class, () -> service.send("bad-private-input", SmsVerificationService.Purpose.REGISTER, ""));
        assertThrows(BusinessException.class, () -> service.send("13812345678", SmsVerificationService.Purpose.PASSWORD_RESET, ""));
        assertTrue(output.getAll().contains("phone=invalid mode=gateway outcome=rejected stage=validate_phone"));
        assertTrue(output.getAll().contains("purpose=PASSWORD_RESET phone=138****5678 mode=gateway outcome=rejected stage=cooldown"));
        assertFalse(output.getAll().contains("bad-private-input"));
    }

    @Test
    void logsGatewayAcceptanceAndRejectionWithoutLoggingResponseBody(CapturedOutput output) throws Exception {
        var redis = mock(StringRedisTemplate.class, RETURNS_DEEP_STUBS);
        when(redis.opsForValue().setIfAbsent(any(), any(), anyLong(), any(TimeUnit.class))).thenReturn(true);
        when(redis.opsForValue().increment(any())).thenReturn(1L);
        var status = new java.util.concurrent.atomic.AtomicInteger(202);
        var upstream = com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1", 0), 0);
        upstream.createContext("/mock-sms", exchange -> {
            try (exchange) {
                exchange.getRequestBody().transferTo(java.io.OutputStream.nullOutputStream());
                byte[] body = "fixture-sensitive-gateway-body".getBytes(java.nio.charset.StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(status.get(), body.length);
                exchange.getResponseBody().write(body);
            }
        });
        upstream.start();
        try {
            var service = service(redis, "prod", "http://127.0.0.1:" + upstream.getAddress().getPort() + "/mock-sms");
            service.send("13812345678", SmsVerificationService.Purpose.PASSWORD_RESET, "");
            status.set(503);
            assertThrows(BusinessException.class, () -> service.send("13812345678", SmsVerificationService.Purpose.PHONE_CHANGE, ""));
        } finally {
            upstream.stop(0);
        }
        assertTrue(output.getAll().contains("outcome=gateway_accepted stage=complete gatewayHttp=202"));
        assertTrue(output.getAll().contains("outcome=failed stage=gateway_rejected gatewayHttp=503"));
        assertFalse(output.getAll().contains("fixture-sensitive-gateway-body"));
        assertFalse(output.getAll().contains("gateway-test-secret"));
    }

    private SmsVerificationService service(StringRedisTemplate redis, String profile, String gateway) {
        Environment environment = mock(Environment.class);
        when(environment.getActiveProfiles()).thenReturn(new String[] { profile });
        return new SmsVerificationService(redis, environment, "test-pepper", gateway,
            "gateway-test-secret", "975132", 5, 60, 10, 20, 5, 30);
    }
}
