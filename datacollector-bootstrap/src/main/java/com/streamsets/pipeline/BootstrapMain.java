package com.streamsets.pipeline;

import java.io.File;
import java.io.FileFilter;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.instrument.Instrumentation;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.security.AccessControlException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;

public class BootstrapMain {
   private static final String PIPELINE_BOOTSTRAP_DEBUG_SYS_PROP = "streamsets.bootstrap.debug";
   public static final String CUSTOM_INIT_CLASS_SYS_PROP = "streamsets.bootstrap.customInitializer.class";
   public static final String CUSTOM_INIT_LIB_DIR_SYS_PROP = "streamsets.bootstrap.customInitializer.libDir";
   public static final String PIPELINE_BOOTSTRAP_CLASSLOADER_SYS_PROP = "streamsets.classloader.debug";
   private static final String STREAMSETS_LIBRARIES_EXTRA_DIR_SYS_PROP = "STREAMSETS_LIBRARIES_EXTRA_DIR";
   public static final String SECURITY_PROVIDER_SYS_OPT = "security.provider";
   private static final String MAIN_CLASS_OPTION = "-mainClass";
   private static final String API_CLASSPATH_OPTION = "-apiClasspath";
   private static final String CONTAINER_CLASSPATH_OPTION = "-containerClasspath";
   private static final String STREAMSETS_LIBRARIES_DIR_OPTION = "-streamsetsLibrariesDir";
   private static final String STREAMSETS_LIBRARIES_EXTRA_DIR_OPTION = "-streamsetsLibrariesExtraDir";
   private static final String USER_LIBRARIES_DIR_OPTION = "-userLibrariesDir";
   private static final String LIBS_COMMON_LIB_DIR_OPTION = "-libsCommonLibDir";
   private static final String CONFIG_DIR_OPTION = "-configDir";
   private static final String PRODUCT_NAME_OPTION = "-productName";
   private static final String SET_CONTEXT_METHOD = "setContext";
   private static final String MAIN_METHOD = "main";
   private static final String STAGE_LIB_JARS_DIR = "lib";
   private static final String STAGE_LIB_CONF_DIR = "etc";
   private static final String JARS_WILDCARD = "*.jar";
   public static final String FILE_SEPARATOR = System.getProperty("file.separator");
   public static final String CLASSPATH_SEPARATOR = System.getProperty("path.separator");
   private static final String MISSING_ARG_MSG = "Missing argument for '%s'";
   private static final String INVALID_OPTION_ARG_MSG = "Invalid option or argument '%s'";
   private static final String OPTION_NOT_SPECIFIED_MSG = "Option not specified '%s <ARG>'";
   private static final String MISSING_STAGE_LIB_JARS_DIR_MSG = "Invalid library '%s', missing lib directory";
   private static final String MISSING_STAGE_LIBRARIES_DIR_MSG = "Stage libraries directory '%s' does not exist";
   private static final String CLASSPATH_DIR_DOES_NOT_EXIST_MSG = "Classpath directory '%s' does not exist";
   private static final String CLASSPATH_PATH_S_IS_NOT_A_DIR_MSG = "Specified Classpath path '%s' is not a directory";
   private static final String CLASSPATH_DIR_IS_EMPTY = "Specified Classpath directory '%s' is empty";
   public static final String DEFAULT_PRODUCT_NAME = "sdc";
   public static final String STREAMFLAKE_PRODUCT_NAME = "streamflake";
   static final String WHITE_LIST_FILE = "stagelibswhitelist.properties";
   static final String SYSTEM_LIBS_WHITE_LIST_KEY = "system.stagelibs.whitelist";
   static final String USER_LIBS_WHITE_LIST_KEY = "user.stagelibs.whitelist";
   static final String SYSTEM_LIBS_BLACK_LIST_KEY = "system.stagelibs.blacklist";
   static final String USER_LIBS_BLACK_LIST_KEY = "user.stagelibs.blacklist";
   static final String ALL_VALUES = "*";
   private static final String WHITE_LIST_PROPERTY_MISSING_MSG = "WhiteList property '%s' is missing in in file '%s'";
   private static final String WHITE_LIST_COULD_NOT_LOAD_FILE_MSG = "Could not load WhiteList file '%s': %s";
   private static final String DEBUG_MSG_PREFIX = "DEBUG: ";
   private static final String WARN_MSG_PREFIX = "WARN : ";
   private static final String PARSER_LIMIT = "parser.limit";
   private static final String DEBUG_MSG = "DEBUG: '%s' %s";
   public static final String WARN_MSG = "WARN : '%s' %s";
   private static final Set emptyDirectories = new HashSet();
   private static Instrumentation instrumentation;
   private static final String CANNOT_READ_SDC_CONFIG_FILE = "File '%s' cannot be read: %s";
   private static final String CANNOT_HAVE_WHITE_BLACK_LIST_MSG = "Configuration file '%s' cannot define both '%s' and '%s' properties";
   private static final String SECURITY_PROVIDER_USED = "Blacklisting '%s' bouncycastle provider.";

