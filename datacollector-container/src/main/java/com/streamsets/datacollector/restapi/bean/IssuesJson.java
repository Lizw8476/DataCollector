package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.validation.Issues;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class IssuesJson {
   private final Issues issues;

   @JsonCreator
   public IssuesJson(
           @JsonProperty("pipelineIssues") List<IssueJson> pipelineIssues,
           @JsonProperty("stageIssues") Map<String, List<IssueJson>> stageIssues,
           @JsonProperty("issueCount") int issueCount) {
      this.issues = new Issues();
      if (pipelineIssues != null) {
         this.issues.addAll(BeanHelper.unwrapIssues(pipelineIssues));
      }

      Iterator var4 = stageIssues.entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry e = (Map.Entry)var4.next();
         if (e.getValue() != null) {
            this.issues.addAll(BeanHelper.unwrapIssues((List)e.getValue()));
         }
      }

   }

   public IssuesJson(Issues issues) {
      this.issues = issues;
   }

   public List getPipelineIssues() {
      return BeanHelper.wrapIssues(this.issues.getPipelineIssues());
   }

   public Map getStageIssues() {
      return BeanHelper.wrapIssuesMap(this.issues.getStageIssues());
   }

   public int getIssueCount() {
      return this.issues.getIssueCount();
   }

   @JsonIgnore
   public Issues getIssues() {
      return this.issues;
   }
}
