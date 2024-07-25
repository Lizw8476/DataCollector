package com.streamsets.datacollector.main;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.PipelineDefinition;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.credential.CredentialStoresTask;
import com.streamsets.datacollector.credential.CredentialStoresTaskImpl;
import com.streamsets.datacollector.execution.EventListenerManager;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.restapi.PipelineStoreResource;
import com.streamsets.datacollector.restapi.StageLibraryResource;
import com.streamsets.datacollector.restapi.bean.DefinitionsJson;
import com.streamsets.datacollector.restapi.bean.PipelineEnvelopeJson;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.store.impl.PipelineCreator;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.PipelineConfigurationUtil;
import com.streamsets.pipeline.BootstrapMain;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.impl.Utils;
import io.airlift.airline.Arguments;
import io.airlift.airline.Command;
import io.airlift.airline.Option;
import java.io.File;
import java.io.FileFilter;
import java.io.FileReader;
import java.io.IOException;
import java.io.OutputStream;
import java.io.Reader;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import org.apache.commons.lang3.function.Failable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Command(
   name = "draft-pipeline"
)
public class DraftPipelineCommand extends MetadataGeneratorMain.MetadataCommand {
   private static final Logger LOG = LoggerFactory.getLogger(DraftPipelineCommand.class);
   private static final String CONFIG_CP_VALIDATION = "stagelibs.classpath.validation.enable";
   private static final String SYSTEM_LIBS_BLACK_LIST_KEY = "system.stagelibs.blacklist";
   private static final ObjectMapper mapper = ObjectMapperFactory.get();
   @Option(
      name = {"--schema-version"},
      description = "Desired schema version for metadata",
      arity = 1
   )
   protected int schemaVersion = 2;
   protected File confDir = new File(System.getProperty("sdc.conf.dir", "."));
   protected Configuration configuration = null;
   @Arguments(
      description = "Stage library directories to include in metadata",
      required = true
   )
   protected List<File> stageLibDirs = new ArrayList();

   public DraftPipelineCommand() {
      if (!this.confDir.exists()) {
         throw new RuntimeException(Utils.format("Configuration directory does not exist: {}", new Object[]{this.confDir}));
      }
   }

   protected Configuration provideConfiguration() {
      Configuration conf = new Configuration();

      try {
         Reader r = new FileReader(new File(this.confDir, "sdc.properties"));

         try {
            conf.load(r);
         } catch (Throwable var6) {
            try {
               r.close();
            } catch (Throwable var5) {
               var6.addSuppressed(var5);
            }

            throw var6;
         }

         r.close();
      } catch (IOException var7) {
         LOG.warn("Product configuration not found: " + var7.getMessage(), var7);
      }

      if (!conf.hasName("stagelibs.classpath.validation.enable")) {
         conf.set("stagelibs.classpath.validation.enable", false);
      }

      if (!conf.hasName("system.stagelibs.blacklist")) {
         LOG.warn("Stagelib blacklist not configured: system.stagelibs.blacklist");
      }

      return conf;
   }

   public Configuration getConfiguration() {
      if (this.configuration == null) {
         this.configuration = this.provideConfiguration();
      }

      return this.configuration;
   }

   protected List getClassLoaders() {
      Set filteredStageLibs = BootstrapMain.getSystemStageLibs(this.confDir.toString(), "sdc");
      FileFilter filter = BootstrapMain.createStageLibFilter(filteredStageLibs);
      return (List)this.stageLibDirs.stream().flatMap((stageLibDir) -> {
         File[] stageLibFolders;
         if (stageLibDir.exists()) {
            stageLibFolders = stageLibDir.listFiles(filter);
            if (stageLibFolders == null) {
               throw new RuntimeException(Utils.format("No stage library dirs under {}", new Object[]{stageLibDir}));
            }
         } else {
            stageLibFolders = new File[0];
         }

         return Arrays.stream(stageLibFolders);
      }).map((folder) -> {
         return new File(folder, "lib");
      }).map(Failable.asFunction(this::getStagelibClassLoader)).collect(ImmutableList.toImmutableList());
   }

   protected DefinitionsJson getMetadata(StageLibraryTask stageLibrary) {
      DefinitionsJson definitions = StageLibraryResource.getDefinitionsJson(stageLibrary, (HideStage.Type)null, String.valueOf(this.schemaVersion));
      definitions.setExecutorVersion(ProductBuildInfo.getDefault().getVersion());
      return definitions;
   }

