package whm.util;

import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.util.Properties;

/** Gửi mail qua SMTP (mặc định Gmail). Tài khoản / app password khai báo trong app.properties. */
public final class XMail {
    private XMail() {
    }

    /** @return true khi app.properties đã có mail.username và mail.password */
    public static boolean isConfigured() {
        return XConfig.get("mail.username") != null && XConfig.get("mail.password") != null;
    }

    public static void send(String to, String subject, String body) {
        if (!isConfigured())
            throw new IllegalStateException("Chưa cấu hình mail.username / mail.password trong app.properties");
        String from = XConfig.get("mail.username");
        String password = XConfig.get("mail.password");

        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", XConfig.get("mail.host", "smtp.gmail.com"));
        props.put("mail.smtp.port", XConfig.get("mail.port", "587"));
        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(from, password);
            }
        });
        try {
            Message msg = new MimeMessage(session);
            msg.setFrom(new InternetAddress(from));
            msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
            msg.setSubject(subject);
            msg.setContent(body, "text/html;charset=UTF-8");
            Transport.send(msg);
        } catch (MessagingException e) {
            throw new IllegalStateException("Gửi mail thất bại", e);
        }
    }
}
