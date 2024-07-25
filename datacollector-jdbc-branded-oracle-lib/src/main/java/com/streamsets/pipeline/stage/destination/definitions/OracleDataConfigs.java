package com.streamsets.pipeline.stage.destination.definitions;

import com.streamsets.stage.config.data.fileformat.FileFormat;
import com.streamsets.stage.config.definitions.ColumnType;
import com.streamsets.stage.config.definitions.TargetDataConfigs;

public interface OracleDataConfigs extends TargetDataConfigs {
   default FileFormat getFileFormat() {
      throw new UnsupportedOperationException();
   }

   default boolean isIgnoreMissingFields() {
      throw new UnsupportedOperationException();
   }

   default String getMissingValue(ColumnType columnType) {
      throw new UnsupportedOperationException();
   }

   default String getInvalidValue(ColumnType columnType) {
      throw new UnsupportedOperationException();
   }

   default String getRowFieldPath() {
      throw new UnsupportedOperationException();
   }
}
