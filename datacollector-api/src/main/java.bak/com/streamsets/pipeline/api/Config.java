package com.streamsets.pipeline.api;

import com.streamsets.pipeline.api.impl.Utils;

public class Config {
   private final String name;
   private final Object value;

   public Config(String name, Object value) {
      this.name = name;
      this.value = value;
   }

   public String getName() {
      return this.name;
   }

   public Object getValue() {
      return this.value;
   }

   public String toString() {
      return Utils.format("Config[name='{}' value='{}']", this.getName(), this.getValue());
   }
}
