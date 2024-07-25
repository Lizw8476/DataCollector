package com.streamsets.datacollector.config;

import java.util.Collections;

public enum ModelType {
   FIELD_SELECTOR_MULTI_VALUE(new NopDefaultPreparer()),
   FIELD_SELECTOR(new NopDefaultPreparer()),
   VALUE_CHOOSER(new NopDefaultPreparer()),
   MULTI_VALUE_CHOOSER(new NopDefaultPreparer()),
   PREDICATE(new EmptyMapDefaultPreparer()),
   LIST_BEAN(new EmptyListDefaultPreparer());

   private final DefaultPreparer defaultPreparer;

   private ModelType(DefaultPreparer defaultPreparer) {
      this.defaultPreparer = defaultPreparer;
   }

   public Object prepareDefault(Object defaultValue) {
      return this.defaultPreparer.prepare(defaultValue);
   }

   // $FF: synthetic method
   private static ModelType[] $values() {
      return new ModelType[]{FIELD_SELECTOR_MULTI_VALUE, FIELD_SELECTOR, VALUE_CHOOSER, MULTI_VALUE_CHOOSER, PREDICATE, LIST_BEAN};
   }

   private interface DefaultPreparer {
      Object prepare(Object var1);
   }

   private static class NopDefaultPreparer implements DefaultPreparer {
      private NopDefaultPreparer() {
      }

      public Object prepare(Object defaultValue) {
         return defaultValue;
      }

      // $FF: synthetic method
      NopDefaultPreparer(Object x0) {
         this();
      }
   }

   private static class EmptyMapDefaultPreparer implements DefaultPreparer {
      private EmptyMapDefaultPreparer() {
      }

      public Object prepare(Object defaultValue) {
         return Collections.emptyMap();
      }

      // $FF: synthetic method
      EmptyMapDefaultPreparer(Object x0) {
         this();
      }
   }

   private static class EmptyListDefaultPreparer implements DefaultPreparer {
      private EmptyListDefaultPreparer() {
      }

      public Object prepare(Object defaultValue) {
         return defaultValue == null ? null : Collections.emptyList();
      }

      // $FF: synthetic method
      EmptyListDefaultPreparer(Object x0) {
         this();
      }
   }
}
