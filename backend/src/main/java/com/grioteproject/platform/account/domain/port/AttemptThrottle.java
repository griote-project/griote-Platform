package com.grioteproject.platform.account.domain.port;

import java.time.Instant;

/** Slows down someone repeating an action: too many recent attempts for one key, and it is refused for a while. */
public interface AttemptThrottle {

    /** True while this key has too many recent attempts. */
    boolean blocked(String key, Instant now);

    void record(String key, Instant now);

    /** Forgets the attempts of a key, as after a right password. */
    void forgive(String key);
}
