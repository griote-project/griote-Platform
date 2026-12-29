package com.grioteproject.platform.account.infra.config;

import com.grioteproject.platform.account.domain.port.AttemptThrottle;
import com.grioteproject.platform.account.infra.security.InMemoryAttemptThrottle;
import com.grioteproject.platform.account.infra.web.ClientRateLimitFilter;
import com.grioteproject.platform.account.infra.web.ClientRateLimitFilter.Limit;
import com.grioteproject.platform.account.infra.web.ScannerFilter;

import tools.jackson.databind.ObjectMapper;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;

@Configuration
class ThrottleConfig {

    /** Wrong passwords for one address: five in a quarter of an hour. */
    @Bean
    AttemptThrottle loginThrottle() {
        return new InMemoryAttemptThrottle(5, Duration.ofMinutes(15));
    }

    @Bean
    ClientRateLimitFilter clientRateLimitFilter(ObjectMapper json, Clock clock) {
        Duration hour = Duration.ofHours(1);
        // Reset and verification links share one allowance: both send mail to an address the caller chooses.
        Limit mail = new Limit(new InMemoryAttemptThrottle(15, hour), false);
        return new ClientRateLimitFilter(Map.of(
                "/api/auth/login", new Limit(new InMemoryAttemptThrottle(50, Duration.ofMinutes(15)), true),
                "/api/auth/register", new Limit(new InMemoryAttemptThrottle(20, hour), false),
                "/api/auth/request-password-reset", mail,
                "/api/auth/resend-verification", mail,
                "/api/auth/reset-password", new Limit(new InMemoryAttemptThrottle(20, hour), false)),
                json, clock);
    }

    /** Five looks for a secret in a quarter of an hour. Before analytics (-101): a blocked flood must not fill its table. */
    @Bean
    FilterRegistrationBean<ScannerFilter> scannerFilter(ObjectMapper json, Clock clock) {
        FilterRegistrationBean<ScannerFilter> registration = new FilterRegistrationBean<>(
                new ScannerFilter(new InMemoryAttemptThrottle(5, Duration.ofMinutes(15)), json, clock));
        registration.setOrder(-102);
        return registration;
    }
}
