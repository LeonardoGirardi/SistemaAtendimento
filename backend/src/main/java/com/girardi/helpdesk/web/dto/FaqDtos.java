package com.girardi.helpdesk.web.dto;

import com.girardi.helpdesk.domain.Faq;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class FaqDtos {

    private FaqDtos() {}

    public record CreateFaqRequest(
            @NotBlank @Size(min = 5, max = 300) String question,
            @NotBlank @Size(min = 5, max = 5000) String answer) {}

    public record FaqResponse(UUID id, String question, String answer, String createdByUsername, Instant createdAt) {

        public static FaqResponse from(Faq faq) {
            return new FaqResponse(
                    faq.getId(),
                    faq.getQuestion(),
                    faq.getAnswer(),
                    faq.getCreatedBy().getUsername(),
                    faq.getCreatedAt());
        }
    }
}
