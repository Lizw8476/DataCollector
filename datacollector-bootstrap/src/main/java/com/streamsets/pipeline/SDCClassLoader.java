package com.streamsets.pipeline;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Collectors;

public class SDCClassLoader extends BlackListURLClassLoader {
   private static final String[] PACKAGES_BLACKLIST_FOR_STAGE_LIBRARIES = new String[]{"com.streamsets.pipeline.api.", "com.streamsets.pipeline.container.", "org.slf4j.", "org.apache.log4j.", "org.apache.logging.log4j.", "org.bouncycastle."};
   static final List SYSTEM_API_CLASSES;
   static final List SYSTEM_API_CHILDREN_CLASSES;
   private static String API = "api";
   private static String API_CHILDREN = "api-children";
   private static final String[] CLASSLOADER_TYPES;
   private static final String SYSTEM_CLASSES_DEFAULT_KEY = "system.classes.default";
   private static boolean debug;
   private final ClassLoader parent;
   private final boolean parentIsAPIClassLoader;
   private final SystemPackage systemPackage;
   private final boolean isPrivate;
   private final ApplicationPackage applicationPackage;

   public static void setDebug(boolean debug) {
      SDCClassLoader.debug = debug;
   }

   public static boolean isDebug() {
      return debug;
   }

   public SDCClassLoader(String type, String name, List urls, ClassLoader parent, String[] blacklistedPackages, SystemPackage systemPackage, ApplicationPackage applicationPackage, boolean isPrivate, boolean parentIsAPIClassLoader, boolean isStageLibClassLoader) {
      super(type, name, getOrderedURLsForClassLoader(urls, isStageLibClassLoader, name), parent, blacklistedPackages);
      if (debug) {
         System.err.println(this.getClass().getSimpleName() + " " + this.getName() + ": urls: " + Arrays.toString(urls.toArray()));
         System.err.println(this.getClass().getSimpleName() + " " + this.getName() + ": system classes: " + systemPackage);
      }

      this.parent = parent;
      this.parentIsAPIClassLoader = parentIsAPIClassLoader;
      if (parent == null) {
         throw new IllegalArgumentException("No parent classloader!");
      } else {
         if (debug) {
            System.err.println(this.getClass().getSimpleName() + " " + this.getName() + ": parent classloader: " + parent);
         }

         if (systemPackage == null) {
            throw new IllegalArgumentException("System classes cannot be null");
         } else {
            this.systemPackage = systemPackage;
            if (debug) {
               System.err.println(this.getClass().getSimpleName() + " " + this.getName() + ": system classes: " + this.systemPackage);
            }

            this.applicationPackage = applicationPackage;
            this.isPrivate = isPrivate;
            if (debug) {
               System.err.println(this.getClass().getSimpleName() + " " + this.getName() + ": application packages: " + this.applicationPackage);
            }

         }
      }
   }

   static List bringStageAndProtoLibsToFront(String stageLibName, List urls) {
      List otherJars = new ArrayList();
      List protolibJars = new ArrayList();
      List stageLibjars = new ArrayList();
      urls = (List)urls.stream().sorted(Comparator.comparing(URL::toExternalForm)).collect(Collectors.toList());
      Iterator var5 = urls.iterator();

      while(var5.hasNext()) {
         URL url = (URL)var5.next();
         String str = url.toExternalForm();
         if (str.endsWith(".jar/")) {
            str = str.replaceAll("/$", "");
         }

         if (str.endsWith(".jar")) {
            int nameIdx = str.lastIndexOf("/");
            if (nameIdx > -1) {
               String jarName = str.substring(nameIdx + 1);
               if (jarName.contains("-protolib-")) {
                  protolibJars.add(url);
               } else if (jarName.contains(stageLibName)) {
                  stageLibjars.add(url);
               } else {
                  otherJars.add(url);
               }
            } else {
               otherJars.add(url);
            }
         } else {
            otherJars.add(url);
         }
      }

      List allJars = new ArrayList();
      if (stageLibjars.size() != 1) {
         throw new ExceptionInInitializerError("Expected exactly 1 stage lib jar but found " + stageLibjars.size() + " with name " + stageLibName);
      } else {
         allJars.addAll(stageLibjars);
         allJars.addAll(protolibJars);
         allJars.addAll(otherJars);
         return allJars;
      }
   }

