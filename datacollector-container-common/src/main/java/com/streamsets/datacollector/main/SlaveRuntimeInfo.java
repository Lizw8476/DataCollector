package com.streamsets.datacollector.main;

import com.codahale.metrics.MetricRegistry;
import java.util.List;

public class SlaveRuntimeInfo extends RuntimeInfo {
   private String masterSDCId;
   private String id;
   private boolean isRemotePipeline;

   public SlaveRuntimeInfo(String propertyPrefix, MetricRegistry metrics, List stageLibraryClassLoaders) {
      super("sdc", propertyPrefix, metrics, stageLibraryClassLoaders);
   }

   public void init() {
   }

   public String getRuntimeDir() {
      return Boolean.getBoolean(this.propertyPrefix + ".testing-mode") ? System.getProperty("user.dir") + "/target/runtime-" + this.getRandomUUID() : System.getProperty("user.dir") + "/" + this.getRandomUUID();
   }

   public void setMasterSDCId(String masterSDCId) {
      this.masterSDCId = masterSDCId;
   }

   public String getMasterSDCId() {
      return this.masterSDCId;
   }

   public void setId(String id) {
      this.id = id;
   }

   public String getId() {
      return this.id;
   }

   public boolean isRemotePipeline() {
      return this.isRemotePipeline;
   }

   public void setRemotePipeline(boolean remotePipeline) {
      this.isRemotePipeline = remotePipeline;
   }

   public boolean isClusterSlave() {
      return true;
   }

   public String getLibsExtraDir() {
      throw new UnsupportedOperationException();
   }
}
