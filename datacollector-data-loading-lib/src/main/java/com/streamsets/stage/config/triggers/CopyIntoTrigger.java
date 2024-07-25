package com.streamsets.stage.config.triggers;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.stage.config.DataLoadingErrors;
import com.streamsets.stage.config.definitions.TableDef;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CopyIntoTrigger implements LoadTrigger {
   private static final Logger LOG = LoggerFactory.getLogger(CopyIntoTrigger.class);
   public static final String ROWS_LOADED_FIELD = "rows_loaded";
   public static final String ROWS_UNLOADED_FIELD = "rows_unloaded";
   private static final String FIRST_ERROR_COLUMN_FIELD = "first_error_column_name";
   private static final String FIRST_ERROR_LINE_FIELD = "first_error_line";
   private static final String FIRST_ERROR_FIELD = "first_error";
   private static final String STATUS_FIELD = "status";
   private static final String SQL_STATUS_LOADED = "LOADED";
   private static final String SQL_STATUS_PARTIALLY_LOADED = "PARTIALLY_LOADED";
   private static final String SQL_STATUS_LOAD_FAILED = "LOAD_FAILED";
   private static final String UNSUCCESSFUL_LOADING_MESSAGE = "An error has occurred while processing the record number %s with the column number %s, named %s: \n%s - %s.";
   private final QueryExecutor queryExecutor;
   private final SqlIngestGenerator generator;
   private final String rowsCounterField;

   public CopyIntoTrigger(QueryExecutor queryExecutor, SqlIngestGenerator generator, String rowsCounterField) {
      this.queryExecutor = queryExecutor;
      this.generator = generator;
      this.rowsCounterField = rowsCounterField;
   }

   public LoadedRecordsInformation process(TableDef tableDef, String stagedFile) throws StageException {
      LOG.debug("Requesting copy into of '{}' file", stagedFile);
      LoadedRecordsInformation recordsInformation = new LoadedRecordsInformation();
      ResultSet resultSet = null;

      try {
         String copyIntoSql = this.generator.generate(tableDef, stagedFile);
         LOG.debug("Running COPY to table {} statement:\n{}", tableDef.getName(), copyIntoSql);

         try {
            resultSet = this.queryExecutor.execute(copyIntoSql);
            if (resultSet != null && resultSet.next()) {
               this.getNumRecordsLoaded(resultSet, stagedFile, recordsInformation);
               this.getLoadingStatus(resultSet, recordsInformation);
            } else {
               LOG.warn("COPY INTO should have returned the copy report");
            }
         } finally {
            this.closeTheResultSet(resultSet);
         }

         return recordsInformation;
      } catch (SQLTransientConnectionException var11) {
         throw new StageException(DataLoadingErrors.DATA_LOADING_39, new Object[]{var11});
      } catch (Exception var12) {
         throw new StageException(DataLoadingErrors.DATA_LOADING_38, new Object[]{stagedFile, tableDef.getName(), var12});
      }
   }

   private void getNumRecordsLoaded(ResultSet resultSet, String stagedFile, LoadedRecordsInformation recordsInformation) {
      try {
         int rowsProcessed = resultSet.getInt(this.rowsCounterField);
         LOG.debug("Stage file '{}' copied '{}' records", stagedFile, rowsProcessed);
         recordsInformation.setNumRecordsLoaded(rowsProcessed);
      } catch (SQLException var5) {
         LOG.debug("The number of processed rows could not be retrieved as column '{}' is not present in the result set.", this.rowsCounterField);
      }

   }

   private void getLoadingStatus(ResultSet resultSet, LoadedRecordsInformation recordsInformation) {
      try {
         String loadingStatus = resultSet.getString("status");
         if (loadingStatus.equals("LOADED")) {
            recordsInformation.setRecordsLoadingState(RecordsLoadingState.SUCCESSFUL);
         } else if (loadingStatus.equals("LOAD_FAILED") || loadingStatus.equals("PARTIALLY_LOADED")) {
            recordsInformation.setRecordsLoadingState(RecordsLoadingState.UNSUCCESSFUL);
            String[] firstErrorColumn = resultSet.getString("first_error_column_name").split("\\[")[1].split(":");
            recordsInformation.setAdditionalInformation(String.format("An error has occurred while processing the record number %s with the column number %s, named %s: \n%s - %s.", resultSet.getString("first_error_line"), firstErrorColumn[1].substring(0, firstErrorColumn[1].length() - 1), firstErrorColumn[0], loadingStatus, resultSet.getString("first_error")));
         }
      } catch (Exception var5) {
         LOG.debug("Could not retrieve information regarding the status of the processed file due to missing fields in the copy report's result set.");
      }

   }

   private void closeTheResultSet(ResultSet resultSet) {
      try {
         if (resultSet != null && !resultSet.isClosed()) {
            resultSet.close();
         }
      } catch (SQLException var3) {
      }

   }

   public interface QueryExecutor {
      ResultSet execute(String var1) throws SQLException;
   }
}
