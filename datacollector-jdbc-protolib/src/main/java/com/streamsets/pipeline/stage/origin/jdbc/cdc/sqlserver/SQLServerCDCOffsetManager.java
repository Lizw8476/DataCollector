package com.streamsets.pipeline.stage.origin.jdbc.cdc.sqlserver;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.multithread.ConnectionManager;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.sqlserver.events.OffsetRemovedEvent;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Iterator;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SQLServerCDCOffsetManager {
   private static final Logger LOG = LoggerFactory.getLogger(SQLServerCDCOffsetManager.class);
   public static final String MIN_LSN_COL = "min_lsn";
   private static final String MIN_LSN_SQL_QUERY = "SELECT MIN(CONVERT(varchar, __$start_lsn, 2)) as %s from %s";
   private static final String NUM_ROWS_COL = "num_rows";
   private static final String OFFSET_TABLE_NAME_STRING = "tableName=";
   private static final String TABLE_ROWS_SQL_QUERY = "SELECT COUNT(*) as %s FROM cdc.fn_cdc_get_all_changes_%s(sys.fn_cdc_get_min_lsn('%s'), sys.fn_cdc_get_max_lsn(), N'all')";
   private ConnectionManager connectionManager;
   private PushSource.Context context;
   private JdbcUtil jdbcUtil;
   private Map offsets;

   public SQLServerCDCOffsetManager(ConnectionManager connectionManager, PushSource.Context context, JdbcUtil jdbcUtil) {
      this.connectionManager = connectionManager;
      this.context = context;
      this.jdbcUtil = jdbcUtil;
   }

   public void manageOffsets(Map offsets) {
      this.offsets = offsets;
      Iterator var2 = offsets.entrySet().iterator();

      while(var2.hasNext()) {
         Map.Entry offset = (Map.Entry)var2.next();
         this.manageOffset(offset);
      }

   }

   public void manageOffset(Map.Entry offset) {
      int numRowsOffsetTable = -1;
      String offsetMinLsn = null;
      String offsetTableName = null;
      String offsetStartLsn = null;
      if (offset != null && !((String)offset.getKey()).equals("$com.streamsets.pipeline.stage.origin.jdbc.CDC.sqlserver.SQLServerCDCSource.offset.version$")) {
         offsetTableName = this.getOffsetTableName(offset);
         if (offsetTableName != null) {
            offsetStartLsn = this.getOffsetStartLsn(offset);
            if (offsetStartLsn != null) {
               this.connectionManager.closeConnection();
               numRowsOffsetTable = this.getNumberOfRowsFromTable(offsetTableName);
               if (numRowsOffsetTable > 0) {
                  offsetMinLsn = this.getMinLsnFromTable(offsetTableName);
               }
            }

            if (numRowsOffsetTable == 0 || numRowsOffsetTable > 0 && offsetMinLsn != null && Long.parseLong(offsetStartLsn, 16) < Long.parseLong(offsetMinLsn, 16)) {
               LOG.trace("Removing offset: " + offset);
               this.offsets.remove(offset.getKey());
               this.createAndSendOneBatchWithOffsetRemovedEvent(offset, offsetTableName, offsetStartLsn, numRowsOffsetTable, offsetMinLsn);
            }
         }
      }

   }

   private String getOffsetTableName(Map.Entry offset) {
      String offsetTableName = null;
      String[] offsetKeyInfo = ((String)offset.getKey()).split(";;;");
      String[] var4 = offsetKeyInfo;
      int var5 = offsetKeyInfo.length;

      for(int var6 = 0; var6 < var5; ++var6) {
         String infoKey = var4[var6];
         if (infoKey.contains("tableName=")) {
            String tableName = infoKey.split("=")[1];
            if (tableName.startsWith("cdc.") && tableName.endsWith("_CT")) {
               offsetTableName = tableName;
               break;
            }
         }
      }

      LOG.debug("Offset Table Name: " + offsetTableName);
      return offsetTableName;
   }

   private String getOffsetStartLsn(Map.Entry offset) {
      String offsetStartLsn = null;
      String[] offsetValueInfo = ((String)offset.getValue()).split("::");
      String[] var4 = offsetValueInfo;
      int var5 = offsetValueInfo.length;

      for(int var6 = 0; var6 < var5; ++var6) {
         String infoValue = var4[var6];
         if (infoValue.contains("__$start_lsn")) {
            offsetStartLsn = infoValue.split("=")[1];
            break;
         }
      }

      LOG.debug("Offset Start LSN: " + offsetStartLsn);
      return offsetStartLsn;
   }

   private int getNumberOfRowsFromTable(String offsetTableName) {
      String captureInstance = offsetTableName.split("cdc.")[1].split("_CT")[0];
      String result = this.executeSqlQuery(String.format("SELECT COUNT(*) as %s FROM cdc.fn_cdc_get_all_changes_%s(sys.fn_cdc_get_min_lsn('%s'), sys.fn_cdc_get_max_lsn(), N'all')", "num_rows", captureInstance, captureInstance), "num_rows");
      int numRowsOffsetTable = -1;

      try {
         numRowsOffsetTable = result != null ? Integer.parseInt(result) : -1;
      } catch (NumberFormatException var6) {
         LOG.error("Failed to parse '" + result + "' as Integer: ", var6);
      }

      return numRowsOffsetTable;
   }

   private String getMinLsnFromTable(String offsetTableName) {
      return this.executeSqlQuery(String.format("SELECT MIN(CONVERT(varchar, __$start_lsn, 2)) as %s from %s", "min_lsn", offsetTableName), "min_lsn");
   }

   private String executeSqlQuery(String sqlQuery, String column) {
      String result = null;

      try {
         PreparedStatement ps = this.connectionManager.getConnection().prepareStatement(sqlQuery);

         try {
            ResultSet rs = ps.executeQuery();

            try {
               LOG.debug("Executing Query: {}", sqlQuery);

               while(true) {
                  if (rs.isClosed() || !rs.next()) {
                     this.jdbcUtil.closeQuietly(rs);
                     this.jdbcUtil.closeQuietly(ps);
                     break;
                  }

                  result = rs.getString(column);
               }
            } catch (Throwable var17) {
               if (rs != null) {
                  try {
                     rs.close();
                  } catch (Throwable var16) {
                     var17.addSuppressed(var16);
                  }
               }

               throw var17;
            }

            if (rs != null) {
               rs.close();
            }
         } catch (Throwable var18) {
            if (ps != null) {
               try {
                  ps.close();
               } catch (Throwable var15) {
                  var18.addSuppressed(var15);
               }
            }

            throw var18;
         }

         if (ps != null) {
            ps.close();
         }
      } catch (SQLException var19) {
         LOG.error("Failed to get table's '" + column + "': ", var19);
      } finally {
         this.connectionManager.closeConnection();
      }

      return result;
   }

   private void createAndSendOneBatchWithOffsetRemovedEvent(Map.Entry offset, String offsetTableName, String offsetStartLsn, int numRowsOffsetTable, String offsetMinLsn) {
      BatchContext batchContext = this.context.startBatch();
      OffsetRemovedEvent.EVENT_CREATOR.create(this.context, batchContext).with("offset", offset.toString()).with("offset-table-name", offsetTableName).with("offset-start-lsn", offsetStartLsn).with("num-rows-in-table-before-offset-removed", (long)numRowsOffsetTable).with("offset-min-lsn", offsetMinLsn).createAndSend();
      this.context.processBatch(batchContext);
   }
}
