package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.validation.Issue;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang.StringUtils;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class IssueJson {
   private final Issue issue;

   @JsonCreator
   public IssueJson(
           @JsonProperty("instanceName") String instanceName,
           @JsonProperty("serviceName") String serviceName,
           @JsonProperty("level") String level,
           @JsonProperty("configGroup") String configGroup,
           @JsonProperty("configName") String configName,
           @JsonProperty("message") String message,
           @JsonProperty("count") long count,
           @JsonProperty("additionalInfo") Map<String, Object> additionalInfo,
           @JsonProperty("antennaDoctorMessages") List<AntennaDoctorMessageJson> antennaDoctorMessages,
           @JsonProperty("errorCode") String errorCode,
           @JsonProperty("humanReadableMessage") String humanReadableMessage,
           @JsonProperty("technicalMessage") String technicalMessage,
           @JsonProperty("remediationSteps") String remediationSteps) {
      if (StringUtils.isEmpty(errorCode) && StringUtils.isEmpty(humanReadableMessage) && StringUtils.isNotEmpty(message)) {
         String[] messageArr = message.split(" - ", 2);
         if (messageArr.length > 1) {
            errorCode = messageArr[0];
            humanReadableMessage = messageArr[1];
         }
      }

      this.issue = new Issue(instanceName, serviceName, configGroup, configName, count, errorCode, humanReadableMessage, additionalInfo, BeanHelper.unwrapAntennaDoctorMessages(antennaDoctorMessages));
   }

   IssueJson(Issue issue) {
      this.issue = issue;
   }

   public String getInstanceName() {
      return this.issue.getInstanceName();
   }

   public String getServiceName() {
      return this.issue.getServiceName();
   }

   public String getLevel() {
      return this.issue.getLevel();
   }

   public String getConfigGroup() {
      return this.issue.getConfigGroup();
   }

   public String getConfigName() {
      return this.issue.getConfigName();
   }

   public String getMessage() {
      return this.issue.getMessage();
   }

   public String getErrorCode() {
      return this.issue.getErrorCode();
   }

   public String getHumanReadableMessage() {
      return this.issue.getHumanReadableMessage();
   }

   public String getTechnicalMessage() {
      return this.issue.getTechnicalMessage();
   }

   public String getRemediationSteps() {
      return this.issue.getRemediationSteps();
   }

   public long getCount() {
      return this.issue.getCount();
   }

   public Map getAdditionalInfo() {
      return this.issue.getAdditionalInfo();
   }

   @JsonIgnore
   public Issue getIssue() {
      return this.issue;
   }

   public List getAntennaDoctorMessages() {
      return BeanHelper.wrapAntennaDoctorMessages(this.issue.getAntennaDoctorMessages());
   }
}
