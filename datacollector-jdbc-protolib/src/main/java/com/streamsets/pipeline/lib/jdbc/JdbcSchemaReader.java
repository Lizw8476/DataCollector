package com.streamsets.pipeline.lib.jdbc;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorCodeRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.jdbc.schemawriter.JdbcSchemaWriter;
import com.streamsets.pipeline.lib.jdbc.typesupport.JdbcType;
import com.streamsets.pipeline.lib.jdbc.typesupport.JdbcTypeInfo;
import com.streamsets.pipeline.stage.processor.jdbcmetadata.JdbcMetadataProcessor;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JdbcSchemaReader {
   private static final Logger LOG = LoggerFactory.getLogger(JdbcMetadataProcessor.class);
   @VisibleForTesting
   public static final int COLUMN_NAME = 4;
   @VisibleForTesting
   public static final int DATA_TYPE = 5;
   @VisibleForTesting
   public static final int TYPE_STRING = 6;
   @VisibleForTesting
   public static final int COLUMN_SIZE = 7;
   @VisibleForTesting
   public static final int DECIMAL_DIGITS = 9;
   private final HikariDataSource dataSource;
   private final JdbcSchemaWriter schemaWriter;
   private final JdbcUtil jdbcUtil;

   public JdbcSchemaReader(HikariDataSource dataSource, JdbcSchemaWriter schemaWriter) {
      this.dataSource = dataSource;
      this.schemaWriter = schemaWriter;
      this.jdbcUtil = UtilsProvider.getJdbcUtil();
   }

   public LinkedHashMap getTableSchema(String schema, String tableName, ErrorCodeRetriever errorCodeRetriever) {
      LinkedHashMap columns = new LinkedHashMap();
      LOG.info("Loading schema for table {}.{}", schema, tableName);

      try {
         Connection connection = this.dataSource.getConnection();

         LinkedHashMap var23;
         label117: {
            try {
               ResultSet metaDataColumns;
               String type;
               try {
                  label118: {
                     metaDataColumns = this.jdbcUtil.getTableMetadata(connection, schema, tableName);

                     label119: {
                        try {
                           if (!metaDataColumns.next()) {
                              var23 = columns;
                              break label119;
                           }
                        } catch (Throwable var15) {
                           if (metaDataColumns != null) {
                              try {
                                 metaDataColumns.close();
                              } catch (Throwable var14) {
                                 var15.addSuppressed(var14);
                              }
                           }

                           throw var15;
                        }

                        if (metaDataColumns != null) {
                           metaDataColumns.close();
                        }
                        break label118;
                     }

                     if (metaDataColumns != null) {
                        metaDataColumns.close();
                     }
                     break label117;
                  }
               } catch (SQLException var16) {
                  type = ErrorInformationRetriever.retrieveErrorCause(var16);
                  LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_203, var16, new Object[]{tableName, type}));
                  throw new StageException(JdbcErrors.JDBC_203, new Object[]{tableName, type});
               }

               try {
                  metaDataColumns = this.jdbcUtil.getColumnMetadata(connection, schema, tableName);

                  try {
                     while(metaDataColumns.next()) {
                        type = metaDataColumns.getString(6);
                        int dataType = metaDataColumns.getInt(5);
                        String columnName = metaDataColumns.getString(4);
                        JdbcType jdbcType = JdbcType.valueOf(type, dataType);
                        if (jdbcType == null) {
                           LOG.error(ErrorLogFormatter.formatError(JdbcErrors.JDBC_91, new Object[]{columnName, type, dataType}));
                           throw new StageException(JdbcErrors.JDBC_91, new Object[]{columnName, type, dataType});
                        }

                        JdbcTypeInfo typeInfo = jdbcType.getSupport().createTypeInfo(jdbcType, this.schemaWriter, metaDataColumns.getInt(7), metaDataColumns.getInt(9));
                        LOG.info("\tLoaded column '{}' {}('{}') as internal type {}", new Object[]{columnName, type, dataType, typeInfo});
                        columns.put(columnName, typeInfo);
                     }
                  } catch (Throwable var17) {
                     if (metaDataColumns != null) {
                        try {
                           metaDataColumns.close();
                        } catch (Throwable var13) {
                           var17.addSuppressed(var13);
                        }
                     }

                     throw var17;
                  }

                  if (metaDataColumns != null) {
                     metaDataColumns.close();
                  }
               } catch (SQLException var18) {
                  type = ErrorInformationRetriever.retrieveErrorCause(var18);
                  LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_09, var18, new Object[]{tableName, type}));
                  throw new StageException(JdbcErrors.JDBC_09, new Object[]{tableName, type});
               }
            } catch (Throwable var19) {
               if (connection != null) {
                  try {
                     connection.close();
                  } catch (Throwable var12) {
                     var19.addSuppressed(var12);
                  }
               }

               throw var19;
            }

            if (connection != null) {
               connection.close();
            }

            return columns;
         }

         if (connection != null) {
            connection.close();
         }

         return var23;
      } catch (SQLException var20) {
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var20);
         ErrorCode errorCode = errorCodeRetriever.getErrorCodeFromException(var20);
         LOG.error(ErrorLogFormatter.formatException(errorCode, var20, new Object[]{errorInformation}));
         throw new StageException(errorCode, new Object[]{errorInformation});
      }
   }
}
