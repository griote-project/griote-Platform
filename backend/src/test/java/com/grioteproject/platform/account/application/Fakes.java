package com.grioteproject.platform.account.application;

import com.grioteproject.platform.account.domain.model.AccountDeleting;
import com.grioteproject.platform.account.domain.model.AccountRegistered;
import com.grioteproject.platform.account.domain.port.AccountEvents;
import com.grioteproject.platform.account.domain.port.AttemptThrottle;
import com.grioteproject.platform.account.domain.port.PasswordHasher;

import java.util.ArrayList;
import java.util.List;

/** The small test doubles several service tests share. */
final class Fakes {

    private Fakes() {
    }

    /** Reversible on purpose: a test can read what was stored, and a wrong password still fails. */
    /** Blocks a key after two failures; the real window is the adapter's business and has its own test. */
    static final class TwoStrikes implements AttemptThrottle {
        private final java.util.Map<String, Integer> failures = new java.util.HashMap<>();

        @Override
        public boolean blocked(String key, java.time.Instant now) {
            return failures.getOrDefault(key, 0) >= 2;
        }

        @Override
        public void record(String key, java.time.Instant now) {
            failures.merge(key, 1, Integer::sum);
        }

        @Override
        public void forgive(String key) {
            failures.remove(key);
        }
    }

    static final class PlainHasher implements PasswordHasher {
        @Override
        public String hash(String rawPassword) {
            return "hashed:" + rawPassword;
        }

        @Override
        public boolean matches(String rawPassword, String hash) {
            return hash(rawPassword).equals(hash);
        }
    }

    static final class RecordingEvents implements AccountEvents {
        final List<AccountRegistered> registered = new ArrayList<>();
        final List<AccountDeleting> deleting = new ArrayList<>();

        @Override
        public void registered(AccountRegistered event) {
            registered.add(event);
        }

        @Override
        public void deleting(AccountDeleting event) {
            deleting.add(event);
        }
    }
}
