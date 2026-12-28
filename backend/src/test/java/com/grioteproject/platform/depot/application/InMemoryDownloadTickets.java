package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.depot.domain.model.DownloadTicket;
import com.grioteproject.platform.depot.domain.port.DownloadTickets;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

final class InMemoryDownloadTickets implements DownloadTickets {

    private final Map<String, DownloadTicket> written = new HashMap<>();

    @Override
    public String write(DownloadTicket ticket) {
        String name = "ticket-" + written.size();
        written.put(name, ticket);
        return name;
    }

    @Override
    public Optional<DownloadTicket> read(String name) {
        return Optional.ofNullable(written.get(name));
    }
}
