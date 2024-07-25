package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain;

public class OffsetConstants {
   public static final String ZONE_ID_PARAMETER_NAME = "zoneId";
   public static final String OFFSET_VERSION_COMMITTED = "v2";
   public static final String OFFSET_VERSION_UNCOMMITTED = "v3";
   public static final String OFFSET_MODE_COMMITTED = "committed";
   public static final String OFFSET_MODE_UNCOMMITTED = "uncommitted";
   public static final String OFFSET_DELIM = "::";
   public static final String DEFAULT_scn = "0";
   public static final int DEFAULT_sequence = 0;
   public static final String DEFAULT_txnId = "";
   public static final String LEGACY_INVALID_OFFSET_STRING = "NULL";
}
