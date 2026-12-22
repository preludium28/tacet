package io.github.preludium28.tacet.logback;

import ch.qos.logback.classic.encoder.PatternLayoutEncoder;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.encoder.Encoder;
import ch.qos.logback.core.encoder.EncoderBase;
import ch.qos.logback.core.joran.spi.DefaultClass;
import io.github.preludium28.tacet.PeselMasker;
import java.nio.charset.StandardCharsets;

/**
 * Logback encoder that masks PESEL numbers in the output of another encoder.
 * It sees the finished log entry, so it covers messages, exceptions and MDC values alike.
 */
public class PeselMaskingEncoder extends EncoderBase<ILoggingEvent> {

    private Encoder<ILoggingEvent> encoder;

    /** Called by Logback for the nested {@code <encoder>} element. */
    @DefaultClass(PatternLayoutEncoder.class)
    public void setEncoder(Encoder<ILoggingEvent> encoder) {
        this.encoder = encoder;
    }

    @Override
    public void start() {
        if (encoder == null) {
            addError("PeselMaskingEncoder needs a nested <encoder>");
            return;
        }
        super.start();
    }

    @Override
    public void stop() {
        super.stop();
        if (encoder != null) {
            encoder.stop();
        }
    }

    @Override
    public byte[] headerBytes() {
        return encoder == null ? null : encoder.headerBytes();
    }

    @Override
    public byte[] encode(ILoggingEvent event) {
        byte[] entry = encoder == null ? null : encoder.encode(event);
        if (entry == null) {
            return null;
        }
        // ISO-8859-1 maps every byte to one character and back, so UTF-8 text survives unchanged.
        String text = new String(entry, StandardCharsets.ISO_8859_1);
        return PeselMasker.mask(text).getBytes(StandardCharsets.ISO_8859_1);
    }

    @Override
    public byte[] footerBytes() {
        return encoder == null ? null : encoder.footerBytes();
    }
}
