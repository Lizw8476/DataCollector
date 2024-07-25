package com.streamsets.pipeline.lib.util;

import com.streamsets.pipeline.stage.util.tls.SecurityProvider;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.security.PrivateKey;
import java.security.Security;
import org.bouncycastle.asn1.pkcs.PrivateKeyInfo;
import org.bouncycastle.openssl.PEMParser;
import org.bouncycastle.openssl.jcajce.JcaPEMKeyConverter;
import org.bouncycastle.openssl.jcajce.JceOpenSSLPKCS8DecryptorProviderBuilder;
import org.bouncycastle.operator.InputDecryptorProvider;
import org.bouncycastle.operator.OperatorCreationException;
import org.bouncycastle.pkcs.PKCS8EncryptedPrivateKeyInfo;
import org.bouncycastle.pkcs.PKCSException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PrivateKeyReader {
   private static final Logger LOG = LoggerFactory.getLogger(PrivateKeyReader.class);
   private static final String PEM_PREFIX = "-----BEGIN ENCRYPTED PRIVATE KEY-----";
   private static final String PEM_SUFFIX = "-----END ENCRYPTED PRIVATE KEY-----";
   private static final String NEW_LINE = "\n";
   private static final String PEM_HYPHENS = "-----";

   private PrivateKeyReader() {
   }

   public static boolean isPemFile(String pem) {
      return (new File(pem)).isFile();
   }

   public static Object getPemObject(Reader pem) throws IOException {
      PEMParser pemParser = new PEMParser(pem);

      Object var2;
      try {
         var2 = pemParser.readObject();
      } catch (Throwable var5) {
         try {
            pemParser.close();
         } catch (Throwable var4) {
            var5.addSuppressed(var4);
         }

         throw var5;
      }

      pemParser.close();
      return var2;
   }

   public static String preparePem(String pem) {
      pem = pem.replace("\n", "");
      boolean hasHyphenPrefix = pem.startsWith("-----");
      boolean hasHyphenSuffix = pem.endsWith("-----");
      if (!hasHyphenPrefix) {
         pem = "-----BEGIN ENCRYPTED PRIVATE KEY-----\n" + pem;
      }

      if (!hasHyphenSuffix) {
         pem = pem + "\n" + "-----END ENCRYPTED PRIVATE KEY-----";
      }

      boolean hasPrefix = pem.startsWith("-----BEGIN ENCRYPTED PRIVATE KEY-----");
      boolean hasSuffix = pem.endsWith("-----END ENCRYPTED PRIVATE KEY-----");
      boolean hasNewLinePrefix = pem.startsWith("-----BEGIN ENCRYPTED PRIVATE KEY-----\n");
      boolean hasNewLineSuffix = pem.endsWith("\n-----END ENCRYPTED PRIVATE KEY-----");
      if (hasPrefix && !hasNewLinePrefix) {
         pem = pem.replace("-----BEGIN ENCRYPTED PRIVATE KEY-----", "-----BEGIN ENCRYPTED PRIVATE KEY-----\n");
      }

      if (hasSuffix && !hasNewLineSuffix) {
         pem = pem.replace("-----END ENCRYPTED PRIVATE KEY-----", "\n-----END ENCRYPTED PRIVATE KEY-----");
      }

      return pem;
   }

   public static PrivateKey get(String pem, String passphrase) throws IOException, PKCSException, OperatorCreationException {
      if (isPemFile(pem)) {
         LOG.info("Private Key path specified, retrieving Private Key from File...");
         return get((Reader)(new FileReader(pem)), passphrase);
      } else {
         LOG.info("Private Key field specified, retrieving...");

         try {
            return get((Reader)(new StringReader(pem)), passphrase);
         } catch (IOException var3) {
            return get((Reader)(new StringReader(preparePem(pem))), passphrase);
         }
      }
   }

   public static PrivateKey get(Reader pem, String passphrase) throws IOException, PKCSException, OperatorCreationException {
      PrivateKeyInfo privateKeyInfo = null;
      Object pemObject = getPemObject(pem);
      if (pemObject == null) {
         throw new IOException("Could not parse object as a PEM");
      } else {
         if (pemObject instanceof PKCS8EncryptedPrivateKeyInfo) {
            PKCS8EncryptedPrivateKeyInfo encryptedPrivateKeyInfo = (PKCS8EncryptedPrivateKeyInfo)pemObject;
            InputDecryptorProvider pkcs8Prov;
            if (passphrase != null && !passphrase.isEmpty()) {
               pkcs8Prov = (new JceOpenSSLPKCS8DecryptorProviderBuilder()).setProvider(SecurityProvider.getSecurityProvider()).build(passphrase.toCharArray());
            } else {
               pkcs8Prov = (new JceOpenSSLPKCS8DecryptorProviderBuilder()).build(new char[0]);
            }

            privateKeyInfo = encryptedPrivateKeyInfo.decryptPrivateKeyInfo(pkcs8Prov);
         } else if (pemObject instanceof PrivateKeyInfo) {
            privateKeyInfo = (PrivateKeyInfo)pemObject;
         }

         JcaPEMKeyConverter converter = (new JcaPEMKeyConverter()).setProvider(SecurityProvider.getSecurityProvider());
         return converter.getPrivateKey(privateKeyInfo);
      }
   }

   static {
      Security.addProvider(SecurityProvider.getSecurityProvider());
   }
}
