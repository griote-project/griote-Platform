package com.grioteproject.platform.depot.infra.config;

import com.grioteproject.platform.account.application.AccountDirectory;
import com.grioteproject.platform.account.application.AuthorRecognition;
import com.grioteproject.platform.depot.application.DepotDocumentService;
import com.grioteproject.platform.depot.application.DepotDocumentServiceImpl;
import com.grioteproject.platform.depot.application.DepotReviewService;
import com.grioteproject.platform.depot.application.DepotPages;
import com.grioteproject.platform.depot.application.DepotPagesImpl;
import com.grioteproject.platform.depot.application.DepotProofService;
import com.grioteproject.platform.depot.application.DepotProofServiceImpl;
import com.grioteproject.platform.depot.application.DepotReviewServiceImpl;
import com.grioteproject.platform.depot.application.ProofRetention;
import com.grioteproject.platform.depot.application.ProofRetentionImpl;
import com.grioteproject.platform.depot.application.DepotService;
import com.grioteproject.platform.depot.application.DepotServiceImpl;
import com.grioteproject.platform.depot.application.PublishedWorks;
import com.grioteproject.platform.depot.application.PublishedWorksImpl;
import com.grioteproject.platform.depot.domain.port.DepotEvents;
import com.grioteproject.platform.depot.domain.port.DepotMetrics;
import com.grioteproject.platform.depot.domain.port.DepotStore;
import com.grioteproject.platform.depot.domain.port.DownloadTickets;
import com.grioteproject.platform.depot.domain.port.PageRenderer;
import com.grioteproject.platform.depot.domain.port.ProofStore;
import com.grioteproject.platform.mail.domain.Mailer;
import com.grioteproject.platform.shared.config.TransactionalServices;
import com.grioteproject.platform.storage.domain.PrivateStorage;
import com.grioteproject.platform.storage.domain.StorageService;
import com.grioteproject.platform.taxonomy.application.TaxonomyService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class DepotServices {

    private final TransactionalServices transactional;

    public DepotServices(TransactionalServices transactional) {
        this.transactional = transactional;
    }

    @Bean
    DepotService depotService(DepotStore depots, TaxonomyService taxonomy, AccountDirectory accounts, StorageService storage,
                              PrivateStorage documentStorage, DepotEvents events, DepotProofService proofs,
                              DepotMetrics metrics) {
        return transactional.wrap(DepotService.class,
                new DepotServiceImpl(depots, taxonomy, accounts, storage, documentStorage, events, proofs, metrics));
    }

    @Bean
    DepotReviewService depotReviewService(DepotStore depots, TaxonomyService taxonomy, AccountDirectory accounts,
                                          AuthorRecognition authors, ProofStore proofs, Mailer mail, Clock clock,
                                          @Value("${app.proofs.required}") boolean proofsRequired, DepotMetrics metrics) {
        return transactional.wrap(DepotReviewService.class,
                new DepotReviewServiceImpl(depots, taxonomy, accounts, authors, proofs, mail, clock, proofsRequired, metrics));
    }

    @Bean
    PublishedWorks publishedWorks(DepotStore depots) {
        return transactional.wrap(PublishedWorks.class, new PublishedWorksImpl(depots));
    }

    @Bean
    DepotDocumentService depotDocumentService(DepotStore depots, PrivateStorage storage, DepotEvents events,
                                              DownloadTickets tickets, Clock clock, DepotMetrics metrics) {
        return transactional.wrap(DepotDocumentService.class,
                new DepotDocumentServiceImpl(depots, storage, events, tickets, clock, metrics));
    }

    /** No transaction around it: drawing a page takes time and must not hold a connection. */
    @Bean
    DepotPages depotPages(DepotDocumentService documents, PrivateStorage storage, AccountDirectory accounts,
                          PageRenderer renderer, Clock clock) {
        return new DepotPagesImpl(documents, storage, accounts, renderer, clock);
    }

    @Bean
    DepotProofService depotProofService(DepotStore depots, ProofStore proofs, PrivateStorage storage) {
        return transactional.wrap(DepotProofService.class, new DepotProofServiceImpl(depots, proofs, storage));
    }

    @Bean
    ProofRetention proofRetention(ProofStore proofs, DepotProofService depotProofs, Clock clock) {
        return transactional.wrap(ProofRetention.class, new ProofRetentionImpl(proofs, depotProofs, clock));
    }
}
