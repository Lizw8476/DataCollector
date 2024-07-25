package com.streamsets.pipeline.stage.processor.jdbclookup;

import com.codahale.metrics.Meter;
import com.codahale.metrics.Timer;
import com.google.common.cache.CacheLoader;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.jdbc.CachedRowResultSet;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.lib.jdbc.JdbcUtil;
import com.streamsets.pipeline.lib.jdbc.UnknownTypeAction;
import com.streamsets.pipeline.lib.jdbc.UtilsProvider;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.sql.Connection;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcLookupLoader extends CacheLoader<String, Optional> {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcLookupLoader.class);
   private final int maxClobSize;
   private final int maxBlobSize;
   private final ErrorRecordHandler errorRecordHandler;
   private final Map columnsToTypes;
   private final DataSource dataSource;
   private final Meter selectMeter;
   private final Timer selectTimer;
   private final JdbcUtil jdbcUtil;
   private final DatabaseVendor vendor;
   private final UnknownTypeAction unknownTypeAction;

   public JdbcLookupLoader(Stage.Context context, DataSource dataSource, Map columnsToTypes, int maxClobSize, int maxBlobSize, ErrorRecordHandler errorRecordHandler, DatabaseVendor vendor, UnknownTypeAction unknownTypeAction) {
      this.dataSource = dataSource;
      this.columnsToTypes = columnsToTypes;
      this.maxClobSize = maxClobSize;
      this.maxBlobSize = maxBlobSize;
      this.errorRecordHandler = errorRecordHandler;
      this.selectMeter = context.createMeter("Select Queries");
      this.selectTimer = context.createTimer("Select Queries");
      this.jdbcUtil = UtilsProvider.getJdbcUtil();
      this.vendor = vendor;
      this.unknownTypeAction = unknownTypeAction;
   }

   public Optional load(String key) throws Exception {
      return this.lookupValuesForRecord(key);
   }

   private Optional lookupValuesForRecord(String preparedQuery) throws StageException {
      LOG.debug("Executing SQL:  {}", preparedQuery);
      List lookupItems = new ArrayList();
      Timer.Context t = this.selectTimer.time();

      try {
         Connection connection;
         Optional var28;
         label270: {
            connection = this.dataSource.getConnection();

            try {
               label255: {
                  Statement stmt = connection.createStatement();

                  label240: {
                     try {
                        CachedRowResultSet resultSet;
                        label256: {
                           resultSet = new CachedRowResultSet(stmt, stmt.executeQuery(preparedQuery));

                           try {
                              t.stop();
                              t = null;

                              while(resultSet.next()) {
                                 ResultSetMetaData md = resultSet.getMetaData();
                                 LinkedHashMap fields = this.jdbcUtil.resultSetToFields(resultSet, this.maxClobSize, this.maxBlobSize, this.columnsToTypes, this.errorRecordHandler, this.unknownTypeAction, this.vendor);
                                 if (this.jdbcUtil.getErrorParsingSQL()) {
                                    break;
                                 }

                                 int numColumns = md.getColumnCount();
                                 if (fields.size() != numColumns) {
                                    throw new OnRecordErrorException(JdbcErrors.JDBC_35, new Object[]{fields.size(), numColumns});
                                 }

                                 lookupItems.add(fields);
                              }

                              if (!lookupItems.isEmpty()) {
                                 break label256;
                              }

                              var28 = Optional.empty();
                           } catch (Throwable var22) {
                              try {
                                 resultSet.close();
                              } catch (Throwable var21) {
                                 var22.addSuppressed(var21);
                              }

                              throw var22;
                           }

                           resultSet.close();
                           break label240;
                        }

                        resultSet.close();
                     } catch (Throwable var23) {
                        if (stmt != null) {
                           try {
                              stmt.close();
                           } catch (Throwable var20) {
                              var23.addSuppressed(var20);
                           }
                        }

                        throw var23;
                     }

                     if (stmt != null) {
                        stmt.close();
                     }
                     break label255;
                  }

                  if (stmt != null) {
                     stmt.close();
                  }
                  break label270;
               }
            } catch (Throwable var24) {
               if (connection != null) {
                  try {
                     connection.close();
                  } catch (Throwable var19) {
                     var24.addSuppressed(var19);
                  }
               }

               throw var24;
            }

            if (connection != null) {
               connection.close();
            }

            return Optional.of(lookupItems);
         }

         if (connection != null) {
            connection.close();
         }

         return var28;
      } catch (SQLException var25) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var25);
         LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_02, var25, new Object[]{preparedQuery, errorInformation}));
         throw new OnRecordErrorException(JdbcErrors.JDBC_02, new Object[]{preparedQuery, errorInformation});
      } finally {
         if (t != null) {
            t.stop();
         }

         this.selectMeter.mark();
      }
   }
}
