package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.client.StringUtil;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.util.ArrayList;
import java.util.List;

@ApiModel(
   description = ""
)
public class SnapshotDataJson {
   private List<List<StageOutputJson>> snapshotBatches = new ArrayList<List<StageOutputJson>>();

   @ApiModelProperty(value = "")
   @JsonProperty("snapshotBatches")
   public List<List<StageOutputJson>> getSnapshotBatches() {
      return snapshotBatches;
   }
   public void setSnapshotBatches(List<List<StageOutputJson>> snapshotBatches) {
      this.snapshotBatches = snapshotBatches;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("class SnapshotDataJson {\n");
      sb.append("    snapshotBatches: ").append(StringUtil.toIndentedString(this.snapshotBatches)).append("\n");
      sb.append("}");
      return sb.toString();
   }
}