   public static Instrumentation getInstrumentation() {
      return instrumentation;
   }

   public static void premain(String args, Instrumentation instrumentation) {
      if (BootstrapMain.instrumentation == null) {
         BootstrapMain.instrumentation = instrumentation;
      } else {
         throw new IllegalStateException("Premain method cannot be called twice (" + BootstrapMain.instrumentation + ")");
      }
   }

   public static void main(String[] args) throws Exception {
      String customInitializerClass = System.getProperty("streamsets.bootstrap.customInitializer.class");
      if (customInitializerClass == null) {
         bootstrap(args);
      } else {
         ClassLoader rootCL = Thread.currentThread().getContextClassLoader();
         String libDir = System.getProperty("streamsets.bootstrap.customInitializer.libDir");
         if (libDir == null || libDir.trim().isEmpty()) {
            throw new IllegalArgumentException(String.format("%s property was specified, but %s (required) was empty", "streamsets.bootstrap.customInitializer.class", "streamsets.bootstrap.customInitializer.libDir"));
         }

         URL[] jarsInInitResourcesDir = ClassLoaderUtil.getJarUrlsInDirectory(libDir);
         ClassLoader initResourcesCL = new URLClassLoader(jarsInInitResourcesDir, rootCL);

         try {
            Thread.currentThread().setContextClassLoader(initResourcesCL);
            Class klass = initResourcesCL.loadClass(customInitializerClass);
            BootstrapInitializer initResources = (BootstrapInitializer)klass.newInstance();
            args = initResources.initialize(args);
         } finally {
            Thread.currentThread().setContextClassLoader(rootCL);
         }

         bootstrap(args);
      }

   }

   private static String getProductConfigFileName(String productName) {
      return productName + ".properties";
   }

