package com.grioteproject.platform.account.infra.metrics;

import com.grioteproject.platform.account.domain.port.AccountMetrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class MicrometerAccountMetrics implements AccountMetrics {

    private final Counter registered;
    private final Counter verified;
    private final Counter loginSucceeded;
    private final Counter loginFailed;

    public MicrometerAccountMetrics(MeterRegistry registry) {
        this.registered = Counter.builder("griote.accounts").tag("event", "registered").register(registry);
        this.verified = Counter.builder("griote.accounts").tag("event", "verified").register(registry);
        this.loginSucceeded = Counter.builder("griote.logins").tag("outcome", "success").register(registry);
        this.loginFailed = Counter.builder("griote.logins").tag("outcome", "failure").register(registry);
    }

    @Override
    public void registered() {
        registered.increment();
    }

    @Override
    public void verified() {
        verified.increment();
    }

    @Override
    public void loginSucceeded() {
        loginSucceeded.increment();
    }

    @Override
    public void loginFailed() {
        loginFailed.increment();
    }
}
