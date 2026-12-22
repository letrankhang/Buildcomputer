package com.buildpc.architecture;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Pattern;

// Why: coding agents read these messages, so each says what to fix on that line and what to leave alone.
final class SourceRules {

    record Rule(String id, Predicate<String> files, Pattern mistake, String message) {
    }

    private static final Predicate<String> JAVA = path -> path.endsWith(".java");
    private static final Predicate<String> MAIN = path -> JAVA.test(path) && path.startsWith("src/main/");
    private static final Predicate<String> MIGRATION = path -> path.contains("db/migration/");

    private static final String NOT_A_COMMENT = "\"\"\"[\\s\\S]*?\"\"\"|\"(?:\\\\.|[^\"\\\\\\n])*+\"|'(?:\\\\.|[^'\\\\\\n])*+'";

    static final List<Rule> ALL = List.of(
            new Rule("comment", JAVA,
                    Pattern.compile("(?:" + NOT_A_COMMENT + "|// Why: [^\\n]{1,110}(?=\\n)(?!\\n\\s*//))"
                            + "|(?<hit>//|/\\*)"),
                    "Only one-line comments of the form '// Why: <reason>' (at most 110 characters) are allowed. "
                            + "FIX: delete this comment, or keep only a reason the code cannot show. "
                            + "Do not change the code around it."),
            new Rule("workaround", JAVA,
                    Pattern.compile("(?:" + NOT_A_COMMENT + ")|// Why: (?=[^\\n]*(?<hit>(?i:\\b(?:workaround|work around"
                            + "|hack|todo|fixme|temporary|for now)\\b)))"),
                    "A comment must not excuse a workaround. FIX: repair the cause so that this line needs no "
                            + "explanation, or ask the owner. Do not only reword the comment."),
            new Rule("switched-off", MAIN,
                    Pattern.compile("(?<hit>@SuppressWarnings\\b)"),
                    "Checks must not be switched off. FIX: delete this annotation and repair the warning it hides."),
            new Rule("role-name", MAIN,
                    Pattern.compile("(?<hit>\\bhas(?:Any)?Role\\(|isUserInRole\\(|'ROLE_)"),
                    "Access is decided by permission, not by role name. "
                            + "FIX: replace only this expression with hasAuthority('object:action')."),
            new Rule("public-wildcard", MAIN,
                    Pattern.compile("(?<hit>\"/api/v1/[^\"]*\\*[^\"]*\")"),
                    "A wildcard makes later endpoints public by accident. "
                            + "FIX: list the exact paths here. Do not change the other matchers."),
            new Rule("service-impl", MAIN,
                    Pattern.compile("(?<hit>\\bclass \\w+ServiceImpl\\b)"),
                    "A service has no separate interface. "
                            + "FIX: name this class XxxService and delete the interface it implements."),
            new Rule("raw-redis", MAIN.and(path -> !path.contains("/common/redis/")),
                    Pattern.compile("(?<hit>\\b(?:String)?RedisTemplate\\s+\\w+\\s*[;,)=])"),
                    "The template can block requests for seconds while Redis is down. "
                            + "FIX: inject RedisAccess here and call get() for each use."),
            new Rule("system-clock", MAIN,
                    Pattern.compile("(?<hit>\\b(?:Instant|LocalDate|LocalDateTime|OffsetDateTime|ZonedDateTime)"
                            + "\\.now\\(\\)|System\\.currentTimeMillis\\(\\)|new Date\\(\\))"),
                    "Tests cannot control the system clock. "
                            + "FIX: inject java.time.Clock and use clock.instant() on this line."),
            new Rule("secret-in-tostring", MAIN,
                    Pattern.compile("(?<hit>\\brecord \\w+\\((?=[^{]*\\bString (?:\\w*[pP]assword|\\w*Token|\\w*[sS]ecret"
                            + "|privateKey)\\b|[^{]*@OtpCode)(?![\\s\\S]*String toString\\(\\)))"),
                    "This record holds a secret and its generated toString() would print it. "
                            + "FIX: override toString() in this record to return \"<RecordName>[]\"."),
            new Rule("sql-timestamp", MIGRATION,
                    Pattern.compile("(?<hit>(?i:\\btimestamp\\b(?! with time zone)))"),
                    "Time without a zone is ambiguous. FIX: use timestamptz for this column."),
            new Rule("sql-money", MIGRATION,
                    Pattern.compile("(?<hit>(?i:\\b(?:money|real|float\\d*|double precision)\\b))"),
                    "Amounts in this type get rounded. FIX: use bigint, in dong, for this column."),
            new Rule("ddl-auto", path -> path.endsWith(".yaml"),
                    Pattern.compile("(?<hit>ddl-auto: (?!validate\\b)\\S+)"),
                    "Only Flyway changes tables. FIX: set ddl-auto to validate and add a migration."));

    private SourceRules() {
    }

    static List<String> check(String path, String text) {
        var source = text.replace("\r\n", "\n");
        var violations = new ArrayList<String>();
        for (var rule : ALL) {
            if (!rule.files().test(path)) {
                continue;
            }
            var matcher = rule.mistake().matcher(source);
            while (matcher.find()) {
                if (matcher.group("hit") != null) {
                    var line = source.substring(0, matcher.start("hit")).lines().count()
                            + (source.startsWith("\n", matcher.start("hit") - 1) ? 1 : 0);
                    violations.add("%s:%d [%s] %s".formatted(path, Math.max(1, line), rule.id(), rule.message()));
                }
            }
        }
        return violations;
    }
}
