package com.buildpc.content.service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Set;

import com.buildpc.content.dto.ArticleNode;
import org.owasp.html.HtmlPolicyBuilder;
import org.owasp.html.HtmlSanitizer;
import org.owasp.html.HtmlStreamEventReceiver;
import org.owasp.html.PolicyFactory;

final class ArticleHtml {

    private static final Set<String> WITHOUT_CONTENT = Set.of("br", "hr");
    private static final PolicyFactory POLICY = new HtmlPolicyBuilder()
            .allowElements("p", "br", "hr", "h2", "h3", "strong", "em", "u", "s", "ul", "ol", "li", "blockquote", "a")
            .allowAttributes("href").onElements("a")
            .allowUrlProtocols("https", "http", "mailto")
            .toFactory();

    private ArticleHtml() {
    }

    static String clean(String html) {
        return POLICY.sanitize(html);
    }

    static List<ArticleNode> parts(String html) {
        var tree = new Tree();
        HtmlSanitizer.sanitize(html, POLICY.apply(tree));
        return tree.root;
    }

    static boolean hasText(String html) {
        return parts(html).stream().anyMatch(ArticleHtml::hasText);
    }

    private static boolean hasText(ArticleNode node) {
        return !node.text().isBlank() || node.children().stream().anyMatch(ArticleHtml::hasText);
    }

    private static class Tree implements HtmlStreamEventReceiver {

        private final List<ArticleNode> root = new ArrayList<>();
        private final Deque<ArticleNode> open = new ArrayDeque<>();

        @Override
        public void openDocument() {
            root.clear();
        }

        @Override
        public void closeDocument() {
            open.clear();
        }

        @Override
        public void openTag(String name, List<String> attributes) {
            var href = attributes.indexOf("href");
            var node = new ArticleNode(name, "", href < 0 ? null : attributes.get(href + 1), new ArrayList<>());
            add(node);
            if (!WITHOUT_CONTENT.contains(name)) {
                open.push(node);
            }
        }

        @Override
        public void closeTag(String name) {
            if (!WITHOUT_CONTENT.contains(name)) {
                open.pop();
            }
        }

        @Override
        public void text(String text) {
            add(new ArticleNode(ArticleNode.TEXT, text, null, List.of()));
        }

        private void add(ArticleNode node) {
            (open.isEmpty() ? root : open.peek().children()).add(node);
        }
    }
}
