package com.grioteproject.platform.depot.domain.port;

import com.grioteproject.platform.depot.domain.model.DownloadTicket;

import java.util.Optional;

/** Writes a ticket so that it can travel in a link, and reads back only the ones this platform wrote. */
public interface DownloadTickets {

    String write(DownloadTicket ticket);

    Optional<DownloadTicket> read(String written);
}
