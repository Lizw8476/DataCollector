package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.streamsets.datacollector.config.StageDefinition;
import java.util.ArrayList;
import java.util.List;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class StageInfoJson {
   private String name;
   private String type;
   private String label;
   private String description;
   private int version;
   private boolean errorStage;
   private boolean statsAggregatorStage;
   private boolean connectionVerifierStage;
   private boolean beta;
   private String icon;
   private String onlineHelpRefUrl;
   private List<String> tags = new ArrayList();

   public StageInfoJson() {
   }

   public StageInfoJson(StageDefinition stageDefinition) {
      this.name = stageDefinition.getName();
      this.type = stageDefinition.getType().name();
      this.label = stageDefinition.getLabel();
      this.description = stageDefinition.getDescription();
      this.version = stageDefinition.getVersion();
      this.errorStage = stageDefinition.isErrorStage();
      this.statsAggregatorStage = stageDefinition.isStatsAggregatorStage();
      this.connectionVerifierStage = stageDefinition.isConnectionVerifierStage();
      this.beta = stageDefinition.isBeta();
      this.icon = stageDefinition.getIcon();
      this.tags = stageDefinition.getTags();
   }

   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   public String getType() {
      return this.type;
   }

   public void setType(String type) {
      this.type = type;
   }

   public String getLabel() {
      return this.label;
   }

   public void setLabel(String label) {
      this.label = label;
   }

   public String getDescription() {
      return this.description;
   }

   public void setDescription(String description) {
      this.description = description;
   }

   public int getVersion() {
      return this.version;
   }

   public void setVersion(int version) {
      this.version = version;
   }

   public boolean isErrorStage() {
      return this.errorStage;
   }

   public void setErrorStage(boolean errorStage) {
      this.errorStage = errorStage;
   }

   public boolean isStatsAggregatorStage() {
      return this.statsAggregatorStage;
   }

   public void setStatsAggregatorStage(boolean statsAggregatorStage) {
      this.statsAggregatorStage = statsAggregatorStage;
   }

   public boolean isBeta() {
      return this.beta;
   }

   public void setBeta(boolean beta) {
      this.beta = beta;
   }

   public String getIcon() {
      return this.icon;
   }

   public void setIcon(String icon) {
      this.icon = icon;
   }

   public String getOnlineHelpRefUrl() {
      return this.onlineHelpRefUrl;
   }

   public void setOnlineHelpRefUrl(String onlineHelpRefUrl) {
      this.onlineHelpRefUrl = onlineHelpRefUrl;
   }

   public List getTags() {
      return this.tags;
   }

   public void setTags(List tags) {
      this.tags = tags;
   }

   public boolean isConnectionVerifierStage() {
      return this.connectionVerifierStage;
   }

   public void setConnectionVerifierStage(boolean connectionVerifierStage) {
      this.connectionVerifierStage = connectionVerifierStage;
   }
}
