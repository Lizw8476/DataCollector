package com.streamsets.pipeline.lib.jdbc;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableSet;
import com.streamsets.datacollector.io.TempFile;
import com.streamsets.datacollector.security.Errors;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;
import java.util.Base64;
import java.util.List;
import java.util.Properties;
import java.util.Set;

import org.eclipse.collections.api.set.MutableSet;
import org.eclipse.collections.impl.factory.Sets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PostgresEncryption extends PostgresHikariPoolConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(PostgresEncryption.class);
   private static final String ENCRYPTION_TAB = "ENCRYPTION";
   private static final String CA_PEM_PARAM = "hikariConfigBean.caPem";
   private static final String SERVER_PEM_PARAM = "hikariConfigBean.serverPem";
   private static final String DRIVER_PROPERTIES_PARAM = "hikariConfigBean.driverProperties";
   private static final String DEFAULT_CONNECTION_STRING_PREFIX = "jdbc:postgresql://";
   private static final String DEFAULT_CONNECTION_STRING_PREFIX_AURORA = "jdbc:postgresql:aws://";
   private Properties encryptionProperties;
   private static final Set BLACKLISTED_PROPS = ImmutableSet.of("sslmode", "sslcert", "sslrootcert");

   @VisibleForTesting
   List superValidateEncryptionConfigs(Stage.Context context) {
      return super.validateConfigs(context);
   }

   public List validateConfigs(Stage.Context context) {
      List issues = this.superValidateEncryptionConfigs(context);
      this.encryptionProperties = new Properties();
      this.encryptionProperties.setProperty("sslmode", this.sslMode.getMode());
      switch (this.sslMode) {
         case VERIFY_CA:
         case VERIFY_FULL:
            try {
               this.encryptionProperties.setProperty("sslcert", this.persistPem(this.serverPem));
            } catch (StageException var5) {
               issues.add(context.createConfigIssue("ENCRYPTION", "hikariConfigBean.serverPem", var5.getErrorCode(), var5.getParams()));
            }

            try {
               this.encryptionProperties.setProperty("sslrootcert", this.persistPem(this.caPem));
            } catch (StageException var4) {
               issues.add(context.createConfigIssue("ENCRYPTION", "hikariConfigBean.caPem", var4.getErrorCode(), var4.getParams()));
            }
         case DISABLED:
         case REQUIRED:
         default:
            MutableSet blacklistedInUse = Sets.intersect(BLACKLISTED_PROPS, super.getDriverProperties().stringPropertyNames());
            if (!blacklistedInUse.isEmpty()) {
               issues.add(context.createConfigIssue("JDBC", "hikariConfigBean.driverProperties", PostgresqlErrors.POSTGRES_INIT_00, new Object[]{blacklistedInUse}));
            }

            return issues;
      }
   }

   @VisibleForTesting
   Properties getEncryptionProperties() {
      return this.encryptionProperties;
   }

   public Properties getDriverProperties() throws StageException {
      Properties properties = super.getDriverProperties();
      if (this.getEncryptionProperties() != null) {
         properties.putAll(this.getEncryptionProperties());
      }

      return properties;
   }

   protected String persistPem(String pem) {
      this.validatePem(pem);

      try {
         File pemFile = TempFile.createFile(".pem");
         Writer writer = new FileWriter(pemFile);

         try {
            writer.write(pem);
         } catch (Throwable var7) {
            try {
               writer.close();
            } catch (Throwable var6) {
               var7.addSuppressed(var6);
            }

            throw var7;
         }

         writer.close();
         return pemFile.getAbsolutePath();
      } catch (IOException var8) {
         Throwable cause = var8.getCause();
         String info = cause != null ? var8.getMessage() + " - " + cause.getMessage() : var8.getMessage();
         LOG.error(ErrorLogFormatter.formatException(PostgresqlErrors.POSTGRES_INIT_01, var8, new Object[]{info}));
         throw new StageException(PostgresqlErrors.POSTGRES_INIT_01, new Object[]{info});
      }
   }

   protected void validatePem(String pem) {
      pem = pem.trim();
      if (pem.startsWith("-----BEGIN CERTIFICATE-----") && pem.endsWith("-----END CERTIFICATE-----")) {
         String[] certificates = pem.split("-----END CERTIFICATE-----");
         String[] var3 = certificates;
         int var4 = certificates.length;

         for(int var5 = 0; var5 < var4; ++var5) {
            String certificate = var3[var5];
            String b64 = certificate.replace("-----BEGIN CERTIFICATE-----", "");

            try {
               Base64.getMimeDecoder().decode(b64);
            } catch (Exception var9) {
               throw new StageException(Errors.SECURITY_001, new Object[]{var9});
            }
         }

      } else {
         LOG.error(ErrorLogFormatter.formatError(PostgresqlErrors.POSTGRES_INIT_02, new Object[0]));
         throw new StageException(PostgresqlErrors.POSTGRES_INIT_02, new Object[0]);
      }
   }
}
