package com.streamsets.pipeline.lib.offset;

import com.streamsets.pipeline.api.ext.json.JsonIncluded;
import com.streamsets.pipeline.api.ext.json.JsonRule;
import com.streamsets.pipeline.api.ext.json.JsonRuleParameter;
import com.streamsets.pipeline.api.ext.json.JsonRule.Format;
import com.streamsets.pipeline.api.ext.json.JsonRule.Strategy;
import java.time.ZonedDateTime;

public abstract class Offset {
   @JsonRule(
      strategy = Strategy.BUILTIN,
      format = Format.CLASS,
      parameters = {@JsonRuleParameter(
   key = "$classLoader",
   name = "$classLoader"
)}
   )
   @JsonIncluded
   private Class stageClass;
   @JsonIncluded
   private String offsetVersion;
   @JsonRule(
      strategy = Strategy.BUILTIN,
      format = Format.ZONED_DATE_TIME,
      pattern = "yyyy-MM-dd HH:mm:ss.nnnnnnnnn Z VV"
   )
   @JsonIncluded
   private ZonedDateTime offsetTime;

   public OffsetMetadata metadata() {
      return (OffsetMetadata)this.getClass().getAnnotation(OffsetMetadata.class);
   }

   public boolean hasContent() {
      return true;
   }

   public abstract boolean isEmpty();

   public Class getStageClass() {
      return this.stageClass;
   }

   public void setStageClass(Class stageClass) {
      this.stageClass = stageClass;
   }

   public String getOffsetVersion() {
      return this.offsetVersion;
   }

   public void setOffsetVersion(String offsetVersion) {
      this.offsetVersion = offsetVersion;
   }

   public ZonedDateTime getOffsetTime() {
      return this.offsetTime;
   }

   public void setOffsetTime(ZonedDateTime offsetTime) {
      this.offsetTime = offsetTime;
   }

   public String toString() {
      return "stageClass" + '=' + '\'' + this.stageClass + '\'' + ',' + "offsetVersion" + '=' + '\'' + this.offsetVersion + '\'' + ',' + "offsetTime" + '=' + '\'' + this.offsetTime + '\'' + ',';
   }
}
