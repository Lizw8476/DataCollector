package com.streamsets.pipeline.lib.mongodb.atlas.security;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBAtlasParameters;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBErrors;
import com.streamsets.pipeline.stage.common.mongodb.atlas.CertificateMode;
import com.streamsets.pipeline.stage.common.mongodb.atlas.MongoDBAtlasConnection;
import com.streamsets.pipeline.stage.common.mongodb.atlas.TLSMode;
import com.streamsets.pipeline.stage.util.tls.SecurityProvider;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.Security;
import java.security.UnrecoverableKeyException;
import java.security.cert.Certificate;
import java.security.cert.CertificateException;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import javax.net.ssl.KeyManager;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import org.apache.commons.lang3.StringUtils;
import org.bouncycastle.asn1.pkcs.PrivateKeyInfo;
import org.bouncycastle.openssl.PEMDecryptorProvider;
import org.bouncycastle.openssl.PEMEncryptedKeyPair;
import org.bouncycastle.openssl.PEMKeyPair;
import org.bouncycastle.openssl.PEMParser;
import org.bouncycastle.openssl.jcajce.JcaPEMKeyConverter;
import org.bouncycastle.openssl.jcajce.JceOpenSSLPKCS8DecryptorProviderBuilder;
import org.bouncycastle.openssl.jcajce.JcePEMDecryptorProviderBuilder;
import org.bouncycastle.operator.InputDecryptorProvider;
import org.bouncycastle.operator.OperatorCreationException;
import org.bouncycastle.pkcs.PKCS8EncryptedPrivateKeyInfo;
import org.bouncycastle.pkcs.PKCSException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class TLSUtils {
   private static final String PKCS12 = "PKCS12";
   private static final String JKS = "JKS";
   private static final String TLS = "TLS";
   private static final String KEYSTORE_PASSWORD = "dummy";
   private static final String PRIVATE_KEY_PARSE_FAILURE = "Private key parse failure";
   private static TrustManagerFactory TRUST_MANAGER_FACTORY;
   private static KeyManagerFactory KEY_MANAGER_FACTORY;

   private TLSUtils() {
      throw new IllegalStateException("Utility class");
   }

   public static @Nullable SSLContext generateTlsContextIfNeeded(@NotNull Stage.@NotNull Context context, @NotNull List issues, @NotNull MongoDBAtlasConnection connection) {
      SSLContext sslContext = null;
      if (!tlsDisabled(connection)) {
         MongoDBAtlasParameters errorConfig = MongoDBAtlasParameters.TLS_MODE;
         String resourcesDir = context.getResourcesDirectory();
         boolean isEmbedded = connection.tlsCertificateMode.equals(CertificateMode.EMBEDDED);
         String caPassword = (String)Optional.ofNullable(connection.tlsCaPassword.get()).orElse("");
         String pkPassword = (String)Optional.ofNullable(connection.tlsClientPrivateKeyPassword.get()).orElse("");

         try {
            TRUST_MANAGER_FACTORY = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            KEY_MANAGER_FACTORY = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            errorConfig = isEmbedded ? MongoDBAtlasParameters.TLS_CA_EMBEDDED : MongoDBAtlasParameters.TLS_CA_PATH;
            MaterialReference caReference = getCertificatePointer(isEmbedded, connection.tlsCAEmbedded, connection.tlsCAPath, resourcesDir);
            if (Objects.nonNull(caReference)) {
               addCertificateToTrustStore(caReference, caPassword);
            } else if (StringUtils.isEmpty(System.getProperty("javax.net.ssl.trustStore"))) {
               issues.add(context.createConfigIssue(errorConfig.group(), errorConfig.path(), MongoDBErrors.MONGODB_25, new Object[0]));
            }

            if (issues.isEmpty() && connection.tlsMode.equals(TLSMode.SERVER_AND_CLIENT_VALIDATION)) {
               errorConfig = isEmbedded ? MongoDBAtlasParameters.TLS_CLIENT_CERTIFICATE_EMBEDDED : MongoDBAtlasParameters.TLS_CLIENT_CERTIFICATE_PATH;
               MaterialReference clientReference = getCertificatePointer(isEmbedded, connection.tlsClientCertificateEmbedded, connection.tlsClientCertificatePath, resourcesDir);
               if (Objects.nonNull(clientReference)) {
                  List certChain = toCertificateList(getCertificates(clientReference, pkPassword));
                  errorConfig = isEmbedded ? MongoDBAtlasParameters.TLS_CLIENT_PRIVATE_KEY_EMBEDDED : MongoDBAtlasParameters.TLS_CLIENT_PRIVATE_KEY_PATH;
                  MaterialReference clientPkReference = getCertificatePointer(isEmbedded, connection.tlsClientPrivateKeyEmbedded, connection.tlsClientPrivateKeyPath, resourcesDir);
                  if (Objects.nonNull(clientPkReference)) {
                     addPrivateKeyToKeyStore(certChain, clientPkReference, pkPassword);
                  } else {
                     addPrivateKeyToKeyStore(certChain, clientReference, pkPassword);
                  }
               } else if (StringUtils.isEmpty(System.getProperty("javax.net.ssl.keyStore"))) {
                  issues.add(context.createConfigIssue(errorConfig.group(), errorConfig.path(), MongoDBErrors.MONGODB_25, new Object[0]));
               }
            }

            TrustManager[] trustManagers = null;

            try {
               trustManagers = TRUST_MANAGER_FACTORY.getTrustManagers();
            } catch (IllegalStateException var14) {
            }

            KeyManager[] keyManagers = null;

            try {
               keyManagers = KEY_MANAGER_FACTORY.getKeyManagers();
            } catch (IllegalStateException var13) {
            }

            if (Objects.nonNull(trustManagers) || Objects.nonNull(keyManagers)) {
               sslContext = SSLContext.getInstance("TLS");
               sslContext.init(keyManagers, trustManagers, null);
            }
         } catch (FileNotFoundException var15) {
            issues.add(context.createConfigIssue(errorConfig.group(), errorConfig.path(), MongoDBErrors.MONGODB_19, new Object[]{var15.getMessage()}));
         } catch (Exception var16) {
            issues.add(context.createConfigIssue(errorConfig.group(), errorConfig.path(), MongoDBErrors.MONGODB_05, new Object[]{var16.getMessage()}));
         }
      }

      return sslContext;
   }

   private static boolean tlsDisabled(MongoDBAtlasConnection connection) {
      return !connection.tlsMode.equals(TLSMode.SERVER_VALIDATION) && !connection.tlsMode.equals(TLSMode.SERVER_AND_CLIENT_VALIDATION);
   }

   private static MaterialReference getCertificatePointer(boolean isEmbedded, CredentialValue embeddedValue, String fileValue, String relativeRoot) throws IOException, NullPointerException {
      MaterialReference certPointer = null;
      String config = isEmbedded ? embeddedValue.get() : fileValue;
      if (Objects.nonNull(config) && !config.trim().isEmpty()) {
         config = config.trim();
         if (isEmbedded) {
            certPointer = new MaterialReference(config);
         } else {
            Path p = getFullPath(config, relativeRoot);
            if (!Objects.nonNull(p)) {
               throw new NullPointerException("Failed to get Path for " + config);
            }

            certPointer = new MaterialReference(p);
         }
      }

      return certPointer;
   }

   private static Path getFullPath(String tlsFile, String relativeRoot) throws FileNotFoundException {
      Path path = null;
      if (!tlsFile.isEmpty()) {
         path = Paths.get(tlsFile);
         if (!path.isAbsolute()) {
            path = Paths.get(relativeRoot, tlsFile);
         }

         if (!Files.exists(path, new LinkOption[0])) {
            throw new FileNotFoundException(path.toString());
         }
      }

      return path;
   }

   private static KeyStore getCertificates(MaterialReference materialReference, String password) throws IOException {
      KeyStore trustStore;
      try {
         List certList = CertificateUtils.loadCertificate(materialReference.getStream());
         trustStore = createTrustStore(certList);
      } catch (CertificateException var4) {
         trustStore = loadKeyStore(materialReference, password.toCharArray());
      }

      return trustStore;
   }

   private static List toCertificateList(KeyStore trustStore) throws KeyStoreException {
      List certList = new ArrayList();
      Enumeration aliases = trustStore.aliases();

      while(aliases.hasMoreElements()) {
         String alias = (String)aliases.nextElement();
         certList.add(trustStore.getCertificate(alias));
      }

      return certList;
   }

   private static void addCertificateToTrustStore(MaterialReference trustReference, String password) throws KeyStoreException, IOException {
      KeyStore trustStore = getCertificates(trustReference, password);
      if (trustStore.size() == 0) {
         throw new KeyStoreException("Unable to load configuration into the trust Store. No trusted certificates found.");
      } else {
         TRUST_MANAGER_FACTORY.init(trustStore);
      }
   }

   private static void addPrivateKeyToKeyStore(List certChain, MaterialReference pkReference, String password) throws KeyStoreException, UnrecoverableKeyException, NoSuchAlgorithmException, IOException {
      Certificate[] certs = new Certificate[0];
      if (Objects.nonNull(certChain)) {
         certs = (Certificate[])certChain.toArray(new Certificate[certChain.size()]);
      }

      KeyStore identityStore;
      try {
         String privateKeyString = pkReference.toString();
         PrivateKey privateKey = parsePrivateKey(privateKeyString, password.toCharArray());
         identityStore = createKeyStore();
         String privateKeyAlias = CertificateUtils.generateAlias();
         identityStore.setKeyEntry(privateKeyAlias, privateKey, password.toCharArray(), certs);
      } catch (TLSException var8) {
         if (!var8.getMessage().equals("Private key parse failure")) {
            throw var8;
         }

         identityStore = loadKeyStore(pkReference, password.toCharArray());
         Iterator var6 = certChain.iterator();

         while(var6.hasNext()) {
            Certificate cert = (Certificate)var6.next();
            if (Objects.isNull(identityStore.getCertificateAlias(cert))) {
               identityStore.setCertificateEntry(CertificateUtils.generateAlias(), cert);
            }
         }
      }

      if (identityStore.size() == 0) {
         throw new KeyStoreException("Unable to load configuration into the identity Store. No trusted certificates or keys found.");
      } else {
         KEY_MANAGER_FACTORY.init(identityStore, password.toCharArray());
      }
   }

   private static PrivateKey parsePrivateKey(String identityContent, char[] keyPassword) {
      try {
         Reader stringReader = new StringReader(identityContent);
         PEMParser pemParser = new PEMParser(stringReader);
         Optional privateKeyInfo = Optional.empty();

         for(Object object = pemParser.readObject(); object != null && !privateKeyInfo.isPresent(); object = pemParser.readObject()) {
            privateKeyInfo = extractPrivateKeyInfo(object, keyPassword);
         }

         pemParser.close();
         stringReader.close();
         JcaPEMKeyConverter converter = (new JcaPEMKeyConverter()).setProvider(SecurityProvider.getSecurityProvider().getName());
         return converter.getPrivateKey((PrivateKeyInfo)privateKeyInfo.orElseThrow(() -> {
            return new TLSException("Private key parse failure");
         }));
      } catch (PKCSException | IOException | OperatorCreationException var7) {
         throw new TLSException(var7);
      }
   }

   private static Optional extractPrivateKeyInfo(Object object, char[] keyPassword) throws IOException, OperatorCreationException, PKCSException {
      PrivateKeyInfo privateKeyInfo = null;
      if (object instanceof PrivateKeyInfo) {
         privateKeyInfo = (PrivateKeyInfo)object;
      } else if (object instanceof PKCS8EncryptedPrivateKeyInfo) {
         InputDecryptorProvider pkcs8Decryptor = (new JceOpenSSLPKCS8DecryptorProviderBuilder()).setProvider(SecurityProvider.getSecurityProvider().getName()).build(keyPassword);
         privateKeyInfo = ((PKCS8EncryptedPrivateKeyInfo)object).decryptPrivateKeyInfo(pkcs8Decryptor);
      } else if (object instanceof PEMKeyPair) {
         privateKeyInfo = ((PEMKeyPair)object).getPrivateKeyInfo();
      } else if (object instanceof PEMEncryptedKeyPair) {
         PEMDecryptorProvider pemDecryptor = (new JcePEMDecryptorProviderBuilder()).setProvider(SecurityProvider.getSecurityProvider().getName()).build(keyPassword);
         PEMKeyPair keyPair = ((PEMEncryptedKeyPair)object).decryptKeyPair(pemDecryptor);
         privateKeyInfo = keyPair.getPrivateKeyInfo();
      }

      return Optional.ofNullable(privateKeyInfo);
   }

   private static KeyStore createTrustStore(List certificates) {
      try {
         KeyStore trustStore = createKeyStore();
         Iterator var2 = certificates.iterator();

         while(var2.hasNext()) {
            Certificate certificate = (Certificate)var2.next();
            trustStore.setCertificateEntry(CertificateUtils.generateAlias(), certificate);
         }

         return trustStore;
      } catch (KeyStoreException var4) {
         throw new TLSException(var4);
      }
   }

   private static @NotNull KeyStore createKeyStore() {
      try {
         KeyStore keyStore = KeyStore.getInstance("PKCS12");
         keyStore.load(null, "dummy".toCharArray());
         return keyStore;
      } catch (IOException | NoSuchAlgorithmException | CertificateException | KeyStoreException var1) {
         throw new TLSException(var1);
      }
   }

   private static KeyStore loadKeyStore(@NotNull MaterialReference material, char[] keystorePassword) {
      KeyStore keyStore;
      try {
         keyStore = loadKeyStore(material.getStream(), keystorePassword, "PKCS12");
      } catch (IOException var6) {
         if (!var6.getMessage().contains("DerInputStream.getLength")) {
            throw new TLSException(var6);
         }

         try {
            keyStore = loadKeyStore(material.getStream(), keystorePassword, "JKS");
         } catch (Exception var5) {
            throw new TLSException(var5);
         }
      }

      return keyStore;
   }

   private static KeyStore loadKeyStore(@NotNull InputStream keystoreInputStream, char[] keystorePassword, String keystoreType) throws IOException {
      try {
         KeyStore keystore = KeyStore.getInstance(keystoreType);
         keystore.load(keystoreInputStream, keystorePassword);
         return keystore;
      } catch (NoSuchAlgorithmException | CertificateException | KeyStoreException var4) {
         throw new TLSException(var4);
      }
   }

   static {
      if (Security.getProvider(SecurityProvider.getSecurityProvider().getName()) == null) {
         Security.addProvider(SecurityProvider.getSecurityProvider());
      }

   }
}
