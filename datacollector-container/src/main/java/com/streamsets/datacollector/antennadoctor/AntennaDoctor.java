package com.streamsets.datacollector.antennadoctor;

import com.streamsets.datacollector.antennadoctor.engine.AntennaDoctorEngine;
import com.streamsets.datacollector.antennadoctor.engine.context.AntennaDoctorContext;
import com.streamsets.datacollector.antennadoctor.engine.context.AntennaDoctorStageContext;
import com.streamsets.datacollector.antennadoctor.storage.AntennaDoctorStorage;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.task.AbstractTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.ErrorCode;
import java.util.Collections;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AntennaDoctor extends AbstractTask implements AntennaDoctorTask, AntennaDoctorStorage.NewRulesDelegate {
   private static final Logger LOG = LoggerFactory.getLogger(AntennaDoctor.class);
   private static AntennaDoctor INSTANCE = null;
   private final String productName;
   private AntennaDoctorStorage storage;
   private AntennaDoctorEngine engine;
   private final AntennaDoctorContext context;

   public static AntennaDoctor getInstance() {
      return INSTANCE;
   }

   public AntennaDoctor(String productName, RuntimeInfo runtimeInfo, BuildInfo buildInfo, Configuration configuration, StageLibraryTask stageLibraryTask) {
      super("Antenna Doctor for " + productName);
      this.productName = productName;
      this.context = new AntennaDoctorContext(runtimeInfo, buildInfo, configuration, stageLibraryTask);
      INSTANCE = this;
   }

   protected void initTask() {
      LOG.info("Initializing Antenna Doctor");
      super.initTask();
      if (!this.context.getConfiguration().get("antennadoctor.enable", false)) {
         LOG.info("Antenna Doctor is disabled");
      } else {
         this.storage = new AntennaDoctorStorage(this.productName, this.context.getBuildInfo(), this.context.getConfiguration(), this.context.getRuntimeInfo().getDataDir(), this);
         this.storage.init();
      }
   }

   protected void stopTask() {
      LOG.info("Stopping Antenna Doctor");
      INSTANCE = null;
      if (this.storage != null) {
         this.storage.stop();
         this.storage = null;
      }

      super.stopTask();
   }

   public void loadNewRules(List rules) {
      this.engine = new AntennaDoctorEngine(this.context, rules);
   }

   public AntennaDoctorContext getContext() {
      return this.context;
   }

   public List onStage(AntennaDoctorStageContext context, Exception exception) {
      AntennaDoctorEngine engine = this.engine;
      return engine != null ? engine.onStage(context, exception) : Collections.emptyList();
   }

   public List onStage(AntennaDoctorStageContext context, ErrorCode errorCode, Object... args) {
      AntennaDoctorEngine engine = this.engine;
      return engine != null ? engine.onStage(context, errorCode, args) : Collections.emptyList();
   }

   public List onStage(AntennaDoctorStageContext context, String errorMessage) {
      AntennaDoctorEngine engine = this.engine;
      return engine != null ? engine.onStage(context, errorMessage) : Collections.emptyList();
   }

   public List onRest(ErrorCode errorCode, Object... args) {
      AntennaDoctorEngine engine = this.engine;
      return engine != null ? engine.onRest(this.getContext(), errorCode, args) : Collections.emptyList();
   }

   public List onRest(Exception exception) {
      AntennaDoctorEngine engine = this.engine;
      return engine != null ? engine.onRest(this.getContext(), exception) : Collections.emptyList();
   }

   public List onValidation(AntennaDoctorStageContext context, String groupName, String configName, ErrorCode errorCode, Object... args) {
      AntennaDoctorEngine engine = this.engine;
      return engine != null ? engine.onValidation(context, groupName, configName, errorCode, args) : Collections.emptyList();
   }
}
