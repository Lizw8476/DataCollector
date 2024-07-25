package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion;

import java.util.HashMap;
import java.util.Map;
import org.apache.commons.lang3.text.StrSubstitutor;

public class QueryBuilder {
   public static final String MARKER = ":";
   public static final String LEFT = "(";
   public static final String RIGHT = ")";
   public static final String PREFIX = ":(";
   public static final String SUFFIX = ")";
   private String query;
   private final Map bindings = new HashMap();

   public QueryBuilder query(String query) {
      this.query = query;
      return this;
   }

   public QueryBuilder bind(String name, String value) {
      this.bindings.put(name, value);
      return this;
   }

   public String build() {
      StrSubstitutor strSubstitutor = new StrSubstitutor(this.bindings, ":(", ")");
      return strSubstitutor.replace(this.query);
   }
}
