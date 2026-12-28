package com.grioteproject.platform.member.infra.persistence;

import com.grioteproject.platform.account.domain.model.Account;
import com.grioteproject.platform.account.domain.port.AccountStore;
import com.grioteproject.platform.member.domain.model.MemberProfile;
import com.grioteproject.platform.member.domain.port.MemberProfileStore;
import com.grioteproject.platform.support.PostgresIT;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional
class JdbcMemberProfileStoreIT extends PostgresIT {

    @Autowired
    private MemberProfileStore profiles;
    @Autowired
    private AccountStore accounts;

    private Long account(String email) {
        return accounts.save(Account.builder().email(email).passwordHash("x").firstName("A").lastName("B").build()).getId();
    }

    @Test
    @DisplayName("a profile round-trips through every column and saving again replaces it")
    void roundTripAndUpsert() {
        Long id = account("awa@example.com");
        profiles.save(MemberProfile.builder().accountId(id).bio("Bio").dateOfBirth(LocalDate.of(1995, 4, 2))
                .linkedinUrl("https://l.in/a").githubUrl("https://g.com/a").websiteUrl("https://a.org")
                .country("Cameroun").pictureKey("key.png").contactable(false).emailPublic(true).build());

        MemberProfile read = profiles.find(id).orElseThrow();
        assertThat(read.getBio()).isEqualTo("Bio");
        assertThat(read.getDateOfBirth()).isEqualTo(LocalDate.of(1995, 4, 2));
        assertThat(read.getLinkedinUrl()).isEqualTo("https://l.in/a");
        assertThat(read.getGithubUrl()).isEqualTo("https://g.com/a");
        assertThat(read.getWebsiteUrl()).isEqualTo("https://a.org");
        assertThat(read.getCountry()).isEqualTo("Cameroun");
        assertThat(read.getPictureKey()).isEqualTo("key.png");
        assertThat(read.isContactable()).isFalse();
        assertThat(read.isEmailPublic()).isTrue();

        read.setContactable(true);
        read.setEmailPublic(false);
        read.setBio(null);
        read.setPictureKey(null);
        profiles.save(read);

        MemberProfile again = profiles.find(id).orElseThrow();
        assertThat(again.getBio()).isNull();
        assertThat(again.getPictureKey()).isNull();
        assertThat(again.getCountry()).isEqualTo("Cameroun");
        assertThat(again.isContactable()).isTrue();
        assertThat(again.isEmailPublic()).isFalse();
    }

    @Test
    @DisplayName("several profiles are read in one query, and accounts without one are absent")
    void findAll() {
        Long awa = account("awa@example.com");
        Long kofi = account("kofi@example.com");
        profiles.save(MemberProfile.builder().accountId(awa).country("Mali").build());

        assertThat(profiles.findAll(List.of(awa, kofi))).containsOnlyKeys(awa);
        assertThat(profiles.findAll(List.of())).isEmpty();
    }

    @Test
    @DisplayName("deleting the account removes its profile")
    void cascade() {
        Long id = account("awa@example.com");
        profiles.save(MemberProfile.empty(id));

        accounts.delete(id);

        assertThat(profiles.find(id)).isEmpty();
    }
}
