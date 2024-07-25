package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common;

public class PostgresCDCStatements {
   public static final String SELECT_SLOT = "select * from pg_replication_slots where slot_name = ?";
   public static final String COUNT_SLOTS = "select count(*) from pg_replication_slots";
   public static final String CREATE_SLOT = "select * from pg_create_logical_replication_slot(?, ?)";
   public static final String TERMINATE_SLOT = "select pg_terminate_backend(active_pid) from pg_replication_slots where active = true and slot_name = ?";
   public static final String DROP_SLOT = "select pg_drop_replication_slot(slot_name) from pg_replication_slots where slot_name = ?";
   public static final String CHECK_WAL_SENDER_ACTIVE = "select * from pg_stat_replication where application_name = ?";
   public static final String SELECT_USER = "select ? from pg_user";
   public static final String GRANT_USER = "grant rds_replication to %s;";
   public static final String SHOW_WAL_LEVEL = "SHOW wal_level";
   public static final String REQUIRED_WAL_LEVEL = "logical";
   public static final String SHOW_MAX_REPLICATION_SLOTS = "SHOW max_replication_slots";
}
