package com.streamsets.pipeline.upgrader;

import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class StringMapConfigPutUpgraderAction extends UpgraderAction {
   private String lookForName;
   private Object ifValueMatches = ".*";
   private String key;
   private Object value;

   public StringMapConfigPutUpgraderAction(Function wrapper) {
      super(wrapper);
   }

   public String getKey() {
      return this.key;
   }

   public StringMapConfigPutUpgraderAction setKey(String key) {
      this.key = key;
      return this;
   }

   public Object getValue() {
      return this.value;
   }

   public StringMapConfigPutUpgraderAction setValue(Object value) {
      this.value = value;
      return this;
   }

   public String getLookForName() {
      return this.lookForName;
   }

   public StringMapConfigPutUpgraderAction setLookForName(String lookForName) {
      this.lookForName = lookForName;
      return this;
   }

   public Object getIfValueMatches() {
      return this.ifValueMatches;
   }

   public StringMapConfigPutUpgraderAction setIfValueMatches(Object ifValueMatches) {
      if (ifValueMatches != null) {
         this.ifValueMatches = ifValueMatches;
      }

      return this;
   }

   public void upgrade(StageUpgrader.Context context, Map originalConfigs, Object configs) {
      Utils.checkNotNull(this.getName(), "name");
      Utils.checkNotNull(this.getKey(), "key");
      Utils.checkNotNull(this.getValue(), "value");
      UpgraderAction.ConfigsAdapter configsAdapter = this.wrap(configs);
      UpgraderAction.ConfigsAdapter.Pair pair = configsAdapter.find(this.getName());
      boolean configFound = true;
      if (this.getLookForName() != null) {
         configFound = this.existsConfigWithValue(this.getLookForName(), this.getIfValueMatches(), configsAdapter);
      }

      if (pair != null && configFound) {
         List entries = (List)pair.getValue();
         entries = entries == null ? new ArrayList() : entries;
         int entryIdx = this.findInListMap(entries);
         Map entry = new HashMap();
         entry.put("key", this.key);
         entry.put("value", this.value);
         if (entryIdx == -1) {
            entries.add(entry);
         } else {
            entries.set(entryIdx, entry);
         }

         configsAdapter.set(this.getName(), entries);
      }

   }

   int findInListMap(List listMap) {
      for(int i = 0; i < listMap.size(); ++i) {
         if (((Map)listMap.get(i)).get("key").equals(this.key)) {
            return i;
         }
      }

      return -1;
   }

   protected UpgraderAction replica() {
      StringMapConfigPutUpgraderAction action = new StringMapConfigPutUpgraderAction(this.wrapper);
      action.name = this.name;
      action.lookForName = this.lookForName;
      action.ifValueMatches = this.ifValueMatches;
      action.key = this.key;
      action.value = this.value;
      return action;
   }
}
