package com.cyb3rcr4t.aigateway.rag;

import java.util.List;

public record PolicyDocument(
        String id,
        String title,
        String category,
        List<String> tags,
        String content
) {}
