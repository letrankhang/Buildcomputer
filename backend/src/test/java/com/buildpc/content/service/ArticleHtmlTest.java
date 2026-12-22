package com.buildpc.content.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;

import com.buildpc.content.dto.ArticleNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ArticleHtmlTest {

    private static final Set<String> TAGS = Set.of("text", "p", "br", "hr", "h2", "h3", "strong", "em", "u", "s", "ul",
            "ol", "li", "blockquote", "a");

    @ParameterizedTest
    @ValueSource(strings = {
            "<p>a</p><script>alert(1)</script>",
            "<p onclick=\"alert(1)\">a</p>",
            "<img src=x onerror=alert(1)>a",
            "<a href=\"javascript:alert(1)\">a</a>",
            "<a href=\"jAvA&#9;script:alert(1)\">a</a>",
            "<a href=\"data:text/html,<script>alert(1)</script>\">a</a>",
            "<iframe src=\"https://evil.example\"></iframe>a",
            "<svg><a xlink:href=\"javascript:alert(1)\">a</a></svg>",
            "<style>p{background:url(javascript:alert(1))}</style><p style=\"x\">a</p>",
            "<form action=\"/\"><input name=\"a\"></form>a",
            "<p>a<br><br/><hr>b<ul><li>c",
            "</p></ul>a<b><i>"})
    void only_harmless_parts_are_left(String html) {
        var clean = ArticleHtml.clean(html);
        assertThat(clean).doesNotContainIgnoringCase("<script", "javascript:", "data:", "onclick", "onerror=", "<iframe",
                "<svg", "style", "<form", "<img");
        assertThat(ArticleHtml.clean(clean)).isEqualTo(clean);
        check(ArticleHtml.parts(clean));
    }

    @Test
    void an_article_keeps_its_structure() {
        var parts = ArticleHtml.parts(ArticleHtml.clean(
                "<h2>Tản nhiệt &amp; quạt</h2><p>Xem <a href=\"https://a.example/?x=1&amp;y=2\">bài này</a><br>nhé</p>"));
        assertThat(parts).extracting(ArticleNode::tag).containsExactly("h2", "p");
        assertThat(parts.getFirst().children().getFirst().text()).isEqualTo("Tản nhiệt & quạt");
        var paragraph = parts.getLast().children();
        assertThat(paragraph).extracting(ArticleNode::tag).containsExactly("text", "a", "br", "text");
        assertThat(paragraph.get(1).href()).isEqualTo("https://a.example/?x=1&y=2");
    }

    @Test
    void markup_alone_is_not_an_article() {
        assertThat(ArticleHtml.hasText("<p> <br></p><ul><li></li></ul>")).isFalse();
        assertThat(ArticleHtml.hasText("<ul><li>a</li></ul>")).isTrue();
    }

    private static void check(List<ArticleNode> nodes) {
        for (var node : nodes) {
            assertThat(TAGS).contains(node.tag());
            assertThat(node.href()).satisfiesAnyOf(href -> assertThat(href).isNull(),
                    href -> assertThat(href).matches("(https?:|mailto:|/).*"));
            check(node.children());
        }
    }
}
