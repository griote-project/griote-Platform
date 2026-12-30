package com.grioteproject.platform.depot.domain.port;

/** Records depot and document activity metrics without coupling the core to a metrics library. */
public interface DepotMetrics {

    void submitted();

    void approved();

    void rejected();

    void changesRequested();

    void documentUploaded();

    void documentDownloaded();

    static DepotMetrics noop() {
        return NOOP;
    }

    DepotMetrics NOOP = new DepotMetrics() {
        @Override
        public void submitted() {}

        @Override
        public void approved() {}

        @Override
        public void rejected() {}

        @Override
        public void changesRequested() {}

        @Override
        public void documentUploaded() {}

        @Override
        public void documentDownloaded() {}
    };
}
