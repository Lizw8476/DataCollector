package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;
import java.util.ArrayList;
import java.util.List;

@GenerateResourceBundle
public enum HttpCollectModeValues implements Label {
   Stream(true, "Stream"),
   Reader(true, "Reader"),
   Bytes(true, "Bytes"),
   String(true, "String");

   private final boolean eligible;
   private final String label;

   private HttpCollectModeValues(boolean eligible, String label) {
      this.eligible = eligible;
      this.label = label;
   }

   public boolean isEligible() {
      return this.eligible;
   }

   public String getLabel() {
      return this.label;
   }

   public static HttpCollectModeValues[] eligible() {
      List modes = new ArrayList();
      HttpCollectModeValues[] var1 = values();
      int var2 = var1.length;

      for(int var3 = 0; var3 < var2; ++var3) {
         HttpCollectModeValues status = var1[var3];
         if (status.isEligible()) {
            modes.add(status);
         }
      }

      return (HttpCollectModeValues[])modes.toArray(new HttpCollectModeValues[0]);
   }

   // $FF: synthetic method
   private static HttpCollectModeValues[] $values() {
      return new HttpCollectModeValues[]{Stream, Reader, Bytes, String};
   }
}
