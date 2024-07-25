package com.streamsets.pipeline.stage.lib.common.snowflake.definitions;

import com.streamsets.stage.config.definitions.DataConfigs;
import java.util.Collections;
import java.util.List;

public interface SnowflakeDataConfigs extends DataConfigs {
   default String getAvroSchemaLocation() {
      return null;
   }

   default String getAvroSchema() {
      return null;
   }

   default boolean isAvroNullableFields() {
      return false;
   }

   default boolean isAvroDefaultNullable() {
      return false;
   }

   default boolean isExpandTypes() {
      return false;
   }

   default String getPrecisionAttribute() {
      return null;
   }

   default int getPrecisionDefault() {
      return 0;
   }

   default String getScaleAttribute() {
      return null;
   }

   default int getScaleDefault() {
      return 0;
   }

   default List getAvroDeFaultTypes() {
      return Collections.emptyList();
   }
}
