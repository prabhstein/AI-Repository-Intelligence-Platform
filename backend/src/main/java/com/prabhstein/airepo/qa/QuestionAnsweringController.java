package com.prabhstein.airepo.qa;

import com.prabhstein.airepo.qa.dto.QuestionRequest;
import com.prabhstein.airepo.qa.dto.QuestionResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class QuestionAnsweringController {
    private final QuestionAnsweringService questionAnsweringService;

    QuestionAnsweringController(QuestionAnsweringService questionAnsweringService) {
        this.questionAnsweringService = questionAnsweringService;
    }

    @PostMapping("/qa")
    QuestionResponse ask(@Valid @RequestBody QuestionRequest request) {
        return questionAnsweringService.answer(request.repositoryId(), request.question());
    }
}