   public URL getResource(String name) {
      URL url = null;
      boolean isSystemPackage = this.systemPackage.isSystem(name);
      if (!isSystemPackage) {
         url = this.findResource(name);
         if (url == null && name.startsWith("/")) {
            if (debug) {
               System.err.println(this.getClass().getSimpleName() + " " + this.getName() + ": Remove leading / off " + name);
            }

            url = this.findResource(name.substring(1));
         }
      }

      if (url == null && (isSystemPackage || !this.applicationPackage.isApplication(name))) {
         url = this.parent.getResource(name);
      }

      if (url != null && debug) {
         System.err.println(this.getClass().getSimpleName() + " " + this.getName() + ": getResource(" + name + ")=" + url);
      }

      return url;
   }

   public Enumeration getResources(String name) throws IOException {
      if (debug) {
         System.err.println("getResources(" + name + ")");
      }

      Enumeration result = null;
      if (!this.systemPackage.isSystem(name)) {
         if (debug) {
            System.err.println("  Searching local repositories");
         }

         result = this.findResources(name);
         if (result != null && result.hasMoreElements()) {
            if (debug) {
               System.err.println("  --> Returning result from local");
            }

            return result;
         }

         if (this.applicationPackage.isApplication(name)) {
            if (debug) {
               System.err.println("  --> application class, returning empty enumeration");
            }

            return Collections.emptyEnumeration();
         }
      }

      if (debug) {
         System.err.println("  Delegating to parent classloader unconditionally " + this.parent);
      }

      result = this.parent.getResources(name);
      if (result != null && result.hasMoreElements()) {
         if (debug) {
            List resultList = Collections.list(result);
            result = Collections.enumeration(resultList);
            System.err.println("  --> Returning result from parent: " + resultList);
         }

         return result;
      } else {
         if (debug) {
            System.err.println("  --> Resource not found, returning empty enumeration");
         }

         return Collections.emptyEnumeration();
      }
   }

   public InputStream getResourceAsStream(String name) {
      if (debug) {
         System.err.println("getResourceAsStream(" + name + ")");
      }

      InputStream stream = null;
      if (!this.systemPackage.isSystem(name)) {
         if (debug) {
            System.err.println("  Searching local repositories");
         }

         URL url = this.findResource(name);
         if (url != null) {
            if (debug) {
               System.err.println("  --> Returning stream from local");
            }

            try {
               return url.openStream();
            } catch (IOException var5) {
            }
         }

         if (this.applicationPackage.isApplication(name)) {
            if (debug) {
               System.err.println("  --> application class, returning null");
            }

            return null;
         }
      }

      if (debug) {
         System.err.println("  Delegating to parent classloader unconditionally " + this.parent);
      }

      stream = this.parent.getResourceAsStream(name);
      if (stream != null) {
         if (debug) {
            System.err.println("  --> Returning stream from parent");
         }

         return stream;
      } else {
         if (debug) {
            System.err.println("  --> Resource not found, returning null");
         }

         return null;
      }
   }

   public Class loadClass(String name) throws ClassNotFoundException {
      return this.loadClass(name, false);
   }

   protected synchronized Class loadClass(String name, boolean resolve) throws ClassNotFoundException {
      if (debug) {
         System.err.println("Thread " + Thread.currentThread().getId() + ": " + this.getClass().getSimpleName() + " " + this.getName() + ": Loading class: " + name);
      }

      Class c = this.findLoadedClass(name);
      ClassNotFoundException ex = null;
      boolean isSystemPackage = this.systemPackage.isSystem(name);
      if (c == null && !isSystemPackage) {
         try {
            c = this.findClass(name);
            if (debug && c != null) {
               System.err.println("Thread " + Thread.currentThread().getId() + ": " + this.getClass().getSimpleName() + " " + this.getName() + ": Loaded class: " + name + " ");
            }
         } catch (ClassNotFoundException var7) {
            if (debug) {
               System.err.println("Thread " + Thread.currentThread().getId() + ": " + this.getClass().getSimpleName() + " " + this.getName() + ": " + var7);
            }

            ex = var7;
         }
      }

      if (c == null && (isSystemPackage || this.parentIsAPIClassLoader || !this.applicationPackage.isApplication(name))) {
         c = this.parent.loadClass(name);
         if (debug && c != null) {
            System.err.println("Thread " + Thread.currentThread().getId() + ": " + this.getClass().getSimpleName() + " " + this.getName() + ": Loaded class from parent: " + name + " ");
         }
      }

      if (c == null) {
         throw ex != null ? ex : new ClassNotFoundException(name);
      } else {
         if (resolve) {
            this.resolveClass(c);
         }

         return c;
      }
   }

