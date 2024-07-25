package com.streamsets.datacollector.inspector;

import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.inspector.categories.ConfigurationHealthCategory;
import com.streamsets.datacollector.inspector.categories.JvmInstanceHealthCategory;
import com.streamsets.datacollector.inspector.categories.MachineHealthCategory;
import com.streamsets.datacollector.inspector.categories.NetworkHealthCategory;
import com.streamsets.datacollector.inspector.model.HealthHostInformation;
import com.streamsets.datacollector.inspector.model.HealthReport;
import com.streamsets.datacollector.inspector.model.HeathCategoryInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.util.Configuration;
import java.time.LocalDateTime;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HealthInspectorManager implements HealthCategory.Context {
   private static final Logger LOG = LoggerFactory.getLogger(HealthInspectorManager.class);
   private static final List<HealthCategory> CATEGORIES = ImmutableList.of(new ConfigurationHealthCategory(), new JvmInstanceHealthCategory(), new MachineHealthCategory(), new NetworkHealthCategory());
   private final Configuration configuration;
   private final RuntimeInfo runtimeInfo;

   public HealthInspectorManager(Configuration configuration, RuntimeInfo runtimeInfo) {
      this.configuration = configuration;
      this.runtimeInfo = runtimeInfo;
   }

   public List availableInspectors() {
      return (List)CATEGORIES.stream().map(HeathCategoryInfo::new).collect(Collectors.toList());
   }

   public HealthReport inspectHealth(List categories) {
      LOG.info("Running Health Inspector with following categories: {}", String.join(",", categories));
      List checks = new LinkedList();
      long startTime = System.currentTimeMillis();
      Iterator var5 = CATEGORIES.iterator();

      while(true) {
         HealthCategory category;
         do {
            if (!var5.hasNext()) {
               HealthHostInformation healthHostInformation = new HealthHostInformation(this.runtimeInfo.getOperatingSystem().getDistributionName(), this.runtimeInfo.getOperatingSystem().getVersion(), this.runtimeInfo.getJavaVersion(), this.runtimeInfo.getTimeZone(), this.runtimeInfo.getTimeOffset(), this.runtimeInfo.getOperatingSystem().getUptimeInformation());
               return new HealthReport(LocalDateTime.now().toString(), System.currentTimeMillis() - startTime, checks, healthHostInformation);
            }

            category = (HealthCategory)var5.next();
         } while(!categories.isEmpty() && !categories.contains(category.getClass().getSimpleName()));

         checks.add(category.inspectHealth(this));
      }
   }

   public Configuration getConfiguration() {
      return this.configuration;
   }

   public RuntimeInfo getRuntimeInfo() {
      return this.runtimeInfo;
   }
}
