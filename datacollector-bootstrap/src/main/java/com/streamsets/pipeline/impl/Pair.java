package com.streamsets.pipeline.impl;

import java.util.Map;

public class Pair implements Map.Entry {
   private Object key;
   private Object value;

   public Pair(Object key, Object value) {
      this.key = key;
      this.value = value;
   }

   public Object getKey() {
      return this.key;
   }

   public Object getValue() {
      return this.value;
   }

   public Object setValue(Object value) {
      throw new UnsupportedOperationException();
   }
}
