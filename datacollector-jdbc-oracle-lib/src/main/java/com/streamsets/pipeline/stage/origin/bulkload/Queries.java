package com.streamsets.pipeline.stage.origin.bulkload;

public class Queries {
   public static final String VALIDATION_QUERY = "SELECT * FROM dual";
   private static final String GET_FIRST_AND_LAST_ROW_ID = "SELECT MIN(ROWID), MAX(ROWID) FROM \"%s\".\"%s\"";
   private static final String COUNT_QUERY = "SELECT count(1) FROM \"%s\".\"%s\" WHERE rowid >= %s AND rowid < %s";
   private static final String COUNT_QUERY_SINGLE_TABLE = "SELECT count(1) FROM \"%s\".\"%s\"";
   private static final String GET_OBJECT_ID = "SELECT object_id FROM all_objects WHERE object_name = '%s'";
   private static final String GET_BLOCKS = "SELECT DISTINCT MAX(block_id) OVER (PARTITION BY grp) max_blocks FROM (SELECT block_id, TRUNC((SUM(blocks) OVER (ORDER BY block_id)-0.01)/(SUM(blocks) OVER ()/4)) grp FROM dba_extents WHERE segment_name = '%s' AND owner = '%s')  ORDER BY max_blocks";
   private static final String PREPARE_BLOCK = "SELECT CAST(dbms_rowid.rowid_create(1, %d, relative_fno, block_id + %d, 0) AS rowid) FROM dba_extents WHERE segment_name = '%s' AND owner = '%s' AND extent_id = 0";

   Queries() {
   }

   public static String getSelectQuery(boolean isLastBlock) {
      return isLastBlock ? "SELECT t.*, rowid FROM \"%s\".\"%s\" t WHERE rowid >= %s AND rowid <= %s" : "SELECT t.*, rowid FROM \"%s\".\"%s\" t WHERE rowid >= %s AND rowid < %s";
   }

   public static String getFirstAndLastRowID() {
      return "SELECT MIN(ROWID), MAX(ROWID) FROM \"%s\".\"%s\"";
   }

   public static String getCountQuery() {
      return "SELECT count(1) FROM \"%s\".\"%s\" WHERE rowid >= %s AND rowid < %s";
   }

   public static String getGetObjectId() {
      return "SELECT object_id FROM all_objects WHERE object_name = '%s'";
   }

   public static String getCountQuerySingleTable() {
      return "SELECT count(1) FROM \"%s\".\"%s\"";
   }

   public static String getGetBlocks() {
      return "SELECT DISTINCT MAX(block_id) OVER (PARTITION BY grp) max_blocks FROM (SELECT block_id, TRUNC((SUM(blocks) OVER (ORDER BY block_id)-0.01)/(SUM(blocks) OVER ()/4)) grp FROM dba_extents WHERE segment_name = '%s' AND owner = '%s')  ORDER BY max_blocks";
   }

   public static String getPrepareBlock() {
      return "SELECT CAST(dbms_rowid.rowid_create(1, %d, relative_fno, block_id + %d, 0) AS rowid) FROM dba_extents WHERE segment_name = '%s' AND owner = '%s' AND extent_id = 0";
   }

   public static String prepareBlock(Long objectId, Long blockId, String tableName, String username) {
      return String.format(getPrepareBlock(), objectId, blockId, tableName, username);
   }

   public static String prepareBlock(String rowId) {
      return String.format("CAST('%s' AS ROWID)", rowId);
   }
}
