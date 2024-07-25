package com.streamsets.pipeline.stage.origin.omniture;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.Base64;
import java.util.Date;
import java.util.TimeZone;

public class OmnitureAuthUtil {
   private static final String SHA1 = "SHA-1";
   private static final String AUTH_DATE_FORMAT = "yyyy-MM-dd'T'HH:mm:ss'Z'";
   private static Base64.Encoder b64 = Base64.getEncoder();

   private OmnitureAuthUtil() {
   }

   public static String getHeader(String clientId, String clientSecret) throws UnsupportedEncodingException {
      byte[] nonceB = generateNonce();
      String nonce = base64Encode(nonceB);
      String created = generateTimestamp();
      String password64 = getBase64Digest(nonceB, created.getBytes("UTF-8"), clientSecret.getBytes("UTF-8"));
      return "UsernameToken Username=\"" + clientId + "\", PasswordDigest=\"" + password64.trim() + "\", Nonce=\"" + nonce.trim() + "\", Created=\"" + created + "\"";
   }

   private static byte[] generateNonce() {
      String nonce = Long.toString((new Date()).getTime());
      return nonce.getBytes(StandardCharsets.UTF_8);
   }

   private static String generateTimestamp() {
      SimpleDateFormat dateFormatter = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'");
      dateFormatter.setTimeZone(TimeZone.getTimeZone("UTC"));
      return dateFormatter.format(new Date());
   }

   private static synchronized String getBase64Digest(byte[] nonce, byte[] created, byte[] password) {
      try {
         MessageDigest messageDigester = MessageDigest.getInstance("SHA-1");
         messageDigester.reset();
         messageDigester.update(nonce);
         messageDigester.update(created);
         messageDigester.update(password);
         return base64Encode(messageDigester.digest());
      } catch (NoSuchAlgorithmException var4) {
         throw new RuntimeException(var4);
      }
   }

   private static String base64Encode(byte[] bytes) {
      return b64.encodeToString(bytes);
   }
}
