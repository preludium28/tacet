package io.github.preludium28.tacet.logback;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.joran.JoranConfigurator;
import ch.qos.logback.classic.util.LogbackMDCAdapter;
import ch.qos.logback.core.status.Status;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Loads a real Logback configuration and reads the log file it produces. */
class PeselMaskingEncoderTest {

    private static final String PATTERN_ENCODER = """
            <encoder>
              <charset>UTF-8</charset>
              <pattern>%msg user=%X{user}%n%ex</pattern>
            </encoder>
            """;
    private static final String JSON_ENCODER =
            "<encoder class=\"ch.qos.logback.classic.encoder.JsonEncoder\"/>";

    @TempDir
    private Path directory;
    private final LoggerContext context = new LoggerContext();

    @Test
    void masksMessage() throws Exception {
        Logger logger = configure(PATTERN_ENCODER);
        logger.info("Zażółć gęślą jaźń: {}", "44051401359");
        assertEquals("Zażółć gęślą jaźń: [PESEL] user=" + System.lineSeparator(), logFile());
    }

    @Test
    void masksExceptionAndItsCause() throws Exception {
        Logger logger = configure(PATTERN_ENCODER);
        logger.error("Failed", new IllegalStateException("outer 44051401359",
                new IllegalArgumentException("inner 44051401359")));
        String log = logFile();
        assertTrue(log.contains("IllegalStateException: outer [PESEL]"), log);
        assertTrue(log.contains("IllegalArgumentException: inner [PESEL]"), log);
        assertFalse(log.contains("44051401359"), log);
    }

    @Test
    void masksMdc() throws Exception {
        Logger logger = configure(PATTERN_ENCODER);
        context.getMDCAdapter().put("user", "44051401359");
        logger.info("Hello");
        assertEquals("Hello user=[PESEL]" + System.lineSeparator(), logFile());
    }

    @Test
    void masksJson() throws Exception {
        Logger logger = configure(JSON_ENCODER);
        logger.info("Customer {}", "44051401359");
        String log = logFile();
        assertTrue(log.contains("[PESEL]"), log);
        assertFalse(log.contains("44051401359"), log);
    }

    @Test
    void reportsMissingNestedEncoder() throws Exception {
        configureXml("");
        assertTrue(context.getStatusManager().getCopyOfStatusList().stream()
                .anyMatch(status -> status.getMessage().contains("needs a nested <encoder>")));
        context.getLogger("test").info("Customer 44051401359");
        assertEquals("", logFile());
    }

    private Logger configure(String nestedEncoder) throws Exception {
        configureXml(nestedEncoder);
        // Spring Boot refuses to start when Logback reports a configuration error.
        assertTrue(context.getStatusManager().getCopyOfStatusList().stream()
                .noneMatch(status -> status.getLevel() >= Status.WARN),
                () -> context.getStatusManager().getCopyOfStatusList().toString());
        return context.getLogger("test");
    }

    private void configureXml(String nestedEncoder) throws Exception {
        context.setMDCAdapter(new LogbackMDCAdapter());
        String xml = """
                <configuration>
                  <appender name="FILE" class="ch.qos.logback.core.FileAppender">
                    <file>%s</file>
                    <encoder class="io.github.preludium28.tacet.logback.PeselMaskingEncoder">
                      %s
                    </encoder>
                  </appender>
                  <root level="INFO"><appender-ref ref="FILE"/></root>
                </configuration>
                """.formatted(directory.resolve("app.log"), nestedEncoder);
        JoranConfigurator configurator = new JoranConfigurator();
        configurator.setContext(context);
        configurator.doConfigure(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
    }

    private String logFile() throws Exception {
        context.stop();
        return Files.readString(directory.resolve("app.log"));
    }
}
