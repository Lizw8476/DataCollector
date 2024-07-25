package com.streamsets.pipeline;

import java.io.FileInputStream;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class ApplicationPackage {
   private static final String MACOS_JAVA_EXTENSIONS_DIR = "/System/Library/Java/Extensions/";
   private static final String JAVA_HOME;
   private static final String STREAMSETS_PACKAGE = "com.streamsets";
   private static final String CLASS_FILE_SUFFIX = ".class";
   private static final String JAR_FILE_SUFFIX = ".jar";
   private static final Map instances;
   private final SortedSet packages;
   private final int lengthOfSmallestPackage;
   private int operationCount;

   public ApplicationPackage(ClassLoader cl) {
      this(findApplicationPackageNames(cl));
   }

   public ApplicationPackage(SortedSet packages) {
      this.packages = packages;
      this.operationCount = 0;
      int lengthOfSmallestPackage = Integer.MAX_VALUE;

      String packageName;
      for(Iterator var3 = packages.iterator(); var3.hasNext(); lengthOfSmallestPackage = Math.min(packageName.length(), lengthOfSmallestPackage)) {
         packageName = (String)var3.next();
      }

      this.lengthOfSmallestPackage = lengthOfSmallestPackage;
   }

   public String toString() {
      return "ApplicationPackage{packages=" + this.packages + ", lengthOfSmallestPackage=" + this.lengthOfSmallestPackage + '}';
   }

   public boolean isApplication(String packageName) {
      if (packageName.isEmpty()) {
         return false;
      } else {
         String canonicalName = ClassLoaderUtil.canonicalizeClassOrResource(packageName);
         String from;
         if (canonicalName.length() > this.lengthOfSmallestPackage) {
            from = canonicalName.substring(0, this.lengthOfSmallestPackage - 1);
         } else {
            if (this.lengthOfSmallestPackage == Integer.MAX_VALUE) {
               return false;
            }

            from = canonicalName.substring(0, 1);
         }

         Iterator var4 = this.packages.subSet(from, canonicalName).iterator();

         String otherPackageName;
         do {
            if (!var4.hasNext()) {
               return false;
            }

            otherPackageName = (String)var4.next();
            ++this.operationCount;
         } while(!canonicalName.startsWith(otherPackageName));

         return true;
      }
   }

   public int getOperationCount() {
      return this.operationCount;
   }

   public static synchronized ApplicationPackage get(ClassLoader cl) {
      ApplicationPackage result = (ApplicationPackage)instances.get(cl);
      if (result == null) {
         result = new ApplicationPackage(cl);
         instances.put(cl, result);
      }

      return result;
   }

   private static SortedSet findApplicationPackageNames(ClassLoader cl) {
      SortedSet<String> packages = new TreeSet();
      if (!(cl instanceof URLClassLoader)) {
         String pathSeparator = System.getProperty("path.separator");
         String[] classPathEntries = System.getProperty("java.class.path").split(pathSeparator);
         String[] var20 = classPathEntries;
         int var21 = classPathEntries.length;

         for(int var22 = 0; var22 < var21; ++var22) {
            String path = var20[var22];
            if (!path.startsWith(JAVA_HOME) && !path.startsWith("/System/Library/Java/Extensions/") && path.endsWith(".jar")) {
               try {
                  ZipInputStream zip = new ZipInputStream(new FileInputStream(path));

                  try {
                     filterPackageNames(packages, zip);
                  } catch (Throwable var12) {
                     try {
                        zip.close();
                     } catch (Throwable var11) {
                        var12.addSuppressed(var11);
                     }

                     throw var12;
                  }

                  zip.close();
               } catch (IOException var15) {
                  if (SDCClassLoader.isDebug()) {
                     System.err.println("Error opening '" + path + "' : " + var15);
                     var15.printStackTrace();
                  }
               }
            }
         }
      } else {
         for(; cl != null; cl = cl.getParent()) {
            if (cl instanceof URLClassLoader) {
               URL[] var2 = ((URLClassLoader)cl).getURLs();
               int var3 = var2.length;

               for(int var4 = 0; var4 < var3; ++var4) {
                  URL url = var2[var4];
                  String path = url.getPath();
                  if (!path.startsWith(JAVA_HOME) && !path.startsWith("/System/Library/Java/Extensions/") && path.endsWith(".jar")) {
                     try {
                        ZipInputStream zip = new ZipInputStream(url.openStream());

                        try {
                           filterPackageNames(packages, zip);
                        } catch (Throwable var14) {
                           try {
                              zip.close();
                           } catch (Throwable var13) {
                              var14.addSuppressed(var13);
                           }

                           throw var14;
                        }

                        zip.close();
                     } catch (IOException var16) {
                        if (SDCClassLoader.isDebug()) {
                           System.err.println("Error opening '" + url + "' : " + var16);
                           var16.printStackTrace();
                        }
                     }
                  }
               }
            }
         }
      }

      SystemPackage systemPackage = new SystemPackage(SDCClassLoader.SYSTEM_API_CHILDREN_CLASSES);
      Objects.requireNonNull(systemPackage);
      packages.removeIf(systemPackage::isSystem);
      removeLogicalDuplicates(packages);
      return packages;
   }

   private static void filterPackageNames(SortedSet packages, ZipInputStream zip) throws IOException {
      for(ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
         if (!entry.isDirectory() && entry.getName().endsWith(".class")) {
            String className = entry.getName().replace('/', '.');
            className = className.substring(0, className.length() - ".class".length());
            if (className.contains(".") && !className.startsWith("com.streamsets")) {
               packages.add(className.substring(0, className.lastIndexOf(46)) + ".");
            }
         }
      }

   }

   static void removeLogicalDuplicates(SortedSet<String> packages) {
      Iterator iterator = packages.iterator();
      if (iterator.hasNext()) {
         String last = (String)iterator.next();

         while(iterator.hasNext()) {
            String current = (String)iterator.next();
            if (current.startsWith(last)) {
               iterator.remove();
            } else {
               last = current;
            }
         }

      }
   }

   static {
      String javaHome = System.getProperty("java.home");
      if (javaHome.endsWith("jre")) {
         javaHome = javaHome.substring(0, javaHome.lastIndexOf("jre"));
      }

      JAVA_HOME = javaHome;
      if (!ApplicationPackage.class.getPackage().getName().startsWith("com.streamsets")) {
         throw new RuntimeException("Refactor occurred without changing StreamSets package name");
      } else {
         instances = new HashMap();
      }
   }
}
