package com.streamsets.pipeline.upgrader;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class IterateConfigListUpgraderAction extends UpgraderAction {
   private List actions = Collections.emptyList();

   public IterateConfigListUpgraderAction() {
      super(CONFIGS_WRAPPER);
   }

   public List getActions() {
      return this.actions;
   }

   public IterateConfigListUpgraderAction setActions(List actions) {
      this.actions = actions;
      return this;
   }

   @Override
   public void upgrade(StageUpgrader.Context context, Map originalConfigs, Object configs) {
      Utils.checkNotNull(this.getName(), "name");
      UpgraderAction.ConfigsAdapter wrapper = this.wrap(configs);
      UpgraderAction.ConfigsAdapter.Pair configsAdapter = wrapper.find(this.getName());
      if (configsAdapter == null) {
         throw new StageException(Errors.YAML_UPGRADER_03, new Object[]{this.getName()});
      } else {
         List<Map<String, Object>> listConfig = (List<Map<String, Object>>) configsAdapter.getValue();
         listConfig = listConfig == null ? Collections.emptyList() : listConfig;
         listConfig = listConfig.stream().map(HashMap::new).collect(Collectors.toList());
         Iterator var7 = listConfig.iterator();

         while(var7.hasNext()) {
            Map element = (Map)var7.next();
            Iterator var9 = this.getActions().iterator();

            while(var9.hasNext()) {
               UpgraderAction action = (UpgraderAction)var9.next();
               action.upgrade(context, originalConfigs, element);
            }
         }

         wrapper.set(this.getName(), listConfig);
      }
   }

   protected UpgraderAction replica() {
      IterateConfigListUpgraderAction action = new IterateConfigListUpgraderAction();
      List actions = new LinkedList();
      Iterator var3 = this.getActions().iterator();

      while(var3.hasNext()) {
         UpgraderAction upgrader = (UpgraderAction)var3.next();
         actions.add(upgrader.replica());
      }

      action.name = this.name;
      action.actions = actions;
      return action;
   }
}
