package com.streamsets.datacollector.security;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.ByteArrayInputStream;
import java.security.KeyFactory;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.interfaces.RSAPrivateKey;
import java.security.spec.EncodedKeySpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public class KeyStoreBuilder {
   private static final String BEGIN_CERT = "-----BEGIN CERTIFICATE-----";
   private static final String END_CERT = "-----END CERTIFICATE-----";
   private static final String BEGIN_PRIVATE_KEY = "-----BEGIN PRIVATE KEY-----";
   private static final String END_PRIVATE_KEY = "-----END PRIVATE KEY-----";
   private final Map certificatePems = new HashMap();
   private final Map privateKeys = new HashMap();

   public KeyStoreBuilder addCertificatePem(String pem) {
      return this.addCertificatePem(UUID.randomUUID().toString(), pem);
   }

   public KeyStoreBuilder addCertificatePem(String alias, String pem) {
      Utils.checkNotNull(alias, "alias");
      Utils.checkNotNull(pem, "pem");
      pem = pem.trim();
      this.checkPemFormat(pem, "-----BEGIN CERTIFICATE-----", "-----END CERTIFICATE-----");
      this.certificatePems.put(alias, pem);
      return this;
   }

   public KeyStoreBuilder addPrivateKey(String privateKey, String password, List certificateChain) {
      return this.addPrivateKey(UUID.randomUUID().toString(), privateKey, password, certificateChain);
   }

   public KeyStoreBuilder addPrivateKey(String alias, String privateKey, String password, List<String> certificateChain) {
      Utils.checkNotNull(alias, "alias");
      Utils.checkNotNull(privateKey, "privateKey");
      Utils.checkNotNull(password, "password");
      Utils.checkNotNull(certificateChain, "certificateChain");
      privateKey = privateKey.trim();
      this.checkPemFormat(privateKey, "-----BEGIN PRIVATE KEY-----", "-----END PRIVATE KEY-----");
      certificateChain = certificateChain.stream().map(String::trim).collect(Collectors.toList());
      certificateChain.forEach((cert) -> {
         this.checkPemFormat(cert, "-----BEGIN CERTIFICATE-----", "-----END CERTIFICATE-----");
      });
      this.privateKeys.put(alias, new PrivateKeyInfo(privateKey, password, certificateChain));
      return this;
   }

   private void checkPemFormat(String pem, String begin, String end) {
      Utils.checkArgument(pem.startsWith(begin) && pem.endsWith(end), "Invalid certificate PEM, missing or incorrect BEGIN/END markers");
   }

   public KeyStore build() {
      try {
         KeyStore keystore = KeyStore.getInstance("JKS");
         keystore.load((KeyStore.LoadStoreParameter)null);
         Iterator var2 = this.certificatePems.entrySet().iterator();

         Map.Entry entry;
         while(var2.hasNext()) {
            entry = (Map.Entry)var2.next();
            keystore.setCertificateEntry((String)entry.getKey(), this.createCertificate((String)entry.getValue()));
         }

         var2 = this.privateKeys.entrySet().iterator();

         while(var2.hasNext()) {
            entry = (Map.Entry)var2.next();
            PrivateKeyInfo keyInfo = (PrivateKeyInfo)entry.getValue();
            keystore.setKeyEntry((String)entry.getKey(), this.createPrivateKey(keyInfo.getPrivateKey()), keyInfo.getPassword().toCharArray(), (Certificate[])keyInfo.getCertificateChain().stream().map(this::createCertificate).toArray((x$0) -> {
               return new Certificate[x$0];
            }));
         }

         return keystore;
      } catch (Exception var5) {
         throw new StageException(Errors.SECURITY_003, new Object[]{var5.toString()});
      }
   }

   X509Certificate createCertificate(String pem) {
      String b64 = pem.replace("-----BEGIN CERTIFICATE-----", "").replace("-----END CERTIFICATE-----", "");

      byte[] certBytes;
      try {
         certBytes = Base64.getMimeDecoder().decode(b64);
      } catch (Exception var6) {
         throw new StageException(Errors.SECURITY_001, new Object[]{var6.toString()});
      }

      try {
         CertificateFactory factory = CertificateFactory.getInstance("X.509");
         return (X509Certificate)factory.generateCertificate(new ByteArrayInputStream(certBytes));
      } catch (Exception var5) {
         throw new StageException(Errors.SECURITY_002, new Object[]{var5.toString()});
      }
   }

   RSAPrivateKey createPrivateKey(String pem) {
      String b64 = pem.replace("-----BEGIN PRIVATE KEY-----", "").replace("-----END PRIVATE KEY-----", "");

      byte[] keyBytes;
      try {
         keyBytes = Base64.getMimeDecoder().decode(b64);
      } catch (Exception var7) {
         throw new StageException(Errors.SECURITY_001, new Object[]{var7.toString()});
      }

      try {
         KeyFactory factory = KeyFactory.getInstance("RSA");
         EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(keyBytes);
         return (RSAPrivateKey)factory.generatePrivate(keySpec);
      } catch (Exception var6) {
         throw new StageException(Errors.SECURITY_006, new Object[]{var6.toString()});
      }
   }

   private static class PrivateKeyInfo {
      private String privateKey;
      private String password;
      private List<String> certificateChain;

      PrivateKeyInfo(String privateKey, String password, List certificateChain) {
         this.privateKey = privateKey;
         this.password = password;
         this.certificateChain = certificateChain;
      }

      public String getPrivateKey() {
         return this.privateKey;
      }

      public String getPassword() {
         return this.password;
      }

      public List<String> getCertificateChain() {
         return this.certificateChain;
      }
   }
}
