package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.util.ArrayList;
import java.util.List;

@ApiModel(
   description = ""
)
public class StageDefinitionJson {
   private String name = null;
   private TypeEnum type = null;
   private String className = null;
   private String label = null;
   private String libraryLabel = null;
   private ConfigGroupDefinitionJson configGroupDefinition = null;
   private RawSourceDefinitionJson rawSourceDefinition = null;
   private Boolean errorStage = null;
   private Boolean statsAggregatorStage = null;
   private Boolean connectionVerifierStage = null;
   private Boolean pipelineLifecycleStage = null;
   private Boolean offsetCommitTrigger = null;
   private Boolean variableOutputStreams = null;
   private Integer outputStreams = null;
   private String outputStreamLabelProviderClass = null;
   private List<ServiceDependencyDefinitionJson> services = null;
   private List<String> hideStage = null;
   private List<ExecutionModesEnum> executionModes = new ArrayList<ExecutionModesEnum>();
   private List<String> outputStreamLabels = new ArrayList<String>();
   private String outputStreamsDrivenByConfig = null;
   private String description = null;
   private Boolean privateClassLoader = null;
   private String library = null;
   private List<ConfigDefinitionJson> configDefinitions = new ArrayList<ConfigDefinitionJson>();
   private String version = null;
   private String icon = null;
   private Boolean onRecordError = null;
   private Boolean preconditions = null;
   private Boolean resetOffset = null;
   private Boolean producingEvents = null;
   private String onlineHelpRefUrl = null;
   private Boolean sendsResponse = null;
   private Boolean beta = null;
   private Integer inputStreams = null;
   private String inputStreamLabelProviderClass = null;
   private List<String> inputStreamLabels = null;
   private List<String> eventDefs = new ArrayList<>();
   private Boolean bisectable = false;
   private String yamlUpgrader;
   private ExplorerSchemaJson explorerSchema;
   private List<ExplorerDefinitionJson> explorerDefinitions;
   private List<CompositeConfigDefinitionJson> compositeConfigDefinitions;
   private String dynamicLabel;

   @ApiModelProperty("")
   @JsonProperty("name")
   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   @ApiModelProperty("")
   @JsonProperty("type")
   public TypeEnum getType() {
      return this.type;
   }

   public void setType(TypeEnum type) {
      this.type = type;
   }

   @ApiModelProperty("")
   @JsonProperty("className")
   public String getClassName() {
      return this.className;
   }

   public void setClassName(String className) {
      this.className = className;
   }

   @ApiModelProperty("")
   @JsonProperty("label")
   public String getLabel() {
      return this.label;
   }

   public void setLabel(String label) {
      this.label = label;
   }

   @ApiModelProperty("")
   @JsonProperty("libraryLabel")
   public String getLibraryLabel() {
      return this.libraryLabel;
   }

   public void setLibraryLabel(String libraryLabel) {
      this.libraryLabel = libraryLabel;
   }

   @ApiModelProperty("")
   @JsonProperty("configGroupDefinition")
   public ConfigGroupDefinitionJson getConfigGroupDefinition() {
      return this.configGroupDefinition;
   }

   public void setConfigGroupDefinition(ConfigGroupDefinitionJson configGroupDefinition) {
      this.configGroupDefinition = configGroupDefinition;
   }

   @ApiModelProperty("")
   @JsonProperty("rawSourceDefinition")
   public RawSourceDefinitionJson getRawSourceDefinition() {
      return this.rawSourceDefinition;
   }

   public void setRawSourceDefinition(RawSourceDefinitionJson rawSourceDefinition) {
      this.rawSourceDefinition = rawSourceDefinition;
   }

   @ApiModelProperty("")
   @JsonProperty("errorStage")
   public Boolean getErrorStage() {
      return this.errorStage;
   }

   public void setErrorStage(Boolean errorStage) {
      this.errorStage = errorStage;
   }

