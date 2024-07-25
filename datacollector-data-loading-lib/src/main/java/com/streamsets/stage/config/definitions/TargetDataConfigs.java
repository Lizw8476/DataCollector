package com.streamsets.stage.config.definitions;

import com.streamsets.pipeline.api.Stage;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.sql.DataSource;

public interface TargetDataConfigs extends DataConfigs {
   boolean isCdcData();

   boolean isDataDriftEnabled();

   boolean isAlwaysCreateVarcharColumns();

   String getRowFieldPath();

   Set getIgnoreFields();

   boolean isIgnoreMissingFields();

   boolean isIgnoreFieldsWithInvalidTypes();

   String getMissingValue(ColumnType var1);

   String getInvalidValue(ColumnType var1);

   boolean isPKMetadataFromJdbcHeader();

   Map getCdcKeyColumnsAllTables();

   List getPrimaryKeyColumns(String var1);

   void addPrimaryKeyColumns(String var1, List var2);

   List getPKInformation(Stage.Context var1, DataSource var2);

   boolean replicateDecimalValues();
}
