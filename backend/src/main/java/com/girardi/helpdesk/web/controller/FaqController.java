package com.girardi.helpdesk.web.controller;

import com.girardi.helpdesk.domain.User;
import com.girardi.helpdesk.security.CurrentUserService;
import com.girardi.helpdesk.service.FaqService;
import com.girardi.helpdesk.web.dto.FaqDtos.CreateFaqRequest;
import com.girardi.helpdesk.web.dto.FaqDtos.FaqResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "FAQ", description = "Self-service answers; readable by all, authored by agents")
@RestController
@RequestMapping("/api/faqs")
public class FaqController {

    private final FaqService faqService;
    private final CurrentUserService currentUserService;

    public FaqController(FaqService faqService, CurrentUserService currentUserService) {
        this.faqService = faqService;
        this.currentUserService = currentUserService;
    }

    @Operation(summary = "List all FAQ entries")
    @GetMapping
    public List<FaqResponse> list() {
        return faqService.findAll().stream().map(FaqResponse::from).toList();
    }

    @Operation(summary = "Publish a new FAQ entry (agents only)")
    @PostMapping
    public ResponseEntity<FaqResponse> create(
            @Valid @RequestBody CreateFaqRequest request, Authentication authentication) {
        User author = currentUserService.require(authentication);
        var faq = faqService.create(request.question(), request.answer(), author);
        return ResponseEntity.status(HttpStatus.CREATED).body(FaqResponse.from(faq));
    }
}
