package com.streamsets.pipeline.lib.jdbc.multithread;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.jdbc.CachedRowResultSet;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.UtilsProvider;
import com.streamsets.pipeline.lib.jdbc.multithread.util.OffsetQueryUtil;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TableReadContext {
   private static final Logger LOGGER = LoggerFactory.getLogger(TableReadContext.class);
   private final DatabaseVendor vendor;
   private final PreparedStatement ps;
   private final String query;
   private ResultSet rs;
   private final boolean neverEvict;
   private int numberOfBatches;
   private long numberOfRecords;
   private final JdbcUtil jdbcUtil;
   private final Connection connection;
   private boolean firstRecord;
   private boolean firstRecordRead;

   public TableReadContext(DatabaseVendor vendor, Connection connection, String query, List paramValuesToSet, int fetchSize, int queryTimeout, Stage.Context context) throws SQLException, StageException {
      this(vendor, connection, query, paramValuesToSet, fetchSize, queryTimeout, false, context);
   }

   public TableReadContext(DatabaseVendor vendor, Connection connection, String query, List paramValuesToSet, int fetchSize, int queryTimeout, boolean neverEvict, Stage.Context context) throws SQLException, StageException {
      this.firstRecord = true;
      this.firstRecordRead = false;
      this.vendor = vendor;
      this.connection = connection;
      this.jdbcUtil = UtilsProvider.getJdbcUtil();
      this.query = query;
      LOGGER.debug("Executing Query :{}", query);
      LOGGER.debug("Parameter Types And Values {}", paramValuesToSet);
      this.ps = connection.prepareStatement(query);
      this.ps.setFetchSize(fetchSize);
      if (queryTimeout >= 0) {
         this.ps.setQueryTimeout(queryTimeout);
      }

      this.setPreparedStParameters(paramValuesToSet);
      AtomicInteger state = new AtomicInteger(-1);
      AtomicReference exceptionMessage = new AtomicReference();
      this.rs = (ResultSet)context.remoteIdleCall(() -> {
         return new CachedRowResultSet(this.ps, this.ps.executeQuery());
      }, (i) -> {
         try {
            if (i == null) {
               return true;
            } else {
               state.set(i.next() ? 1 : 0);
               return state.get() == 0;
            }
         } catch (SQLException var4) {
            exceptionMessage.set(ErrorInformationRetriever.retrieveErrorCause(var4));
            return true;
         }
      }, "Executing JDBC query {} ", new Object[]{query});
      if (state.get() == -1) {
         throw new SQLException((String)exceptionMessage.get());
      } else {
         this.firstRecord = state.get() == 1;
         this.setFirstRecordRead(false);
         this.resetProcessingMetrics();
         this.neverEvict = neverEvict;
      }
   }

   private void setPreparedStParameters(List paramValuesToSet) throws SQLException, StageException {
      for(int paramIdx = 1; paramIdx <= paramValuesToSet.size(); ++paramIdx) {
         setParamVal(this.vendor, this.ps, paramIdx, (Integer)((Pair)paramValuesToSet.get(paramIdx - 1)).getLeft(), (String)((Pair)paramValuesToSet.get(paramIdx - 1)).getRight());
      }

   }

   private static void setParamVal(DatabaseVendor vendor, PreparedStatement ps, int paramIdx, int sqlType, String paramVal) throws SQLException, StageException {
      Utils.checkState(OffsetQueryUtil.SQL_TYPE_TO_FIELD_TYPE.containsKey(sqlType) || ((Set)TableContextUtil.VENDOR_PARTITIONABLE_TYPES.getOrDefault(vendor, Collections.emptySet())).contains(sqlType), Utils.format("Unsupported Partition Offset Type: {}", new Object[]{sqlType}));
      switch (sqlType) {
         case 91:
            ps.setDate(paramIdx, new Date(Long.valueOf(paramVal)));
            break;
         case 92:
            ps.setTime(paramIdx, new Time(Long.valueOf(paramVal)));
            break;
         case 93:
            Timestamp ts = TableContextUtil.getTimestampForOffsetValue(paramVal);
            ps.setTimestamp(paramIdx, ts);
            break;
         default:
            switch (vendor) {
               case ORACLE:
                  if (((Set)TableContextUtil.VENDOR_PARTITIONABLE_TYPES.get(DatabaseVendor.ORACLE)).contains(sqlType)) {
                     switch (sqlType) {
                        case -102:
                        case -101:
                           ps.setObject(paramIdx, paramVal == null ? null : ZonedDateTime.parse(paramVal, DateTimeFormatter.ISO_OFFSET_DATE_TIME));
                           return;
                        default:
                           throw new IllegalStateException(Utils.format("Unsupported type for ORACLE database: {}", new Object[]{sqlType}));
                     }
                  }
                  break;
               case SQL_SERVER:
                  if (((Set)TableContextUtil.VENDOR_PARTITIONABLE_TYPES.get(DatabaseVendor.SQL_SERVER)).contains(sqlType) && sqlType == -155) {
                     ps.setObject(paramIdx, paramVal, sqlType);
                     return;
                  }
            }

            ps.setObject(paramIdx, Field.create((Field.Type)OffsetQueryUtil.SQL_TYPE_TO_FIELD_TYPE.get(sqlType), paramVal).getValue());
      }

   }

   public ResultSet getResultSet() {
      return this.rs;
   }

   public String getQuery() {
      return this.query;
   }

   public int getNumberOfBatches() {
      return this.numberOfBatches;
   }

   public long getNumberOfRecords() {
      return this.numberOfRecords;
   }

   public void resetProcessingMetrics() {
      this.numberOfBatches = 0;
      this.numberOfRecords = 0L;
   }

   public void addProcessingMetrics(int batch, long records) {
      this.numberOfBatches += batch;
      this.numberOfRecords += records;
   }

   public boolean isNeverEvict() {
      return this.neverEvict;
   }

   public void destroy() {
      this.jdbcUtil.closeQuietly(this.rs);
      this.jdbcUtil.closeQuietly(this.ps);
   }

   public ResultSet getMoreResultSet() throws SQLException {
      ResultSet resultSet = null;
      if (this.ps.getMoreResults()) {
         resultSet = this.ps.getResultSet();
      }

      return resultSet;
   }

   public void closeResultSet() {
      try {
         if (this.rs != null && !this.rs.isClosed()) {
            this.rs.close();
         }
      } catch (SQLException var2) {
         LOGGER.warn("Exception thrown while trying to close result set, continuing");
      }

   }

   public Connection getConnection() {
      return this.connection;
   }

   public boolean hasFirstRecord() {
      return this.firstRecord;
   }

   public boolean isFirstRecordRead() {
      return this.firstRecordRead;
   }

   public void setFirstRecordRead(boolean firstRecordRead) {
      this.firstRecordRead = firstRecordRead;
   }
}
