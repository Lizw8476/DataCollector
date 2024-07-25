package com.streamsets.datacollector.restapi.bean;

import com.streamsets.datacollector.dynamicpreview.DynamicPreviewRequestJson;
import java.util.List;

public class DynamicPreviewRequestWithOverridesJson {
   private List<StageOutputJson> stageOutputsToOverrideJson;
   private DynamicPreviewRequestJson dynamicPreviewRequestJson;

   public List<StageOutputJson> getStageOutputsToOverrideJson() {
      return this.stageOutputsToOverrideJson;
   }

   public void setStageOutputsToOverrideJson(List<StageOutputJson> stageOutputsToOverrideJson) {
      this.stageOutputsToOverrideJson = stageOutputsToOverrideJson;
   }

   public DynamicPreviewRequestJson getDynamicPreviewRequestJson() {
      return this.dynamicPreviewRequestJson;
   }

   public void setDynamicPreviewRequestJson(DynamicPreviewRequestJson dynamicPreviewRequestJson) {
      this.dynamicPreviewRequestJson = dynamicPreviewRequestJson;
   }
}
