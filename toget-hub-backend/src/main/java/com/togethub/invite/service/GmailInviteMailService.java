package com.togethub.invite.service;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.model.Message;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.UserCredentials;
import com.togethub.common.config.GmailConfig;
import com.togethub.common.exception.CustomException;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Properties;

@Service
@RequiredArgsConstructor
@Slf4j
public class GmailInviteMailService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final GmailConfig gmailConfig;

    public void sendInvitation(String recipientEmail, String workspaceName, String inviteUrl, String inviteCode, LocalDateTime expiresAt) {
        if (!gmailConfig.isConfigured()) {
            throw new CustomException(HttpStatus.SERVICE_UNAVAILABLE, "Gmail API 환경변수가 설정되지 않았습니다.");
        }

        try {
            Gmail gmail = createGmailClient();
            MimeMessage email = createEmail(recipientEmail, workspaceName, inviteUrl, inviteCode, expiresAt);

            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            email.writeTo(buffer);

            String encodedEmail = Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(buffer.toByteArray());

            Message message = new Message().setRaw(encodedEmail);
            gmail.users().messages().send("me", message).execute();
        } catch (GeneralSecurityException | IOException | MessagingException e) {
            log.error("Gmail API 초대 메일 발송에 실패했습니다.", e);
            throw new CustomException(HttpStatus.BAD_GATEWAY, "초대 메일 발송에 실패했습니다.");
        }
    }

    private Gmail createGmailClient() throws GeneralSecurityException, IOException {
        UserCredentials credentials = UserCredentials.newBuilder()
                .setClientId(gmailConfig.getClientId())
                .setClientSecret(gmailConfig.getClientSecret())
                .setRefreshToken(gmailConfig.getRefreshToken())
                .build();

        return new Gmail.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                GsonFactory.getDefaultInstance(),
                new HttpCredentialsAdapter(credentials)
        )
                .setApplicationName(gmailConfig.getApplicationName())
                .build();
    }

    private MimeMessage createEmail(
            String recipientEmail,
            String workspaceName,
            String inviteUrl,
            String inviteCode,
            LocalDateTime expiresAt
    ) throws MessagingException {
        Session session = Session.getInstance(new Properties());
        MimeMessage email = new MimeMessage(session);

        email.setFrom(new InternetAddress(gmailConfig.getSender()));
        email.addRecipient(jakarta.mail.Message.RecipientType.TO, new InternetAddress(recipientEmail));
        email.setSubject("[toget'hub] " + workspaceName + " 워크스페이스 초대", StandardCharsets.UTF_8.name());
        email.setText(
                """
                toget'hub 워크스페이스에 초대되었습니다.

                워크스페이스: %s
                초대 링크: %s
                초대 코드: %s
                만료 일시: %s

                본인이 요청한 초대가 아니라면 이 메일을 무시해 주세요.
                """.formatted(workspaceName, inviteUrl, inviteCode, expiresAt.format(DATE_TIME_FORMATTER)),
                StandardCharsets.UTF_8.name()
        );

        return email;
    }
}
