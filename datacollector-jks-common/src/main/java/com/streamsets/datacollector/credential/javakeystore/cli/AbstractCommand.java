package com.streamsets.datacollector.credential.javakeystore.cli;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Preconditions;
import com.streamsets.datacollector.credential.javakeystore.AbstractJavaKeyStoreCredentialStore;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.credential.CredentialStore;
import com.streamsets.pipeline.api.impl.Utils;
import io.airlift.airline.Option;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.util.Iterator;
import java.util.List;

public abstract class AbstractCommand implements Runnable {
   @Option(
      name = {"-i", "--id"},
      description = "Credential store ID",
      required = true
   )
   public String storeId;
   @Option(
      name = {"--stack"},
      description = "In case of error print the stack trace",
      required = false
   )
   public boolean stackTrace;
   @Option(
      name = {"--product"},
      description = "Product name (ex: sdc, transformer, etc.)",
      allowedValues = {"sdc", "transformer"}
   )
   public String productName = "sdc";

   protected String getProductName() {
      return this.productName;
   }

   protected CredentialStore.Context createContext(final Configuration configuration, final String confDir) {
      return new CredentialStore.Context() {
         public String getId() {
            return AbstractCommand.this.storeId;
         }

         public CredentialStore.ConfigIssue createConfigIssue(final ErrorCode errorCode, final Object... args) {
            return new CredentialStore.ConfigIssue() {
               public String toString() {
                  return errorCode.toString() + " - " + Utils.format(errorCode.getMessage(), args);
               }
            };
         }

         public String getConfig(String configName) {
            return configuration.get("credentialStore." + AbstractCommand.this.storeId + ".config." + configName, null);
         }

         public String getStreamSetsConfigDir() {
            return confDir;
         }
      };
   }

   protected Configuration loadConfiguration(String product, String dirName) {
      File dir = (new File(dirName)).getAbsoluteFile();
      Preconditions.checkState(dir.exists(), Utils.format("Directory '{}' does not exist", new Object[]{dir}));
      Configuration.setFileRefsBaseDir(new File(dirName));
      File file = new File(dir, String.format("%s.properties", product));
      Preconditions.checkState(file.exists(), Utils.format("File '{}' does not exist", new Object[]{file}));
      Configuration conf = new Configuration();

      try {
         Reader reader = new FileReader(file);

         try {
            conf.load(reader);
         } catch (Throwable var10) {
            try {
               reader.close();
            } catch (Throwable var9) {
               var10.addSuppressed(var9);
            }

            throw var10;
         }

         reader.close();
      } catch (IOException var11) {
         throw new RuntimeException(var11);
      }

      conf = conf.getSubSetConfiguration("credentialStore." + this.storeId + ".");
      return conf;
   }

   public void run() {
      AbstractJavaKeyStoreCredentialStore store = this.createStore();

      try {
         String product = this.getProductName();
         String systemPropertyName = String.format("%s.conf.dir", product);
         String confDir = System.getProperty(systemPropertyName);
         Preconditions.checkNotNull(confDir, String.format("%s system property not defined", systemPropertyName));
         Configuration configuration = this.loadConfiguration(product, confDir);
         List issues = store.init(this.createContext(configuration, confDir));
         if (!issues.isEmpty()) {
            System.err.println();
            System.err.printf("Could not initialize Credential Store '%s\n", this.storeId);
            Iterator var7 = issues.iterator();

            while(var7.hasNext()) {
               CredentialStore.ConfigIssue issue = (CredentialStore.ConfigIssue)var7.next();
               System.err.println("  " + issue);
            }

            throw new RuntimeException();
         }

         this.execute(store);
      } catch (Exception var12) {
         throw new RuntimeException(var12);
      } finally {
         store.destroy();
      }

   }

   @VisibleForTesting
   protected abstract AbstractJavaKeyStoreCredentialStore createStore();

   protected abstract void execute(AbstractJavaKeyStoreCredentialStore var1);
}
