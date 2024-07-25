package com.streamsets.datacollector.usagestats;

import com.google.common.collect.ImmutableMap;
import com.streamsets.datacollector.activation.Activation;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.util.SysInfo;
import java.util.Map;

public class SystemInfo {
   private final SystemStats sysStats;
   private final Activation activation;
   private volatile ActivationInfo activationInfo;

   public SystemInfo(BuildInfo buildInfo, RuntimeInfo runtimeInfo, SysInfo sysInfo, Activation activation) {
      this.activation = activation;
      this.activationInfo = new ActivationInfo(activation);
      this.sysStats = (new SystemStats() {
      }).setSdcId(runtimeInfo.getId()).setProductName(runtimeInfo.getProductName()).setDataCollectorVersion(buildInfo.getVersion()).setBuildRepoSha(buildInfo.getBuiltRepoSha()).setExtraInfo(this.getExtraInfo(sysInfo)).setDpmEnabled(runtimeInfo.isDPMEnabled()).setStaticWebDisabled(runtimeInfo.isStaticWebDisabled()).setActivationInfo(this.activationInfo);
   }

   public boolean hasChanged() {
      return !this.activationInfo.equals(new ActivationInfo(this.activation));
   }

   public void resetChanges() {
      this.activationInfo = new ActivationInfo(this.activation);
      this.sysStats.setActivationInfo(this.activationInfo);
   }

   private Map getExtraInfo(SysInfo sysInfo) {
      ImmutableMap.Builder builder = ImmutableMap.builder();
      sysInfo.toMap().entrySet().forEach((entry) -> {
         if (entry.getValue() != null) {
            builder.put((String)entry.getKey(), entry.getValue());
         }

      });
      return builder.build();
   }

   public SystemStats getSystemStats() {
      return (new SystemStats() {
      }).copyFrom(this.sysStats);
   }
}
