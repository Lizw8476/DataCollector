package com.streamsets.pipeline.upgrader;

import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Iterator;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RemoveConfigUpgraderAction extends UpgraderAction {
   private String namePattern;

   public RemoveConfigUpgraderAction(Function wrapper) {
      super(wrapper);
   }

   public String getNamePattern() {
      return this.namePattern;
   }

   public RemoveConfigUpgraderAction setNamePattern(String namePattern) {
      this.namePattern = namePattern;
      return this;
   }

   public void upgrade(StageUpgrader.Context context, Map originalConfigs, Object configs) {
      Utils.checkNotNull(this.getNamePattern(), "namePattern");
      Pattern pattern = Pattern.compile(this.getNamePattern());
      UpgraderAction.ConfigsAdapter configsAdapter = this.wrap(configs);
      Iterator iterator = configsAdapter.iterator();

      while(iterator.hasNext()) {
         UpgraderAction.ConfigsAdapter.Pair config = (UpgraderAction.ConfigsAdapter.Pair)iterator.next();
         Matcher matcher = pattern.matcher(config.getName());
         if (matcher.matches()) {
            configsAdapter.remove(config.getName());
         }
      }

   }

   protected UpgraderAction replica() {
      RemoveConfigUpgraderAction action = new RemoveConfigUpgraderAction(this.wrapper);
      action.name = this.name;
      action.namePattern = this.namePattern;
      return action;
   }
}
