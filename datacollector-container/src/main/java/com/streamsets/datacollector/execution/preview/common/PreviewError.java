package com.streamsets.datacollector.execution.preview.common;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum PreviewError implements ErrorCode {
   PREVIEW_0001("No task is running"),
   PREVIEW_0002("Could not retrieve the preview output : {}"),
   PREVIEW_0003("Encountered error while previewing : {}"),
   PREVIEW_0101("Error executing {} actions in dynamic preview: {}"),
   PREVIEW_0102("Error executing preview event for dynamic preview; no immediate result available from which to fetch previewer ID"),
   PREVIEW_0103("Error executing dynamic preview: could not detect generated pipeline ID after running before actions"),
   PREVIEW_0104("Error executing dynamic preview: remote exception: {}"),
   PREVIEW_0105("Error executing dynamic preview: previewer is unavailable"),
   PREVIEW_0106("Error executing dynamic preview: could not find stagelib definition for stage {} in library {}");

   private final String msg;

   private PreviewError(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static PreviewError[] $values() {
      return new PreviewError[]{PREVIEW_0001, PREVIEW_0002, PREVIEW_0003, PREVIEW_0101, PREVIEW_0102, PREVIEW_0103, PREVIEW_0104, PREVIEW_0105, PREVIEW_0106};
   }
}
