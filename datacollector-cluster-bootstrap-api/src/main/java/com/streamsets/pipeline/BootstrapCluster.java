package com.streamsets.pipeline;

import com.streamsets.pipeline.spark.api.SparkTransformer;
import java.io.File;
import java.io.FileInputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.spark.api.java.JavaSparkContext;
import org.apache.spark.sql.SparkSession;

public class BootstrapCluster {
   public static final String STREAMSETS_LIBS_PREFIX = "streamsets-libs/";
   private static volatile boolean initialized = false;
   private static Properties properties;
   private static ClassLoader apiCL;
   private static ClassLoader containerCL;
   private static ClassLoader sparkCL;
   private static List stageLibrariesCLs;
   private static String dataDir;
   private static List transformerCLs;
   private static String pipelineJson;
   private static List transformers;

   private BootstrapCluster() {
   }

   public static synchronized Properties getProperties() throws Exception {
      initialize();
      return properties;
   }

   private static synchronized void initialize() throws Exception {
      if (!initialized) {
         boolean isTestingMode = Boolean.getBoolean("sdc.testing-mode");
         String libraryRoot;
         String etcRoot;
         String resourcesRoot;
         if (isTestingMode) {
            libraryRoot = (new File(System.getProperty("user.dir"), "target")).getAbsolutePath();
            etcRoot = (new File(System.getProperty("user.dir"), "target")).getAbsolutePath();
            resourcesRoot = (new File(System.getProperty("user.dir"), "target")).getAbsolutePath();
         } else {
            libraryRoot = (new File(System.getProperty("user.dir"), "libs.tar.gz")).getAbsolutePath();
            etcRoot = (new File(System.getProperty("user.dir") + "/etc.tar.gz/etc/")).getAbsolutePath();
            resourcesRoot = (new File(System.getProperty("user.dir") + "/resources.tar.gz/resources/")).getAbsolutePath();
         }

         System.setProperty("sdc.transient-env", "true");
         System.setProperty("sdc.static-web.dir", (new File(libraryRoot, "sdc-static-web")).getAbsolutePath());
         System.setProperty("sdc.conf.dir", etcRoot);
         System.setProperty("sdc.resources.dir", resourcesRoot);
         File sdcProperties = new File(etcRoot, "sdc.properties");
         if (!sdcProperties.isFile()) {
            String msg = "SDC Properties file does not exist at expected location: " + sdcProperties;
            throw new IllegalStateException(msg);
         } else {
            properties = new Properties();
            FileInputStream inStream = new FileInputStream(sdcProperties);

            try {
               properties.load(inStream);
            } catch (Throwable var27) {
               try {
                  inStream.close();
               } catch (Throwable var24) {
                  var27.addSuppressed(var24);
               }

               throw var27;
            }

            inStream.close();
            File rootDataDir = new File(etcRoot, "data");
            dataDir = rootDataDir.getAbsolutePath();
            File basePipelineDir = new File(rootDataDir, "pipelines");
            String pipelineName = properties.getProperty("cluster.pipeline.name");
            if (pipelineName == null) {
               throw new IllegalStateException("Pipeline to be run cannot be null");
            } else {
               SDCClassLoader.setDebug(Boolean.getBoolean("streamsets.classloader.debug"));
               Object apiUrls;
               Object containerUrls;
               Object streamsetsLibsUrls;
               Object userLibsUrls;
               if (isTestingMode) {
                  apiUrls = new ArrayList();
                  containerUrls = new ArrayList();
                  streamsetsLibsUrls = new HashMap();
                  userLibsUrls = new HashMap();
                  ((Map)streamsetsLibsUrls).put("streamsets-libs/streamsets-datacollector-spark-protolib", BootstrapMain.getClasspathUrls(System.getProperty("user.dir") + "/target/"));
               } else {
                  apiUrls = BootstrapMain.getClasspathUrls(libraryRoot + "/api-lib/*.jar");
                  containerUrls = BootstrapMain.getClasspathUrls(libraryRoot + "/container-lib/*.jar");
                  Set systemStageLibs;
                  Set userStageLibs;
                  if (BootstrapMain.isDeprecatedWhiteListConfiguration(etcRoot)) {
                     System.out.println(String.format("WARN : '%s' %s", "Using deprecated stage library whitelist configuration file", "stagelibswhitelist.properties"));
                     systemStageLibs = BootstrapMain.getWhiteList(etcRoot, "system.stagelibs.whitelist");
                     userStageLibs = BootstrapMain.getWhiteList(etcRoot, "user.stagelibs.whitelist");
                  } else {
                     systemStageLibs = BootstrapMain.getSystemStageLibs(etcRoot, "sdc");
                     userStageLibs = BootstrapMain.getUserStageLibs(etcRoot, "sdc");
                  }

                  String libsCommonLibDir = libraryRoot + "/libs-common-lib";
                  streamsetsLibsUrls = BootstrapMain.getStageLibrariesClasspaths(libraryRoot + "/streamsets-libs", null, systemStageLibs, libsCommonLibDir);
                  userLibsUrls = BootstrapMain.getStageLibrariesClasspaths(libraryRoot + "/user-libs", null, userStageLibs, libsCommonLibDir);
               }

               Map libsUrls = new LinkedHashMap();
               libsUrls.putAll((Map)streamsetsLibsUrls);
               libsUrls.putAll((Map)userLibsUrls);
               ClassLoader parent = Thread.currentThread().getContextClassLoader();
               if (parent == null) {
                  parent = ClassLoader.getSystemClassLoader();
               }

               apiCL = SDCClassLoader.getAPIClassLoader((List)apiUrls, parent);
               containerCL = SDCClassLoader.getContainerCLassLoader((List)containerUrls, apiCL);
               stageLibrariesCLs = new ArrayList();
               File pipelineDir = new File(basePipelineDir, escapedPipelineName(apiCL, pipelineName));
               File pipelineJsonFile = new File(pipelineDir, "pipeline.json");
               String sparkLib;
               if (!pipelineJsonFile.isFile()) {
                  sparkLib = "Pipeline JSON file does not exist at expected location: " + pipelineJsonFile;
                  throw new IllegalStateException(sparkLib);
               } else {
                  try {
                     pipelineJson = new String(Files.readAllBytes(Paths.get(pipelineJsonFile.toURI())), StandardCharsets.UTF_8);
                  } catch (Exception var26) {
                     String msg = "Error reading Pipeline JSON File at: " + pipelineJsonFile;
                     throw new IllegalStateException(msg, var26);
                  }

                  sparkLib = getSourceLibraryName();
                  List sparkProcessorLibs = (List)getSparkProcessorLibraryNames().stream().map((x) -> {
                     return "streamsets-libs/" + x;
                  }).collect(Collectors.toList());
                  if (sparkLib == null) {
                     throw new IllegalStateException("Couldn't find the source library in pipeline file");
                  } else {
                     System.err.println("\n Cluster lib is " + sparkLib);

                     SDCClassLoader sdcClassLoader;
                     for(Iterator var18 = libsUrls.entrySet().iterator(); var18.hasNext(); stageLibrariesCLs.add(sdcClassLoader)) {
                        Map.Entry entry = (Map.Entry)var18.next();
                        String[] parts = ((String)entry.getKey()).split(System.getProperty("file.separator"));
                        String type;
                        if (parts.length != 2) {
                           type = "Invalid library name: " + (String)entry.getKey();
                           throw new IllegalStateException(type);
                        }

                        type = parts[0];
                        String name = parts[1];
                        sdcClassLoader = SDCClassLoader.getStageClassLoader(type, name, (List)entry.getValue(), apiCL);
                        if (((String)entry.getKey()).endsWith(sparkLib)) {
                           if (sparkCL != null) {
                              throw new IllegalStateException("Found two classloaders for " + sparkLib);
                           }

                           sparkCL = sdcClassLoader;
                        }

                        if (sparkProcessorLibs.contains(entry.getKey())) {
                           if (transformerCLs == null) {
                              transformerCLs = new ArrayList();
                           }

                           transformerCLs.add(sdcClassLoader);
                        }
                     }

                     if (sparkCL == null) {
                        throw new IllegalStateException("Could not find classloader for " + sparkLib);
                     } else {
                        try {
                           Class runtimeModuleClz = Class.forName("com.streamsets.datacollector.main.SlaveRuntimeModule", true, containerCL);
                           Method setStageLibraryClassLoadersMethod = runtimeModuleClz.getMethod("setStageLibraryClassLoaders", List.class);
                           setStageLibraryClassLoadersMethod.invoke(null, stageLibrariesCLs);
                        } catch (Exception var25) {
                           String msg = "Error trying to bookstrap Spark while setting stage classloaders: " + var25;
                           throw new IllegalStateException(msg, var25);
                        }

                        initialized = true;
                     }
                  }
               }
            }
         }
      }
   }

