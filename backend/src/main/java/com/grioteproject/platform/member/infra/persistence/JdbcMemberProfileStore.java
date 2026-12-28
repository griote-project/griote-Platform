package com.grioteproject.platform.member.infra.persistence;

import com.grioteproject.platform.member.domain.model.MemberProfile;
import com.grioteproject.platform.member.domain.port.MemberProfileStore;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.sql.Date;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.grioteproject.platform.shared.persistence.JdbcValues.at;
import static com.grioteproject.platform.shared.persistence.JdbcValues.instant;

@Component
class JdbcMemberProfileStore implements MemberProfileStore {

    private static final String COLUMNS =
            "account_id, bio, date_of_birth, linkedin_url, github_url, website_url, country, picture_key, contactable, email_public,"
            + " updated_at";

    private static final RowMapper<MemberProfile> ROW = (row, number) -> MemberProfile.builder()
            .accountId(row.getLong("account_id"))
            .bio(row.getString("bio"))
            .dateOfBirth(row.getObject("date_of_birth", java.time.LocalDate.class))
            .linkedinUrl(row.getString("linkedin_url"))
            .githubUrl(row.getString("github_url"))
            .websiteUrl(row.getString("website_url"))
            .country(row.getString("country"))
            .pictureKey(row.getString("picture_key"))
            .contactable(row.getBoolean("contactable"))
            .emailPublic(row.getBoolean("email_public"))
            .updatedAt(instant(row, "updated_at"))
            .build();

    private final JdbcClient jdbc;

    JdbcMemberProfileStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<MemberProfile> find(Long accountId) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM member_profiles WHERE account_id = :id")
                .param("id", accountId).query(ROW).optional();
    }

    @Override
    public Map<Long, MemberProfile> findAll(Collection<Long> accountIds) {
        if (accountIds.isEmpty()) return Map.of();
        List<MemberProfile> found = jdbc.sql("SELECT " + COLUMNS + " FROM member_profiles WHERE account_id = ANY(:ids)")
                .param("ids", accountIds.toArray(Long[]::new)).query(ROW).list();
        Map<Long, MemberProfile> byAccount = new HashMap<>();
        found.forEach(profile -> byAccount.put(profile.getAccountId(), profile));
        return byAccount;
    }

    @Override
    public MemberProfile save(MemberProfile profile) {
        jdbc.sql("""
                INSERT INTO member_profiles (account_id, bio, date_of_birth, linkedin_url, github_url, website_url,
                                             country, picture_key, contactable, email_public, updated_at)
                VALUES (:account, :bio, :birth, :linkedin, :github, :website, :country, :picture, :contactable, :emailPublic,
                        :updatedAt)
                ON CONFLICT (account_id) DO UPDATE SET bio = EXCLUDED.bio, date_of_birth = EXCLUDED.date_of_birth,
                       linkedin_url = EXCLUDED.linkedin_url, github_url = EXCLUDED.github_url,
                       website_url = EXCLUDED.website_url, country = EXCLUDED.country,
                       picture_key = EXCLUDED.picture_key, contactable = EXCLUDED.contactable,
                       email_public = EXCLUDED.email_public,
                       updated_at = EXCLUDED.updated_at""")
                .param("account", profile.getAccountId())
                .param("bio", profile.getBio())
                .param("birth", profile.getDateOfBirth() == null ? null : Date.valueOf(profile.getDateOfBirth()))
                .param("linkedin", profile.getLinkedinUrl())
                .param("github", profile.getGithubUrl())
                .param("website", profile.getWebsiteUrl())
                .param("country", profile.getCountry())
                .param("picture", profile.getPictureKey())
                .param("contactable", profile.isContactable())
                .param("emailPublic", profile.isEmailPublic())
                .param("updatedAt", at(profile.getUpdatedAt()))
                .update();
        return profile.toBuilder().build();
    }
}
