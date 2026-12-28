package com.grioteproject.platform.depot.infra.ticket;

import com.grioteproject.platform.depot.domain.model.DownloadTicket;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class HmacDownloadTicketsTest {

    private static final DownloadTicket TICKET = new DownloadTicket(3L, false, 5L, 9L, Instant.parse("2026-06-01T10:02:00Z"));

    private final HmacDownloadTickets tickets = new HmacDownloadTickets("a-secret-of-at-least-thirty-two-bytes");

    @Test
    @DisplayName("a ticket reads back as it was written and needs no escaping in a link")
    void roundTrip() {
        String written = tickets.write(TICKET);

        assertThat(written).matches("[A-Za-z0-9._-]+");
        assertThat(tickets.read(written)).contains(TICKET);
    }

    @Test
    @DisplayName("a ticket that was changed, signed with another secret or made up is refused")
    void forged() {
        String written = tickets.write(TICKET);

        assertThat(tickets.read(written.replaceFirst("3\\.0\\.5", "3.1.5"))).isEmpty();
        assertThat(tickets.read(written.replaceFirst("\\.9\\.", ".8."))).isEmpty();
        assertThat(new HmacDownloadTickets("another-secret-of-thirty-two-bytes!!").read(written)).isEmpty();
        for (String made : new String[]{null, "", ".", "3.0.5.9.99999999999", "x.y"}) assertThat(tickets.read(made)).isEmpty();
    }
}
