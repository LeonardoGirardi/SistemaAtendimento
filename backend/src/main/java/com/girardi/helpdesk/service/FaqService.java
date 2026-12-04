package com.girardi.helpdesk.service;

import com.girardi.helpdesk.domain.Faq;
import com.girardi.helpdesk.domain.User;
import com.girardi.helpdesk.repository.FaqRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FAQ entries: readable by everyone signed in, writable by admins. */
@Service
@Transactional(readOnly = true)
public class FaqService {

    private final FaqRepository faqRepository;

    public FaqService(FaqRepository faqRepository) {
        this.faqRepository = faqRepository;
    }

    public List<Faq> findAll() {
        return faqRepository.findAllWithAuthor();
    }

    @Transactional
    public Faq create(String question, String answer, User author) {
        Faq faq = new Faq();
        faq.setQuestion(question.trim());
        faq.setAnswer(answer.trim());
        faq.setCreatedBy(author);
        return faqRepository.save(faq);
    }
}
