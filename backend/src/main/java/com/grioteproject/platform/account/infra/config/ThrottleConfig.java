package com.grioteproject.platform.account.infra.config;

import com.grioteproject.platform.account.domain.port.AttemptThrottle;
import com.grioteproject.platform.account.infra.security.InMemoryAttemptThrottle;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
class ThrottleConfig {

    /** Wrong passwords for one address: five in a quarter of an hour. */
    @Bean
    AttemptThrottle loginThrottle() {
        return new InMemoryAttemptThrottle(5, Duration.ofMinutes(15));
    }
}