   private static String escapedPipelineName(ClassLoader apiCL, String name) {
      try {
         Class pipelineUtils = apiCL.loadClass("com.streamsets.pipeline.api.impl.PipelineUtils");
         Method escapedPipelineName = pipelineUtils.getMethod("escapedPipelineName", String.class);
         return (String)escapedPipelineName.invoke(null, name);
      } catch (Exception var4) {
         throw new RuntimeException("Error escaping pipeline name '" + name + "': " + var4, var4);
      }
   }

   public static Object startPipeline(Runnable postBatchRunnable) throws Exception {
      initialize();
      ClassLoader originalClassLoader = Thread.currentThread().getContextClassLoader();

      Object var4;
      try {
         Thread.currentThread().setContextClassLoader(containerCL);
         Class embeddedPipelineFactoryClz = Class.forName("com.streamsets.datacollector.EmbeddedDataCollectorFactory", true, containerCL);
         Method createPipelineMethod = embeddedPipelineFactoryClz.getMethod("startPipeline", Runnable.class);
         var4 = createPipelineMethod.invoke(null, postBatchRunnable);
      } catch (Exception var8) {
         String msg = "Error trying to create pipeline: " + var8;
         throw new IllegalStateException(msg, var8);
      } finally {
         Thread.currentThread().setContextClassLoader(originalClassLoader);
      }

      return var4;
   }

