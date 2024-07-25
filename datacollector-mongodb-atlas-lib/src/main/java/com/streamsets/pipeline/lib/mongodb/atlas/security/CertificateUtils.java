package com.streamsets.pipeline.lib.mongodb.atlas.security;

import com.google.common.io.ByteStreams;
import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class CertificateUtils {
   private static final String CERTIFICATE_TYPE = "X.509";
   private static final String P7B_HEADER = "-----BEGIN PKCS7-----";
   private static final String P7B_FOOTER = "-----END PKCS7-----";
   private static final String PEM_HEADER = "-----BEGIN CERTIFICATE-----";
   private static final String PEM_FOOTER = "-----END CERTIFICATE-----";
   private static final Pattern PEM_PATTERN = Pattern.compile("-----BEGIN CERTIFICATE-----(.*?)-----END CERTIFICATE-----", 32);
   private static final Pattern P7B_PATTERN = Pattern.compile("-----BEGIN PKCS7-----(.*?)-----END PKCS7-----", 32);
   private static final String EMPTY = "";

   private CertificateUtils() {
   }

   public static @Nullable List loadCertificate(@NotNull InputStream certificateStream) throws CertificateException, IOException {
      List certificates = new ArrayList((Collection)Objects.requireNonNull(parseCertificate(certificateStream)));
      return Collections.unmodifiableList(certificates);
   }

   private static @Nullable List parseCertificate(@NotNull InputStream certificateStream) throws CertificateException, IOException {
      List certificates = null;
      byte[] certificateData = ByteStreams.toByteArray(certificateStream);
      if (isAsciiOnly(certificateData)) {
         String certificateContent = new String(certificateData, StandardCharsets.UTF_8);
         if (isPemFormatted(certificateContent)) {
            certificates = parseCertificate(PEM_PATTERN.matcher(certificateContent));
         } else if (isP7bFormatted(certificateContent)) {
            certificates = parseCertificate(P7B_PATTERN.matcher(certificateContent));
         }
      } else {
         ByteArrayInputStream byteStream = new ByteArrayInputStream(certificateData);
         certificates = parseDerCertificate(byteStream);
      }

      return certificates;
   }

   private static boolean isPemFormatted(@NotNull String certificateContent) {
      return PEM_PATTERN.matcher(certificateContent).find();
   }

   private static boolean isP7bFormatted(@NotNull String certificateContent) {
      return P7B_PATTERN.matcher(certificateContent).find();
   }

   private static boolean isAsciiOnly(byte[] s) {
      boolean result = true;
      if (s != null) {
         byte[] var2 = s;
         int var3 = s.length;

         for(int var4 = 0; var4 < var3; ++var4) {
            int c = var2[var4];
            if (c != 10 && c != 13 && (c < 31 || c > 127)) {
               result = false;
               break;
            }
         }
      }

      return result;
   }

   private static @NotNull List parseCertificate(@NotNull Matcher certificateMatcher) throws CertificateException {
      List certificates = new ArrayList();

      while(certificateMatcher.find()) {
         String certificate = certificateMatcher.group(1);
         String sanitizedCertificate = certificate.replaceAll("[\\n|\\r]+", "").trim();
         byte[] decodedCertificate = Base64.getDecoder().decode(sanitizedCertificate);
         ByteArrayInputStream byteStream = new ByteArrayInputStream(decodedCertificate);
         List parsedCertificates = parseDerCertificate(byteStream);
         certificates.addAll(parsedCertificates);

         try {
            byteStream.close();
         } catch (Exception var8) {
         }
      }

      return Collections.unmodifiableList(certificates);
   }

   public static @Nullable List parseDerCertificate(InputStream certificateStream) throws CertificateException {
      BufferedInputStream bufferedCertificateStream = new BufferedInputStream(certificateStream);
      CertificateFactory certificateFactory = CertificateFactory.getInstance("X.509");
      return (List)certificateFactory.generateCertificates(bufferedCertificateStream).stream().collect(Collectors.collectingAndThen(Collectors.toList(), Collections::unmodifiableList));
   }

   public static @NotNull String generateAlias() {
      return UUID.randomUUID().toString();
   }
}
