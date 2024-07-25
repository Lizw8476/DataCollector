package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.lib.properties.PropertiesBackedEnum;
import java.util.Properties;

public enum JdbcUtilStatement implements PropertiesBackedEnum {
   GET_COLUMNS("GetColumns");

   private static final Properties properties = new Properties();
   private String property;
   private String value;

   public String statement() {
      return this.value();
   }

   private JdbcUtilStatement(String property) {
      this.property = property;
   }

   public Properties getProperties() {
      return properties;
   }

   public String getKey() {
      return this.property;
   }

   public void setKey(String key) {
   }

   public String getValue() {
      return this.value;
   }

   public void setValue(String value) {
      this.value = value;
   }

   // $FF: synthetic method
   private static JdbcUtilStatement[] $values() {
      return new JdbcUtilStatement[]{GET_COLUMNS};
   }
}
