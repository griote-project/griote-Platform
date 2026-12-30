package com.grioteproject.platform.account.domain.port;

/** Records account lifecycle and login metrics without coupling the core to a metrics library. */
public interface AccountMetrics {

    void registered();

    void verified();

    void loginSucceeded();

    void loginFailed();

    static AccountMetrics noop() {
        return NOOP;
    }

    AccountMetrics NOOP = new AccountMetrics() {
        @Override
        public void registered() {}

        @Override
        public void verified() {}

        @Override
        public void loginSucceeded() {}

        @Override
        public void loginFailed() {}
    };
}
