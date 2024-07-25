package com.streamsets.pipeline.api.impl;

import java.util.Locale;

public abstract class LocaleInContext {
   private static final ThreadLocal LOCALE_TL = new ThreadLocal() {
      protected Locale initialValue() {
         return Locale.getDefault();
      }
   };

   private LocaleInContext() {
   }

   public static void set(Locale locale) {
      LOCALE_TL.set(locale != null ? locale : Locale.getDefault());
   }

   public static Locale get() {
      return (Locale)LOCALE_TL.get();
   }
}
