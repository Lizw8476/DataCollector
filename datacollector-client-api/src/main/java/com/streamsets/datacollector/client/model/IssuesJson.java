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
public class IssuesJson {
   private List<IssueJson> pipelineIssues = new ArrayList<IssueJson>();
   private Map<String, List<IssueJson>> stageIssues = new HashMap<String, List<IssueJson>>();
   private Integer issueCount = null;

   @ApiModelProperty("")
   @JsonProperty("pipelineIssues")
   public List<IssueJson> getPipelineIssues() {
      return this.pipelineIssues;
   }

   public void setPipelineIssues(List<IssueJson> pipelineIssues) {
      this.pipelineIssues = pipelineIssues;
   }

   @ApiModelProperty("")
   @JsonProperty("stageIssues")
   public Map<String, List<IssueJson>> getStageIssues() {
      return this.stageIssues;
   }

   public void setStageIssues(Map<String, List<IssueJson>> stageIssues) {
      this.stageIssues = stageIssues;
   }

   @ApiModelProperty("")
   @JsonProperty("issueCount")
   public Integer getIssueCount() {
      return this.issueCount;
   }

   public void setIssueCount(Integer issueCount) {
      this.issueCount = issueCount;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class IssuesJson {\n");
      sb.append("    pipelineIssues: ").append(StringUtil.toIndentedString(this.pipelineIssues)).append("\n");
      sb.append("    stageIssues: ").append(StringUtil.toIndentedString(this.stageIssues)).append("\n");
      sb.append("    issueCount: ").append(StringUtil.toIndentedString(this.issueCount)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