   public static void bootstrap(String[] args) throws Exception {
      String apiClasspath;
      try {
         System.getProperty("test.to.ensure.security.is.configured.correctly");
      } catch (AccessControlException var28) {
         apiClasspath = "Error: Security is enabled but sdc policy file is misconfigured";
         throw new IllegalArgumentException(apiClasspath, var28);
      }

      SDCClassLoader.setDebug(Boolean.getBoolean("streamsets.classloader.debug"));
      String mainClass = null;
      apiClasspath = null;
      String containerClasspath = null;
      String streamsetsLibrariesDir = null;
      String streamsetsLibrariesExtraDir = null;
      String userLibrariesDir = null;
      String configDir = null;
      String libsCommonLibDir = null;
      String productName = "sdc";

      for(int i = 0; i < args.length; ++i) {
         if (args[i].equals("-mainClass")) {
            ++i;
            if (i >= args.length) {
               throw new IllegalArgumentException(String.format("Missing argument for '%s'", "-mainClass"));
            }

            mainClass = args[i];
         } else if (args[i].equals("-apiClasspath")) {
            ++i;
            if (i >= args.length) {
               throw new IllegalArgumentException(String.format("Missing argument for '%s'", "-apiClasspath"));
            }

            apiClasspath = args[i];
         } else if (args[i].equals("-containerClasspath")) {
            ++i;
            if (i >= args.length) {
               throw new IllegalArgumentException(String.format("Missing argument for '%s'", "-containerClasspath"));
            }

            containerClasspath = args[i];
         } else if (args[i].equals("-streamsetsLibrariesDir")) {
            ++i;
            if (i >= args.length) {
               throw new IllegalArgumentException(String.format("Missing argument for '%s'", "-streamsetsLibrariesDir"));
            }

            streamsetsLibrariesDir = args[i];
         } else if (args[i].equals("-streamsetsLibrariesExtraDir")) {
            ++i;
            if (i >= args.length) {
               throw new IllegalArgumentException(String.format("Missing argument for '%s'", "-streamsetsLibrariesExtraDir"));
            }

            streamsetsLibrariesExtraDir = args[i];
         } else if (args[i].equals("-userLibrariesDir")) {
            ++i;
            if (i >= args.length) {
               throw new IllegalArgumentException(String.format("Missing argument for '%s'", "-userLibrariesDir"));
            }

            userLibrariesDir = args[i];
         } else if (args[i].equals("-configDir")) {
            ++i;
            if (i >= args.length) {
               throw new IllegalArgumentException(String.format("Missing argument for '%s'", "-userLibrariesDir"));
            }

            configDir = args[i];
         } else if (args[i].equals("-libsCommonLibDir")) {
            ++i;
            if (i >= args.length) {
               throw new IllegalArgumentException(String.format("Missing argument for '%s'", "-userLibrariesDir"));
            }

            libsCommonLibDir = args[i];
         } else {
            if (!args[i].equals("-productName")) {
               throw new IllegalArgumentException(String.format("Invalid option or argument '%s'", args[i]));
            }

            ++i;
            if (i >= args.length) {
               throw new IllegalArgumentException(String.format("Missing argument for '%s'", "-productName"));
            }

            productName = args[i];
         }
      }

      if (mainClass == null) {
         throw new IllegalArgumentException(String.format("Option not specified '%s <ARG>'", "-mainClass"));
      } else if (apiClasspath == null) {
         throw new IllegalArgumentException(String.format("Option not specified '%s <ARG>'", "-apiClasspath"));
      } else if (containerClasspath == null) {
         throw new IllegalArgumentException(String.format("Option not specified '%s <ARG>'", "-containerClasspath"));
      } else if (streamsetsLibrariesDir == null) {
         throw new IllegalArgumentException(String.format("Option not specified '%s <ARG>'", "-streamsetsLibrariesDir"));
      } else if (userLibrariesDir == null) {
         throw new IllegalArgumentException(String.format("Option not specified '%s <ARG>'", "-userLibrariesDir"));
      } else if (configDir == null) {
         throw new IllegalArgumentException(String.format("Option not specified '%s <ARG>'", "-configDir"));
      } else {
         boolean debug = Boolean.getBoolean("streamsets.bootstrap.debug");
         if (debug) {
            System.out.println("DEBUG: ");
            System.out.println(String.format("DEBUG: '%s' %s", "-configDir", configDir));
            System.out.println("DEBUG: ");
            System.out.println(String.format("DEBUG: '%s' %s", "-mainClass", mainClass));
            System.out.println("DEBUG: ");
            System.out.println(String.format("DEBUG: '%s' %s", "-apiClasspath", apiClasspath));
            System.out.println("DEBUG: ");
            System.out.println(String.format("DEBUG: '%s' %s", "-containerClasspath", containerClasspath));
            System.out.println("DEBUG: ");
            System.out.println(String.format("DEBUG: '%s' %s", "-streamsetsLibrariesDir", streamsetsLibrariesDir));
            System.out.println("DEBUG: ");
            System.out.println(String.format("DEBUG: '%s' %s", "-streamsetsLibrariesExtraDir", streamsetsLibrariesExtraDir));
            System.out.println("DEBUG: ");
            System.out.println(String.format("DEBUG: '%s' %s", "-userLibrariesDir", userLibrariesDir));
         }

         List apiUrls = getClasspathUrls(apiClasspath);
         apiUrls = filterIncompatibleApiUrls(apiUrls, debug);
         List containerUrls = getClasspathUrls(containerClasspath);
         Set systemStageLibs;
         Set userStageLibs;
         if (isDeprecatedWhiteListConfiguration(configDir)) {
            System.out.println(String.format("WARN : '%s' %s", "Using deprecated stage library whitelist configuration file", "stagelibswhitelist.properties"));
            systemStageLibs = getWhiteList(configDir, "system.stagelibs.whitelist");
            userStageLibs = getWhiteList(configDir, "user.stagelibs.whitelist");
         } else {
            systemStageLibs = getSystemStageLibs(configDir, productName);
            userStageLibs = getUserStageLibs(configDir, productName);
         }

         if (debug) {
            String whiteListStr = systemStageLibs == null ? "*" : systemStageLibs.toString();
            System.out.println(String.format("DEBUG: '%s' %s", "System stage libs", whiteListStr));
            whiteListStr = userStageLibs == null ? "*" : userStageLibs.toString();
            System.out.println(String.format("DEBUG: '%s' %s", "User stage libs", whiteListStr));
         }

         if (streamsetsLibrariesExtraDir != null) {
            System.setProperty("STREAMSETS_LIBRARIES_EXTRA_DIR", streamsetsLibrariesExtraDir);
         }

         Map streamsetsLibsUrls = getStageLibrariesClasspaths(streamsetsLibrariesDir, streamsetsLibrariesExtraDir, systemStageLibs, libsCommonLibDir);
         Map userLibsUrls = getStageLibrariesClasspaths(userLibrariesDir, streamsetsLibrariesExtraDir, systemStageLibs, libsCommonLibDir);
         if (debug) {
            System.out.println("DEBUG: ");
            System.out.println(String.format("DEBUG: '%s' %s", "API classpath            : ", apiUrls));
            System.out.println("DEBUG: ");
            System.out.println(String.format("DEBUG: '%s' %s", "Container classpath      :", containerUrls));
            System.out.println("DEBUG: ");
            System.out.println(String.format("DEBUG: '%s' %s", "StreamSets libraries classpath:", streamsetsLibsUrls));
            System.out.println("DEBUG: ");
            System.out.println(String.format("DEBUG: '%s' %s", "User libraries classpath:", userLibsUrls));
            System.out.println("DEBUG: ");
         }

         Map libsUrls = new LinkedHashMap();
         libsUrls.putAll(streamsetsLibsUrls);
         libsUrls.putAll(userLibsUrls);
         setOverRunProperties(configDir, productName);
         SDCClassLoader apiCL = SDCClassLoader.getAPIClassLoader(apiUrls, ClassLoader.getSystemClassLoader());
         if (debug) {
            System.out.println("DEBUG: ");
            System.out.print(apiCL.dumpClasspath("DEBUG: "));
            System.out.println("DEBUG: ");
         }

         SDCClassLoader containerCL = SDCClassLoader.getContainerCLassLoader(containerUrls, apiCL);
         if (debug) {
            System.out.println("DEBUG: ");
            System.out.print(containerCL.dumpClasspath("DEBUG: "));
            System.out.println("DEBUG: ");
         }

         List stageLibrariesCLs = new ArrayList();

         SDCClassLoader cl;
         for(Iterator var21 = libsUrls.entrySet().iterator(); var21.hasNext(); stageLibrariesCLs.add(cl)) {
            Map.Entry entry = (Map.Entry)var21.next();
            String[] parts = ((String)entry.getKey()).split(FILE_SEPARATOR);
            String type;
            if (parts.length != 2) {
               type = "Invalid library name: " + (String)entry.getKey();
               throw new IllegalStateException(type);
            }

            type = parts[0];
            String name = parts[1];
            SDCClassLoader parentCL = productName.equals("streamflake") ? containerCL : apiCL;
            cl = SDCClassLoader.getStageClassLoader(type, name, (List)entry.getValue(), parentCL);
            if (debug) {
               System.out.println("DEBUG: ");
               System.out.print(cl.dumpClasspath("DEBUG: "));
               System.out.println("DEBUG: ");
            }
         }

         Thread.currentThread().setContextClassLoader(containerCL);
         Class klass = containerCL.loadClass(mainClass);
         Method method = klass.getMethod("setContext", ClassLoader.class, ClassLoader.class, List.class, Instrumentation.class);
         method.invoke(null, apiCL, containerCL, stageLibrariesCLs, instrumentation);
         method = klass.getMethod("main", String[].class);
         method.invoke(null, new String[0]);
      }
   }

