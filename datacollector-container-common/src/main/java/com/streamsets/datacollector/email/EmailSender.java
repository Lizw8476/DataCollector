package com.streamsets.datacollector.email;

import com.streamsets.datacollector.util.Configuration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import javax.activation.DataHandler;
import javax.inject.Inject;
import javax.mail.Address;
import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.Message.RecipientType;
import javax.mail.internet.AddressException;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;
import javax.mail.util.ByteArrayDataSource;

public class EmailSender {
   private static final String MAIL_CONFIGS_PREFIX = "mail.";
   private static final String MAIL_TRANSPORT_PROTOCOL = "mail.transport.protocol";
   private static final String MAIL_TRANSPORT_PROTOCOL_DEFAULT = "smtp";
   private static final String EMAIL_SMTP_USER = "xmail.username";
   private static final String EMAIL_SMTP_PASS = "xmail.password";
   private static final String EMAIL_SMTP_FROM = "xmail.from.address";
   private final Properties javaMailProps;
   private final String protocol;
   private final String host;
   private final String user;
   private final String password;
   private final String from;
   private final boolean auth;
   private Session session;

   @Inject
   public EmailSender(Configuration conf) {
      this.javaMailProps = this.createJavaMailSessionProperties(conf.getSubSetConfiguration("mail."));
      this.protocol = this.javaMailProps.getProperty("mail.transport.protocol", "smtp");
      this.host = this.javaMailProps.getProperty("mail." + this.protocol + ".host");
      this.auth = Boolean.parseBoolean(this.javaMailProps.getProperty("mail." + this.protocol + ".auth"));
      this.user = conf.get("xmail.username", "");
      this.password = conf.get("xmail.password", "").trim();
      this.from = conf.get("xmail.from.address", "sdc@localhost");
   }

   private Properties getDefaultsJavaMailSessionProperties() {
      Properties properties = new Properties();
      properties.setProperty("mail.smtp.host", "localhost");
      properties.setProperty("mail.smtp.port", "25");
      properties.setProperty("mail.smtp.auth", "false");
      properties.setProperty("mail.smtp.starttls.enable", "false");
      properties.setProperty("mail.smtps.host", "localhost");
      properties.setProperty("mail.smtps.port", "465");
      properties.setProperty("mail.smtps.auth", "false");
      return properties;
   }

   private Properties createJavaMailSessionProperties(Configuration conf) {
      Properties properties = new Properties(this.getDefaultsJavaMailSessionProperties());
      Iterator var3 = conf.getValues().entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry entry = (Map.Entry)var3.next();
         properties.setProperty((String)entry.getKey(), ((String)entry.getValue()).trim());
      }

      return properties;
   }

   private InternetAddress toAddress(String email) throws AddressException {
      return new InternetAddress(email.trim());
   }

   private List toAddress(List emails) throws AddressException {
      List list = new ArrayList(emails.size());
      Iterator var3 = emails.iterator();

      while(var3.hasNext()) {
         String email = (String)var3.next();
         list.add(this.toAddress(email));
      }

      return list;
   }

   private Session createSession() {
      Session session;
      if (!this.auth) {
         session = Session.getInstance(this.javaMailProps);
      } else {
         session = Session.getInstance(this.javaMailProps, new Authenticator() {
            protected PasswordAuthentication getPasswordAuthentication() {
               return new PasswordAuthentication(EmailSender.this.user, EmailSender.this.password);
            }
         });
      }

      return session;
   }

   public void send(List addresses, String subject, String body) throws EmailException {
      this.send(addresses, subject, body, null);
   }

   public void send(List addresses, String subject, String body, List attachments) throws EmailException {
      try {
         this.session = this.session == null ? this.createSession() : this.session;
         Message message = new MimeMessage(this.session);
         InternetAddress fromAddr = this.toAddress(this.from);
         message.setFrom(fromAddr);
         List toAddrs = this.toAddress(addresses);
         message.addRecipients(RecipientType.TO, (Address[])toAddrs.toArray(new InternetAddress[toAddrs.size()]));
         message.setSubject(subject);
         if (attachments != null && !attachments.isEmpty()) {
            MimeMultipart multipart = new MimeMultipart();
            MimeBodyPart htmlBodyPart = new MimeBodyPart();
            htmlBodyPart.setContent(body, "text/html; charset=UTF-8");
            multipart.addBodyPart(htmlBodyPart);
            Iterator var10 = attachments.iterator();

            while(var10.hasNext()) {
               Attachment attachment = (Attachment)var10.next();
               MimeBodyPart attachmentBodyPart = new MimeBodyPart();
               ByteArrayDataSource dataSource = new ByteArrayDataSource(attachment.getInputStream(), attachment.getContentType());
               attachmentBodyPart.setDataHandler(new DataHandler(dataSource));
               attachmentBodyPart.setFileName(attachment.getFilename());
               multipart.addBodyPart(attachmentBodyPart);
            }

            message.setContent(multipart);
         } else {
            message.setContent(body, "text/html; charset=UTF-8");
         }

         Transport transport = this.session.getTransport(this.protocol);
         if (this.auth) {
            transport.connect(this.host, this.user, this.password);
         } else {
            transport.connect(this.host, null, null);
         }

         transport.sendMessage(message, message.getAllRecipients());
         transport.close();
      } catch (Exception var14) {
         this.session = null;
         throw new EmailException(var14);
      }
   }
}