   protected void generateAdditionalMetadata(RuntimeInfo runtimeInfo, StageLibraryTask stageLibrary) throws IOException {
      CredentialStoresTask credentialStoresTask = new CredentialStoresTaskImpl(runtimeInfo, this.getConfiguration(), stageLibrary, new EventListenerManager());
      credentialStoresTask.init();
      credentialStoresTask.run();
      DefaultStages defaultStages = new DefaultStages(stageLibrary);
      PipelineDefinition var10002 = stageLibrary.getPipeline();
      String var10004 = MetadataGeneratorMain.BUILD_INFO.getVersion();
      String var10005 = runtimeInfo.getId();
      Objects.requireNonNull(defaultStages);
      Supplier var10006 = () -> {
         return defaultStages.getDefaultStatsAggrStageInstance();
      };
      Objects.requireNonNull(defaultStages);
      Supplier var10007 = () -> {
         return defaultStages.getDefaultTestOriginStageInstance();
      };
      Objects.requireNonNull(defaultStages);
      PipelineCreator pipelineCreator = new PipelineCreator(var10002, 6, var10004, var10005, var10006, var10007, () -> {
         return defaultStages.getDefaultErrorStageInstance();
      });
      PipelineConfiguration pipelineConfig = pipelineCreator.create("", "", "", "", null);
      RuleDefinitions ruleDefinitions = new RuleDefinitions(3, 3, PipelineStoreResource.createMetricsRuleDefinitions(0L), Collections.emptyList(), Collections.emptyList(), Collections.emptyList(), null, stageLibrary.getPipelineRules().getPipelineRulesDefaultConfigs());
      PipelineEnvelopeJson pipelineEnvelope = PipelineConfigurationUtil.getPipelineEnvelope(stageLibrary, credentialStoresTask, this.getConfiguration(), pipelineConfig, ruleDefinitions, false, true, false);
      ObjectNode draftPipeline = (ObjectNode)mapper.convertValue(pipelineEnvelope, ObjectNode.class);
      draftPipeline.withObject("/pipelineConfig/info").set("uuid", null);
      draftPipeline.withObject("/pipelineConfig").set("uuid", null);
      OutputStream out = Files.newOutputStream((new File(this.output, "draft-pipeline.json")).toPath());

      try {
         mapper.writeValue(out, draftPipeline);
      } catch (Throwable var14) {
         if (out != null) {
            try {
               out.close();
            } catch (Throwable var13) {
               var14.addSuppressed(var13);
            }
         }

         throw var14;
      }

      if (out != null) {
         out.close();
      }

      credentialStoresTask.stop();
   }

   private static class DefaultStages {
      private final StageLibraryTask stageLibrary;

      private DefaultStages(StageLibraryTask stageLibrary) {
         this.stageLibrary = stageLibrary;
      }

      private StageConfiguration getDefaultTestOriginStageInstance() {
         StageConfiguration testOriginStageInstance = PipelineConfigurationUtil.getStageConfigurationWithDefaultValues(this.stageLibrary, "streamsets-datacollector-dev-lib", "com_streamsets_pipeline_stage_devtest_rawdata_RawDataDSource", "com_streamsets_pipeline_stage_devtest_rawdata_RawDataDSource_TestOriginStage", "Test Origin - ");
         if (testOriginStageInstance != null) {
            testOriginStageInstance.setOutputLanes(ImmutableList.of(testOriginStageInstance.getInstanceName() + "OutputLane1"));
         }

         return testOriginStageInstance;
      }

      private StageConfiguration getDefaultStatsAggrStageInstance() {
         return PipelineConfigurationUtil.getStageConfigurationWithDefaultValues(this.stageLibrary, "streamsets-datacollector-basic-lib", "com_streamsets_pipeline_stage_destination_devnull_StatsDpmDirectlyDTarget", "statsAggregatorStageInstance", "Stats Aggregator -");
      }

      private StageConfiguration getDefaultErrorStageInstance() {
         return PipelineConfigurationUtil.getStageConfigurationWithDefaultValues(this.stageLibrary, "streamsets-datacollector-basic-lib", "com_streamsets_pipeline_stage_destination_devnull_ToErrorNullDTarget", "errorStageStageInstance", "Error -");
      }

      // $FF: synthetic method
      DefaultStages(StageLibraryTask x0, Object x1) {
         this(x0);
      }
   }
}