   private static void setOverRunProperties(String configDir, String productName) {
      Properties config = readProductConfiguration(configDir, productName);
      if (config.containsKey("parser.limit") && Integer.parseInt(config.getProperty("parser.limit")) > 1048576) {
         System.setProperty("DataFactoryBuilder.OverRunLimit", config.getProperty("parser.limit"));
         System.setProperty("overrun.reader.read.limit", config.getProperty("parser.limit"));
      }

   }

   public static Set getSystemStageLibs(String configDir, String productName) {
      return getStageLibs(configDir, "system.stagelibs.whitelist", "system.stagelibs.blacklist", productName);
   }

   public static Set getUserStageLibs(String configDir, String productName) {
      return getStageLibs(configDir, "user.stagelibs.whitelist", "user.stagelibs.blacklist", productName);
   }

   public static Set getStageLibs(String configDir, String whiteListKey, String blackListKey, String productName) {
      Set stageLibs = null;
      if (isDeprecatedWhiteListConfiguration(configDir)) {
         System.out.println(String.format("WARN : '%s' %s", "Using deprecated stage library whitelist configuration file", "stagelibswhitelist.properties"));
         stageLibs = getWhiteList(configDir, whiteListKey);
      } else {
         Properties config = readProductConfiguration(configDir, productName);
         validateWhiteBlackList(config, whiteListKey, blackListKey, productName);
         if (config.containsKey(whiteListKey)) {
            stageLibs = getList(config, whiteListKey, true);
         } else if (config.containsKey(blackListKey)) {
            stageLibs = getList(config, blackListKey, false);
         }
      }

      return stageLibs;
   }

