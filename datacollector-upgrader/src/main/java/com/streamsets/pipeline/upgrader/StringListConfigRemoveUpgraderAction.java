package com.streamsets.pipeline.upgrader;

import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class StringListConfigRemoveUpgraderAction extends UpgraderAction {
   private String lookForName;
   private Object ifValueMatches = ".*";
   private String value;

   public StringListConfigRemoveUpgraderAction(Function wrapper) {
      super(wrapper);
   }

   public String getValue() {
      return this.value;
   }

   public StringListConfigRemoveUpgraderAction setValue(String value) {
      this.value = value;
      return this;
   }

   public String getLookForName() {
      return this.lookForName;
   }

   public StringListConfigRemoveUpgraderAction setLookForName(String lookForName) {
      this.lookForName = lookForName;
      return this;
   }

   public Object getIfValueMatches() {
      return this.ifValueMatches;
   }

   public StringListConfigRemoveUpgraderAction setIfValueMatches(Object ifValueMatches) {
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

      if (pair != null && configFound) {
         List entries = (List)pair.getValue();
         entries = entries == null ? new ArrayList() : new ArrayList(entries);
         entries.remove(this.getValue());
         configsAdapter.set(this.getName(), entries);
      }

   }

   protected UpgraderAction replica() {
      StringListConfigRemoveUpgraderAction action = new StringListConfigRemoveUpgraderAction(this.wrapper);
      action.name = this.name;
      action.lookForName = this.lookForName;
      action.ifValueMatches = this.ifValueMatches;
      action.value = this.value;
      return action;
   }
}
