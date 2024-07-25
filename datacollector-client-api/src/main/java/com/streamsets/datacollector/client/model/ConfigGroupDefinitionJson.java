package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@ApiModel(
   description = ""
)
public class ConfigGroupDefinitionJson {
   private Map<String, List<String>> classNameToGroupsMap = new HashMap<String, List<String>>();
   private List<Map<String, String>> groupNameToLabelMapList = new ArrayList<Map<String, String>>();

   @ApiModelProperty("")
   @JsonProperty("classNameToGroupsMap")
   public Map<String, List<String>>  getClassNameToGroupsMap() {
      return this.classNameToGroupsMap;
   }

   public void setClassNameToGroupsMap(Map<String, List<String>>  classNameToGroupsMap) {
      this.classNameToGroupsMap = classNameToGroupsMap;
   }

   @ApiModelProperty("")
   @JsonProperty("groupNameToLabelMapList")
   public List<Map<String, String>> getGroupNameToLabelMapList() {
      return this.groupNameToLabelMapList;
   }

   public void setGroupNameToLabelMapList(List<Map<String, String>> groupNameToLabelMapList) {
      this.groupNameToLabelMapList = groupNameToLabelMapList;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class ConfigGroupDefinitionJson {\n");
      sb.append("    classNameToGroupsMap: ").append(StringUtil.toIndentedString(this.classNameToGroupsMap)).append("\n");
      sb.append("    groupNameToLabelMapList: ").append(StringUtil.toIndentedString(this.groupNameToLabelMapList)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