   public static Set getWhiteList(String configDir, String property) {
      Set set = null;
      File whiteListFile = (new File(configDir, "stagelibswhitelist.properties")).getAbsoluteFile();
      if (whiteListFile.exists()) {
         try {
            InputStream is = new FileInputStream(whiteListFile);

            try {
               Properties props = new Properties();
               props.load(is);
               String whiteList = props.getProperty(property);
               if (whiteList == null) {
                  throw new IllegalArgumentException(String.format("WhiteList property '%s' is missing in in file '%s'", property, whiteListFile));
               }

               whiteList = whiteList.trim();
               if (!whiteList.equals("*")) {
                  set = new HashSet();
                  String[] var7 = whiteList.split(",");
                  int var8 = var7.length;

                  for(int var9 = 0; var9 < var8; ++var9) {
                     String name = var7[var9];
                     name = name.trim();
                     if (!name.isEmpty()) {
                        set.add("+" + name.trim());
                     }
                  }
               }
            } catch (Throwable var12) {
               try {
                  is.close();
               } catch (Throwable var11) {
                  var12.addSuppressed(var11);
               }

               throw var12;
            }

            is.close();
         } catch (IOException var13) {
            throw new IllegalArgumentException(String.format("Could not load WhiteList file '%s': %s", whiteListFile, var13.toString()), var13);
         }
      }

      return set;
   }

