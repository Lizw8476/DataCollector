package com.streamsets.pipeline.api.ext.json;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public interface JsonDelegate {
   JsonRule annotation();

   String serialize(Object var1, Map var2);

   Object deserialize(String var1, Map var2);

   default List getParameters() {
      List parameters = new ArrayList();
      JsonRuleParameter[] var2 = this.annotation().parameters();
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         JsonRuleParameter parameter = var2[var4];
         parameters.add(parameter.name());
      }

      return parameters;
   }

   default Object findOption(Map options, String name) {
      Object option = null;
      JsonRuleParameter[] var4 = this.annotation().parameters();
      int var5 = var4.length;

      for(int var6 = 0; var6 < var5; ++var6) {
         JsonRuleParameter parameter = var4[var6];
         if (parameter.key().equals(name)) {
            option = options.get(parameter.name());
            break;
         }
      }

      return option;
   }

   default String getPattern(Map options) {
      Object option = this.findOption(options, "pattern");
      return option == null ? null : (String)option;
   }

   default boolean isEmpty(String string) {
      return string == null || string.trim().length() == 0;
   }

   public abstract static class Parameters {
      public static final String PATTERN = "pattern";
   }
}
