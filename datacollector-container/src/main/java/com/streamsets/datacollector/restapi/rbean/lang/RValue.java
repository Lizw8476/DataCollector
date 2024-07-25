package com.streamsets.datacollector.restapi.rbean.lang;

public abstract class RValue<V extends RValue, T> extends RType<V> {
   private final Type type;
   private T value;
   private boolean scrubbed;

   public RValue(Type type) {
      this.type = type;
   }

   public RValue(Type type, T value) {
      this.type = type;
      this.value = value;
   }

   public Type getType() {
      return this.type;
   }

   public T getValue() {
      return this.value;
   }

   public V setValue(T value) {
      if (!this.scrubbed) {
         this.value = value;
      }

      return (V) this;
   }

   public boolean isScrubbed() {
      return this.scrubbed;
   }

   public V setScrubbed(boolean scrubbed) {
      this.scrubbed = scrubbed;
      if (scrubbed) {
         this.value = null;
      }

      return (V) this;
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         RValue<V, ?> rValue = (RValue<V, ?>) o;
         return this.getValue() != null ? this.getValue().equals(rValue.getValue()) : rValue.getValue() == null;
      } else {
         return false;
      }
   }

   public int hashCode() {
      return this.getValue() != null ? this.getValue().hashCode() : 0;
   }

   public String toString() {
      return this.getClass().getSimpleName() + "{ value=" + this.getValue() + '}';
   }
}