   public static boolean isDeprecatedWhiteListConfiguration(String configDir) {
      return (new File(configDir, "stagelibswhitelist.properties")).getAbsoluteFile().exists();
   }

   public static Properties readProductConfiguration(String configDir, String productName) {
      File file = (new File(configDir, getProductConfigFileName(productName))).getAbsoluteFile();

      try {
         InputStream is = new FileInputStream(file);

         Properties var5;
         try {
            Properties props = new Properties();
            props.load(is);
            var5 = props;
         } catch (Throwable var7) {
            try {
               is.close();
            } catch (Throwable var6) {
               var7.addSuppressed(var6);
            }

            throw var7;
         }

         is.close();
         return var5;
      } catch (IOException var8) {
         throw new IllegalArgumentException(String.format("File '%s' cannot be read: %s", file, var8.toString()));
      }
   }

   public static void validateWhiteBlackList(Properties props, String whiteList, String blackList, String productName) {
      if (props.containsKey(whiteList) && props.containsKey(blackList)) {
         throw new IllegalArgumentException(String.format("Configuration file '%s' cannot define both '%s' and '%s' properties", getProductConfigFileName(productName), whiteList, blackList));
      }
   }

   public static Set getList(Properties props, String property, boolean whitelist) {
      String prefix = whitelist ? "+" : "-";
      Set set = null;
      String whiteList = props.getProperty(property, null);
      if (whiteList != null) {
         set = new HashSet();
         String[] var6 = whiteList.split(",");
         int var7 = var6.length;

         for(int var8 = 0; var8 < var7; ++var8) {
            String name = var6[var8];
            name = name.trim();
            if (!name.isEmpty()) {
               set.add(prefix + name.trim());
            }
         }
      }

      return set;
   }

   public static FileFilter createStageLibFilter(final Set stageLibs) {
      return new FileFilter() {
         public boolean accept(File pathname) {
            boolean accept = false;
            if (pathname.isDirectory()) {
               if (stageLibs == null) {
                  accept = true;
               } else {
                  boolean isWhiteList = ((String)stageLibs.iterator().next()).startsWith("+");
                  if (isWhiteList && stageLibs.contains("+" + pathname.getName())) {
                     accept = true;
                  } else if (!isWhiteList && !stageLibs.contains("-" + pathname.getName())) {
                     accept = true;
                  }
               }
            }

            return accept;
         }
      };
   }

