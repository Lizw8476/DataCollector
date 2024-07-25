package com.streamsets.datacollector.runner;

import com.codahale.metrics.Counter;
import com.codahale.metrics.Gauge;
import com.codahale.metrics.Histogram;
import com.codahale.metrics.Meter;
import com.codahale.metrics.MetricRegistry;
import com.codahale.metrics.Timer;
import com.google.common.base.Preconditions;
import com.streamsets.datacollector.antennadoctor.AntennaDoctor;
import com.streamsets.datacollector.antennadoctor.engine.context.AntennaDoctorStageContext;
import com.streamsets.datacollector.config.ConfigDefinition;
import com.streamsets.datacollector.definition.ConcreteELDefinitionExtractor;
import com.streamsets.datacollector.el.ELEvaluator;
import com.streamsets.datacollector.el.ELVariables;
import com.streamsets.datacollector.email.EmailException;
import com.streamsets.datacollector.email.EmailSender;
import com.streamsets.datacollector.metrics.MetricsConfigurator;
import com.streamsets.datacollector.record.RecordImpl;
import com.streamsets.datacollector.record.io.JsonWriterReaderFactory;
import com.streamsets.datacollector.record.io.RecordWriterReaderFactory;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.ElUtil;
import com.streamsets.datacollector.validation.Issue;
import com.streamsets.pipeline.api.ConfigIssue;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.StageType;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.ext.ContextExtensions;
import com.streamsets.pipeline.api.ext.JsonObjectReader;
import com.streamsets.pipeline.api.ext.JsonRecordWriter;
import com.streamsets.pipeline.api.ext.RecordReader;
import com.streamsets.pipeline.api.ext.RecordWriter;
import com.streamsets.pipeline.api.ext.Sampler;
import com.streamsets.pipeline.api.ext.json.Mode;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.sampling.RecordSampler;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class ProtoContext implements ProtoConfigurableEntity.Context, ContextExtensions {
   private static final Logger LOG = LoggerFactory.getLogger(ProtoContext.class);
   private static final String CUSTOM_METRICS_PREFIX = "custom.";
   protected static final String STAGE_CONF_PREFIX = "stage.conf_";
   private static final String SDC_RECORD_SAMPLING_POPULATION_SIZE = "sdc.record.sampling.population.size";
   private static final String SDC_RECORD_SAMPLING_SAMPLE_SIZE = "sdc.record.sampling.sample.size";
   private final Configuration configuration;
   private final Map configToElDefMap;
   private final Map constants;
   private final EmailSender emailSender;
   protected final MetricRegistry metrics;
   protected final String pipelineId;
   protected final int runnerId;
   protected int runnerCount;
   protected final String rev;
   private final Sampler sampler;
   protected final String stageInstanceName;
   protected final String serviceInstanceName;
   protected final String resourcesDir;
   protected final AntennaDoctor antennaDoctor;
   protected final AntennaDoctorStageContext antennaDoctorContext;
   protected final StatsCollector statsCollector;
   static final Object[] NULL_ONE_ARG = new Object[]{null};

   protected ProtoContext(Configuration configuration, Map configToElDefMap, Map constants, EmailSender emailSender, MetricRegistry metrics, String pipelineId, String rev, int runnerId, String stageInstanceName, StageType stageType, String serviceInstanceName, String resourcesDir, AntennaDoctor antennaDoctor, AntennaDoctorStageContext antennaDoctorStageContext, StatsCollector statsCollector) {
      this.configuration = configuration.getSubSetConfiguration("stage.conf_", true);
      this.configToElDefMap = configToElDefMap;
      this.constants = constants;
      this.emailSender = emailSender;
      this.metrics = metrics;
      this.pipelineId = pipelineId;
      this.rev = rev;
      this.runnerId = runnerId;
      this.runnerCount = 1;
      this.stageInstanceName = stageInstanceName;
      this.serviceInstanceName = serviceInstanceName;
      this.resourcesDir = resourcesDir;
      this.antennaDoctor = antennaDoctor;
      this.antennaDoctorContext = antennaDoctorStageContext;
      this.statsCollector = statsCollector;
      int sampleSize = configuration.get("sdc.record.sampling.sample.size", 1);
      int populationSize = configuration.get("sdc.record.sampling.population.size", 10000);
      this.sampler = new RecordSampler(this, stageType == StageType.SOURCE, sampleSize, populationSize);
   }

   protected static Map getConfigToElDefMap(List configs) {
      Map configToElDefMap = new HashMap();
      Iterator var2 = configs.iterator();

      while(true) {
         ConfigDefinition configDefinition;
         do {
            do {
               if (!var2.hasNext()) {
                  return configToElDefMap;
               }

               configDefinition = (ConfigDefinition)var2.next();
               configToElDefMap.put(configDefinition.getFieldName(), ElUtil.getElDefClassArray(configDefinition.getElDefs()));
            } while(configDefinition.getModel() == null);
         } while(configDefinition.getModel().getConfigDefinitions() == null);

         Iterator var4 = configDefinition.getModel().getConfigDefinitions().iterator();

         while(var4.hasNext()) {
            ConfigDefinition configDef = (ConfigDefinition)var4.next();
            configToElDefMap.put(configDef.getFieldName(), ElUtil.getElDefClassArray(configDef.getElDefs()));
         }
      }
   }

   public String getConfig(String configName) {
      return this.configuration.get(configName, null);
   }

   public com.streamsets.pipeline.api.Configuration getConfiguration() {
      return this.configuration;
   }

   public int getRunnerId() {
      return this.runnerId;
   }

   public int getRunnerCount() {
      return this.runnerCount;
   }

   public void setRunnerCount(int count) {
      this.runnerCount = count;
   }

   public String getResourcesDirectory() {
      return this.resourcesDir;
   }

   public Record createRecord(String recordSourceId) {
      return new RecordImpl(this.stageInstanceName, recordSourceId, (byte[])null, null);
   }

   public Record createRecord(String recordSourceId, byte[] raw, String rawMime) {
      return new RecordImpl(this.stageInstanceName, recordSourceId, raw, rawMime);
   }

   public Map getPipelineConstants() {
      return this.constants;
   }

   public ConfigIssue createConfigIssue(String configGroup, String configName, ErrorCode errorCode, Object... args) {
      Preconditions.checkNotNull(errorCode, "errorCode cannot be null");
      args = args != null ? (Object[])args.clone() : NULL_ONE_ARG;
      if (this.statsCollector != null) {
         this.statsCollector.errorCode(errorCode);
      }

      ConfigIssueImpl issue = new ConfigIssueImpl(this.stageInstanceName, this.serviceInstanceName, configGroup, configName, errorCode, args);
      if (this.antennaDoctor != null) {
         issue.setAntennaDoctorMessages(this.antennaDoctor.onValidation(this.antennaDoctorContext, configGroup, configName, errorCode, args));
      }

      return issue;
   }

   public MetricRegistry getMetrics() {
      return this.metrics;
   }

   public Timer createTimer(String name) {
      return MetricsConfigurator.createStageTimer(this.getMetrics(), "custom." + this.stageInstanceName + "." + name + "." + this.runnerId, this.pipelineId, this.rev);
   }

   public Timer getTimer(String name) {
      return MetricsConfigurator.getTimer(this.getMetrics(), "custom." + this.stageInstanceName + "." + name + "." + this.runnerId);
   }

   public Meter createMeter(String name) {
      return MetricsConfigurator.createStageMeter(this.getMetrics(), "custom." + this.stageInstanceName + "." + name + "." + this.runnerId, this.pipelineId, this.rev);
   }

   public Meter getMeter(String name) {
      return MetricsConfigurator.getMeter(this.getMetrics(), "custom." + this.stageInstanceName + "." + name + "." + this.runnerId);
   }

   public Counter createCounter(String name) {
      return MetricsConfigurator.createStageCounter(this.getMetrics(), "custom." + this.stageInstanceName + "." + name + "." + this.runnerId, this.pipelineId, this.rev);
   }

   public Counter getCounter(String name) {
      return MetricsConfigurator.getCounter(this.getMetrics(), "custom." + this.stageInstanceName + "." + name + "." + this.runnerId);
   }

   public Histogram createHistogram(String name) {
      return MetricsConfigurator.createStageHistogram5Min(this.getMetrics(), "custom." + this.stageInstanceName + "." + name + "." + this.runnerId, this.pipelineId, this.rev);
   }

   public Histogram getHistogram(String name) {
      return MetricsConfigurator.getHistogram(this.getMetrics(), "custom." + this.stageInstanceName + "." + name + "." + this.runnerId);
   }

   public Gauge createGauge(String name) {
      return MetricsConfigurator.createStageGauge(this.getMetrics(), "custom." + this.stageInstanceName + "." + name + "." + this.runnerId, null, this.pipelineId, this.rev);
   }

   public Gauge createGauge(String name, Comparator comparator) {
      return MetricsConfigurator.createStageGauge(this.getMetrics(), "custom." + this.stageInstanceName + "." + name + "." + this.runnerId, comparator, this.pipelineId, this.rev);
   }

   public Gauge getGauge(String name) {
      return MetricsConfigurator.getGauge(this.getMetrics(), "custom." + this.stageInstanceName + "." + name + "." + this.runnerId);
   }

   public void parseEL(String el) throws ELEvalException {
      ELEvaluator.parseEL(el);
   }

   public ELVars createELVars() {
      return new ELVariables(this.constants);
   }

   public ELEval createELEval(String configName) {
      return this.createELEval(configName, (Class[])this.configToElDefMap.get(configName));
   }

   public ELEval createELEval(String configName, Class... elDefClasses) {
      List classes = new ArrayList();
      Class[] configClasses = (Class[])this.configToElDefMap.get(configName);
      if (configClasses != null) {
         Collections.addAll(classes, configClasses);
      }

      if (elDefClasses != null) {
         Collections.addAll(classes, elDefClasses);
      }

      return new ELEvaluator(configName, true, this.constants, ConcreteELDefinitionExtractor.get(), (Class[])classes.toArray(new Class[classes.size()]));
   }

   public RecordReader createRecordReader(InputStream inputStream, long initialPosition, int maxObjectLen) throws IOException {
      return RecordWriterReaderFactory.createRecordReader(inputStream, initialPosition, maxObjectLen);
   }

   public RecordWriter createRecordWriter(OutputStream outputStream) throws IOException {
      return RecordWriterReaderFactory.createRecordWriter((ProtoConfigurableEntity.Context)this, outputStream);
   }

   public void notify(List addresses, String subject, String body) throws StageException {
      try {
         this.emailSender.send(addresses, subject, body);
      } catch (EmailException var5) {
         LOG.error(Utils.format(ContainerError.CONTAINER_01001.getMessage(), new Object[]{var5.toString(), var5}));
         throw new StageException(ContainerError.CONTAINER_01001, new Object[]{var5.toString(), var5});
      }
   }

   public Sampler getSampler() {
      return this.sampler;
   }

   public JsonObjectReader createJsonObjectReader(Reader reader, long initialPosition, Mode mode, Class objectClass) throws IOException {
      return JsonWriterReaderFactory.createObjectReader(reader, initialPosition, mode, objectClass);
   }

   public JsonObjectReader createJsonObjectReader(Reader reader, long initialPosition, int maxObjectLen, Mode mode, Class objectClass) throws IOException {
      return JsonWriterReaderFactory.createObjectReader(reader, initialPosition, mode, objectClass, maxObjectLen);
   }

   public JsonRecordWriter createJsonRecordWriter(Writer writer, Mode mode) throws IOException {
      return JsonWriterReaderFactory.createRecordWriter(writer, mode);
   }

   static class ConfigIssueImpl extends Issue implements ConfigIssue {
      public ConfigIssueImpl(String stageName, String serviceName, String configGroup, String configName, ErrorCode errorCode, Object... args) {
         super(stageName, serviceName, configGroup, configName, errorCode, args);
      }
   }
}
