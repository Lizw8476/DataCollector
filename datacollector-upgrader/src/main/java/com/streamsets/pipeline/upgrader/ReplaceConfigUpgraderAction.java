package com.streamsets.pipeline.upgrader;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ReplaceConfigUpgraderAction extends UpgraderAction {
   public static final String MATCHES_ALL = ".*";
   public static final String DEFAULT_TOKEN = "$$";
   private Object ifOldValueMatches = ".*";
   private String tokenForOldValue = "$$";
   private Object newValue;
   private Integer newValueFromMatchIndex;
   private Object elseNewValue;

   public ReplaceConfigUpgraderAction(Function wrapper) {
      super(wrapper);
   }

   public Object getIfOldValueMatches() {
      return this.ifOldValueMatches;
   }

   public ReplaceConfigUpgraderAction setIfOldValueMatches(Object ifOldValueMatches) {
      if (ifOldValueMatches != null) {
         this.ifOldValueMatches = ifOldValueMatches;
      }

      return this;
   }

   public String getTokenForOldValue() {
      return this.tokenForOldValue;
   }

   public ReplaceConfigUpgraderAction setTokenForOldValue(String tokenForOldValue) {
      if (tokenForOldValue != null) {
         this.tokenForOldValue = tokenForOldValue;
      }

      return this;
   }

   public Object getNewValue() {
      return this.newValue;
   }

   public ReplaceConfigUpgraderAction setNewValue(Object newValue) {
      this.newValue = newValue;
      return this;
   }

   public ReplaceConfigUpgraderAction setNewValueFromMatchIndex(Object matchIndex) {
      if (matchIndex instanceof Integer) {
         this.newValueFromMatchIndex = (Integer)matchIndex;
         return this;
      } else {
         throw new StageException(Errors.YAML_UPGRADER_14, new Object[]{matchIndex});
      }
   }

   public Object getElseNewValue() {
      return this.elseNewValue;
   }

   public ReplaceConfigUpgraderAction setElseNewValue(Object elseNewValue) {
      this.elseNewValue = elseNewValue;
      return this;
   }

   protected Object getNewValue(Map originalConfigs, Object oldValue, Object newValue) {
      Object value = newValue;
      if (newValue instanceof String) {
         String newValueStr = (String)newValue;
         if (newValueStr.contains(this.tokenForOldValue)) {
            if (!(oldValue instanceof String)) {
               throw new StageException(Errors.YAML_UPGRADER_05, new Object[]{this.getName()});
            }

            value = newValueStr.replace(this.tokenForOldValue, (String)oldValue);
         }

         value = this.resolveValueIfEL(originalConfigs, value);
      }

      return value;
   }

   protected Object getNewValueFromMatchIndex(UpgraderAction.ConfigsAdapter.Pair config) {
      Pattern pattern = Pattern.compile(this.getIfOldValueMatches().toString());
      Matcher match = pattern.matcher(config.getValue().toString());
      if (match.matches()) {
         try {
            this.newValue = match.group(this.newValueFromMatchIndex);
         } catch (IndexOutOfBoundsException var5) {
            return this.elseNewValue;
         }

         return this.newValue;
      } else {
         return this.elseNewValue;
      }
   }

   public void upgrade(StageUpgrader.Context context, Map originalConfigs, Object configs) {
      Utils.checkNotNull(this.getName(), "name");
      if (this.newValue != null && this.newValueFromMatchIndex != null) {
         throw new StageException(Errors.YAML_UPGRADER_15, new Object[]{this.getName(), this.newValue, this.newValueFromMatchIndex});
      } else if (this.newValue == null && this.newValueFromMatchIndex == null) {
         throw new StageException(Errors.YAML_UPGRADER_16, new Object[]{this.getName(), this.newValue, this.newValueFromMatchIndex});
      } else {
         UpgraderAction.ConfigsAdapter configsAdapter = this.wrap(configs);
         UpgraderAction.ConfigsAdapter.Pair config = configsAdapter.find(this.getName());
         if (config != null) {
            if (".*".equals(this.getIfOldValueMatches())) {
               configsAdapter.set(this.getName(), this.getNewValue(originalConfigs, config.getValue(), this.getNewValue()));
            } else {
               boolean matches;
               if (config.getValue() instanceof String) {
                  Pattern pattern = Pattern.compile(this.getIfOldValueMatches().toString());
                  matches = pattern.matcher(config.getValue().toString()).matches();
               } else {
                  matches = config.getValue().equals(this.getIfOldValueMatches());
               }

               if (matches && this.newValueFromMatchIndex == null) {
                  configsAdapter.set(this.getName(), this.getNewValue(originalConfigs, config.getValue(), this.getNewValue()));
               } else if (matches && this.newValueFromMatchIndex != null) {
                  configsAdapter.set(this.getName(), this.getNewValueFromMatchIndex(config));
               } else if (this.getElseNewValue() != null) {
                  configsAdapter.set(this.getName(), this.getNewValue(originalConfigs, config.getValue(), this.getElseNewValue()));
               }
            }
         }

      }
   }

   protected UpgraderAction replica() {
      ReplaceConfigUpgraderAction action = new ReplaceConfigUpgraderAction(this.wrapper);
      action.name = this.name;
      action.ifOldValueMatches = this.ifOldValueMatches;
      action.tokenForOldValue = this.tokenForOldValue;
      action.newValue = this.newValue;
      action.newValueFromMatchIndex = this.newValueFromMatchIndex;
      action.elseNewValue = this.elseNewValue;
      return action;
   }
}
