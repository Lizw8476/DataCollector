package com.streamsets.datacollector.record;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Preconditions;
import com.google.common.base.Predicate;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.impl.ErrorMessage;
import com.streamsets.pipeline.api.impl.LocalizableString;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.Serializable;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class HeaderImpl implements Record.Header, Predicate<String>, Cloneable, Serializable {
   private static final String RESERVED_PREFIX = "_.";
   private static final String STAGE_CREATOR_INSTANCE_ATTR = "_.stageCreator";
   private static final String RECORD_SOURCE_ID_ATTR = "_.recordSourceId";
   private static final String STAGES_PATH_ATTR = "_.stagePath";
   private static final String RAW_DATA_ATTR = "_.rawData";
   private static final String RAW_MIME_TYPE_ATTR = "_.rawMimeType";
   private static final String TRACKING_ID_ATTR = "_.trackingId";
   private static final String PREVIOUS_TRACKING_ID_ATTR = "_.previousTrackingId";
   private static final String ERROR_CODE_ATTR = "_.errorCode";
   private static final String ERROR_MESSAGE_ATTR = "_.errorMessage";
   private static final String HUMAN_READABLE_MESSAGE_ATTR = "_.humanReadableMessage";
   private static final String TECHNICAL_MESSAGE_ATTR = "_.technicalMessage";
   private static final String REMEDIATION_STEPS_ATTR = "_.remediationSteps";
   private static final String ERROR_STAGE_ATTR = "_.errorStage";
   private static final String ERROR_STAGE_LABEL_ATTR = "_.errorStageLabel";
   private static final String ERROR_TIMESTAMP_ATTR = "_.errorTimestamp";
   private static final String SOURCE_RECORD_ATTR = "_.sourceRecord";
   private static final String ERROR_DATACOLLECTOR_ID_ATTR = "_.dataCollectorId";
   private static final String ERROR_PIPELINE_NAME_ATTR = "_.pipelineName";
   private static final String ERROR_STACKTRACE = "_.errorStackTrace";
   private static final String ERROR_JOB_ID = "_.errorJobId";
   private static final String ERROR_JOB_NAME = "_.errorJobName";
   public static final String TRANSFORMER_RECORD = "transformerRecord";
   private static final List REQUIRED_ATTRIBUTES = ImmutableList.of("_.stageCreator", "_.recordSourceId");
   private Map<String, Object> map;
   private static final String REQUIRED_ATTR_EXCEPTION_MSG = "Does not have required attributes";
   private static final String RESERVED_PREFIX_EXCEPTION_MSG = "Header attributes cannot start with '_.'";

   public HeaderImpl() {
      this.map = new HashMap();
      this.map.put("_.sourceRecord", null);
   }

   @VisibleForTesting
   Map getInternalHeaderMap() {
      return this.map;
   }

   public boolean isMapNull() {
      return this.map == null;
   }

   public boolean isMapEmpty() {
      return this.map != null && this.map.isEmpty();
   }

   private HeaderImpl(HeaderImpl header) {
      this.map = new HashMap(header.map);
   }

   public boolean apply(String input) {
      return !input.startsWith("_.");
   }

   public String getStageCreator() {
      return (String)this.map.get("_.stageCreator");
   }

   public String getSourceId() {
      return (String)this.map.get("_.recordSourceId");
   }

   public String getStagesPath() {
      return (String)this.map.get("_.stagePath");
   }

   public String getTrackingId() {
      return (String)this.map.get("_.trackingId");
   }

   public String getPreviousTrackingId() {
      return (String)this.map.get("_.previousTrackingId");
   }

   public byte[] getRaw() {
      byte[] raw = (byte[])this.map.get("_.rawData");
      return raw != null ? (byte[])raw.clone() : null;
   }

   public String getRawMimeType() {
      return (String)this.map.get("_.rawMimeType");
   }

   public String getErrorDataCollectorId() {
      return (String)this.map.get("_.dataCollectorId");
   }

   public String getErrorPipelineName() {
      return (String)this.map.get("_.pipelineName");
   }

   public String getErrorCode() {
      return (String)this.map.get("_.errorCode");
   }

   public String getErrorMessage() {
      Object error = this.map.get("_.errorMessage");
      return error == null ? null : (error instanceof LocalizableString ? ((LocalizableString)error).getLocalized() : (String)error);
   }

   public String getHumanReadableMessage() {
      Object error = this.map.get("_.humanReadableMessage");
      return error == null ? null : (error instanceof LocalizableString ? ((LocalizableString)error).getHumanReadableMessage() : (String)error);
   }

   public String getTechnicalMessage() {
      Object error = this.map.get("_.technicalMessage");
      return error == null ? null : (error instanceof LocalizableString ? ((LocalizableString)error).getTechnicalMessage() : (String)error);
   }

   public String getRemediationSteps() {
      Object error = this.map.get("_.remediationSteps");
      return error == null ? null : (error instanceof LocalizableString ? ((LocalizableString)error).getRemediationSteps() : (String)error);
   }

   public String getErrorStage() {
      return (String)this.map.get("_.errorStage");
   }

   public String getErrorStageLabel() {
      return (String)this.map.get("_.errorStageLabel");
   }

   public long getErrorTimestamp() {
      Object time = this.map.get("_.errorTimestamp");
      return time != null ? (Long)time : 0L;
   }

   public String getErrorStackTrace() {
      return (String)this.map.get("_.errorStackTrace");
   }

   public String getErrorJobId() {
      return (String)this.map.get("_.errorJobId");
   }

   public String getErrorJobName() {
      return (String)this.map.get("_.errorJobName");
   }

   public Set getAttributeNames() {
      return ImmutableSet.copyOf(Sets.filter(this.map.keySet(), this));
   }

   public String getAttribute(String name) {
      Preconditions.checkNotNull(name, "name cannot be null");
      Preconditions.checkArgument(!name.startsWith("_."), "Header attributes cannot start with '_.'");
      return (String)this.map.get(name);
   }

   public void setAttribute(String name, String value) {
      Preconditions.checkNotNull(name, "name cannot be null");
      Preconditions.checkArgument(!name.startsWith("_."), "Header attributes cannot start with '_.'");
      Preconditions.checkNotNull(value, "value cannot be null");
      this.map.put(name, value);
   }

   public void deleteAttribute(String name) {
      Preconditions.checkNotNull(name, "name cannot be null");
      Preconditions.checkArgument(!name.startsWith("_."), "Header attributes cannot start with '_.'");
      this.map.remove(name);
   }

   public Map getValues() {
      return Maps.filterKeys(this.map, this);
   }

   public HeaderImpl(String stageCreator, String sourceId, String stagesPath, String trackingId, String previousTrackingId, byte[] raw, String rawMimeType, String errorDataCollectorId, String errorPipelineName, String errorStage, String errorStageName, String errorCode, String errorMessage, String humanReadableMessage, String technicalMessage, String remediationSteps, long errorTimestamp, String errorStackTrace, Map map, String errorJobId, String errorJobName) {
      this.map = map;
      this.setStageCreator(stageCreator);
      this.setSourceId(sourceId);
      if (stagesPath != null) {
         this.setStagesPath(stagesPath);
      }

      if (trackingId != null) {
         this.setTrackingId(trackingId);
      }

      if (errorDataCollectorId != null && errorPipelineName != null) {
         this.setErrorContext(errorDataCollectorId, errorPipelineName);
      }

      if (errorCode != null) {
         this.setError(errorStage, errorStageName, errorCode, errorMessage, humanReadableMessage, technicalMessage, remediationSteps, errorTimestamp, errorStackTrace);
      }

      if (previousTrackingId != null) {
         this.setPreviousTrackingId(previousTrackingId);
      }

      if (raw != null) {
         this.setRaw(raw);
         this.setRawMimeType(rawMimeType);
      }

      map.put("_.sourceRecord", null);
      if (errorJobId != null) {
         this.setErrorJobId(errorJobId);
      }

      if (errorJobName != null) {
         this.setErrorJobName(errorJobName);
      }

   }

   public void setStageCreator(String stateCreator) {
      Preconditions.checkNotNull(stateCreator, "stateCreator cannot be null");
      this.map.put("_.stageCreator", stateCreator);
   }

   public void setSourceId(String sourceId) {
      Preconditions.checkNotNull(sourceId, "sourceId cannot be null");
      this.map.put("_.recordSourceId", sourceId);
   }

   public void setStagesPath(String stagePath) {
      Preconditions.checkNotNull(stagePath, "stagePath cannot be null");
      this.map.put("_.stagePath", stagePath);
   }

   public void setTrackingId(String trackingId) {
      Preconditions.checkNotNull(trackingId, "trackingId cannot be null");
      this.map.put("_.trackingId", trackingId);
   }

   public void setPreviousTrackingId(String previousTrackingId) {
      Preconditions.checkNotNull(previousTrackingId, "previousTrackingId cannot be null");
      this.map.put("_.previousTrackingId", previousTrackingId);
   }

   public void setRaw(byte[] raw) {
      Preconditions.checkNotNull(raw, "raw cannot be null");
      this.map.put("_.rawData", raw.clone());
   }

   public void setRawMimeType(String rawMime) {
      Preconditions.checkNotNull(rawMime, "rawMime cannot be null");
      this.map.put("_.rawMimeType", rawMime);
   }

   public void setErrorJobId(String errorJobId) {
      Preconditions.checkNotNull(errorJobId, "errorJobId cannot be null");
      this.map.put("_.errorJobId", errorJobId);
   }

   public void setErrorJobName(String errorJobName) {
      Preconditions.checkNotNull(errorJobName, "errorJobName cannot be null");
      this.map.put("_.errorJobName", errorJobName);
   }

   public void setError(String errorStage, String errorStageName, ErrorMessage errorMessage) {
      Preconditions.checkNotNull(errorMessage, "errorCode cannot be null");
      this.setError(errorStage, errorStageName, errorMessage.getErrorCode(), errorMessage.getNonLocalized(), errorMessage.getHumanReadableMessage(), errorMessage.getTechnicalMessage(), errorMessage.getRemediationSteps(), System.currentTimeMillis(), errorMessage.getErrorStackTrace());
   }

   public void copyErrorFrom(Record record) {
      Record.Header header = record.getHeader();
      this.setError(header.getErrorStage(), header.getErrorStageLabel(), header.getErrorCode(), header.getErrorMessage(), header.getHumanReadableMessage(), header.getTechnicalMessage(), header.getRemediationSteps(), header.getErrorTimestamp(), header.getErrorStackTrace());
      if (header.getErrorJobId() != null) {
         this.setErrorJobId(header.getErrorJobId());
      }

      if (header.getErrorJobName() != null) {
         this.setErrorJobName(header.getErrorJobName());
      }

   }

   public void setErrorContext(String datacollector, String pipelineName) {
      this.map.put("_.dataCollectorId", datacollector);
      this.map.put("_.pipelineName", pipelineName);
   }

   private void setError(String errorStage, String errorStageName, String errorCode, String errorMessage, String humanReadableMessage, String technicalMessage, String remediationSteps, long errorTimestamp, String errorStackTrace) {
      this.map.put("_.errorStage", errorStage);
      this.map.put("_.errorStageLabel", errorStageName);
      this.map.put("_.errorCode", errorCode);
      this.map.put("_.errorMessage", errorMessage);
      this.map.put("_.humanReadableMessage", humanReadableMessage);
      this.map.put("_.technicalMessage", technicalMessage);
      this.map.put("_.remediationSteps", remediationSteps);
      this.map.put("_.errorTimestamp", errorTimestamp);
      this.map.put("_.errorStackTrace", errorStackTrace);
   }

   public void setSourceRecord(Record record) {
      this.map.put("_.sourceRecord", record);
   }

   public Record getSourceRecord() {
      return (Record)this.map.get("_.sourceRecord");
   }

   public int hashCode() {
      return this.map.hashCode();
   }

   public boolean equals(Object obj) {
      boolean eq = this == obj;
      if (!eq && obj != null && obj instanceof HeaderImpl) {
         Map otherMap = ((HeaderImpl)obj).map;
         eq = this.map.size() == otherMap.size();
         if (eq) {
            Iterator var4 = this.map.entrySet().iterator();

            while(var4.hasNext()) {
               label125: {
                  Map.Entry entry = (Map.Entry)var4.next();
                  String key = (String)entry.getKey();
                  Object value = entry.getValue();
                  Object otherValue = otherMap.get(key);
                  switch (key) {
                     case "_.sourceRecord":
                        break label125;
                     case "_.rawData":
                        eq = value == otherValue;
                        if (eq || value == null || otherValue == null) {
                           break label125;
                        }

                        byte[] arr = (byte[])value;
                        byte[] otherArr = (byte[])otherValue;
                        eq = arr.length == otherArr.length;
                        int i = 0;

                        while(true) {
                           if (!eq || i >= arr.length) {
                              break label125;
                           }

                           eq = arr[i] == otherArr[i];
                           ++i;
                        }
                  }

                  eq = value == otherValue || value != null && value.equals(otherValue);
               }

               if (!eq) {
                  break;
               }
            }
         }
      }

      return eq;
   }

   public HeaderImpl clone() {
      return new HeaderImpl(this);
   }

   public String toString() {
      return Utils.format("HeaderImpl[{}]", new Object[]{this.getSourceId()});
   }

   public Map getAllAttributes() {
      return Collections.unmodifiableMap(this.map);
   }

   private Map<String, Object> getSystemAttributes() {
      Map existingSystemAttr = new HashMap();
      List existingReservedKeys = (List)this.map.keySet().stream().filter((key) -> {
         return key.startsWith("_.");
      }).collect(Collectors.toList());
      existingReservedKeys.forEach((key) -> {
         existingSystemAttr.put(key, this.map.get(key));
      });
      return existingSystemAttr;
   }

   private boolean hasRequiredAttributes(Set keys) {
      if (!keys.containsAll(REQUIRED_ATTRIBUTES)) {
         return false;
      } else {
         Set existingReservedKeys = this.getSystemAttributes().keySet();
         return keys.containsAll(existingReservedKeys);
      }
   }

   public Map overrideUserAndSystemAttributes(Map newAttrs) {
      if (!this.hasRequiredAttributes(newAttrs.keySet())) {
         throw new IllegalArgumentException("Does not have required attributes");
      } else {
         Map old = Collections.unmodifiableMap(this.map);
         this.map = new HashMap(newAttrs);
         return old;
      }
   }

   public Map getUserAttributes() {
      return (Map)this.map.entrySet().stream().filter((map) -> {
         return !((String)map.getKey()).startsWith("_.");
      }).collect(Collectors.toMap((map) -> {
         return (String)map.getKey();
      }, (map) -> {
         return map.getValue();
      }));
   }

   public Map<String, Object> setUserAttributes(Map<String, Object> newAttributes) {
      Map<String, Object> old = Collections.unmodifiableMap(getUserAttributes());
      this.map = this.getSystemAttributes();
      newAttributes.forEach((k, v) -> {
         this.setAttribute(k, v.toString());
      });
      return old;
   }
}
