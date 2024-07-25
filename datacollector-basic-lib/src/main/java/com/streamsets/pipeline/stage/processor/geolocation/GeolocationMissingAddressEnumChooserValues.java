package com.streamsets.pipeline.stage.processor.geolocation;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class GeolocationMissingAddressEnumChooserValues extends BaseEnumChooserValues {
   public GeolocationMissingAddressEnumChooserValues() {
      super(GeolocationMissingAddressAction.class);
   }
}
