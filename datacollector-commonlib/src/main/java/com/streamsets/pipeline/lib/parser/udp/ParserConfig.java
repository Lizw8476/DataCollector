package com.streamsets.pipeline.lib.parser.udp;

import java.util.HashMap;
import java.util.Map;

public class ParserConfig {
   Map configs = new HashMap();

   public ParserConfig() {
   }

   public ParserConfig(ParserConfigKey key, Object value) {
      this.configs.put(key, value);
   }

   public ParserConfig(Map other) {
      this.configs.putAll(other);
   }

   public String getString(ParserConfigKey key) {
      return (String)this.configs.get(key);
   }

   public long getLong(ParserConfigKey key) {
      return (Long)this.configs.get(key);
   }

   public int getInteger(ParserConfigKey key) {
      return (Integer)this.configs.get(key);
   }

   public Boolean getBoolean(ParserConfigKey key) {
      return (Boolean)this.configs.get(key);
   }

   public Object get(ParserConfigKey key) {
      return this.configs.get(key);
   }

   public void putConfigs(Map other) {
      this.configs.putAll(other);
   }

   public void setConfigs(Map other) {
      this.configs.clear();
      this.putConfigs(other);
   }

   public void removeConfig(ParserConfigKey key) {
      this.configs.remove(key);
   }

   public void put(ParserConfigKey key, Object value) {
      this.configs.put(key, value);
   }
}
