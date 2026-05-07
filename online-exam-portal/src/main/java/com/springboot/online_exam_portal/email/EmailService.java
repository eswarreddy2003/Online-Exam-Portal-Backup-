package com.springboot.online_exam_portal.email;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
import java.util.List;

/**
 * Centralised email sender. All sends are async (fire-and-forget) so the
 * user's HTTP request isn't blocked by SMTP latency. Failures are logged
 * but never thrown to the caller.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final String fromName;
    private final boolean enabled;

    public EmailService(JavaMailSender mailSender,
                        @Value("${app.mail.from:noreply@examportal.local}") String fromAddress,
                        @Value("${app.mail.from-name:ExamPortal}") String fromName,
                        @Value("${app.mail.enabled:true}") boolean enabled) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.fromName = fromName;
        this.enabled = enabled;
    }

    @Async
    public void sendHtml(String to, String subject, String htmlBody) {
        sendHtml(List.of(to), subject, htmlBody);
    }

    @Async
    public void sendHtml(List<String> recipients, String subject, String htmlBody) {
        if (!enabled) {
            log.info("[mail disabled] would send '{}' to {}", subject, recipients);
            return;
        }
        if (recipients == null || recipients.isEmpty()) return;
        try {
            MimeMessage msg = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(msg, true, "UTF-8");
            helper.setFrom(fromAddress, fromName);
            helper.setTo(recipients.toArray(new String[0]));
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(msg);
            log.info("Sent email '{}' to {}", subject, recipients);
        } catch (MessagingException | UnsupportedEncodingException e) {
            log.error("Failed to send email '{}' to {}: {}", subject, recipients, e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected mail error: {}", e.getMessage());
        }
    }
}
