package com.streamsets.datacollector.store.impl;

import com.streamsets.datacollector.config.*;
import com.streamsets.datacollector.store.PipelineInfo;

import java.util.*;
import java.util.function.Supplier;

public class FragmentCreator {
   static final String REV = "0";
   private final PipelineFragmentDefinition fragmentDefinition;
   private final int schemaVersion;
   private final int version;
   private final String sdcVersion;
   private final String sdcId;
   private final Supplier defaultTestOriginStageInstanceSupplier;

   public FragmentCreator(PipelineFragmentDefinition fragmentDefinition, int version, int schemaVersion, String sdcVersion, String sdcId, Supplier defaultTestOriginStageInstanceSupplier) {
      this.fragmentDefinition = fragmentDefinition;
      this.schemaVersion = schemaVersion;
      this.sdcVersion = sdcVersion;
      this.sdcId = sdcId;
      this.version = version;
      this.defaultTestOriginStageInstanceSupplier = defaultTestOriginStageInstanceSupplier;
   }

   public PipelineFragmentConfiguration create(String user, String pipelineId, String pipelineTitle, String description, Date date) {
      UUID uuid = UUID.randomUUID();
      PipelineInfo info = new PipelineInfo(pipelineId, pipelineTitle, description, date, date, user, user, "0", uuid, false, null, this.sdcVersion, this.sdcId);
      PipelineFragmentConfiguration fragment = new PipelineFragmentConfiguration(uuid, version, schemaVersion, pipelineTitle, pipelineId, pipelineId, description, Collections.emptyList(), Collections.emptyList(), Collections.emptyMap(), fragmentDefinition.getPipelineFragmentDefaultConfigs(), (StageConfiguration)this.defaultTestOriginStageInstanceSupplier.get());
      fragment.setPipelineInfo(info);
      return fragment;
   }
}