   public static Map getStageLibrariesClasspaths(String stageLibrariesDir, String librariesExtraDir, Set stageLibs, String libsCommonLibDir) throws Exception {
      Map map = new LinkedHashMap();
      File baseDir = (new File(stageLibrariesDir)).getAbsoluteFile();
      if (baseDir.exists()) {
         File[] libDirs = baseDir.listFiles(createStageLibFilter(stageLibs));
         StringBuilder commonLibJars = new StringBuilder();
         if (libsCommonLibDir != null) {
            commonLibJars.append((new File(libsCommonLibDir)).getAbsolutePath()).append(FILE_SEPARATOR).append("*.jar").append(CLASSPATH_SEPARATOR);
         }

         File[] var8 = libDirs;
         int var9 = libDirs.length;

         for(int var10 = 0; var10 < var9; ++var10) {
            File libDir = var8[var10];
            File jarsDir = new File(libDir, "lib");
            File etc = new File(libDir, "etc");
            if (!jarsDir.exists()) {
               throw new IllegalArgumentException(String.format("Invalid library '%s', missing lib directory", libDir));
            }

            StringBuilder sb = new StringBuilder();
            if (etc.exists()) {
               sb.append(etc.getAbsolutePath()).append(FILE_SEPARATOR).append(CLASSPATH_SEPARATOR);
            }

            sb.append(commonLibJars);
            sb.append(jarsDir.getAbsolutePath()).append(FILE_SEPARATOR).append("*.jar");
            if (librariesExtraDir != null) {
               File libExtraDir = new File(librariesExtraDir, libDir.getName());
               if (libExtraDir.exists()) {
                  File extraJarsDir = new File(libExtraDir, "lib");
                  if (extraJarsDir.exists()) {
                     sb.append(CLASSPATH_SEPARATOR).append(extraJarsDir.getAbsolutePath()).append(FILE_SEPARATOR).append("*.jar");
                  }

                  File extraEtc = new File(libExtraDir, "etc");
                  if (extraEtc.exists()) {
                     sb.append(CLASSPATH_SEPARATOR).append(extraEtc.getAbsolutePath());
                  }
               }
            }

            map.put(libDir.getParentFile().getName() + FILE_SEPARATOR + libDir.getName(), getClasspathUrls(sb.toString()));
         }

         return map;
      } else {
         throw new IllegalArgumentException(String.format("Stage libraries directory '%s' does not exist", baseDir));
      }
   }

   public static List getClasspathUrls(String classPath) throws Exception {
      List urls = new ArrayList();
      String[] var2 = classPath.split(CLASSPATH_SEPARATOR);
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         String path = var2[var4];
         if (!path.isEmpty()) {
            File f;
            if (path.toLowerCase().endsWith("*.jar")) {
               path = path.substring(0, path.length() - "*.jar".length());
               f = (new File(path)).getAbsoluteFile();
               if (!f.exists()) {
                  throw new IllegalArgumentException(String.format("Classpath directory '%s' does not exist", f));
               }

               File[] jars = f.listFiles((pathname) -> {
                  return pathname.getName().toLowerCase().endsWith("*.jar".substring(1));
               });
               if (jars == null) {
                  throw new IllegalArgumentException(String.format("Specified Classpath path '%s' is not a directory", f));
               }

               if (jars.length == 0) {
                  if (emptyDirectories.add(f.toString())) {
                     System.out.printf("%s%s%n", "WARN : ", String.format("Specified Classpath directory '%s' is empty", f));
                  }
               } else {
                  File[] var8 = jars;
                  int var9 = jars.length;

                  for(int var10 = 0; var10 < var9; ++var10) {
                     File jar = var8[var10];
                     urls.add(jar.toURI().toURL());
                  }
               }
            } else {
               if (!path.endsWith(FILE_SEPARATOR)) {
                  path = path + FILE_SEPARATOR;
               }

               f = (new File(path)).getAbsoluteFile();
               if (!f.exists()) {
                  throw new IllegalArgumentException(String.format("Classpath directory '%s' does not exist", f));
               }

               if (!f.isDirectory()) {
                  throw new IllegalArgumentException(String.format("Specified Classpath path '%s' is not a directory", f));
               }

               urls.add(f.toURI().toURL());
            }
         }
      }

      return urls;
   }

   public static List filterIncompatibleApiUrls(List apiURLs, boolean debug) {
      String blacklistedProvider;
      if (System.getProperty("security.provider") != null && System.getProperty("security.provider").equals("BCFIPS")) {
         blacklistedProvider = "bcprov-";
      } else {
         blacklistedProvider = "bc-fips-";
      }

      if (debug) {
         System.out.println("DEBUG: " + String.format("Blacklisting '%s' bouncycastle provider.", blacklistedProvider));
      }

      return (List)apiURLs.stream().filter((url) -> {
         return !url.toString().contains(blacklistedProvider);
      }).collect(Collectors.toList());
   }

   BootstrapMain() {
   }
}
