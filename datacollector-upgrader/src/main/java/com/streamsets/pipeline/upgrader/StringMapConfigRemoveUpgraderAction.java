package com.streamsets.pipeline.upgrader;

import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class StringMapConfigRemoveUpgraderAction extends UpgraderAction {
   private String lookForName;
   private Object ifValueMatches = ".*";
   private String key;
   private Object value;

   public StringMapConfigRemoveUpgraderAction(Function wrapper) {
      super(wrapper);
   }

   public String getKey() {
      return this.key;
   }

   public StringMapConfigRemoveUpgraderAction setKey(String key) {
      this.key = key;
      return this;
   }

   public Object getValue() {
      return this.value;
   }

   public StringMapConfigRemoveUpgraderAction setValue(Object value) {
      this.value = value;
      return this;
   }

   public String getLookForName() {
      return this.lookForName;
   }

   public StringMapConfigRemoveUpgraderAction setLookForName(String lookForName) {
      this.lookForName = lookForName;
      return this;
   }

   public Object getIfValueMatches() {
      return this.ifValueMatches;
   }

   public StringMapConfigRemoveUpgraderAction setIfValueMatches(Object ifValueMatches) {
      if (ifValueMatches != null) {
         this.ifValueMatches = ifValueMatches;
      }

      return this;
   }

   public void upgrade(StageUpgrader.Context context, Map originalConfigs, Object configs) {
      Utils.checkNotNull(this.getName(), "name");
      Utils.checkArgument(this.getKey() != null || this.getValue() != null, "key and value cannot be both NULL");
      UpgraderAction.ConfigsAdapter configsAdapter = this.wrap(configs);
      UpgraderAction.ConfigsAdapter.Pair pair = configsAdapter.find(this.getName());
      boolean configFound = true;
      if (this.getLookForName() != null) {
         configFound = this.existsConfigWithValue(this.getLookForName(), this.getIfValueMatches(), configsAdapter);
      }

      if (pair != null && configFound) {
         List entries = (List)pair.getValue();
         entries = entries == null ? new ArrayList() : entries;
         Iterator iterator = entries.iterator();

         while(iterator.hasNext()) {
            Map entry = (Map)iterator.next();
            if (this.getKey() != null && this.getKey().equals(entry.get("key"))) {
               iterator.remove();
            }

            if (this.getValue() != null && this.getValue().equals(entry.get("value"))) {
               iterator.remove();
            }
         }

         configsAdapter.set(this.getName(), entries);
      }

   }

   protected UpgraderAction replica() {
      StringMapConfigRemoveUpgraderAction action = new StringMapConfigRemoveUpgraderAction(this.wrapper);
      action.name = this.name;
      action.lookForName = this.lookForName;
      action.ifValueMatches = this.ifValueMatches;
      action.key = this.key;
      action.value = this.value;
      return action;
   }
}
