package com.grioteproject.platform.mail.infra;

import com.grioteproject.platform.mail.domain.Email;
import com.grioteproject.platform.mail.domain.Mailer;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.annotation.PreDestroy;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Emails leave once the caller's transaction has committed, on one background thread.
 *
 * Sending inside the transaction meant a slow or failing SMTP server made the request slow or
 * rolled it back: a sign-up was lost because its welcome email could not go out. Now the
 * account exists whatever the mail server does, and an email is never sent for a change that
 * was rolled back. A single thread also keeps a newsletter from opening dozens of SMTP
 * connections at once, which mailbox providers throttle.
 */
@Service
public class SmtpMailer implements Mailer {
    private static final Logger log = LoggerFactory.getLogger(SmtpMailer.class);

    private final JavaMailSender sender;
    private final EmailTemplates templates;
    private final String from;
    private final Executor delivery;
    private final MeterRegistry metrics;
    private final Counter sent;
    private final Counter failed;
    private final Timer sentDuration;
    private final Timer failedDuration;

    @Autowired
    public SmtpMailer(JavaMailSender sender, EmailTemplates templates,
                      @Value("${app.mail.from:Griote Project <contact@griote.org>}") String from,
                      MeterRegistry metrics) {
        this(sender, templates, from, Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "mail-delivery");
            thread.setDaemon(true);
            return thread;
        }), metrics);
    }

    SmtpMailer(JavaMailSender sender, EmailTemplates templates, String from, Executor delivery) {
        this(sender, templates, from, delivery, new SimpleMeterRegistry());
    }

    SmtpMailer(JavaMailSender sender, EmailTemplates templates, String from, Executor delivery, MeterRegistry metrics) {
        this.sender = sender;
        this.templates = templates;
        this.from = from;
        this.delivery = delivery;
        this.metrics = metrics;
        this.sent = Counter.builder("griote.mail").tag("outcome", "sent").register(metrics);
        this.failed = Counter.builder("griote.mail").tag("outcome", "failed").register(metrics);
        this.sentDuration = Timer.builder("griote.mail.delivery").tag("outcome", "sent").register(metrics);
        this.failedDuration = Timer.builder("griote.mail.delivery").tag("outcome", "failed").register(metrics);
    }

    @Override
    public void send(Email email) {
        // Rendered now, on the caller's thread: the data is still loaded, and a template bug
        // surfaces in the request instead of disappearing in a background log.
        RenderedEmail rendered = templates.render(email);
        Runnable task = () -> deliver(email, rendered);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    delivery.execute(task);
                }
            });
        } else {
            delivery.execute(task);
        }
    }

    @Override
    public String previewHtml(Email email) {
        return templates.render(email).html();
    }

    private void deliver(Email email, RenderedEmail rendered) {
        Timer.Sample sample = Timer.start(metrics);
        boolean ok = false;
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, "UTF-8");
            helper.setFrom(from);
            helper.setTo(email.to());
            helper.setSubject(rendered.subject());
            helper.setText(rendered.text(), rendered.html());
            for (var header : rendered.headers().entrySet()) message.setHeader(header.getKey(), header.getValue());
            sender.send(message);
            ok = true;
        } catch (MessagingException | RuntimeException failure) {
            log.error("{} not delivered", email.getClass().getSimpleName(), failure);
        } finally {
            if (ok) {
                sent.increment();
                sample.stop(sentDuration);
            } else {
                failed.increment();
                sample.stop(failedDuration);
            }
        }
    }

    /** Lets queued emails go out before the application stops. */
    @PreDestroy
    void drain() throws InterruptedException {
        if (delivery instanceof ExecutorService executor) {
            executor.shutdown();
            executor.awaitTermination(30, TimeUnit.SECONDS);
        }
    }
}
