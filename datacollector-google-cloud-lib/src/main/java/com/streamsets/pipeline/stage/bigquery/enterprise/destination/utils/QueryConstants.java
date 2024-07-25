package com.streamsets.pipeline.stage.bigquery.enterprise.destination.utils;

public class QueryConstants {
   public static final String PLACEHOLDER_FOR_DEFAULT_FIELD_PARTITION = "streamsets_default_partition_column_for_EL_tables";
   public static final String CDC_OPERATION = "_CDC_OP_";
   public static final String TABLE_PREFIX = "sdc_tmp_%s";
   public static final String JOB_PREFIX = "sdc_tmp_%s";

   private QueryConstants() {
   }
}
