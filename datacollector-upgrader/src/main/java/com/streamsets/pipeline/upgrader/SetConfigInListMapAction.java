package com.streamsets.pipeline.upgrader;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class SetConfigInListMapAction extends UpgraderAction {
   private String lookForName;
   private Object ifValueMatches = ".*";
   private String value;
   private String listName;

   public SetConfigInListMapAction(Function wrapper) {
      super(wrapper);
   }

   public void upgrade(StageUpgrader.Context context, Map originalConfigs, Object configs) {
      Utils.checkNotNull(this.getName(), "name");
      Utils.checkNotNull(this.getListName(), "listName");
      Utils.checkNotNull(this.getValue(), "value");
      UpgraderAction.ConfigsAdapter configsAdapter = this.wrap(configs);
      UpgraderAction.ConfigsAdapter.Pair configList = configsAdapter.find(this.getListName());
      if (configList == null) {
         throw new StageException(Errors.YAML_UPGRADER_03, new Object[]{this.getListName()});
      } else {
         Object resolved = this.resolveValueIfEL(configsAdapter.toConfigMap(), this.value);
         List listConfig = (List)configList.getValue();
         boolean enabled = true;
         if (this.getLookForName() != null) {
            enabled = this.existsConfigWithValue(this.getLookForName(), this.getIfValueMatches(), configsAdapter);
         }

         if (enabled) {
            Iterator var9 = listConfig.iterator();

            while(var9.hasNext()) {
               Map config = (Map)var9.next();
               config.put(this.getName(), resolved);
            }
         }

      }
   }

   public String getValue() {
      return this.value;
   }

   public SetConfigInListMapAction setValue(String value) {
      this.value = value;
      return this;
   }

   public String getListName() {
      return this.listName;
   }

   public SetConfigInListMapAction setListName(String listName) {
      this.listName = listName;
      return this;
   }

   public String getLookForName() {
      return this.lookForName;
   }

   public SetConfigInListMapAction setLookForName(String lookForName) {
      this.lookForName = lookForName;
      return this;
   }

   public Object getIfValueMatches() {
      return this.ifValueMatches;
   }

   public SetConfigInListMapAction setIfValueMatches(Object ifValueMatches) {
      if (ifValueMatches != null) {
         this.ifValueMatches = ifValueMatches;
      }

      return this;
   }

   protected UpgraderAction replica() {
      SetConfigInListMapAction action = new SetConfigInListMapAction(this.wrapper);
      action.name = this.name;
      action.listName = this.listName;
      action.value = this.value;
      action.lookForName = this.lookForName;
      action.ifValueMatches = this.ifValueMatches;
      return action;
   }
}
