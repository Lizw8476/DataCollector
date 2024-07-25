package com.streamsets.pipeline;

import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

public class SystemPackage {
   private final List<String> packages;

   public SystemPackage(String[] packages) {
      this(Arrays.asList(packages));
   }

   public SystemPackage(List<String> packages) {
      this.packages = packages;
   }

   public boolean isSystem(String packageName) {
      return isSystemClass(packageName, this.packages);
   }

   private static boolean isSystemClass(String name, List packageList) {
      boolean result = false;
      if (packageList != null) {
         String canonicalName = ClassLoaderUtil.canonicalizeClassOrResource(name);
         Iterator var4 = packageList.iterator();

         while(true) {
            String c;
            boolean shouldInclude;
            do {
               do {
                  if (!var4.hasNext()) {
                     return result;
                  }

                  c = (String)var4.next();
                  shouldInclude = true;
                  if (c.startsWith("-")) {
                     c = c.substring(1);
                     shouldInclude = false;
                  }
               } while(!canonicalName.startsWith(c));
            } while(!c.endsWith(".") && canonicalName.length() != c.length() && (canonicalName.length() <= c.length() || canonicalName.charAt(c.length()) != '$'));

            if (!shouldInclude) {
               return false;
            }

            result = true;
         }
      } else {
         return result;
      }
   }
}
