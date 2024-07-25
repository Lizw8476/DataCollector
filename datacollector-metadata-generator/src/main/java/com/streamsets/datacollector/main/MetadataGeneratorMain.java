package com.streamsets.datacollector.main;

import com.codahale.metrics.MetricRegistry;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.definition.ConcreteELDefinitionExtractor;
import com.streamsets.datacollector.execution.alerts.DataRuleEvaluator;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.restapi.bean.BeanHelper;
import com.streamsets.datacollector.restapi.bean.DefinitionsJson;
import com.streamsets.datacollector.restapi.bean.PipelineConfigurationJson;
import com.streamsets.datacollector.stagelibrary.ClassLoaderStageLibraryTask;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.stagelibrary.StageLibraryUtil;
import com.streamsets.datacollector.store.impl.PipelineCreator;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.SDCClassLoader;
import com.streamsets.pipeline.api.impl.Utils;
import io.airlift.airline.Cli;
import io.airlift.airline.Command;
import io.airlift.airline.Help;
import io.airlift.airline.Option;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.net.MalformedURLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import org.apache.commons.io.IOUtils;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MetadataGeneratorMain {
   private static final Logger LOG = LoggerFactory.getLogger(MetadataGeneratorMain.class);
   static final BuildInfo BUILD_INFO = ProductBuildInfo.getDefault();
   private static final String EL_CONSTANT_DEFS = "elConstantDefinitions";
   private static final String EL_FUNCTION_DEFS = "elFunctionDefinitions";

   public static void main(String[] args) {
      if (System.getProperty("sdc.conf.dir") == null) {
         System.setProperty("sdc.conf.dir", System.getProperty("user.dir"));
      }

      Configuration.setFileRefsBaseDir(new File(System.getProperty("sdc.conf.dir")));
      Cli.CliBuilder cliBuilder = Cli.builder("streamsets metadata-generator").withDescription("Generates pipeline executor and stage libraries metadata for StreamSets Cloud").withDefaultCommand(Help.class).withCommands(Help.class, new Class[]{ExecutorMetadataCommand.class, StageLibMetadataCommand.class, DraftPipelineCommand.class});
      Runnable runnable = (Runnable)cliBuilder.build().parse(args);
      runnable.run();
   }

   @Command(
      name = "pipeline-executor"
   )
   public static class ExecutorMetadataCommand extends MetadataCommand {
      protected DefinitionsJson getMetadata(StageLibraryTask stageLibrary) {
         List stageDefinitions = stageLibrary.getStages();
         DefinitionsJson definitions = new DefinitionsJson();
         definitions.setExecutorVersion(ProductBuildInfo.getDefault().getVersion());
         List pipeline = new ArrayList(1);
         pipeline.add(BeanHelper.wrapPipelineDefinition(stageLibrary.getPipeline()));
         definitions.setPipeline(pipeline);
         List pipelineFragment = new ArrayList(1);
         pipelineFragment.add(BeanHelper.wrapPipelineFragmentDefinition(stageLibrary.getPipelineFragment()));
         definitions.setPipelineFragment(pipelineFragment);
         List serviceDefinitions = stageLibrary.getServiceDefinitions();
         definitions.setServices(BeanHelper.wrapServiceDefinitions(serviceDefinitions));
         List pipelineRules = new ArrayList(1);
         pipelineRules.add(BeanHelper.wrapPipelineRulesDefinition(stageLibrary.getPipelineRules()));
         definitions.setPipelineRules(pipelineRules);
         definitions.setRulesElMetadata(DataRuleEvaluator.getELDefinitions());
         Map map = new HashMap();
         map.put("elFunctionDefinitions", BeanHelper.wrapElFunctionDefinitionsIdx(ConcreteELDefinitionExtractor.get().getElFunctionsCatalog()));
         map.put("elConstantDefinitions", BeanHelper.wrapElConstantDefinitionsIdx(ConcreteELDefinitionExtractor.get().getELConstantsCatalog()));
         definitions.setElCatalog(map);
         return definitions;
      }

      protected void generateAdditionalMetadata(RuntimeInfo runtimeInfo, StageLibraryTask task) throws IOException {
         PipelineCreator pipelineCreator = new PipelineCreator(task.getPipeline(), 6, MetadataGeneratorMain.BUILD_INFO.getVersion(), runtimeInfo.getId(), () -> {
            return null;
         }, () -> {
            return null;
         }, () -> {
            return null;
         });
         PipelineConfiguration pipelineConfiguration = pipelineCreator.create(null, null, null, null, null);
         PipelineConfigurationJson pipelineConfigurationJson = new PipelineConfigurationJson(pipelineConfiguration);
         PrintStream out = new PrintStream(new FileOutputStream(new File(this.output, "empty-pipeline.json")));

         try {
            ObjectMapperFactory.get().writeValue(out, pipelineConfigurationJson);
         } catch (Throwable var10) {
            try {
               out.close();
            } catch (Throwable var9) {
               var10.addSuppressed(var9);
            }

            throw var10;
         }

         out.close();
      }
   }

   @Command(
      name = "stagelib"
   )
   public static class StageLibMetadataCommand extends MetadataCommand {
      @Option(
         name = {"-s", "--stagelib-dir"},
         description = "Base directory of the stage library to generate metadata from",
         arity = 1,
         required = true
      )
      private String stagelibDir;

      protected File getStagelibDir() {
         File stagelibDirFile = (new File(this.stagelibDir)).getAbsoluteFile();
         if (!stagelibDirFile.exists()) {
            System.err.printf("ERROR: Stage library directory '%s\n'", this.stagelibDir);
            System.exit(1);
         }

         File stagelibLibDirFile = new File(stagelibDirFile, "lib");
         if (!stagelibLibDirFile.exists()) {
            System.err.printf("ERROR: Stage library lib/ directory '%s\n'", stagelibLibDirFile);
            System.exit(1);
         }

         return stagelibLibDirFile;
      }

      protected List getClassLoaders() throws Exception {
         return ImmutableList.builder().addAll(super.getClassLoaders()).add(this.getStagelibClassLoader(this.getStagelibDir())).build();
      }

      protected DefinitionsJson getMetadata(StageLibraryTask stageLibrary) {
         List stageDefinitions = stageLibrary.getStages();
         DefinitionsJson definitions = new DefinitionsJson();
         if (!stageDefinitions.isEmpty()) {
            try {
               InputStream is = ((StageDefinition)stageDefinitions.get(0)).getStageClassLoader().getResourceAsStream("data-collector-library.properties");

               try {
                  Properties properties = new Properties();
                  properties.load(is);
                  definitions.setVersion(properties.getProperty("cloud.version"));
                  definitions.setCategory(properties.getProperty("cloud.category"));
                  definitions.setCategoryLabel(properties.getProperty("cloud.category.label"));
                  definitions.setExecutorVersion(properties.getProperty("cloud.executor.version"));
               } catch (Throwable var9) {
                  if (is != null) {
                     try {
                        is.close();
                     } catch (Throwable var8) {
                        var9.addSuppressed(var8);
                     }
                  }

                  throw var9;
               }

               if (is != null) {
                  is.close();
               }
            } catch (Exception var10) {
               System.err.printf("ERROR: Could not obtain cloud version/category information: '%s\n'", var10);
               System.exit(1);
            }
         }

         List stages = new ArrayList(stageDefinitions.size());
         stages.addAll(BeanHelper.wrapStageDefinitions(stageDefinitions));
         definitions.setStages(stages);
         Map map = new HashMap();
         map.put("elFunctionDefinitions", BeanHelper.wrapElFunctionDefinitionsIdx(ConcreteELDefinitionExtractor.get().getElFunctionsCatalog()));
         map.put("elConstantDefinitions", BeanHelper.wrapElConstantDefinitionsIdx(ConcreteELDefinitionExtractor.get().getELConstantsCatalog()));
         definitions.setElCatalog(map);
         Iterator var6 = stageDefinitions.iterator();

         while(var6.hasNext()) {
            StageDefinition stageDefinition = (StageDefinition)var6.next();
            this.extractIcon(stageDefinition);
            this.extractYamlUpgrader(stageDefinition);
         }

         return definitions;
      }
   }

   public abstract static class MetadataCommand implements Runnable {
      @Option(
         name = {"-o", "--output-dir"},
         description = "Directory to write metadata to",
         arity = 1,
         required = true
      )
      protected String output;

      protected @NotNull SDCClassLoader getStagelibClassLoader(File stagelibJarsDir) throws MalformedURLException {
         MetadataGeneratorMain.LOG.debug("loading stage lib: {}", stagelibJarsDir);
         return StageLibraryUtil.getStageLibClassLoader(stagelibJarsDir);
      }

      protected List getClassLoaders() throws Exception {
         String streamsetsLibs = System.getProperty("sdc.libraries.dir");
         if (streamsetsLibs == null) {
            System.err.println("ERROR: Missing 'sdc.libraries.dir' system properties");
            System.exit(1);
         }

         File dataFormatJarsLib = new File(streamsetsLibs, "/streamsets-datacollector-dataformats-lib/lib");
         SDCClassLoader dataFormatClassLoader = this.getStagelibClassLoader(dataFormatJarsLib);
         return ImmutableList.of(dataFormatClassLoader);
      }

      protected void extractIcon(StageDefinition stageDefinition) {
         String iconFile = stageDefinition.getIcon();
         if (iconFile != null && iconFile.trim().length() > 0) {
            if (iconFile.startsWith("/")) {
               iconFile = iconFile.substring(1);
            }

            File newIconFile = new File(new File(this.output), stageDefinition.getIcon());
            File newIconDir = newIconFile.getParentFile();
            if (!newIconDir.exists()) {
               newIconDir.mkdir();
            }

            try {
               InputStream iconIn = stageDefinition.getStageClassLoader().getResourceAsStream(iconFile);

               try {
                  OutputStream iconOut = new FileOutputStream(newIconFile);

                  try {
                     IOUtils.copy(iconIn, iconOut);
                  } catch (Throwable var11) {
                     try {
                        iconOut.close();
                     } catch (Throwable var10) {
                        var11.addSuppressed(var10);
                     }

                     throw var11;
                  }

                  iconOut.close();
               } catch (Throwable var12) {
                  if (iconIn != null) {
                     try {
                        iconIn.close();
                     } catch (Throwable var9) {
                        var12.addSuppressed(var9);
                     }
                  }

                  throw var12;
               }

               if (iconIn != null) {
                  iconIn.close();
               }
            } catch (IOException var13) {
               System.err.printf("ERROR: Could not extract icon for '%s': %s", stageDefinition.getName(), var13);
               System.exit(1);
            }
         }

      }

      protected void extractYamlUpgrader(StageDefinition stageDefinition) {
         String yamlFile = stageDefinition.getYamlUpgrader();
         if (yamlFile != null && yamlFile.trim().length() > 0) {
            if (yamlFile.startsWith("/")) {
               yamlFile = yamlFile.substring(1);
            }

            File newyamlFile = new File(new File(this.output), stageDefinition.getYamlUpgrader());
            File newyamlDir = newyamlFile.getParentFile();
            if (!newyamlDir.exists()) {
               newyamlDir.mkdir();
            }

            try {
               InputStream yamlIn = stageDefinition.getStageClassLoader().getResourceAsStream(yamlFile);

               try {
                  OutputStream yamlOut = new FileOutputStream(newyamlFile);

                  try {
                     IOUtils.copy(yamlIn, yamlOut);
                  } catch (Throwable var11) {
                     try {
                        yamlOut.close();
                     } catch (Throwable var10) {
                        var11.addSuppressed(var10);
                     }

                     throw var11;
                  }

                  yamlOut.close();
               } catch (Throwable var12) {
                  if (yamlIn != null) {
                     try {
                        yamlIn.close();
                     } catch (Throwable var9) {
                        var12.addSuppressed(var9);
                     }
                  }

                  throw var12;
               }

               if (yamlIn != null) {
                  yamlIn.close();
               }
            } catch (IOException var13) {
               System.err.printf("ERROR: Could not extract yaml upgrader for '%s': %s", stageDefinition.getName(), var13);
               System.exit(1);
            }
         }

      }

      protected Configuration getConfiguration() {
         return new Configuration();
      }

      protected abstract DefinitionsJson getMetadata(StageLibraryTask var1);

      protected void generateAdditionalMetadata(RuntimeInfo runtimeInfo, StageLibraryTask task) throws IOException {
      }

      public void run() {
         try {
            RuntimeInfo runtimeInfo = new RuntimeInfo("sdc", "sdc", new MetricRegistry(), this.getClassLoaders()) {
               public void init() {
               }

               public String getId() {
                  return null;
               }

               public String getMasterSDCId() {
                  return null;
               }

               public String getRuntimeDir() {
                  return System.getProperty("user.dir");
               }

               public String getDataDir() {
                  return this.getRuntimeDir();
               }

               public String getLogDir() {
                  return this.getRuntimeDir();
               }

               public boolean isClusterSlave() {
                  return false;
               }
            };
            Objects.requireNonNull(runtimeInfo);
            Utils.setSdcIdCallable(runtimeInfo::getId);
            ClassLoaderStageLibraryTask task = new ClassLoaderStageLibraryTask(runtimeInfo, MetadataGeneratorMain.BUILD_INFO, this.getConfiguration());
            task.init();
            task.run();
            File outputDir = new File(this.output);
            if (outputDir.exists()) {
               System.err.printf("ERROR: Directory '%s' already exists", outputDir.getAbsolutePath());
               System.exit(1);
            }

            if (!outputDir.mkdirs()) {
               System.err.printf("ERROR: Directory '%s' could not be created", outputDir.getAbsolutePath());
               System.exit(1);
            }

            PrintStream out = new PrintStream(new FileOutputStream(new File(this.output, "metadata.json")));

            try {
               ObjectMapperFactory.get().writeValue(out, this.getMetadata(task));
            } catch (Throwable var8) {
               try {
                  out.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }

               throw var8;
            }

            out.close();
            this.generateAdditionalMetadata(runtimeInfo, task);
            task.stop();
         } catch (Exception var9) {
            MetadataGeneratorMain.LOG.error("Error generating metadata: {}", var9.getMessage(), var9);
            System.exit(1);
         }

      }
   }
}
