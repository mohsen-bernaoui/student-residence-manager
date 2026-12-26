package io.github.mohsenbernaoui.residence.auth;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Component;

/**
 * A distorted-text challenge for sign-up, so no third-party service sees visitors. It slows casual
 * scripts; it is not proof against character recognition. Answers live in memory and work once.
 */
@Component
public class Captcha {

    public record Challenge(String id, String image) {
    }

    private record Answer(String text, Instant expires) {
    }

    private static final String LETTERS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final Duration LIFETIME = Duration.ofMinutes(5);
    private static final int MOST_PENDING = 5_000;

    private final Map<String, Answer> pending = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final Clock clock = Clock.systemUTC();

    public Challenge issue() {
        pending.values().removeIf(answer -> answer.expires().isBefore(clock.instant()));
        if (pending.size() >= MOST_PENDING) {
            pending.clear();
        }
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < 5; i++) {
            text.append(LETTERS.charAt(random.nextInt(LETTERS.length())));
        }
        String id = UUID.randomUUID().toString();
        pending.put(id, new Answer(text.toString(), clock.instant().plus(LIFETIME)));
        return new Challenge(id, draw(text.toString()));
    }

    /** True once at most for each challenge, whatever the case typed. */
    public boolean solve(String id, String typed) {
        Answer answer = pending.remove(id);
        return answer != null && answer.expires().isAfter(clock.instant())
                && answer.text().equalsIgnoreCase(typed.strip());
    }

    /** For tests only. */
    String peek(String id) {
        return pending.get(id).text();
    }

    private String draw(String text) {
        BufferedImage image = new BufferedImage(200, 64, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 200, 64);
        g.setStroke(new BasicStroke(1.5f));
        for (int i = 0; i < 7; i++) {
            g.setColor(new Color(100 + random.nextInt(100), 100 + random.nextInt(100), 100 + random.nextInt(100)));
            g.drawLine(random.nextInt(200), random.nextInt(64), random.nextInt(200), random.nextInt(64));
        }
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 34));
        for (int i = 0; i < text.length(); i++) {
            Graphics2D letter = (Graphics2D) g.create();
            letter.translate(16 + i * 36, 44);
            letter.rotate((random.nextDouble() - 0.5) * 0.7);
            letter.setColor(new Color(random.nextInt(90), random.nextInt(90), random.nextInt(90)));
            letter.drawString(String.valueOf(text.charAt(i)), 0, random.nextInt(9) - 4);
            letter.dispose();
        }
        g.dispose();
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", bytes);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(bytes.toByteArray());
        } catch (IOException impossible) {
            throw new UncheckedIOException(impossible);
        }
    }
}
