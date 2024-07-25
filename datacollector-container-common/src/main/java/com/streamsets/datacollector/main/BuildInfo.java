package com.streamsets.datacollector.main;

import com.streamsets.pipeline.api.impl.Utils;
import java.io.InputStream;
import java.util.Properties;
import javax.annotation.concurrent.ThreadSafe;
import org.slf4j.Logger;

@ThreadSafe
public abstract class BuildInfo {
   private final Properties info;

   protected BuildInfo(String buildInfoFile) {
      this.info = this.load(buildInfoFile);
   }

   protected Properties load(String resourceName) {
      Properties props = new Properties();
      ClassLoader cl = Thread.currentThread().getContextClassLoader();
      InputStream is = cl.getResourceAsStream(resourceName);
      if (is != null) {
         try {
            props.load(is);
            is.close();
         } catch (Exception var6) {
            throw new RuntimeException(Utils.format("Could not read '{}' from classpath: {}", new Object[]{resourceName, var6.toString()}), var6);
         }
      }

      return props;
   }

   public Properties getInfo() {
      Properties propertiesClone = new Properties();
      propertiesClone.putAll(this.info);
      return propertiesClone;
   }

   public String getVersion() {
      return this.info.getProperty("version", "?");
   }

   public String getBuiltDate() {
      return this.info.getProperty("built.date", "?");
   }

   public String getBuiltBy() {
      return this.info.getProperty("built.by", "?");
   }

   public String getBuiltRepoSha() {
      return this.info.getProperty("built.repo.sha", "?");
   }

   public String getSourceMd5Checksum() {
      return this.info.getProperty("source.md5.checksum", "?");
   }

   public String getScalaBinaryVersion() {
      return this.info.getProperty("scala.binary.version", "?");
   }

   public void log(Logger log) {
      log.info("Build info:");
      log.info("  Version        : {}", this.getVersion());
      log.info("  Date           : {}", this.getBuiltDate());
      log.info("  Built by       : {}", this.getBuiltBy());
      log.info("  Repo SHA       : {}", this.getBuiltRepoSha());
      log.info("  Source MD5     : {}", this.getSourceMd5Checksum());
      if (!this.getScalaBinaryVersion().equals("?")) {
         log.info("  Scala Binary Version     : {}", this.getScalaBinaryVersion());
      }

   }
}