   @ApiModelProperty("")
   @JsonProperty("statsAggregatorStage")
   public Boolean getStatsAggregatorStage() {
      return this.statsAggregatorStage;
   }

   public void setStatsAggregatorStage(Boolean statsAggregatorStage) {
      this.statsAggregatorStage = statsAggregatorStage;
   }

   @ApiModelProperty("")
   @JsonProperty("connectionVerifierStage")
   public Boolean getConnectionVerifierStage() {
      return this.connectionVerifierStage;
   }

   public void setConnectionVerifierStage(Boolean connectionVerifierStage) {
      this.connectionVerifierStage = connectionVerifierStage;
   }

   @ApiModelProperty("")
   @JsonProperty("pipelineLifecycleStage")
   public Boolean getPipelineLifecycleStage() {
      return this.pipelineLifecycleStage;
   }

   public void setPipelineLifecycleStage(Boolean pipelineLifecycleStage) {
      this.pipelineLifecycleStage = pipelineLifecycleStage;
   }

   @ApiModelProperty("")
   @JsonProperty("offsetCommitTrigger")
   public Boolean getOffsetCommitTrigger() {
      return this.offsetCommitTrigger;
   }

   public void setOffsetCommitTrigger(Boolean offsetCommitTrigger) {
      this.offsetCommitTrigger = offsetCommitTrigger;
   }

   @ApiModelProperty("")
   @JsonProperty("variableOutputStreams")
   public Boolean getVariableOutputStreams() {
      return this.variableOutputStreams;
   }

   public void setVariableOutputStreams(Boolean variableOutputStreams) {
      this.variableOutputStreams = variableOutputStreams;
   }

   @ApiModelProperty("")
   @JsonProperty("outputStreams")
   public Integer getOutputStreams() {
      return this.outputStreams;
   }

   public void setOutputStreams(Integer outputStreams) {
      this.outputStreams = outputStreams;
   }

   @ApiModelProperty("")
   @JsonProperty("outputStreamLabelProviderClass")
   public String getOutputStreamLabelProviderClass() {
      return this.outputStreamLabelProviderClass;
   }

   public void setOutputStreamLabelProviderClass(String outputStreamLabelProviderClass) {
      this.outputStreamLabelProviderClass = outputStreamLabelProviderClass;
   }

   @ApiModelProperty("")
   @JsonProperty("outputStreamLabels")
   public List<String> getOutputStreamLabels() {
      return this.outputStreamLabels;
   }

   public void setOutputStreamLabels(List<String> outputStreamLabels) {
      this.outputStreamLabels = outputStreamLabels;
   }

   @ApiModelProperty("")
   @JsonProperty("outputStreamsDrivenByConfig")
   public String getOutputStreamsDrivenByConfig() {
      return this.outputStreamsDrivenByConfig;
   }

   public void setOutputStreamsDrivenByConfig(String outputStreamsDrivenByConfig) {
      this.outputStreamsDrivenByConfig = outputStreamsDrivenByConfig;
   }

   @ApiModelProperty("")
   @JsonProperty("services")
   public List<ServiceDependencyDefinitionJson> getServices() {
      return this.services;
   }

   public void setServices(List<ServiceDependencyDefinitionJson> services) {
      this.services = services;
   }

   @ApiModelProperty("")
   @JsonProperty("hideStage")
   public List<String> getHideStage() {
      return this.hideStage;
   }

   public void setHideStage(List<String> hideStage) {
      this.hideStage = hideStage;
   }

   @ApiModelProperty("")
   @JsonProperty("executionModes")
   public List<ExecutionModesEnum> getExecutionModes() {
      return this.executionModes;
   }

   public void setExecutionModes(List<ExecutionModesEnum> executionModes) {
      this.executionModes = executionModes;
   }

   @ApiModelProperty("")
   @JsonProperty("description")
   public String getDescription() {
      return this.description;
   }

