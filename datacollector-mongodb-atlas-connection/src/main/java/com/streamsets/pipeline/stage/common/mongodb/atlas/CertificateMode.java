package com.streamsets.pipeline.stage.common.mongodb.atlas;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum CertificateMode implements Label {
   EMBEDDED("Embedded"),
   FILE("File");

   private final String label;

   private CertificateMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static CertificateMode[] $values() {
      return new CertificateMode[]{EMBEDDED, FILE};
   }
}
