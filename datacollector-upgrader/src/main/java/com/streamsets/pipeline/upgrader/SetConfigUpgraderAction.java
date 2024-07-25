package com.streamsets.pipeline.upgrader;

import com.streamsets.pipeline.api.StageUpgrader;
import java.util.Map;
import java.util.function.Function;

public class SetConfigUpgraderAction extends UpgraderAction {
   private String lookForName;
   private Object ifValueMatches = ".*";
   private Object value;
   private String elseName;
   private Object elseValue;
   private Boolean convertToInt;
   private Boolean convertToString;
   private Boolean convertToBoolean;

   public SetConfigUpgraderAction(Function wrapper) {
      super(wrapper);
      this.convertToInt = Boolean.FALSE;
      this.convertToString = Boolean.FALSE;
      this.convertToBoolean = Boolean.FALSE;
   }

   public Object getValue() {
      return this.value;
   }

   public SetConfigUpgraderAction setValue(Object value) {
      this.value = value;
      return this;
   }

   public String getLookForName() {
      return this.lookForName;
   }

   public SetConfigUpgraderAction setLookForName(String lookForName) {
      this.lookForName = lookForName;
      return this;
   }

   public Object getIfValueMatches() {
      return this.ifValueMatches;
   }

   public SetConfigUpgraderAction setIfValueMatches(Object ifValueMatches) {
      if (ifValueMatches != null) {
         this.ifValueMatches = ifValueMatches;
      }

      return this;
   }

   public String getElseName() {
      return this.elseName;
   }

   public SetConfigUpgraderAction setElseName(String elseName) {
      this.elseName = elseName;
      return this;
   }

   public Object getElseValue() {
      return this.elseValue;
   }

   public SetConfigUpgraderAction setElseValue(Object elseValue) {
      this.elseValue = elseValue;
      return this;
   }

   public Boolean getConvertToInt() {
      return Boolean.TRUE.equals(this.convertToInt);
   }

   public void setConvertToInt(Boolean convertToInt) {
      this.convertToInt = convertToInt == null ? Boolean.FALSE : convertToInt;
   }

   public Boolean getConvertToString() {
      return Boolean.TRUE.equals(this.convertToString);
   }

   public void setConvertToString(Boolean convertToString) {
      this.convertToString = convertToString == null ? Boolean.FALSE : convertToString;
   }

   public Boolean getConvertToBoolean() {
      return Boolean.TRUE.equals(this.convertToBoolean);
   }

   public void setConvertToBoolean(Boolean convertToBoolean) {
      this.convertToBoolean = convertToBoolean == null ? Boolean.FALSE : convertToBoolean;
   }

   public void upgrade(StageUpgrader.Context context, Map originalConfigs, Object configs) {
      if (this.getName() == null && this.getElseName() == null) {
         throw new NullPointerException("either name or elseName must be not null");
      } else if (this.getName() != null && this.getValue() == null) {
         throw new NullPointerException("value cannot be null when name is set");
      } else if (this.getElseName() != null && this.getElseValue() == null) {
         throw new NullPointerException("elseValue cannot be null when elseName is set");
      } else {
         UpgraderAction.ConfigsAdapter configsAdapter = this.wrap(configs);
         if (this.getLookForName() == null) {
            Object value = this.resolveValueIfEL(configsAdapter.toConfigMap(), this.getValue());
            if (this.getConvertToInt() && value instanceof String) {
               configsAdapter.set(this.getName(), Integer.valueOf(value.toString()));
            } else if (this.getConvertToString() && value != null) {
               configsAdapter.set(this.getName(), value.toString());
            } else if (this.getConvertToBoolean() && value != null) {
               configsAdapter.set(this.getName(), Boolean.parseBoolean(value.toString()));
            } else {
               configsAdapter.set(this.getName(), value);
            }
         } else {
            boolean configFound = this.existsConfigWithValue(this.getLookForName(), this.getIfValueMatches(), configsAdapter);
            if (this.getName() != null && configFound) {
               configsAdapter.set(this.getName(), this.resolveValueIfEL(configsAdapter.toConfigMap(), this.getValue()));
            } else if (this.getElseName() != null && !configFound) {
               configsAdapter.set(this.getElseName(), this.resolveValueIfEL(configsAdapter.toConfigMap(), this.getElseValue()));
            }
         }

      }
   }

   protected UpgraderAction replica() {
      SetConfigUpgraderAction action = new SetConfigUpgraderAction(this.wrapper);
      action.name = this.name;
      action.lookForName = this.lookForName;
      action.ifValueMatches = this.ifValueMatches;
      action.value = this.value;
      action.elseName = this.elseName;
      action.elseValue = this.elseValue;
      action.convertToInt = this.convertToInt;
      action.convertToString = this.convertToString;
      action.convertToBoolean = this.convertToBoolean;
      return action;
   }
}
