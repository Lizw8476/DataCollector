package com.streamsets.pipeline.stage.teradata.destination;

import com.google.common.base.Preconditions;
import com.streamsets.stage.config.data.fileformat.FileFormat;
import com.streamsets.stage.config.data.fileformat.FileFormatConfig;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.utils.DataSourceOperator;

public class TeradataContext {
   private final DataSourceOperator dataSourceOperator;
   private final DataSourceOperator fastLoadOperator;
   private final TableDefStore tableDefStore;
   private final boolean isTableElVar;
   private final String normalizedTableName;
   private final boolean isTableAutoCreate;
   private final boolean enableFastLoad;
   private final String authorizationDatabase;
   private final String authorizationName;
   private final boolean isCdcData;
   private final FileFormat fileFormat;
   private final FileFormatConfig fileFormatConfig;

   public static Builder builder() {
      return new Builder();
   }

   public TeradataContext(DataSourceOperator dataSource, DataSourceOperator fastLoadOperator, TableDefStore tableDefStore, boolean isTableElVar, String normalizedTableName, boolean isTableAutoCreate, boolean enableFastLoad, String authorizationDatabase, String authorizationName, boolean isCdcData, FileFormat fileFormat, FileFormatConfig fileFormatConfig) {
      this.dataSourceOperator = dataSource;
      this.fastLoadOperator = fastLoadOperator;
      this.tableDefStore = tableDefStore;
      this.isTableElVar = isTableElVar;
      this.normalizedTableName = normalizedTableName;
      this.isTableAutoCreate = isTableAutoCreate;
      this.enableFastLoad = enableFastLoad;
      this.authorizationDatabase = authorizationDatabase;
      this.authorizationName = authorizationName;
      this.isCdcData = isCdcData;
      this.fileFormat = fileFormat;
      this.fileFormatConfig = fileFormatConfig;
   }

   public DataSourceOperator getDataSourceOperator() {
      return this.dataSourceOperator;
   }

   public DataSourceOperator getFastLoadOperator() {
      return this.fastLoadOperator;
   }

   public TableDefStore getTableDefStore() {
      return this.tableDefStore;
   }

   public boolean isTableElVar() {
      return this.isTableElVar;
   }

   public String getNormalizedTableName() {
      return this.normalizedTableName;
   }

   public boolean isTableAutoCreate() {
      return this.isTableAutoCreate;
   }

   public boolean isEnableFastLoad() {
      return this.enableFastLoad;
   }

   public String getAuthorizationDatabase() {
      return this.authorizationDatabase;
   }

   public String getAuthorizationName() {
      return this.authorizationName;
   }

   public boolean isCdcData() {
      return this.isCdcData;
   }

   public FileFormat getFileFormat() {
      return this.fileFormat;
   }

   public FileFormatConfig getFileFormatConfig() {
      return this.fileFormatConfig;
   }

   public static class Builder {
      private DataSourceOperator dataSourceOperator;
      private DataSourceOperator fastLoadOperator;
      private TableDefStore tableDefStore;
      private boolean isTableElVar;
      private String normalizedTableName;
      private boolean isTableAutoCreate;
      private boolean enableFastLoad;
      private String authorizationDatabase;
      private String authorizationName;
      private boolean isCdcData;
      private FileFormat fileFormat;
      private FileFormatConfig fileFormatConfig;

      public Builder setDataSourceOperator(DataSourceOperator dataSourceOperator) {
         this.dataSourceOperator = dataSourceOperator;
         return this;
      }

      public Builder setFastLoadOperator(DataSourceOperator fastLoadOperator) {
         this.fastLoadOperator = fastLoadOperator;
         return this;
      }

      public Builder setTableDefStore(TableDefStore tableDefStore) {
         this.tableDefStore = tableDefStore;
         return this;
      }

      public Builder setIsTableElVar(boolean isTableElVar) {
         this.isTableElVar = isTableElVar;
         return this;
      }

      public Builder setNormalizedTableName(String normalizedTableName) {
         this.normalizedTableName = normalizedTableName;
         return this;
      }

      public Builder setIsTableAutoCreate(boolean isTableAutoCreate) {
         this.isTableAutoCreate = isTableAutoCreate;
         return this;
      }

      public Builder setEnableFastLoad(boolean enableFastLoad) {
         this.enableFastLoad = enableFastLoad;
         return this;
      }

      public Builder setAuthorizationDatabase(String authorizationDatabase) {
         this.authorizationDatabase = authorizationDatabase;
         return this;
      }

      public Builder setAuthorizationName(String authorizationName) {
         this.authorizationName = authorizationName;
         return this;
      }

      public Builder setIsCdcData(boolean isCdcData) {
         this.isCdcData = isCdcData;
         return this;
      }

      public Builder setFileFormat(FileFormat fileFormat) {
         this.fileFormat = fileFormat;
         return this;
      }

      public Builder setFileFormatConfig(FileFormatConfig fileFormatConfig) {
         this.fileFormatConfig = fileFormatConfig;
         return this;
      }

      public TeradataContext build() {
         Preconditions.checkState(this.dataSourceOperator != null, "dataSourceOperator cannot be NULL");
         Preconditions.checkState(this.tableDefStore != null, "tableDefStore cannot be NULL");
         Preconditions.checkState(this.normalizedTableName != null, "normalizedTableName cannot be NULL");
         Preconditions.checkState(this.authorizationDatabase != null, "authorizationDatabase cannot be NULL");
         Preconditions.checkState(this.authorizationName != null, "authorizationName cannot be NULL");
         Preconditions.checkState(this.fileFormat != null, "fileFormat cannot be NULL");
         Preconditions.checkState(this.fileFormatConfig != null, "fileFormatConfig cannot be NULL");
         return new TeradataContext(this.dataSourceOperator, this.fastLoadOperator, this.tableDefStore, this.isTableElVar, this.normalizedTableName, this.isTableAutoCreate, this.enableFastLoad, this.authorizationDatabase, this.authorizationName, this.isCdcData, this.fileFormat, this.fileFormatConfig);
      }
   }
}
