package com.streamsets.datacollector.store.impl;

import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.PipelineDefinition;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.store.PipelineInfo;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public class PipelineCreator {
   static final String REV = "0";
   private final PipelineDefinition pipelineDefinition;
   private final int schemaVersion;
   private final String sdcVersion;
   private final String sdcId;
   private final Supplier defaultStatsAggrInstanceSupplier;
   private final Supplier defaultTestOriginStageInstanceSupplier;
   private final Supplier defaultErrorStageInstanceSupplier;

   public PipelineCreator(PipelineDefinition pipelineDefinition, int schemaVersion, String sdcVersion, String sdcId, Supplier defaultStatsAggrInstanceSupplier, Supplier defaultTestOriginStageInstanceSupplier, Supplier defaultErrorStageInstanceSupplier) {
      this.pipelineDefinition = pipelineDefinition;
      this.schemaVersion = schemaVersion;
      this.sdcVersion = sdcVersion;
      this.sdcId = sdcId;
      this.defaultStatsAggrInstanceSupplier = defaultStatsAggrInstanceSupplier;
      this.defaultTestOriginStageInstanceSupplier = defaultTestOriginStageInstanceSupplier;
      this.defaultErrorStageInstanceSupplier = defaultErrorStageInstanceSupplier;
   }

   public PipelineConfiguration create(String user, String pipelineId, String pipelineTitle, String description, Date date) {
      UUID uuid = UUID.randomUUID();
      PipelineInfo info = new PipelineInfo(pipelineId, pipelineTitle, description, date, date, user, user, "0", uuid, false, null, this.sdcVersion, this.sdcId);
      PipelineConfiguration pipeline = new PipelineConfiguration(this.schemaVersion, 42, pipelineId, uuid, pipelineTitle, description, this.pipelineDefinition.getPipelineDefaultConfigs(), Collections.emptyMap(), null, Collections.emptyList(), (StageConfiguration)this.defaultErrorStageInstanceSupplier.get(), (StageConfiguration)this.defaultStatsAggrInstanceSupplier.get(), Collections.emptyList(), Collections.emptyList(), (StageConfiguration)this.defaultTestOriginStageInstanceSupplier.get());
      pipeline.setPipelineInfo(info);
      return pipeline;
   }
}
