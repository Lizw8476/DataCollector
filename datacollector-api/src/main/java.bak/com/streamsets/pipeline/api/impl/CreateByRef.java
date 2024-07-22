package com.streamsets.pipeline.api.impl;

import java.util.concurrent.Callable;

public class CreateByRef {
   private static final ThreadLocal BY_REF_TL = new ThreadLocal() {
      protected Boolean initialValue() {
         return Boolean.FALSE;
      }
   };

   private CreateByRef() {
   }

   public static boolean isByRef() {
      return BY_REF_TL.get() == Boolean.TRUE;
   }

   public static Object call(Callable callable) throws Exception {
      boolean alreadyByRef = BY_REF_TL.get() == Boolean.TRUE;

      Object var2;
      try {
         if (!alreadyByRef) {
            BY_REF_TL.set(Boolean.TRUE);
         }

         var2 = callable.call();
      } finally {
         if (!alreadyByRef) {
            BY_REF_TL.set(Boolean.FALSE);
         }

      }

      return var2;
   }
}
