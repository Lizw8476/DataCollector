package com.streamsets.pipeline.upgrader;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RegisterServiceAction extends UpgraderAction {
   private String service;
   private String existingConfigsPattern;

   public RegisterServiceAction(Function wrapper) {
      super(wrapper);
   }

   public void setService(String service) {
      this.service = service;
   }

   public void setExistingConfigsPattern(String existingConfigsPattern) {
      this.existingConfigsPattern = existingConfigsPattern;
   }

   public void upgrade(StageUpgrader.Context context, Map originalConfigs, Object configs) {
      List serviceConfigs = new ArrayList();
      if (this.existingConfigsPattern != null && !this.existingConfigsPattern.isEmpty()) {
         Pattern pattern = Pattern.compile(this.existingConfigsPattern);
         UpgraderAction.ConfigsAdapter configsAdapter = this.wrap(configs);
         Iterator iterator = configsAdapter.iterator();

         while(iterator.hasNext()) {
            UpgraderAction.ConfigsAdapter.Pair config = (UpgraderAction.ConfigsAdapter.Pair)iterator.next();
            Matcher matcher = pattern.matcher(config.getName());
            if (matcher.matches()) {
               UpgraderAction.ConfigsAdapter.Pair pair = configsAdapter.remove(config.getName());
               serviceConfigs.add(new Config(matcher.group(1), pair.getValue()));
            }
         }
      }

      try {
         context.registerService(Thread.currentThread().getContextClassLoader().loadClass(this.service), serviceConfigs);
      } catch (ClassNotFoundException var11) {
         throw new StageException(Errors.YAML_UPGRADER_12, new Object[]{this.service});
      }
   }

   protected UpgraderAction replica() {
      RegisterServiceAction action = new RegisterServiceAction(this.wrapper);
      action.name = this.name;
      action.service = this.service;
      action.existingConfigsPattern = this.existingConfigsPattern;
      return action;
   }
}
