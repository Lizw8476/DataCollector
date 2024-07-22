package com.streamsets.pipeline.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.Collections;
import java.util.List;

@Retention(RetentionPolicy.RUNTIME)
@java.lang.annotation.Target({ElementType.TYPE})
public @interface ConnectionDef {
   String label();

   String type();

   String description();

   int version();

   String upgraderDef();

   ConnectionEngine[] supportedEngines();

   public static class Constants {
      public static final String CONNECTION_SELECT_MANUAL = "MANUAL";

      public static class ConnectionChooserValues implements ChooserValues {
         private static final List VALUES = Collections.singletonList("MANUAL");
         private static final List LABELS = Collections.singletonList("None");

         public String getResourceBundle() {
            return null;
         }

         public List getValues() {
            return VALUES;
         }

         public List getLabels() {
            return LABELS;
         }
      }
   }
}
