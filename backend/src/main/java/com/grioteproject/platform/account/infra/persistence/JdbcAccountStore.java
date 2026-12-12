package com.grioteproject.platform.account.infra.persistence;

import com.grioteproject.platform.account.domain.model.Account;
import com.grioteproject.platform.account.domain.model.AccountSearch;
import com.grioteproject.platform.account.domain.model.Role;
import com.grioteproject.platform.account.domain.port.AccountStore;
import com.grioteproject.platform.shared.paging.PageQuery;
import com.grioteproject.platform.shared.paging.Paged;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.grioteproject.platform.shared.persistence.JdbcValues.at;
import static com.grioteproject.platform.shared.persistence.JdbcValues.enumOf;
import static com.grioteproject.platform.shared.persistence.JdbcValues.instant;
import static com.grioteproject.platform.shared.persistence.JdbcValues.name;

@Component
class JdbcAccountStore implements AccountStore {

    private static final String COLUMNS =
            "id, email, password_hash, first_name, last_name, role, email_verified, terms_accepted_at, created_at, updated_at";

    private static final RowMapper<Account> ROW = (row, number) -> Account.builder()
            .id(row.getLong("id"))
            .email(row.getString("email"))
            .passwordHash(row.getString("password_hash"))
            .firstName(row.getString("first_name"))
            .lastName(row.getString("last_name"))
            .role(enumOf(row, "role", Role.class))
            .emailVerified(row.getBoolean("email_verified"))
            .termsAcceptedAt(instant(row, "terms_accepted_at"))
            .createdAt(instant(row, "created_at"))
            .updatedAt(instant(row, "updated_at"))
            .build();

    private final JdbcClient jdbc;

    JdbcAccountStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Account> findById(Long id) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM accounts WHERE id = :id").param("id", id).query(ROW).optional();
    }

    @Override
    public Optional<Account> findByEmail(String email) {
        // Served by accounts_email_lower_idx.
        return jdbc.sql("SELECT " + COLUMNS + " FROM accounts WHERE lower(email) = lower(:email)")
                .param("email", email).query(ROW).optional();
    }

    @Override
    public List<Account> findAllById(Collection<Long> ids) {
        if (ids.isEmpty()) return List.of();
        return jdbc.sql("SELECT " + COLUMNS + " FROM accounts WHERE id = ANY(:ids)")
                .param("ids", ids.toArray(Long[]::new)).query(ROW).list();
    }

    @Override
    public Paged<Account> search(AccountSearch search, PageQuery page) {
        Filter filter = Filter.of(search);
        Map<String, Object> params = new HashMap<>(filter.params());
        params.put("limit", page.size());
        params.put("offset", (long) page.page() * page.size());
        List<Long> totals = new ArrayList<>();
        List<Account> accounts = jdbc.sql("SELECT " + COLUMNS + ", count(*) OVER () AS total FROM accounts" + filter.where()
                        + " ORDER BY created_at DESC, id DESC LIMIT :limit OFFSET :offset")
                .params(params)
                .query((row, number) -> {
                    if (number == 0) totals.add(row.getLong("total"));
                    return ROW.mapRow(row, number);
                })
                .list();
        long total = !totals.isEmpty() ? totals.get(0) : page.page() == 0 ? 0 : count(filter);
        return new Paged<>(accounts, page.page(), page.size(), total);
    }

    private long count(Filter filter) {
        return jdbc.sql("SELECT count(*) FROM accounts" + filter.where()).params(filter.params()).query(Long.class).single();
    }

    @Override
    public Account save(Account account) {
        Map<String, Object> params = new HashMap<>();
        params.put("email", account.getEmail());
        params.put("passwordHash", account.getPasswordHash());
        params.put("firstName", account.getFirstName());
        params.put("lastName", account.getLastName());
        params.put("role", name(account.getRole()));
        params.put("emailVerified", account.isEmailVerified());
        params.put("updatedAt", at(account.getUpdatedAt()));
        if (account.getId() == null) {
            params.put("createdAt", at(account.getCreatedAt()));
            params.put("termsAcceptedAt", at(account.getTermsAcceptedAt()));
            Long id = jdbc.sql("""
                    INSERT INTO accounts (email, password_hash, first_name, last_name, role, email_verified,
                                          terms_accepted_at, created_at, updated_at)
                    VALUES (:email, :passwordHash, :firstName, :lastName, :role, :emailVerified,
                            :termsAcceptedAt, :createdAt, :updatedAt)
                    RETURNING id""").params(params).query(Long.class).single();
            return account.toBuilder().id(id).build();
        }
        params.put("id", account.getId());
        int updated = jdbc.sql("""
                UPDATE accounts SET email = :email, password_hash = :passwordHash, first_name = :firstName,
                       last_name = :lastName, role = :role, email_verified = :emailVerified, updated_at = :updatedAt
                WHERE id = :id""").params(params).update();
        if (updated == 0) throw new IllegalStateException("No account " + account.getId() + " to update");
        return account.toBuilder().build();
    }

    @Override
    public void delete(Long id) {
        jdbc.sql("DELETE FROM accounts WHERE id = :id").param("id", id).update();
    }

    /** The back-office filters as a WHERE clause; values are always bound, never concatenated. */
    private record Filter(String where, Map<String, Object> params) {

        static Filter of(AccountSearch search) {
            List<String> clauses = new ArrayList<>();
            Map<String, Object> params = new HashMap<>();
            if (search.role() != null) {
                clauses.add("role = :role");
                params.put("role", search.role().name());
            }
            if (search.email() != null && !search.email().isBlank()) {
                clauses.add("lower(email) LIKE :email");
                params.put("email", like(search.email()));
            }
            if (search.name() != null && !search.name().isBlank()) {
                clauses.add("(lower(first_name) LIKE :name OR lower(last_name) LIKE :name)");
                params.put("name", like(search.name()));
            }
            return new Filter(clauses.isEmpty() ? "" : " WHERE " + String.join(" AND ", clauses), params);
        }

        /** A fragment typed by an admin, with the LIKE wildcards it may contain made literal. */
        private static String like(String fragment) {
            String escaped = fragment.trim().toLowerCase()
                    .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
            return "%" + escaped + "%";
        }
    }
}
