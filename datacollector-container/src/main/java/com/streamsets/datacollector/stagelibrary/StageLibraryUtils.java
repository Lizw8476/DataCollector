package com.streamsets.datacollector.stagelibrary;

import com.streamsets.pipeline.api.impl.LocalizableMessage;
import java.lang.reflect.Method;

public class StageLibraryUtils {
   private static final String LIBRARY_RB = "data-collector-library-bundle";

   private StageLibraryUtils() {
   }

   public static String getLibraryName(ClassLoader cl) {
      String name;
      try {
         Method method = cl.getClass().getMethod("getName");
         name = (String)method.invoke(cl);
      } catch (NoSuchMethodException var3) {
         name = "default";
      } catch (Exception var4) {
         throw new RuntimeException(var4);
      }

      return name;
   }

   public static String getLibraryType(ClassLoader cl) {
      String name = null;

      try {
         Method method = cl.getClass().getMethod("getType");
         method.setAccessible(true);
         name = (String)method.invoke(cl);
      } catch (NoSuchMethodException var3) {
      } catch (Exception var4) {
         throw new RuntimeException(var4);
      }

      return name;
   }

   public static String getLibraryLabel(ClassLoader cl) {
      String label = getLibraryName(cl);
      LocalizableMessage lm = new LocalizableMessage(cl, "data-collector-library-bundle", "library.name", label, new Object[0]);
      return lm.getLocalized();
   }
}
