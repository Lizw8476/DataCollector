package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion;

import com.streamsets.pipeline.api.ext.json.JsonDelegate;
import com.streamsets.pipeline.api.ext.json.JsonRule;
import java.math.BigDecimal;
import java.util.Map;

public class BigDecimalDelegate implements JsonDelegate<BigDecimal> {
   private final JsonRule annotation;

   public BigDecimalDelegate(JsonRule annotation) {
      this.annotation = annotation;
   }

   public JsonRule annotation() {
      return this.annotation;
   }

   public String serialize(BigDecimal value, Map options) {
      return value == null ? null : value.toPlainString();
   }

   public BigDecimal deserialize(String value, Map options) {
      return value == null ? null : new BigDecimal(value);
   }
}