   public void setDescription(String description) {
      this.description = description;
   }

   @ApiModelProperty("")
   @JsonProperty("privateClassLoader")
   public Boolean getPrivateClassLoader() {
      return this.privateClassLoader;
   }

   public void setPrivateClassLoader(Boolean privateClassLoader) {
      this.privateClassLoader = privateClassLoader;
   }

   @ApiModelProperty("")
   @JsonProperty("library")
   public String getLibrary() {
      return this.library;
   }

   public void setLibrary(String library) {
      this.library = library;
   }

   @ApiModelProperty("")
   @JsonProperty("configDefinitions")
   public List<ConfigDefinitionJson> getConfigDefinitions() {
      return this.configDefinitions;
   }

   public void setConfigDefinitions(List<ConfigDefinitionJson> configDefinitions) {
      this.configDefinitions = configDefinitions;
   }

   @ApiModelProperty("")
   @JsonProperty("version")
   public String getVersion() {
      return this.version;
   }

   public void setVersion(String version) {
      this.version = version;
   }

   @ApiModelProperty("")
   @JsonProperty("icon")
   public String getIcon() {
      return this.icon;
   }

   public void setIcon(String icon) {
      this.icon = icon;
   }

   @ApiModelProperty("")
   @JsonProperty("onRecordError")
   public Boolean getOnRecordError() {
      return this.onRecordError;
   }

   public void setOnRecordError(Boolean onRecordError) {
      this.onRecordError = onRecordError;
   }

   @ApiModelProperty("")
   @JsonProperty("preconditions")
   public Boolean getPreconditions() {
      return this.preconditions;
   }

   public void setPreconditions(Boolean preconditions) {
      this.preconditions = preconditions;
   }

   @ApiModelProperty("")
   @JsonProperty("resetOffset")
   public Boolean getResetOffset() {
      return this.resetOffset;
   }

   public void setResetOffset(Boolean resetOffset) {
      this.resetOffset = resetOffset;
   }

   @ApiModelProperty("")
   @JsonProperty("producingEvents")
   public Boolean getProducingEvents() {
      return this.producingEvents;
   }

   public void setProducingEvents(Boolean producingEvents) {
      this.producingEvents = producingEvents;
   }

   @ApiModelProperty("")
   @JsonProperty("onlineHelpRefUrl")
   public String getOnlineHelpRefUrl() {
      return this.onlineHelpRefUrl;
   }

   public void setOnlineHelpRefUrl(String onlineHelpRefUrl) {
      this.onlineHelpRefUrl = onlineHelpRefUrl;
   }

   @ApiModelProperty("")
   @JsonProperty("sendsResponse")
   public Boolean getSendsResponse() {
      return this.sendsResponse;
   }

   public void setSendsResponse(Boolean sendsResponse) {
      this.sendsResponse = sendsResponse;
   }

   @ApiModelProperty("")
   @JsonProperty("beta")
   public Boolean getBeta() {
      return this.beta;
   }

   public void setBeta(Boolean beta) {
      this.beta = beta;
   }

   @ApiModelProperty("")
   @JsonProperty("inputStreams")
   public Integer getInputStreams() {
      return this.inputStreams;
   }

   public void setInputStreams(Integer inputStreams) {
      this.inputStreams = inputStreams;
   }

   @ApiModelProperty("")
   @JsonProperty("inputStreamLabelProviderClass")
   public String getInputStreamLabelProviderClass() {
      return this.inputStreamLabelProviderClass;
   }

   public void setInputStreamLabelProviderClass(String inputStreamLabelProviderClass) {
      this.inputStreamLabelProviderClass = inputStreamLabelProviderClass;
   }

   @ApiModelProperty("")
   @JsonProperty("inputStreamLabels")
   public List<String>  getInputStreamLabels() {
      return this.inputStreamLabels;
   }

