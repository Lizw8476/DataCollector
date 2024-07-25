package com.streamsets.pipeline.stage.util.scripting;

import com.streamsets.pipeline.api.Record;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

public class NativeScriptRecord extends ScriptRecord {
   public final Record sdcRecord;
   public Object value;
   public final String stageCreator;
   public final String sourceId;
   public final String stagesPath;
   public final String trackingId;
   public final String previousTrackingId;
   public final Map attributes;
   public final String errorDataCollectorId;
   public final String errorPipelineName;
   public final String errorCode;
   public final String errorMessage;
   public final String errorStage;
   public final String errorStageLabel;
   public final long errorTimestamp;
   public final String errorStackTrace;
   public final String errorJobId;

   NativeScriptRecord(Record record, Object scriptObject) {
      this.sdcRecord = record;
      this.stageCreator = record.getHeader().getStageCreator();
      this.sourceId = record.getHeader().getSourceId();
      this.stagesPath = record.getHeader().getStagesPath();
      this.trackingId = record.getHeader().getTrackingId();
      this.previousTrackingId = record.getHeader().getPreviousTrackingId();
      Set headerAttributeNames = record.getHeader().getAttributeNames();
      this.attributes = new HashMap();
      Iterator var4 = headerAttributeNames.iterator();

      while(var4.hasNext()) {
         String key = (String)var4.next();
         this.attributes.put(key, record.getHeader().getAttribute(key));
      }

      this.errorDataCollectorId = record.getHeader().getErrorDataCollectorId();
      this.errorPipelineName = record.getHeader().getErrorPipelineName();
      this.errorCode = record.getHeader().getErrorCode();
      this.errorMessage = record.getHeader().getErrorMessage();
      this.errorStage = record.getHeader().getErrorStage();
      this.errorStageLabel = record.getHeader().getErrorStageLabel();
      this.errorTimestamp = record.getHeader().getErrorTimestamp();
      this.errorStackTrace = record.getHeader().getErrorStackTrace();
      this.errorJobId = record.getHeader().getErrorJobId();
      this.value = scriptObject;
   }
}
