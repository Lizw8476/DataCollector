package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.ErrorCode;

public enum AuroraPostgresErrors implements ErrorCode {
   AURORA_00("Error while connecting to the database"),
   AURORA_01("Invalid JDBC URL. Use the following format: 'jdbc:postgresql:aws://<database-name>.<database-instance>.<aws_region>.rds.amazonaws.com:<port>/"),
   AURORA_05("Incorrect driver {} for PostgreSQL Aurora database");

   private final String message;

   private AuroraPostgresErrors(String message) {
      this.message = message;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.message;
   }

   // $FF: synthetic method
   private static AuroraPostgresErrors[] $values() {
      return new AuroraPostgresErrors[]{AURORA_00, AURORA_01, AURORA_05};
   }
}
