package com.streamsets.datacollector.main;

import com.codahale.metrics.MetricRegistry;
import com.fasterxml.uuid.Generators;
import com.google.common.io.Files;
import com.streamsets.datacollector.security.usermgnt.TrxUsersManager;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.Callable;

public class StandaloneRuntimeInfo extends RuntimeInfo {
   private String id;
   private File baseDir;

   public StandaloneRuntimeInfo(String productName, String propertyPrefix, MetricRegistry metrics, List stageLibraryClassLoaders) {
      super(productName, propertyPrefix, metrics, stageLibraryClassLoaders);
   }

   public StandaloneRuntimeInfo(String productName, String propertyPrefix, MetricRegistry metrics, List stageLibraryClassLoaders, File baseDir) {
      super(productName, propertyPrefix, metrics, stageLibraryClassLoaders);
      this.baseDir = baseDir;
   }

   public void init() {
      this.id = this.getSdcId(this.getDataDir());
      Utils.setSdcIdCallable(new Callable() {
         public String call() throws Exception {
            return StandaloneRuntimeInfo.this.id;
         }
      });
      File usersFile = new File(this.getConfigDir(), "/form-realm.properties");
      File[] files = usersFile.getParentFile().listFiles((dir, name) -> {
         return name.startsWith("form-realm.properties");
      });
      if (files != null && files.length > 0) {
         try {
            new TrxUsersManager(usersFile);
         } catch (IOException var4) {
            throw new RuntimeException(var4);
         }
      }

   }

   public String getRuntimeDir() {
      if (this.baseDir != null) {
         return this.baseDir.getAbsolutePath();
      } else {
         return Boolean.getBoolean(this.propertyPrefix + ".testing-mode") ? System.getProperty("test.data.dir") + "/runtime-" + this.getRandomUUID() : System.getProperty("user.dir");
      }
   }

   private String getSdcId(String dir) {
      File dataDir = new File(dir);
      if (!dataDir.exists() && !dataDir.mkdirs()) {
         throw new RuntimeException(Utils.format("Could not create data directory '{}'", new Object[]{dataDir}));
      } else {
         File idFile = new File(dataDir, "sdc.id");
         if (!idFile.exists()) {
            try {
               Files.write(Generators.timeBasedGenerator().generate().toString(), idFile, StandardCharsets.UTF_8);
            } catch (IOException var6) {
               throw new RuntimeException(Utils.format("Could not create SDC ID file '{}': {}", new Object[]{idFile, var6.toString()}), var6);
            }
         }

         try {
            return Files.readFirstLine(idFile, StandardCharsets.UTF_8).trim();
         } catch (IOException var5) {
            throw new RuntimeException(Utils.format("Could not read SDC ID file '{}': {}", new Object[]{idFile, var5.toString()}), var5);
         }
      }
   }

   public String getId() {
      return this.id;
   }

   public String getMasterSDCId() {
      return null;
   }

   public boolean isClusterSlave() {
      return false;
   }

   public void setBaseDir(File baseDir) {
      this.baseDir = baseDir;
   }
}
