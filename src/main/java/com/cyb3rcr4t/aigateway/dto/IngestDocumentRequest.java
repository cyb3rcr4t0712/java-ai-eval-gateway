package com.cyb3rcr4t.aigateway.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record IngestDocumentRequest(
        @NotBlank(message = "id must not be blank")
        @Pattern(regexp = "^[A-Z0-9-]{3,64}$", message = "id must match ^[A-Z0-9-]{3,64}$")
        String id,

        @NotBlank(message = "title must not be blank")
        @Size(max = 200)
        String title,

        @NotBlank(message = "category must not be blank")
        @Size(max = 64)
        String category,

        List<String> tags,

        @NotBlank(message = "content must not be blank")
        @Size(max = 4000)
        String content
) {}
