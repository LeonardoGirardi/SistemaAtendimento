package com.girardi.helpdesk.config;

import com.girardi.helpdesk.domain.Faq;
import com.girardi.helpdesk.domain.User;
import com.girardi.helpdesk.domain.enums.AccountType;
import com.girardi.helpdesk.repository.FaqRepository;
import com.girardi.helpdesk.repository.UserRepository;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates the bootstrap admin account, and some FAQ rows so a fresh demo is not empty.
 *
 * <p>Replaces the desktop {@code AdminInitializer}, which hardcoded
 * {@code Admin}/{@code admin123} — a password that was also published in the
 * README. Here the credentials come from configuration; if no password is set, a
 * random one is generated and printed once to the log, so an unattended container
 * is never reachable with a guessable default.
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final FaqRepository faqRepository;
    private final PasswordEncoder passwordEncoder;
    private final HelpdeskProperties properties;

    public DataSeeder(
            UserRepository userRepository,
            FaqRepository faqRepository,
            PasswordEncoder passwordEncoder,
            HelpdeskProperties properties) {
        this.userRepository = userRepository;
        this.faqRepository = faqRepository;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        User admin = seedAdmin();
        if (properties.demoData()) {
            seedFaqs(admin);
        }
    }

    private User seedAdmin() {
        String username = properties.admin().username();
        return userRepository
                .findByUsername(username)
                .orElseGet(() -> {
                    String password = properties.admin().password();
                    boolean generated = password == null || password.isBlank();
                    if (generated) {
                        password = randomPassword();
                    }

                    User user = new User();
                    user.setUsername(username);
                    user.setEmail(properties.admin().email());
                    user.setPassword(passwordEncoder.encode(password));
                    user.setAccountType(AccountType.ADMIN);
                    user.setActive(true);
                    User saved = userRepository.save(user);

                    if (generated) {
                        log.warn(
                                """

                                ============================================================
                                 Admin account created with a GENERATED password.
                                 username: {}
                                 password: {}
                                 Set ADMIN_PASSWORD to choose your own. This is shown once.
                                ============================================================
                                """,
                                username,
                                password);
                    } else {
                        log.info("Admin account '{}' created from configuration.", username);
                    }
                    return saved;
                });
    }

    private void seedFaqs(User author) {
        if (faqRepository.count() > 0) {
            return;
        }
        List<String[]> entries = List.of(
                new String[] {
                    "How do I open a support ticket?",
                    "Go to \"New ticket\", describe the problem and attach any relevant file. "
                            + "You will be able to follow the conversation from your ticket list."
                },
                new String[] {
                    "What do the ticket statuses mean?",
                    "Open: received, not yet picked up. In progress: an agent is working on it. "
                            + "Resolved: closed by the agent. Cancelled: withdrawn."
                },
                new String[] {
                    "Can I reply after a ticket is resolved?",
                    "No. Resolved and cancelled tickets are read-only. Please open a new ticket "
                            + "and reference the previous one."
                },
                new String[] {
                    "Which files can I attach?",
                    "Any file up to 10 MB. PDFs are the most useful for invoices and reports."
                });

        entries.forEach(entry -> {
            Faq faq = new Faq();
            faq.setQuestion(entry[0]);
            faq.setAnswer(entry[1]);
            faq.setCreatedBy(author);
            faqRepository.save(faq);
        });
        log.info("Seeded {} demo FAQ entries.", entries.size());
    }

    private static String randomPassword() {
        byte[] bytes = new byte[12];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
