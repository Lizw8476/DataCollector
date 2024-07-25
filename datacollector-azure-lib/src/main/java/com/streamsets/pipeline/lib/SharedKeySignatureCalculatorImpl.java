package com.streamsets.pipeline.lib;

import com.google.common.base.Preconditions;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.apache.commons.lang3.StringUtils;

public class SharedKeySignatureCalculatorImpl implements SharedKeySignatureCalculator {
   private static final String EMPTY_FIELD = "";
   private static final String HMAC_SHA256 = "HmacSHA256";
   private final String verb;
   private final String contentEncoding;
   private final String contentLanguage;
   private final String contentLength;
   private final String contentMD5;
   private final String contentType;
   private final String date;
   private final String ifModifiedSince;
   private final String ifMatch;
   private final String ifNoneMatch;
   private final String ifUnmodifiedSince;
   private final String range;
   private final String canonicalizedHeaders;
   private final String canonicalizedResource;

   public SharedKeySignatureCalculatorImpl(String verb, String contentEncoding, String contentLanguage, String contentLength, String contentMD5, String contentType, String date, String ifModifiedSince, String ifMatch, String ifNoneMatch, String ifUnmodifiedSince, String range, String canonicalizedHeaders, String canonicalizedResource) {
      this.verb = verb;
      this.contentEncoding = contentEncoding;
      this.contentLanguage = contentLanguage;
      this.contentLength = contentLength;
      this.contentMD5 = contentMD5;
      this.contentType = contentType;
      this.date = date;
      this.ifModifiedSince = ifModifiedSince;
      this.ifMatch = ifMatch;
      this.ifNoneMatch = ifNoneMatch;
      this.ifUnmodifiedSince = ifUnmodifiedSince;
      this.range = range;
      this.canonicalizedHeaders = canonicalizedHeaders;
      this.canonicalizedResource = canonicalizedResource;
   }

   public String getSignature(String key) throws InvalidKeyException, NoSuchAlgorithmException {
      String stringToSign = this.getStringToSign();
      byte[] hmacSha256 = this.performHmacSha256(stringToSign, key);
      return Base64.getEncoder().encodeToString(hmacSha256);
   }

   private String getStringToSign() {
      return String.format("%s\n%s\n%s\n%s\n%s\n%s\n%s\n%s\n%s\n%s\n%s\n%s\n%s%s", this.verb, this.contentEncoding, this.contentLanguage, this.contentLength, this.contentMD5, this.contentType, this.date, this.ifModifiedSince, this.ifMatch, this.ifNoneMatch, this.ifUnmodifiedSince, this.range, this.canonicalizedHeaders, this.canonicalizedResource);
   }

   private byte[] performHmacSha256(String stringToSign, String key) throws NoSuchAlgorithmException, InvalidKeyException {
      Charset charset = StandardCharsets.UTF_8;
      Mac hmacSha256 = Mac.getInstance("HmacSHA256");
      SecretKeySpec secretKeySpec = new SecretKeySpec(Base64.getDecoder().decode(key), "HmacSHA256");
      hmacSha256.init(secretKeySpec);
      return hmacSha256.doFinal(charset.encode(stringToSign).array());
   }

   public static class Builder {
      private String verb = "";
      private String contentEncoding = "";
      private String contentLanguage = "";
      private String contentLength = "";
      private String contentMD5 = "";
      private String contentType = "";
      private String date = "";
      private String ifModifiedSince = "";
      private String ifMatch = "";
      private String ifNoneMatch = "";
      private String ifUnmodifiedSince = "";
      private String range = "";
      private String canonicalizedHeaders = "";
      private String canonicalizedResource = "";

      public void setVerb(String verb) {
         this.verb = verb;
      }

      public void setContentEncoding(String contentEncoding) {
         this.contentEncoding = contentEncoding;
      }

      public void setContentLanguage(String contentLanguage) {
         this.contentLanguage = contentLanguage;
      }

      public void setContentLength(String contentLength) {
         this.contentLength = contentLength;
      }

      public void setContentMD5(String contentMD5) {
         this.contentMD5 = contentMD5;
      }

      public void setContentType(String contentType) {
         this.contentType = contentType;
      }

      public void setDate(String date) {
         this.date = date;
      }

      public void setIfModifiedSince(String ifModifiedSince) {
         this.ifModifiedSince = ifModifiedSince;
      }

      public void setIfMatch(String ifMatch) {
         this.ifMatch = ifMatch;
      }

      public void setIfNoneMatch(String ifNoneMatch) {
         this.ifNoneMatch = ifNoneMatch;
      }

      public void setIfUnmodifiedSince(String ifUnmodifiedSince) {
         this.ifUnmodifiedSince = ifUnmodifiedSince;
      }

      public void setRange(String range) {
         this.range = range;
      }

      public void setCanonicalizedHeaders(String canonicalizedHeaders) {
         this.canonicalizedHeaders = canonicalizedHeaders;
      }

      public void setCanonicalizedResource(String canonicalizedResource) {
         this.canonicalizedResource = canonicalizedResource;
      }

      public SharedKeySignatureCalculatorImpl build() {
         Preconditions.checkState(StringUtils.isNotEmpty(this.verb));
         return new SharedKeySignatureCalculatorImpl(this.verb, this.contentEncoding, this.contentLanguage, this.contentLength, this.contentMD5, this.contentType, this.date, this.ifModifiedSince, this.ifMatch, this.ifNoneMatch, this.ifUnmodifiedSince, this.range, this.canonicalizedHeaders, this.canonicalizedResource);
      }
   }
}