   public static SDCClassLoader getAPIClassLoader(List apiURLs, ClassLoader parent) {
      return new SDCClassLoader("api-lib", "API", apiURLs, parent, (String[])null, new SystemPackage(SYSTEM_API_CLASSES), ApplicationPackage.get(parent), false, false, false);
   }

   public static SDCClassLoader getContainerCLassLoader(List containerURLs, ClassLoader apiCL) {
      return new ContainerClassLoader("container-lib", "Container", containerURLs, apiCL, (String[])null, new SystemPackage(SYSTEM_API_CHILDREN_CLASSES), ApplicationPackage.get(apiCL.getParent()), false, true, false);
   }

   public static SDCClassLoader getStageClassLoader(String type, String name, List libURLs, ClassLoader apiCL) {
      return getStageClassLoader(type, name, libURLs, apiCL, false);
   }

   public static SDCClassLoader getStageClassLoader(String type, String name, List libURLs, ClassLoader apiCL, boolean isPrivate) {
      return new SDCClassLoader(type, name, libURLs, apiCL, PACKAGES_BLACKLIST_FOR_STAGE_LIBRARIES, new SystemPackage(SYSTEM_API_CHILDREN_CLASSES), ApplicationPackage.get(apiCL.getParent()), isPrivate, true, true);
   }

   public SDCClassLoader duplicateStageClassLoader() {
      return getStageClassLoader(this.getType(), this.getName(), this.urls, this.parent, true);
   }

   private static List getOrderedURLsForClassLoader(List urls, boolean isStageLibClassLoader, String stageLibName) {
      return isStageLibClassLoader ? bringStageAndProtoLibsToFront(stageLibName, urls) : urls;
   }

   public boolean isPrivate() {
      return this.isPrivate;
   }

   public String toString() {
      return String.format("SDCClassLoader[type=%s name=%s private=%b]", this.getType(), this.getName(), this.isPrivate);
   }

   static {
      CLASSLOADER_TYPES = new String[]{API, API_CHILDREN};
      debug = false;
      Map systemClassesDefaultsMap = new HashMap();
      String[] var1 = CLASSLOADER_TYPES;
      int var2 = var1.length;

      for(int var3 = 0; var3 < var2; ++var3) {
         String classLoaderType = var1[var3];
         String propertiesFile = classLoaderType + "-classloader.properties";

         try {
            InputStream is = SDCClassLoader.class.getClassLoader().getResourceAsStream(propertiesFile);

            try {
               if (is == null) {
                  throw new ExceptionInInitializerError("properties file " + propertiesFile + " is not found");
               }

               Properties props = new Properties();
               props.load(is);
               String systemClassesDefault = props.getProperty("system.classes.default");
               if (systemClassesDefault == null) {
                  throw new ExceptionInInitializerError("property system.classes.default is not found");
               }

               systemClassesDefaultsMap.put(classLoaderType, systemClassesDefault);
            } catch (Throwable var10) {
               if (is != null) {
                  try {
                     is.close();
                  } catch (Throwable var9) {
                     var10.addSuppressed(var9);
                  }
               }

               throw var10;
            }

            if (is != null) {
               is.close();
            }
         } catch (IOException var11) {
            throw new ExceptionInInitializerError(var11);
         }
      }

      SYSTEM_API_CLASSES = Collections.unmodifiableList(Arrays.asList(ClassLoaderUtil.getTrimmedStrings((String)ClassLoaderUtil.checkNotNull((String)systemClassesDefaultsMap.get(API), API))));
      List apiChildren = new ArrayList(Arrays.asList(ClassLoaderUtil.getTrimmedStrings((String)ClassLoaderUtil.checkNotNull((String)systemClassesDefaultsMap.get(API_CHILDREN), API_CHILDREN))));
      apiChildren.addAll(SYSTEM_API_CLASSES);
      SYSTEM_API_CHILDREN_CLASSES = Collections.unmodifiableList(apiChildren);
   }
}
