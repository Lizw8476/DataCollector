package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

@ApiModel(
   description = ""
)
public class PreviewInfoJson {
   private String previewerId = null;
   private StatusEnum status = null;

   @ApiModelProperty("")
   @JsonProperty("previewerId")
   public String getPreviewerId() {
      return this.previewerId;
   }

   public void setPreviewerId(String previewerId) {
      this.previewerId = previewerId;
   }

   @ApiModelProperty("")
   @JsonProperty("status")
   public StatusEnum getStatus() {
      return this.status;
   }

   public void setStatus(StatusEnum status) {
      this.status = status;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class PreviewInfoJson {\n");
      sb.append("    previewerId: ").append(StringUtil.toIndentedString(this.previewerId)).append("\n");
      sb.append("    status: ").append(StringUtil.toIndentedString(this.status)).append("\n");
      sb.append("}");
      return sb.toString();
   }

   public static enum StatusEnum {
      CREATED("CREATED"),
      VALIDATING("VALIDATING"),
      VALID("VALID"),
      INVALID("INVALID"),
      VALIDATION_ERROR("VALIDATION_ERROR"),
      STARTING("STARTING"),
      START_ERROR("START_ERROR"),
      RUNNING("RUNNING"),
      RUN_ERROR("RUN_ERROR"),
      FINISHING("FINISHING"),
      FINISHED("FINISHED"),
      CANCELLING("CANCELLING"),
      CANCELLED("CANCELLED"),
      TIMING_OUT("TIMING_OUT"),
      TIMED_OUT("TIMED_OUT");

      private String value;

      private StatusEnum(String value) {
         this.value = value;
      }

      @JsonIgnore
      public boolean isOneOf(StatusEnum... types) {
         if (types == null) {
            return false;
         } else {
            StatusEnum[] var2 = types;
            int var3 = types.length;

            for(int var4 = 0; var4 < var3; ++var4) {
               StatusEnum t = var2[var4];
               if (this == t) {
                  return true;
               }
            }

            return false;
         }
      }

      public String toString() {
         return this.value;
      }

      // $FF: synthetic method
      private static StatusEnum[] $values() {
         return new StatusEnum[]{CREATED, VALIDATING, VALID, INVALID, VALIDATION_ERROR, STARTING, START_ERROR, RUNNING, RUN_ERROR, FINISHING, FINISHED, CANCELLING, CANCELLED, TIMING_OUT, TIMED_OUT};
      }
   }
}
