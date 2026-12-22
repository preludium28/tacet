# tacet

[![Maven Central](https://img.shields.io/maven-central/v/io.github.preludium28/tacet)](https://central.sonatype.com/artifact/io.github.preludium28/tacet)
[![Java 17+](https://img.shields.io/badge/Java-17%2B-blue)](#installation)
[![License: MIT](https://img.shields.io/badge/license-MIT-green)](LICENSE)

Tacet masks PESEL numbers (Polish national IDs) in Logback logs and any other text. A tiny Java 17 library that adds no dependencies to your project.

```
before:  Payment failed for customer 44051401359
after:   Payment failed for customer [PESEL]
```

In sheet music, *tacet* tells an instrument to stay silent.

## Installation

Requires Java 17 or newer.

Maven:

```xml
<dependency>
    <groupId>io.github.preludium28</groupId>
    <artifactId>tacet</artifactId>
    <version>0.1.0</version>
</dependency>
```

Gradle:

```groovy
implementation 'io.github.preludium28:tacet:0.1.0'
```

## Mask all logs (Logback, Spring Boot)

Wrap your encoder in `PeselMaskingEncoder`. No code changes needed. Example `logback-spring.xml`:

```xml
<configuration>
  <appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">
    <encoder class="io.github.preludium28.tacet.logback.PeselMaskingEncoder">
      <encoder>
        <pattern>%d %-5level %logger{36} - %msg%n</pattern>
      </encoder>
    </encoder>
  </appender>

  <root level="INFO">
    <appender-ref ref="CONSOLE"/>
  </root>
</configuration>
```

This masks the whole log entry: messages, exceptions with their causes, and MDC values, including logs from third-party libraries.

- **Wrap the encoder of every appender.** An appender you leave out is not masked.
- **JSON logs work too.** Set the `class` of the inner `<encoder>` to your JSON encoder.
- **Appenders without an encoder are not covered**, for example those that send log events straight to an external service.
- Tested with Logback 1.5. Needs an ASCII-compatible charset such as UTF-8 (not UTF-16).

## Mask any text

```java
import io.github.preludium28.tacet.PeselMasker;

PeselMasker.mask("Payment failed for customer 44051401359");
// Payment failed for customer [PESEL]
```

## What counts as a PESEL

Exactly 11 digits with:

- a valid checksum,
- a real birth date between 1900 and 2099.

This leaves bank account numbers and most ordinary IDs untouched.

## Limitations

- **It sometimes masks an ordinary number.** About 0.7% of random 11-digit numbers look like a valid PESEL.
- **It misses a PESEL with a typo**, because the checksum no longer matches.
- **It misses a PESEL split by spaces or hyphens.**
- **It does not detect any other data**, such as names, addresses or tax IDs.

Tacet is a safety net, not a guarantee of GDPR compliance. The best option is not to log personal data at all.

## Check it yourself

Tacet does not open network connections or files. List the packages it uses:

```
mvn package
jdeps -verbose:package target/classes
```

You should see only basic JDK packages and Logback. Packages marked `not found` belong to Logback.

## Verify the download

Every file on Maven Central is signed, and the SHA-256 checksums are listed in the [release notes](https://github.com/preludium28/tacet/releases).

```
curl -O https://repo1.maven.org/maven2/io/github/preludium28/tacet/0.1.0/tacet-0.1.0.jar
curl -O https://repo1.maven.org/maven2/io/github/preludium28/tacet/0.1.0/tacet-0.1.0.jar.asc

# Checksum: compare with the release notes (on Linux use sha256sum)
shasum -a 256 tacet-0.1.0.jar

# Signature
gpg --keyserver hkps://keyserver.ubuntu.com --recv-keys CEF066D036A6174B2A93A2F86429C4607DA8A336
gpg --verify tacet-0.1.0.jar.asc tacet-0.1.0.jar
```

GPG should report a good signature from key `CEF0 66D0 36A6 174B 2A93  A2F8 6429 C460 7DA8 A336`. A warning that the key is not certified is expected: it only means you have not marked the key as trusted yourself.

## Tests

```
mvn test
```

## License

[MIT](LICENSE)
