package com.streamsets.pipeline.stage.processor.kv.redis;

import com.streamsets.pipeline.lib.redis.DataType;
import java.util.Objects;

public class LookupValue {
   private DataType type;
   private Object value;

   public LookupValue(Object value, DataType type) {
      this.value = value;
      this.type = type;
   }

   public DataType getType() {
      return this.type;
   }

   public Object getValue() {
      return this.value;
   }

   public boolean equals(Object other) {
      boolean result = false;
      if (other instanceof LookupValue) {
         LookupValue that = (LookupValue)other;
         result = this.type.equals(that.getType()) && (this.value == null && that.getValue() == null || this.value.equals(that.getValue()));
      }

      return result;
   }

   public int hashCode() {
      return Objects.hash(new Object[]{this.type, this.value});
   }
}
