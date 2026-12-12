package com.grioteproject.platform.account.infra.persistence;

import com.grioteproject.platform.account.domain.model.Account;
import com.grioteproject.platform.account.domain.model.AccountSearch;
import com.grioteproject.platform.account.domain.model.Role;
import com.grioteproject.platform.account.domain.port.AccountStore;
import com.grioteproject.platform.shared.paging.PageQuery;
import com.grioteproject.platform.shared.paging.Paged;
import com.grioteproject.platform.support.PostgresIT;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Transactional
class JdbcAccountStoreIT extends PostgresIT {

    @Autowired
    private AccountStore accounts;

    private Account save(String email, String first, String last, Role role) {
        return accounts.save(Account.builder().email(email).passwordHash("hash").firstName(first).lastName(last)
                .role(role).build());
    }

    @Test
    @DisplayName("an account round-trips through every column")
    void roundTrip() {
        Account saved = accounts.save(Account.builder().email("awa@example.com").passwordHash("hash")
                .firstName("Awa").lastName("Diallo").role(Role.ADMIN).emailVerified(true)
                .termsAcceptedAt(java.time.Instant.parse("2026-12-01T10:00:00Z")).build());

        Account read = accounts.findById(saved.getId()).orElseThrow();

        assertThat(read.getEmail()).isEqualTo("awa@example.com");
        assertThat(read.getPasswordHash()).isEqualTo("hash");
        assertThat(read.getFirstName()).isEqualTo("Awa");
        assertThat(read.getLastName()).isEqualTo("Diallo");
        assertThat(read.getRole()).isEqualTo(Role.ADMIN);
        assertThat(read.isEmailVerified()).isTrue();
        assertThat(read.getTermsAcceptedAt()).isEqualTo("2026-12-01T10:00:00Z");
        assertThat(read.getCreatedAt()).isCloseTo(saved.getCreatedAt(), org.assertj.core.api.Assertions.within(1, java.time.temporal.ChronoUnit.MILLIS));
    }

    @Test
    @DisplayName("the author role is stored and found by the role filter")
    void authorRole() {
        Account author = save("author@example.com", "Awa", "Diop", Role.AUTHOR);
        save("member@example.com", "Kofi", "Mensah", Role.USER);

        assertThat(accounts.findById(author.getId()).orElseThrow().getRole()).isEqualTo(Role.AUTHOR);
        Paged<Account> found = accounts.search(new AccountSearch(Role.AUTHOR, null, null), new PageQuery(0, 10));
        assertThat(found.items()).extracting(Account::getEmail).containsExactly("author@example.com");
    }

    @Test
    @DisplayName("saving an account that has an id updates it in place")
    void update() {
        Account saved = save("awa@example.com", "Awa", "D", Role.USER);
        saved.setFirstName("Awa2");
        saved.setEmailVerified(true);
        saved.setRole(Role.ADMIN);

        accounts.save(saved);

        Account read = accounts.findById(saved.getId()).orElseThrow();
        assertThat(read.getFirstName()).isEqualTo("Awa2");
        assertThat(read.isEmailVerified()).isTrue();
        assertThat(read.getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    @DisplayName("an email is found whatever its case, and cannot be taken twice")
    void emailsIgnoreCase() {
        save("Awa@Example.com", "Awa", "D", Role.USER);

        assertThat(accounts.findByEmail("awa@example.COM")).isPresent();
        assertThatThrownBy(() -> save("AWA@example.com", "Other", "D", Role.USER)).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    @DisplayName("several ids are read in one go and unknown ones are absent")
    void findAllById() {
        Account awa = save("awa@example.com", "Awa", "D", Role.USER);
        Account kofi = save("kofi@example.com", "Kofi", "M", Role.USER);

        assertThat(accounts.findAllById(List.of(awa.getId(), kofi.getId(), 0L))).extracting(Account::getEmail)
                .containsExactlyInAnyOrder("awa@example.com", "kofi@example.com");
        assertThat(accounts.findAllById(List.of())).isEmpty();
    }

    @Test
    @DisplayName("the search filters by role, email and name, newest first, with the total")
    void search() {
        save("awa@example.com", "Awa", "Diallo", Role.USER);
        save("boss@example.com", "Boss", "Man", Role.ADMIN);
        save("kofi@example.com", "Kofi", "Mensah", Role.USER);

        Paged<Account> users = accounts.search(new AccountSearch(Role.USER, null, null), new PageQuery(0, 10));
        assertThat(users.items()).extracting(Account::getEmail).containsExactly("kofi@example.com", "awa@example.com");
        assertThat(users.total()).isEqualTo(2);

        assertThat(accounts.search(new AccountSearch(null, "BOSS@", null), new PageQuery(0, 10)).items()).hasSize(1);
        assertThat(accounts.search(new AccountSearch(null, null, "dial"), new PageQuery(0, 10)).items())
                .extracting(Account::getEmail).containsExactly("awa@example.com");
        assertThat(accounts.search(new AccountSearch(null, null, "mens"), new PageQuery(0, 10)).items())
                .extracting(Account::getEmail).containsExactly("kofi@example.com");
    }

    @Test
    @DisplayName("the wildcards of a typed filter are literal")
    void wildcardsAreLiteral() {
        save("awa@example.com", "Awa", "D", Role.USER);

        assertThat(accounts.search(new AccountSearch(null, "%", null), new PageQuery(0, 10)).total()).isZero();
        assertThat(accounts.search(new AccountSearch(null, null, "_"), new PageQuery(0, 10)).total()).isZero();
    }

    @Test
    @DisplayName("paging keeps the total, even past the last page")
    void paging() {
        for (int i = 0; i < 5; i++) save("user" + i + "@example.com", "U", "S", Role.USER);

        Paged<Account> second = accounts.search(AccountSearch.none(), new PageQuery(1, 2));
        assertThat(second.items()).extracting(Account::getEmail).containsExactly("user2@example.com", "user1@example.com");
        assertThat(second.total()).isEqualTo(5);
        assertThat(second.totalPages()).isEqualTo(3);

        Paged<Account> beyond = accounts.search(AccountSearch.none(), new PageQuery(9, 2));
        assertThat(beyond.items()).isEmpty();
        assertThat(beyond.total()).isEqualTo(5);
    }

    @Test
    @DisplayName("a deleted account is gone")
    void delete() {
        Account awa = save("awa@example.com", "Awa", "D", Role.USER);

        accounts.delete(awa.getId());

        assertThat(accounts.findById(awa.getId())).isEmpty();
    }
}
