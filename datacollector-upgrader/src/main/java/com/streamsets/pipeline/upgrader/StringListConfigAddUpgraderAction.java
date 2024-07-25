package com.streamsets.pipeline.upgrader;

import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class StringListConfigAddUpgraderAction extends UpgraderAction {
   private String lookForName;
   private Object ifValueMatches = ".*";
   private String value;

   public StringListConfigAddUpgraderAction(Function wrapper) {
      super(wrapper);
   }

   public String getValue() {
      return this.value;
   }

   public StringListConfigAddUpgraderAction setValue(String value) {
      this.value = value;
      return this;
   }

   public String getLookForName() {
      return this.lookForName;
   }

   public StringListConfigAddUpgraderAction setLookForName(String lookForName) {
      this.lookForName = lookForName;
      return this;
   }

   public Object getIfValueMatches() {
      return this.ifValueMatches;
   }

   public StringListConfigAddUpgraderAction setIfValueMatches(Object ifValueMatches) {
      if (ifValueMatches != null) {
         this.ifValueMatches = ifValueMatches;
      }

      return this;
   }

   public void upgrade(StageUpgrader.Context context, Map originalConfigs, Object configs) {
      Utils.checkNotNull(this.getName(), "name");
      Utils.checkNotNull(this.getValue(), "value");
      UpgraderAction.ConfigsAdapter configsAdapter = this.wrap(configs);
      UpgraderAction.ConfigsAdapter.Pair pair = configsAdapter.find(this.getName());
      boolean configFound = true;
      if (this.getLookForName() != null) {
         configFound = this.existsConfigWithValue(this.getLookForName(), this.getIfValueMatches(), configsAdapter);
      }

      if (configFound) {
         List entries = pair == null ? new ArrayList() : (List)pair.getValue();
         entries = entries == null ? new ArrayList() : entries;
         entries.add(this.resolveValueIfEL(originalConfigs, this.value).toString());
         configsAdapter.set(this.getName(), entries);
      }

   }

   protected UpgraderAction replica() {
      StringListConfigAddUpgraderAction action = new StringListConfigAddUpgraderAction(this.wrapper);
      action.name = this.name;
      action.lookForName = this.lookForName;
      action.ifValueMatches = this.ifValueMatches;
      action.value = this.value;
      return action;
   }
}
