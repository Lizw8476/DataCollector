package com.streamsets.pipeline.upgrader;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageUpgrader;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class UpgradeToVersion {
   List actions = Collections.emptyList();

   public List getActions() {
      return this.actions;
   }

   public UpgradeToVersion setActions(List actions) {
      this.actions = actions;
      return this;
   }

   public void upgrade(List configs, StageUpgrader.Context context) {
      Map originalConfigs = new HashMap();
      Iterator var4 = configs.iterator();

      while(var4.hasNext()) {
         Config config = (Config)var4.next();
         originalConfigs.put(config.getName(), config.getValue());
      }

      var4 = this.actions.iterator();

      while(var4.hasNext()) {
         UpgraderAction action = (UpgraderAction)var4.next();
         action.replica().upgrade(context, originalConfigs, configs);
      }

   }
}
