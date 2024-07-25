package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import com.streamsets.pipeline.api.PlaceholderBean;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@ApiModel(
   description = ""
)
public class ConfigDefinitionJson {
   private String name = null;
   private TypeEnum type = null;
   private UploadEnum upload = null;
   private Object defaultValue = null;
   private String label = null;
   private PlaceholderBean placeholder = null;
   private String mode = null;
   private Boolean required = null;
   private List<String> elDefs = new ArrayList();
   private List<String> elFunctionDefinitionsIdx = new ArrayList();
   private List<String> elConstantDefinitionsIdx = new ArrayList();
   private ModelDefinitionJson model = null;
   private Integer lines = null;
   private Integer displayPosition = null;
   private Map<String, List<Object>> dependsOnMap = new HashMap<String, List<Object>>();
   private Map<String, List<Object>> excludesOnMap = new HashMap();
   private String description = null;
   private String dependsOn = null;
   private List<Object> triggeredByValues = new ArrayList<Object>();
   private BigInteger min;
   private String group = null;
   private DisplayModeEnum displayMode;
   private String connectionType;
   private List<String> constraints;  //FIXME?
   private EvaluationEnum evaluation;
   private BigInteger max;
   private String fieldName;
   private boolean requiredForExplorerLoad;
   private ExplorerConfigDefinitionJson explorerConfig;

   public ConfigDefinitionJson() {
      this.displayMode = ConfigDefinitionJson.DisplayModeEnum.BASIC;
      this.connectionType = null;
      this.constraints = null;
      this.evaluation = null;
      this.fieldName = null;
   }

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
   @JsonProperty("upload")
   public UploadEnum getUpload() {
      return this.upload;
   }

   public void setUpload(UploadEnum upload) {
      this.upload = upload;
   }

   @ApiModelProperty("")
   @JsonProperty("defaultValue")
   public Object getDefaultValue() {
      return this.defaultValue;
   }

