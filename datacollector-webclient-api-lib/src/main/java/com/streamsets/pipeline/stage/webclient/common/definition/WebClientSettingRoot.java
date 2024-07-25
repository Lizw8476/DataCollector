package com.streamsets.pipeline.stage.webclient.common.definition;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum WebClientSettingRoot implements Label {
   WEBCLIENT("configuration"),
   GITHUB("githubConfiguration");

   private final String label;

   private WebClientSettingRoot(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static WebClientSettingRoot[] $values() {
      return new WebClientSettingRoot[]{WEBCLIENT, GITHUB};
   }
}
