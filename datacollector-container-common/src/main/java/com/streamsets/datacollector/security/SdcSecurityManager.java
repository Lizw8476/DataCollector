package com.streamsets.datacollector.security;

import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.ContainerClassLoader;
import com.streamsets.pipeline.SDCClassLoader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

public class SdcSecurityManager extends SecurityManager {
   public static final String PROPERTY_EXCEPTIONS = "security_manager.sdc_dirs.exceptions";
   public static final String PROPERTY_STAGE_EXCEPTIONS = "security_manager.sdc_dirs.exceptions.lib.";
   private final Set exceptions = new HashSet();
   private final Map stageLibExceptions = new HashMap();
   private final String configDir;
   private final String dataDir;
   private final String resourcesDir;

   public SdcSecurityManager(RuntimeInfo runtimeInfo, Configuration configuration) {
      this.configDir = runtimeInfo.getConfigDir();
      this.dataDir = runtimeInfo.getDataDir();
      this.resourcesDir = runtimeInfo.getResourcesDir();
      Class containerClassLoader = ContainerClassLoader.class;
      Class sdcClassLoader = SDCClassLoader.class;
      this.setExceptions(configuration);
   }

   private void setExceptions(Configuration configuration) {
      this.exceptions.clear();
      this.stageLibExceptions.clear();
      String[] var2 = configuration.get("security_manager.sdc_dirs.exceptions", "").split(",");
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         String path = var2[var4];
         this.exceptions.add(this.replaceVariables(path));
      }

      Configuration stageSpecific = configuration.getSubSetConfiguration("security_manager.sdc_dirs.exceptions.lib.", true);
      Iterator var11 = stageSpecific.getValues().entrySet().iterator();

      while(var11.hasNext()) {
         Map.Entry entry = (Map.Entry)var11.next();
         Set stageExceptions = new HashSet();
         String[] var6 = ((String)entry.getValue()).split(",");
         int var7 = var6.length;

         for(int var8 = 0; var8 < var7; ++var8) {
            String path = var6[var8];
            stageExceptions.add(this.replaceVariables(path));
         }

         this.stageLibExceptions.put((String)entry.getKey(), stageExceptions);
      }

   }

   private String replaceVariables(String path) {
      return path.replace("$SDC_DATA", this.dataDir).replace("$SDC_CONF", this.configDir).replace("$SDC_RESOURCES", this.resourcesDir);
   }

   public void checkRead(String file) {
      this.checkPrivatePathsForRead(file);
      super.checkRead(file);
   }

   public void checkRead(String file, Object context) {
      this.checkPrivatePathsForRead(file);
      super.checkRead(file, context);
   }

   public void checkWrite(String file) {
      this.checkPrivatePathsForWrite(file);
      super.checkWrite(file);
   }

   public void checkDelete(String file) {
      this.checkPrivatePathsForWrite(file);
      super.checkDelete(file);
   }

   private void checkPrivatePathsForRead(String path) {
      if (path.startsWith(this.configDir) || path.startsWith(this.dataDir)) {
         this.ensureProperPermissions(path);
      }

   }

   private void checkPrivatePathsForWrite(String path) {
      this.checkPrivatePathsForRead(path);
      if (path.startsWith(this.configDir) || path.startsWith(this.dataDir) || path.startsWith(this.resourcesDir)) {
         this.ensureProperPermissions(path);
      }

   }

   private void ensureProperPermissions(String path) {
      ClassLoader cl = Thread.currentThread().getContextClassLoader();
      if (!(cl instanceof ContainerClassLoader)) {
         if (!this.exceptions.contains(path)) {
            if (cl instanceof SDCClassLoader) {
               String libraryName = ((SDCClassLoader)cl).getName();
               if (this.stageLibExceptions.containsKey(libraryName) && ((Set)this.stageLibExceptions.get(libraryName)).contains(path)) {
                  return;
               }
            }

            throw new SecurityException(Utils.format("Classloader {} is not allowed access to Data Collector internal directories ({}).", new Object[]{cl.toString(), path}));
         }
      }
   }
}
