package com.buildpc.content.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

// Why: the website builds articles from these parts, so no written HTML ever runs in a browser.
public record ArticleNode(@NotNull String tag, @NotNull String text, String href,
        @NotNull List<ArticleNode> children) {

    public static final String TEXT = "text";
}