   public void setDefaultValue(Object defaultValue) {
      this.defaultValue = defaultValue;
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
   @JsonProperty("placeholder")
   public PlaceholderBean getPlaceholder() {
      return this.placeholder;
   }

   public void setPlaceholder(PlaceholderBean placeholder) {
      this.placeholder = placeholder;
   }

   @ApiModelProperty("")
   @JsonProperty("mode")
   public String getMode() {
      return this.mode;
   }

   public void setMode(String mode) {
      this.mode = mode;
   }

   @ApiModelProperty("")
   @JsonProperty("required")
   public Boolean getRequired() {
      return this.required;
   }

   public void setRequired(Boolean required) {
      this.required = required;
   }

   @ApiModelProperty("")
   @JsonProperty("elDefs")
   public List getElDefs() {
      return this.elDefs;
   }

   public void setElDefs(List elDefs) {
      this.elDefs = elDefs;
   }

   @ApiModelProperty("")
   @JsonProperty("elFunctionDefinitionsIdx")
   public List getElFunctionDefinitionsIdx() {
      return this.elFunctionDefinitionsIdx;
   }

   public void setElFunctionDefinitionsIdx(List elFunctionDefinitionsIdx) {
      this.elFunctionDefinitionsIdx = elFunctionDefinitionsIdx;
   }

   @ApiModelProperty("")
   @JsonProperty("elConstantDefinitionsIdx")
   public List getElConstantDefinitionsIdx() {
      return this.elConstantDefinitionsIdx;
   }

   public void setElConstantDefinitionsIdx(List elConstantDefinitionsIdx) {
      this.elConstantDefinitionsIdx = elConstantDefinitionsIdx;
   }

   @ApiModelProperty("")
   @JsonProperty("model")
   public ModelDefinitionJson getModel() {
      return this.model;
   }

   public void setModel(ModelDefinitionJson model) {
      this.model = model;
   }

   @ApiModelProperty("")
   @JsonProperty("lines")
   public Integer getLines() {
      return this.lines;
   }

   public void setLines(Integer lines) {
      this.lines = lines;
   }

   @ApiModelProperty("")
   @JsonProperty("displayPosition")
   public Integer getDisplayPosition() {
      return this.displayPosition;
   }

   public void setDisplayPosition(Integer displayPosition) {
      this.displayPosition = displayPosition;
   }

   @ApiModelProperty("")
   @JsonProperty("dependsOnMap")
   public Map<String, List<Object>> getDependsOnMap() {
      return this.dependsOnMap;
   }

   public void setDependsOnMap(Map<String, List<Object>> dependsOnMap) {
      this.dependsOnMap = dependsOnMap;
   }

   @ApiModelProperty("")
   @JsonProperty("excludesOnMap")
   public Map<String, List<Object>> getExcludesOnMap() {
      return this.excludesOnMap;
   }

   public void setExcludesOnMap(Map excludesOnMap) {
      this.excludesOnMap = excludesOnMap;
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
   @JsonProperty("dependsOn")
   public String getDependsOn() {
      return this.dependsOn;
   }

   public void setDependsOn(String dependsOn) {
      this.dependsOn = dependsOn;
   }

   @ApiModelProperty("")
   @JsonProperty("triggeredByValues")
   public List getTriggeredByValues() {
      return this.triggeredByValues;
   }

   public void setTriggeredByValues(List triggeredByValues) {
      this.triggeredByValues = triggeredByValues;
   }

   @ApiModelProperty("")
   @JsonProperty("min")
   public BigInteger getMin() {
      return this.min;
   }

   public void setMin(BigInteger min) {
      this.min = min;
   }

   @ApiModelProperty("")
   @JsonProperty("group")
   public String getGroup() {
      return this.group;
   }

   public void setGroup(String group) {
      this.group = group;
   }

   @ApiModelProperty("")
   @JsonProperty("evaluation")
   public EvaluationEnum getEvaluation() {
      return this.evaluation;
   }

   public void setEvaluation(EvaluationEnum evaluation) {
      this.evaluation = evaluation;
   }

   @ApiModelProperty("")
   @JsonProperty("max")
   public BigInteger getMax() {
      return this.max;
   }

   public void setMax(BigInteger max) {
      this.max = max;
   }

   @ApiModelProperty("")
   @JsonProperty("fieldName")
   public String getFieldName() {
      return this.fieldName;
   }

   public void setFieldName(String fieldName) {
      this.fieldName = fieldName;
   }

   @ApiModelProperty("")
   @JsonProperty("displayMode")
   public DisplayModeEnum getDisplayMode() {
      return this.displayMode;
   }

   public ConfigDefinitionJson setDisplayMode(DisplayModeEnum displayMode) {
      this.displayMode = displayMode;
      return this;
   }

   @ApiModelProperty("")
   @JsonProperty("connectionType")
   public String getConnectionType() {
      return this.connectionType;
   }

   public void setConnectionType(String connectionType) {
      this.connectionType = connectionType;
   }

   @ApiModelProperty("")
   @JsonProperty("requiredForExplorerLoad")
   public boolean isRequiredForExplorerLoad() {
      return this.requiredForExplorerLoad;
   }

   public ConfigDefinitionJson setRequiredForExplorerLoad(boolean requiredForExplorerLoad) {
      this.requiredForExplorerLoad = requiredForExplorerLoad;
      return this;
   }

   @ApiModelProperty("")
   @JsonProperty("explorerConfig")
   public ExplorerConfigDefinitionJson getExplorerConfig() {
      return this.explorerConfig;
   }

   public ConfigDefinitionJson setExplorerConfig(ExplorerConfigDefinitionJson explorerConfig) {
      this.explorerConfig = explorerConfig;
      return this;
   }

   @ApiModelProperty("")
   @JsonProperty("constraints")
   public List getConstraints() {
      return this.constraints;
   }

   public void setConstraints(List constraints) {
      this.constraints = constraints;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class ConfigDefinitionJson {\n");
      sb.append("    name: ").append(StringUtil.toIndentedString(this.name)).append("\n");
      sb.append("    type: ").append(StringUtil.toIndentedString(this.type)).append("\n");
      sb.append("    defaultValue: ").append(StringUtil.toIndentedString(this.defaultValue)).append("\n");
      sb.append("    label: ").append(StringUtil.toIndentedString(this.label)).append("\n");
      sb.append("    placeholder: ").append(StringUtil.toIndentedString(this.placeholder)).append("\n");
      sb.append("    mode: ").append(StringUtil.toIndentedString(this.mode)).append("\n");
      sb.append("    required: ").append(StringUtil.toIndentedString(this.required)).append("\n");
      sb.append("    elDefs: ").append(StringUtil.toIndentedString(this.elDefs)).append("\n");
      sb.append("    elFunctionDefinitionsIdx: ").append(StringUtil.toIndentedString(this.elFunctionDefinitionsIdx)).append("\n");
      sb.append("    elConstantDefinitionsIdx: ").append(StringUtil.toIndentedString(this.elConstantDefinitionsIdx)).append("\n");
      sb.append("    model: ").append(StringUtil.toIndentedString(this.model)).append("\n");
      sb.append("    lines: ").append(StringUtil.toIndentedString(this.lines)).append("\n");
      sb.append("    displayPosition: ").append(StringUtil.toIndentedString(this.displayPosition)).append("\n");
      sb.append("    dependsOnMap: ").append(StringUtil.toIndentedString(this.dependsOnMap)).append("\n");
      sb.append("    dependsOnMapExclusion: ").append(StringUtil.toIndentedString(this.excludesOnMap)).append("\n");
      sb.append("    description: ").append(StringUtil.toIndentedString(this.description)).append("\n");
      sb.append("    dependsOn: ").append(StringUtil.toIndentedString(this.dependsOn)).append("\n");
      sb.append("    triggeredByValues: ").append(StringUtil.toIndentedString(this.triggeredByValues)).append("\n");
      sb.append("    min: ").append(StringUtil.toIndentedString(this.min)).append("\n");
      sb.append("    group: ").append(StringUtil.toIndentedString(this.group)).append("\n");
      sb.append("    evaluation: ").append(StringUtil.toIndentedString(this.evaluation)).append("\n");
      sb.append("    max: ").append(StringUtil.toIndentedString(this.max)).append("\n");
      sb.append("    fieldName: ").append(StringUtil.toIndentedString(this.fieldName)).append("\n");
      sb.append("    constraints: ").append(StringUtil.toIndentedString(this.constraints)).append("\n");
      sb.append("}");
      return sb.toString();
   }

   public static enum TypeEnum {
      BOOLEAN("BOOLEAN"),
      NUMBER("NUMBER"),
      STRING("STRING"),
      LIST("LIST"),
      MAP("MAP"),
      MODEL("MODEL"),
      CHARACTER("CHARACTER"),
      TEXT("TEXT"),
      CREDENTIAL("CREDENTIAL"),
      RUNTIME("RUNTIME");

      private String value;

      private TypeEnum(String value) {
         this.value = value;
      }

      public String toString() {
         return this.value;
      }

      // $FF: synthetic method
      private static TypeEnum[] $values() {
         return new TypeEnum[]{BOOLEAN, NUMBER, STRING, LIST, MAP, MODEL, CHARACTER, TEXT, CREDENTIAL, RUNTIME};
      }
   }

   public static enum UploadEnum {
      NO("NO"),
      TEXT("TEXT"),
      BASE64("BASE64");

      private String value;

      private UploadEnum(String value) {
         this.value = value;
      }

      public String toString() {
         return this.value;
      }

      // $FF: synthetic method
      private static UploadEnum[] $values() {
         return new UploadEnum[]{NO, TEXT, BASE64};
      }
   }

   public static enum DisplayModeEnum {
      BASIC,
      ADVANCED;

      // $FF: synthetic method
      private static DisplayModeEnum[] $values() {
         return new DisplayModeEnum[]{BASIC, ADVANCED};
      }
   }

   public static enum EvaluationEnum {
      IMPLICIT("IMPLICIT"),
      EXPLICIT("EXPLICIT");

      private String value;

      private EvaluationEnum(String value) {
         this.value = value;
      }

      public String toString() {
         return this.value;
      }

      // $FF: synthetic method
      private static EvaluationEnum[] $values() {
         return new EvaluationEnum[]{IMPLICIT, EXPLICIT};
      }
   }
}
