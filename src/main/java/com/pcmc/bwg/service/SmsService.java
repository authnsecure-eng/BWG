package com.pcmc.bwg.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sends OTP texts via Fast2SMS's Quick SMS route (route=q), which works
 * without DLT template registration. Best-effort by design: an OTP flow must
 * never fail just because the SMS gateway is unreachable or disabled - the
 * OTP is already persisted (and, in dev, returned in the response), so a
 * failed/skipped send here only means the recipient doesn't get a text, not
 * that the whole request should error out.
 */
@Service
public class SmsService {

    private static final Logger log = LoggerFactory.getLogger(SmsService.class);
    private static final String FAST2SMS_URL = "https://www.fast2sms.com/dev/bulkV2";

    private final String apiKey;
    private final boolean enabled;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public SmsService(@Value("${app.sms.fast2sms-api-key:}") String apiKey,
                       @Value("${app.sms.enabled:false}") boolean enabled,
                       ObjectMapper objectMapper) {
        this.apiKey = apiKey;
        this.enabled = enabled;
        this.objectMapper = objectMapper;
    }

    public void sendOtp(String mobileNo, String otp) {
        if (!enabled || apiKey == null || apiKey.isBlank()) {
            log.warn("SMS sending is disabled or FAST2SMS_API_KEY is not set; skipping OTP SMS to mobileNo={}", mobileNo);
            return;
        }
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("route", "q");
            body.put("message", "Your PCMC BWG OTP is " + otp + ". Do not share this with anyone.");
            body.put("numbers", mobileNo);
            body.put("flash", "0");

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(FAST2SMS_URL))
                    .timeout(Duration.ofSeconds(10))
                    .header("Authorization", apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                log.info("OTP SMS dispatched to mobileNo={}, fast2smsStatus={}, body={}",
                        mobileNo, response.statusCode(), response.body());
            } else {
                log.error("Fast2SMS returned non-2xx status={} for mobileNo={}, body={}",
                        response.statusCode(), mobileNo, response.body());
            }
        } catch (Exception ex) {
            log.error("Failed to send OTP SMS to mobileNo={}", mobileNo, ex);
        }
    }
}
