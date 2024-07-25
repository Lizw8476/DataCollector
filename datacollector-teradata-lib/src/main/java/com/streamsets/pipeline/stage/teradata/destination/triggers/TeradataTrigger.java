package com.streamsets.pipeline.stage.teradata.destination.triggers;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.teradata.destination.Errors;
import com.streamsets.pipeline.stage.teradata.destination.TeradataContext;
import com.streamsets.pipeline.stage.teradata.destination.utils.SqlUtils;
import com.streamsets.stage.config.DataLoadingErrors;
import com.streamsets.stage.config.data.fileformat.CsvFileFormatConfig;
import com.streamsets.stage.config.data.fileformat.FileFormat;
import com.streamsets.stage.config.data.fileformat.FileFormatConfig;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.StageConfigs;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.triggers.LoadTrigger;
import com.streamsets.stage.config.triggers.LoadedRecordsInformation;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;
import java.io.SequenceInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import java.util.Collections;
import java.util.Iterator;
import java.util.StringJoiner;
import org.apache.commons.lang3.RandomStringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class TeradataTrigger implements LoadTrigger {
   private static final Logger LOG = LoggerFactory.getLogger(TeradataTrigger.class);
   private final TeradataContext teradataContext;
   private final StageConfigs stageConfigs;
   private final int threadNumber;
   private final String fileFormatOptions;

   TeradataTrigger(TeradataContext teradataContext, StageConfigs stageConfigs, int threadNumber) {
      this.teradataContext = teradataContext;
      this.stageConfigs = stageConfigs;
      this.threadNumber = threadNumber;
      this.fileFormatOptions = getFileFormatOptions(teradataContext.getFileFormat(), teradataContext.getFileFormatConfig());
   }

   public LoadedRecordsInformation process(TableDef tableDef, String stagedFile) throws StageException {
      LoadedRecordsInformation recordsInformation = new LoadedRecordsInformation();

      try {
         String stagingTable = this.getTemporaryTableName();
         LOG.debug("Running Load Trigger to table {} using {}", tableDef.getName(), stagingTable);

         try {
            this.createStagingTable(tableDef, stagedFile, stagingTable, this.stageConfigs.getStageUrl());
            recordsInformation.setNumRecordsLoaded(this.executeTrigger(tableDef, stagingTable));
            LOG.debug("Load Trigger to table {} using {} finished with {} records", new Object[]{tableDef.getName(), stagingTable, recordsInformation.getNumRecordsLoaded()});
         } finally {
            this.dropTemporaryTable(tableDef, stagingTable);
         }

         return recordsInformation;
      } catch (SQLTransientConnectionException var10) {
         throw new StageException(DataLoadingErrors.DATA_LOADING_39, new Object[]{var10});
      } catch (Exception var11) {
         throw new StageException(DataLoadingErrors.DATA_LOADING_38, new Object[]{stagedFile, tableDef.getName(), var11});
      }
   }

   private static String getFileFormatOptions(FileFormat fileFormat, FileFormatConfig fileFormatConfig) {
      String options;
      switch (fileFormat) {
         case CSV:
            options = String.format("HEADER ('FALSE') ROWFORMAT ('{\"field_delimiter\":\"%s\",\"record_delimiter\":\"\\n\"}')\n", ((CsvFileFormatConfig)fileFormatConfig).getColumnSeparator());
            break;
         case PARQUET:
            options = "STOREDAS ('PARQUET')";
            break;
         default:
            options = "";
      }

      return options;
   }

   protected abstract String getSqlTrigger(TableDef var1, String var2);

   private String getTemporaryTableName() {
      return String.format("sdc_tmp_%s_%s", this.threadNumber, RandomStringUtils.randomAlphanumeric(14));
   }

   protected void createStagingTable(TableDef tableDef, String stagedFile, String tableName, String stageUrl) throws SQLException {
      if (this.teradataContext.isEnableFastLoad()) {
         this.createTemporaryTable(tableDef, tableName);
         this.fastLoadStagingFile(tableDef, tableName, stagedFile);
      } else {
         this.createForeignTable(tableDef, stagedFile, tableName, this.teradataContext.getAuthorizationDatabase(), this.teradataContext.getAuthorizationName(), stageUrl);
      }

   }

   private void createTemporaryTable(TableDef tableDef, String tableName) throws SQLException {
      LOG.debug("Creating Temporary Staging table {}", tableName);
      String createTmpTableSql = SqlUtils.getCreateTableDdl(tableDef.getDatabase(), tableName, tableDef.getColumns(), Collections.emptySet(), this.teradataContext.isCdcData(), tableDef.isCaseSensitive());
      this.teradataContext.getDataSourceOperator().query(createTmpTableSql).execute();
   }

   private void fastLoadStagingFile(TableDef tableDef, String tableName, String stagedFile) {
      LOG.debug("Creating FastLoad Staging table {} using {}", tableName, stagedFile);
      StringJoiner headerJoiner = new StringJoiner(",");
      StringJoiner valuesJoiner = new StringJoiner(",");
      if (this.teradataContext.isCdcData()) {
         headerJoiner.add("_CDC_OP_");
         valuesJoiner.add("?");
      }

      Iterator var6 = tableDef.getColumns().iterator();

      while(var6.hasNext()) {
         ColumnDef columnDef = (ColumnDef)var6.next();
         headerJoiner.add(columnDef.getName());
         valuesJoiner.add("?");
      }

      String fastLoadInsert = SqlUtils.getFastLoadInsertIntoDdl(tableDef.getDatabase(), tableName, valuesJoiner.toString(), tableDef.isCaseSensitive());

      try {
         InputStream dataStream = Files.newInputStream((new File(stagedFile)).toPath());

         try {
            String header = headerJoiner + System.getProperty("line.separator");
            InputStream isHeader = new ByteArrayInputStream(header.getBytes(StandardCharsets.US_ASCII));
            InputStream combined = new SequenceInputStream(isHeader, dataStream);
            this.teradataContext.getFastLoadOperator().prepareQuery(fastLoadInsert).preparePreparedStatement((preparedStatement) -> {
               preparedStatement.setAsciiStream(1, combined, -1);
            }).executeUpdate();
         } catch (Throwable var12) {
            if (dataStream != null) {
               try {
                  dataStream.close();
               } catch (Throwable var11) {
                  var12.addSuppressed(var11);
               }
            }

            throw var12;
         }

         if (dataStream != null) {
            dataStream.close();
         }

      } catch (Exception var13) {
         Exception actualException = var13;
         if (var13 instanceof SQLException) {
            int exceptionDepth = 0;

            for(SQLException next = (SQLException)var13; exceptionDepth < 5 && (next = next.getNextException()) != null; ++exceptionDepth) {
               actualException = next;
            }
         }

         LOG.error("Error performing FastLoad Staging in {}", tableName);
         throw new StageException(Errors.TERADATA_32, new Object[]{tableDef.getName(), actualException});
      }
   }

   private void createForeignTable(TableDef tableDef, String stagedFile, String tableName, String authorizationDatabase, String authorizationName, String stageUrl) throws SQLException {
      LOG.debug("Creating Foreign Staging table {} using {}", tableName, stagedFile);
      String createForeignTableSql = SqlUtils.getCreateForeignTableDdl(tableDef.getDatabase(), tableName, authorizationDatabase, authorizationName, tableDef.getColumns(), this.teradataContext.isCdcData(), stageUrl + stagedFile, this.fileFormatOptions, tableDef.isCaseSensitive());
      this.teradataContext.getDataSourceOperator().query(createForeignTableSql).execute();
   }

   private int executeTrigger(TableDef tableDef, String foreignTable) throws SQLException {
      String insertIntoSql = this.getSqlTrigger(tableDef, foreignTable);
      return this.teradataContext.getDataSourceOperator().query(insertIntoSql).executeUpdate();
   }

   private void dropTemporaryTable(TableDef tableDef, String tableName) {
      LOG.debug("Dropping Temporary tables associated to {}", tableDef.getName());

      try {
         String dropTableSql = SqlUtils.getDropTableDdl(tableDef.getDatabase(), tableName, tableDef.isCaseSensitive());
         this.teradataContext.getDataSourceOperator().query(dropTableSql).execute();
         if (this.teradataContext.isEnableFastLoad()) {
            String tableError1 = tableName + "_ERR_1";
            dropTableSql = SqlUtils.getDropTableDdl(tableDef.getDatabase(), tableError1, tableDef.isCaseSensitive());
            this.teradataContext.getDataSourceOperator().query(dropTableSql).retry(false).execute();
            String tableError2 = tableName + "_ERR_2";
            dropTableSql = SqlUtils.getDropTableDdl(tableDef.getDatabase(), tableError2, tableDef.isCaseSensitive());
            this.teradataContext.getDataSourceOperator().query(dropTableSql).retry(false).execute();
         }
      } catch (SQLException var6) {
         LOG.error("Error dropping Temporary tables associated to {}", tableName, var6);
      }

   }
}
