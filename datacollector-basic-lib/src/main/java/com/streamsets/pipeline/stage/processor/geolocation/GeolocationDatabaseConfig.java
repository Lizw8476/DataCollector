package com.streamsets.pipeline.stage.processor.geolocation;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class GeolocationDatabaseConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "GeoIP2 Database File",
      description = "An absolute path or a file under SDC resources directory in GeoIP2 format",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "GEOLOCATION"
   )
   public String geoIP2DBFile;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "GeoIP2 Database Type",
      description = "The type of GeoIP2 database being used",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "GEOLOCATION"
   )
   @ValueChooserModel(GeolocationDBTypeEnumChooserValues.class)
   public GeolocationDBType geoIP2DBType;

   public String toString() {
      return "GeolocationFieldConfig{geoIP2DBFile='" + this.geoIP2DBFile + '\'' + ", geoIP2DBType='" + this.geoIP2DBType + '\'' + '}';
   }
}