   public void setInputStreamLabels(List<String> inputStreamLabels) {
      this.inputStreamLabels = inputStreamLabels;
   }

   public List<String> getEventDefs() {
      return this.eventDefs;
   }

   public void setEventDefs(List<String> eventDefs) {
      this.eventDefs = eventDefs;
   }

   @ApiModelProperty("")
   @JsonProperty("bisectable")
   public Boolean isBisectable() {
      return this.bisectable;
   }

   public void setBisectable(Boolean bisectable) {
      this.bisectable = bisectable;
   }

   @ApiModelProperty("")
   @JsonProperty("yamlUpgrader")
   public String getYamlUpgrader() {
      return this.yamlUpgrader;
   }

   public StageDefinitionJson setYamlUpgrader(String yamlUpgrader) {
      this.yamlUpgrader = yamlUpgrader;
      return this;
   }

   @ApiModelProperty("")
   @JsonProperty("explorerSchema")
   public ExplorerSchemaJson getExplorerSchema() {
      return this.explorerSchema;
   }

   public StageDefinitionJson setExplorerSchema(ExplorerSchemaJson explorerSchema) {
      this.explorerSchema = explorerSchema;
      return this;
   }

   @ApiModelProperty("")
   @JsonProperty("explorerDefinitions")
   public List<ExplorerDefinitionJson> getExplorerDefinitions() {
      return this.explorerDefinitions;
   }

   public StageDefinitionJson setExplorerDefinitions(List<ExplorerDefinitionJson>  explorerDefinitions) {
      this.explorerDefinitions = explorerDefinitions;
      return this;
   }

   @ApiModelProperty("")
   @JsonProperty("compositeConfigDefinitions")
   public List<CompositeConfigDefinitionJson> getCompositeConfigDefinitions() {
      return this.compositeConfigDefinitions;
   }

   public StageDefinitionJson setCompositeConfigDefinitions(List<CompositeConfigDefinitionJson> compositeConfigDefinitions) {
      this.compositeConfigDefinitions = compositeConfigDefinitions;
      return this;
   }

   @ApiModelProperty("")
   @JsonProperty("dynamicLabel")
   public String getDynamicLabel() {
      return this.dynamicLabel;
   }

   public void setDynamicLabel(String dynamicLabel) {
      this.dynamicLabel = dynamicLabel;
   }

   public static enum TypeEnum {
      SOURCE("SOURCE"),
      PROCESSOR("PROCESSOR"),
      EXECUTOR("EXECUTOR"),
      TARGET("TARGET");

      private final String value;

      private TypeEnum(String value) {
         this.value = value;
      }

      public String toString() {
         return this.value;
      }

      // $FF: synthetic method
      private static TypeEnum[] $values() {
         return new TypeEnum[]{SOURCE, PROCESSOR, EXECUTOR, TARGET};
      }
   }

   public static enum ExecutionModesEnum {
      STANDALONE("STANDALONE"),
      CLUSTER_BATCH("CLUSTER_BATCH"),
      CLUSTER_YARN_STREAMING("CLUSTER_YARN_STREAMING"),
      CLUSTER_MESOS_STREAMING("CLUSTER_MESOS_STREAMING"),
      SLAVE("SLAVE"),
      EDGE("EDGE"),
      EMR_BATCH("EMR_BATCH"),
      BATCH("BATCH"),
      STREAMING("STREAMING"),
      SNOWPARK("SNOWPARK");

      private final String value;

      private ExecutionModesEnum(String value) {
         this.value = value;
      }

      public String toString() {
         return this.value;
      }

      // $FF: synthetic method
      private static ExecutionModesEnum[] $values() {
         return new ExecutionModesEnum[]{STANDALONE, CLUSTER_BATCH, CLUSTER_YARN_STREAMING, CLUSTER_MESOS_STREAMING, SLAVE, EDGE, EMR_BATCH, BATCH, STREAMING, SNOWPARK};
      }
   }
}
