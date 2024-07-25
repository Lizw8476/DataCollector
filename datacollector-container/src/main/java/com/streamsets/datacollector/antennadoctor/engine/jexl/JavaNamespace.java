package com.streamsets.datacollector.antennadoctor.engine.jexl;

public class JavaNamespace {
   public static boolean hasClass(ClassLoader cl, String name) {
      try {
         Class x = cl.loadClass(name);
         return x != null;
      } catch (ClassNotFoundException var3) {
         return false;
      }
   }
}
