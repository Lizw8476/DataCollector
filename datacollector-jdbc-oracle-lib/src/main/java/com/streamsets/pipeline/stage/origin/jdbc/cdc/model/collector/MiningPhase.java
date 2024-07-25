package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector;

import com.streamsets.pipeline.api.Label;

public enum MiningPhase implements Label {
   LAUNCHING("Launching"),
   TABLES_FROM_CATALOG("Extracting Tables from Catalog"),
   TABLES_AND_COLUMNS_FROM_CATALOG("Extracting Tables and Columns from Catalog"),
   TABLES_AND_PRIMARY_KEYS_FROM_CATALOG("Extracting Tables and Primary Keys from Catalog"),
   TABLE_PARTITIONS_FROM_CATALOG("Extracting Table Partitions from Catalog"),
   TABLE_SUBPARTITIONS_FROM_CATALOG("Extracting Table Subpartitions from Catalog"),
   COLUMNS_FROM_CATALOG("Extracting Columns from Catalog"),
   PRIMARY_KEYS_FROM_CATALOG("Extracting Primary Keys from Catalog"),
   DICTIONARY_LOG_SELECTION("Selecting Log Files for Dictionary"),
   DICTIONARY_FROM_LOG("Extracting Dictionary from Log"),
   TABLES_FROM_OFFSET("Extracting Tables from Offset"),
   CONTENTS_FROM_LOGMINER("Extracting Contents from LogMiner"),
   WAITING_ARCHIVED_LOGS("Waiting for Available Archived Log Files"),
   POLLING_ARCHIVED_LOGS("Pooling for Archived Log Files Applied Status"),
   COLLECTING_LOG_FILES("Collecting Log Files for Data Ingestion"),
   CHECKING_LOG_FILES("Checking Log Files List for Data Ingestion"),
   SETTING_UP_LOGMINER_SESSION("Setting Up LogMiner Session"),
   STARTING_LOGMINER_SESSION("Starting LogMiner Session"),
   DESCRIBING_LOGMINER_SESSION("Retrieving LogMiner Session Description"),
   INGESTING_LOGMINER_CONTENTS("Ingesting LogMiner Contents"),
   INGESTING_LOGMINER_CONTENTS_DICTIONARY("Ingesting LogMiner Dictionary Contents"),
   INGESTING_LOGMINER_CONTENTS_DATA("Ingesting LogMiner Data Contents"),
   CRAFTING_LOGMINER_CONTENTS("Crafting LogMiner Contents"),
   FETCHING_LOGMINER_CONTENTS("Fetching LogMiner Contents"),
   ENDING_LOGMINER_SESSION("Ingesting LogMiner Contents");

   private final String label;

   private MiningPhase(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static MiningPhase[] $values() {
      return new MiningPhase[]{LAUNCHING, TABLES_FROM_CATALOG, TABLES_AND_COLUMNS_FROM_CATALOG, TABLES_AND_PRIMARY_KEYS_FROM_CATALOG, TABLE_PARTITIONS_FROM_CATALOG, TABLE_SUBPARTITIONS_FROM_CATALOG, COLUMNS_FROM_CATALOG, PRIMARY_KEYS_FROM_CATALOG, DICTIONARY_LOG_SELECTION, DICTIONARY_FROM_LOG, TABLES_FROM_OFFSET, CONTENTS_FROM_LOGMINER, WAITING_ARCHIVED_LOGS, POLLING_ARCHIVED_LOGS, COLLECTING_LOG_FILES, CHECKING_LOG_FILES, SETTING_UP_LOGMINER_SESSION, STARTING_LOGMINER_SESSION, DESCRIBING_LOGMINER_SESSION, INGESTING_LOGMINER_CONTENTS, INGESTING_LOGMINER_CONTENTS_DICTIONARY, INGESTING_LOGMINER_CONTENTS_DATA, CRAFTING_LOGMINER_CONTENTS, FETCHING_LOGMINER_CONTENTS, ENDING_LOGMINER_SESSION};
   }
}