   private static String getSourceLibraryName() throws Exception {
      try {
         return (String)callOnPiplineConfigurationUtil("getSourceLibName");
      } catch (Exception var2) {
         String msg = "Error trying to retrieve library name from pipeline json: " + var2;
         throw new IllegalStateException(msg, var2);
      }
   }

   public static List getSparkProcessorLibraryNames() throws Exception {
      return (List)callOnPiplineConfigurationUtil("getSparkProcessorConf");
   }

   private static Object callOnPiplineConfigurationUtil(String method) throws Exception {
      ClassLoader originalClassLoader = Thread.currentThread().getContextClassLoader();

      Object var4;
      try {
         Thread.currentThread().setContextClassLoader(containerCL);
         Class pipelineConfigurationUtil = Class.forName("com.streamsets.datacollector.util.PipelineConfigurationUtil", true, containerCL);
         Method m = pipelineConfigurationUtil.getMethod(method, String.class);
         var4 = m.invoke(null, pipelineJson);
      } finally {
         Thread.currentThread().setContextClassLoader(originalClassLoader);
      }

      return var4;
   }

   public static void createTransformers(JavaSparkContext context, SparkSession sparkSession) throws Exception {
      transformers = new ArrayList();
      if (transformerCLs != null) {
         List configs = (List)callOnPiplineConfigurationUtil("getSparkTransformers");
         Iterator var3 = configs.iterator();

         while(var3.hasNext()) {
            Object transformerConfig = var3.next();

            try {
               String transformerClass = (String)transformerConfig.getClass().getMethod("getTransformerClass").invoke(transformerConfig);
               Class clazz = Class.forName(transformerClass);
               SparkTransformer transformer = (SparkTransformer)clazz.newInstance();
               List params = (List)transformerConfig.getClass().getMethod("getTransformerParameters").invoke(transformerConfig);

               try {
                  Method sparkSessionInit = transformer.getClass().getMethod("init", SparkSession.class, List.class);
                  sparkSessionInit.invoke(transformer, sparkSession, params);
               } catch (NoSuchMethodException var10) {
                  System.out.format("SparkSession support not found in SparkTransformer: %s", var10);
               }

               transformer.init(context, params);
               transformers.add(transformer);
            } catch (Exception var11) {
               throw new RuntimeException(var11);
            }
         }

      }
   }

   public static List getTransformers() {
      return transformers;
   }

   public static Object getClusterFunction(String id) throws Exception {
      initialize();
      ClassLoader originalClassLoader = Thread.currentThread().getContextClassLoader();

      Object var2;
      try {
         Thread.currentThread().setContextClassLoader(sparkCL);
         var2 = Class.forName("com.streamsets.pipeline.cluster.ClusterFunctionImpl", true, sparkCL).getMethod("create", Properties.class, String.class, String.class).invoke(null, properties, id, dataDir);
      } catch (Exception var7) {
         String msg = "Error trying to obtain ClusterFunction Class: " + var7;
         throw new IllegalStateException(msg, var7);
      } finally {
         Thread.currentThread().setContextClassLoader(originalClassLoader);
      }

      return var2;
   }

   public static void printSystemPropsEnvVariables() {
      Map env = System.getenv();
      System.out.println("Below are the environment variables: ");
      Iterator var1 = env.entrySet().iterator();

      while(var1.hasNext()) {
         Map.Entry mapEntry = (Map.Entry)var1.next();
         System.out.format("%s=%s%n", mapEntry.getKey(), mapEntry.getValue());
      }

      Properties p = System.getProperties();
      System.out.println("\n\n Below are the Java system properties: ");
      Iterator var5 = p.entrySet().iterator();

      while(var5.hasNext()) {
         Map.Entry mapEntry = (Map.Entry)var5.next();
         System.out.format("%s=%s%n", (String)mapEntry.getKey(), (String)mapEntry.getValue());
      }

   }
}
