package com.streamsets.datacollector.validation;

import com.streamsets.datacollector.restapi.bean.AntennaDoctorMessageJson;
import com.streamsets.pipeline.api.AntennaDoctorMessage;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.validation.ValidationIssue;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Issue implements Serializable, ValidationIssue {
   private final String instanceName;
   private final String serviceName;
   private final String configGroup;
   private final String configName;
   private long count;
   private transient ErrorMessage message;
   private Map<String, Object> additionalInfo = new HashMap<>();
   private List<AntennaDoctorMessage> antennaDoctorMessages = new ArrayList<>();

   protected Issue(String instanceName, String serviceName, String configGroup, String configName, ErrorCode error, Object... args) {
      this.instanceName = instanceName;
      this.serviceName = serviceName;
      this.configGroup = configGroup;
      this.configName = configName;
      this.count = 1L;
      this.message = new ErrorMessage(error, args);
   }

   public Issue(String instanceName, String serviceName, String configGroup, String configName, long count, String errorCode, String humanReadableMessage,
                Map<String, Object> additionalInfo, List<AntennaDoctorMessage> antennaDoctorMessages) {
      this.instanceName = instanceName;
      this.serviceName = serviceName;
      this.configGroup = configGroup;
      this.configName = configName;
      this.count = count;
      this.message = new ErrorMessage(errorCode, humanReadableMessage, System.currentTimeMillis());
      this.additionalInfo = additionalInfo;
      this.antennaDoctorMessages = antennaDoctorMessages;
   }

   public void setAdditionalInfo(String key, Object value) {
      if (this.additionalInfo == null) {
         this.additionalInfo = new HashMap();
      }

      this.additionalInfo.put(key, value);
   }

   public void setMessage(ErrorMessage message) {
      this.message = message;
   }

   public Map getAdditionalInfo() {
      return this.additionalInfo;
   }

   public String getMessage() {
      return this.message.getLocalized();
   }

   public String getHumanReadableMessage() {
      return this.message.getHumanReadableMessage();
   }

   public String getTechnicalMessage() {
      return this.message.getTechnicalMessage();
   }

   public String getRemediationSteps() {
      return this.message.getRemediationSteps();
   }

   public String getErrorCode() {
      return this.message.getErrorCode();
   }

   public String getInstanceName() {
      return this.instanceName;
   }

   public String getServiceName() {
      return this.serviceName;
   }

   public String getLevel() {
      String level;
      if (this.instanceName == null) {
         level = this.getConfigName() == null ? "PIPELINE" : "PIPELINE_CONFIG";
      } else {
         level = this.getConfigName() == null ? "STAGE" : "STAGE_CONFIG";
      }

      return level;
   }

   public String getConfigGroup() {
      return this.configGroup;
   }

   public String getConfigName() {
      return this.configName;
   }

   public String toString() {
      return Utils.format("Issue[instance='{}' service='{}' group='{}' config='{}' message='{}']", new Object[]{this.instanceName, this.serviceName, this.configGroup, this.configName, this.message.getNonLocalized()});
   }

   public long getCount() {
      return this.count;
   }

   public void incCount() {
      ++this.count;
   }

   public void setAntennaDoctorMessages(List messages) {
      this.antennaDoctorMessages = messages;
   }

   public List getAntennaDoctorMessages() {
      return this.antennaDoctorMessages;
   }
}
