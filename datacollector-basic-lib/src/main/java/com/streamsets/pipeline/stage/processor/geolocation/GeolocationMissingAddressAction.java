package com.streamsets.pipeline.stage.processor.geolocation;

import com.streamsets.pipeline.api.Label;

public enum GeolocationMissingAddressAction implements Label {
   TO_ERROR("Send to Error"),
   REPLACE_WITH_NULLS("Replace With Nulls"),
   IGNORE("Ignore");

   private String name;

   private GeolocationMissingAddressAction(String name) {
      this.name = name;
   }

   public String getLabel() {
      return this.name;
   }

   // $FF: synthetic method
   private static GeolocationMissingAddressAction[] $values() {
      return new GeolocationMissingAddressAction[]{TO_ERROR, REPLACE_WITH_NULLS, IGNORE};
   }
}
