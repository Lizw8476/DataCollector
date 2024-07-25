package com.streamsets.pipeline.upgrader;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class YamlStageUpgrader implements StageUpgrader {
   private static final Logger LOG = LoggerFactory.getLogger(YamlStageUpgrader.class);
   public static final int NO_CONFIG_VERSIONS_HANDLED = -1;
   private int upgraderVersion;
   private String stageName;
   private int minimumConfigVersionHandled = -1;
   private Map<Integer, UpgradeToVersion> toVersionMap = Collections.emptyMap();

   public int getUpgraderVersion() {
      return this.upgraderVersion;
   }

   public YamlStageUpgrader setUpgraderVersion(int upgraderVersion) {
      this.upgraderVersion = upgraderVersion;
      return this;
   }

   public String getStageName() {
      return this.stageName;
   }

   public YamlStageUpgrader setStageName(String stageName) {
      this.stageName = stageName;
      return this;
   }

   public Map getToVersionMap() {
      return this.toVersionMap;
   }

   public YamlStageUpgrader setToVersionMap(Map toVersionMap) {
      this.toVersionMap = toVersionMap;
      this.minimumConfigVersionHandled = toVersionMap.isEmpty() ? -1 : (Integer)(new TreeMap(toVersionMap)).firstKey() - 1;
      return this;
   }

   public int getMinimumConfigVersionHandled() {
      return this.minimumConfigVersionHandled;
   }

   public List upgrade(List<Config> configs, StageUpgrader.Context context) throws StageException {
      LOG.debug("Upgrade '{}' stage from '{}' version to '{}' version", new Object[]{context.getStageInstance(), context.getFromVersion(), context.getToVersion()});
      TreeMap upgradesToVersionToUse = (TreeMap)this.toVersionMap.entrySet().stream().filter((e) -> {
         return e.getKey() > context.getFromVersion() && e.getKey() <= context.getToVersion();
      }).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (o1, o2) -> {
         return o1;
      }, TreeMap::new));
      Iterator var4 = upgradesToVersionToUse.entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry upgradeToVersion = (Map.Entry)var4.next();
         LOG.debug("Upgrading '{}' stage to '{}' version", context.getStageInstance(), upgradeToVersion.getKey());
         ((UpgradeToVersion)upgradeToVersion.getValue()).upgrade(configs, context);
      }

      return configs;
   }

   public List upgrade(String library, String stageName, String stageInstance, int fromVersion, int toVersion, List configs) throws StageException {
      throw new UnsupportedOperationException("Use the new signature");
   }
}
